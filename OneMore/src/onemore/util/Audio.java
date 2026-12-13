package onemore.util;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Properties;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.LineEvent;
import javax.sound.sampled.LineListener;

// Atribusi AI: dibantu Claude (Anthropic) untuk memindahkan ke paket util dan mengganti catch kosong dengan log (syarat 4).
/**
 * Musik latar dan efek suara.
 *
 * - Musik: file "music.wav" (16-bit PCM WAV) kalau ada, ditaruh di folder src proyek
 *   (sejajar dengan Main.java) atau di folder tempat game dijalankan.
 *   Kalau tidak ada, dipakai lagu bawaan yang dibuat lewat kode.
 * - Efek suara (lompat, mati) dibuat lewat kode, jadi tidak butuh file apa pun.
 * - Kalau komputer tidak punya output suara, semuanya diam-diam dimatikan dan game tetap jalan.
 *
 * Volume 0..100 untuk musik dan efek, disimpan di ~/.onemore-settings.properties.
 */
public final class Audio {
    private static final File FILE = new File(System.getProperty("user.home"), ".onemore-settings.properties");
    private static final float RATE = 22050f;
    private static final AudioFormat FORMAT = new AudioFormat(RATE, 16, 1, true, false);

    private static int musicVol = 70;
    private static int sfxVol = 80;
    private static boolean disabled = false;      // tidak ada perangkat suara
    private static Clip music = null;
    private static String musicInfo = "not started";

    private static final short[] JUMP = makeJump();
    private static final short[] DEATH = makeDeath();

    private static final ExecutorService SFX = Executors.newSingleThreadExecutor(new ThreadFactory() {
        @Override
        public Thread newThread(Runnable r) {
            Thread t = new Thread(r, "sfx");
            t.setDaemon(true);
            return t;
        }
    });

    static {
        load();
    }

    private Audio() { }

    // ---------------------------------------------------------------- pengaturan

    public static int musicVolume() { return musicVol; }

    public static int sfxVolume() { return sfxVol; }

    public static String musicInfo() { return musicInfo; }

    public static synchronized void setMusicVolume(int v) {
        musicVol = clamp(v);
        applyMusicVolume();
        save();
    }

    public static void setSfxVolume(int v) {
        sfxVol = clamp(v);
        save();
    }

    private static int clamp(int v) { return Math.max(0, Math.min(100, v)); }

    private static void load() {
        if (!FILE.isFile()) return;                  // belum pernah mengatur suara: pakai nilai bawaan
        Properties p = new Properties();
        try (InputStream in = new FileInputStream(FILE)) {
            p.load(in);
            musicVol = clamp(Integer.parseInt(p.getProperty("music", "70").trim()));
            sfxVol = clamp(Integer.parseInt(p.getProperty("sfx", "80").trim()));
        } catch (IOException | NumberFormatException e) {
            AppLog.info("Pengaturan suara belum ada atau rusak, memakai nilai bawaan", e);
        }
    }

    private static void save() {
        Properties p = new Properties();
        p.setProperty("music", String.valueOf(musicVol));
        p.setProperty("sfx", String.valueOf(sfxVol));
        try (OutputStream out = new FileOutputStream(FILE)) {
            p.store(out, "One More - sound settings");
        } catch (IOException e) {
            AppLog.warn("Pengaturan suara tidak bisa disimpan (tidak mengganggu permainan)", e);
        }
    }

    // ---------------------------------------------------------------- musik

    /** Mulai musik latar (aman dipanggil berkali-kali). Dijalankan di thread terpisah. */
    public static void startMusic() {
        Thread t = new Thread(new Runnable() {
            @Override
            public void run() { openMusic(); }
        }, "music-loader");
        t.setDaemon(true);
        t.start();
    }

    private static synchronized void openMusic() {
        if (music != null || disabled) return;
        Clip c = null;
        String info = "built-in loop";
        try {
            AudioInputStream ais = openMusicFile();
            if (ais != null) {
                try {
                    c = AudioSystem.getClip();
                    c.open(ais);
                    info = "music.wav";
                } catch (Exception e) {
                    if (c != null) c.close();
                    c = null;
                    info = "music.wav not supported (use 16-bit WAV), using built-in loop";
                } finally {
                    ais.close();
                }
            }
            if (c == null) {
                short[] pcm = makeMusic();
                byte[] b = toBytes(pcm, 1.0);
                c = AudioSystem.getClip();
                c.open(FORMAT, b, 0, b.length);
            }
        } catch (Throwable e) {
            disabled = true;
            musicInfo = "no audio device";
            return;
        }
        music = c;
        musicInfo = info;
        applyMusicVolume();
    }

    private static AudioInputStream openMusicFile() {
        try {
            InputStream in = Audio.class.getResourceAsStream("/music.wav");
            if (in == null) {
                File f = new File("music.wav");
                if (!f.isFile()) f = new File("src/music.wav");
                if (!f.isFile()) return null;
                in = new FileInputStream(f);
            }
            return AudioSystem.getAudioInputStream(new BufferedInputStream(in));
        } catch (Exception e) {
            AppLog.info("music.wav tidak bisa dibuka, memakai musik bawaan", e);
            return null;
        }
    }

    private static synchronized void applyMusicVolume() {
        Clip c = music;
        if (c == null) return;
        try {
            if (musicVol == 0) {
                c.stop();
                return;
            }
            if (c.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                FloatControl gain = (FloatControl) c.getControl(FloatControl.Type.MASTER_GAIN);
                float db = (float) (20.0 * Math.log10(musicVol / 100.0));
                gain.setValue(Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), db)));
            }
            if (!c.isRunning()) c.loop(Clip.LOOP_CONTINUOUSLY);
        } catch (Throwable e) {
            AppLog.warn("Volume musik tidak bisa diatur di perangkat ini", e);
        }
    }

    // ---------------------------------------------------------------- efek suara

    public static void jump() { play(JUMP); }

    public static void death() { play(DEATH); }

    private static void play(final short[] pcm) {
        if (disabled || sfxVol == 0) return;
        final double vol = sfxVol / 100.0;
        SFX.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    byte[] b = toBytes(pcm, vol);
                    final Clip c = AudioSystem.getClip();
                    c.open(FORMAT, b, 0, b.length);
                    c.addLineListener(new LineListener() {
                        @Override
                        public void update(LineEvent e) {
                            if (e.getType() == LineEvent.Type.STOP) c.close();
                        }
                    });
                    c.start();
                } catch (Throwable e) {
                    disabled = true;
                }
            }
        });
    }

    // ---------------------------------------------------------------- sintesis

    private static byte[] toBytes(short[] pcm, double vol) {
        byte[] b = new byte[pcm.length * 2];
        for (int i = 0; i < pcm.length; i++) {
            int v = (int) Math.round(pcm[i] * vol);
            b[2 * i] = (byte) (v & 0xff);
            b[2 * i + 1] = (byte) ((v >> 8) & 0xff);
        }
        return b;
    }

    private static short clip16(double v) {
        return (short) Math.max(-32767, Math.min(32767, Math.round(v * 32767)));
    }

    private static double square(double phase, double duty) {
        return (phase - Math.floor(phase)) < duty ? 1.0 : -1.0;
    }

    private static double triangle(double phase) {
        double f = phase - Math.floor(phase);
        return f < 0.5 ? 4 * f - 1 : 3 - 4 * f;
    }

    /** "Boing" pendek yang naik nadanya. */
    private static short[] makeJump() {
        int n = (int) (RATE * 0.16);
        short[] s = new short[n];
        double phase = 0;
        for (int i = 0; i < n; i++) {
            double t = i / (double) n;
            double f = 330 + 520 * t;
            phase += f / RATE;
            double env = Math.pow(1 - t, 1.5);
            s[i] = clip16(0.30 * env * square(phase, 0.5));
        }
        return s;
    }

    /** Nada turun dengan sedikit derau: "waah". */
    private static short[] makeDeath() {
        int n = (int) (RATE * 0.42);
        short[] s = new short[n];
        java.util.Random r = new java.util.Random(7);
        double phase = 0;
        for (int i = 0; i < n; i++) {
            double t = i / (double) n;
            double f = 420 * Math.pow(0.18, t);
            phase += f / RATE;
            double env = Math.pow(1 - t, 1.2);
            double tone = 0.7 * square(phase, 0.35) + 0.3 * (r.nextDouble() * 2 - 1);
            s[i] = clip16(0.34 * env * tone);
        }
        return s;
    }

    private static double midi(int note) {
        return 440.0 * Math.pow(2, (note - 69) / 12.0);
    }

    /** Lagu bawaan: arpeggio chiptune 8 birama yang diulang. */
    private static short[] makeMusic() {
        final double bpm = 132;
        int eighth = (int) (RATE * 60 / bpm / 2);
        int[][] chords = {
            {69, 72, 76}, {65, 69, 72}, {72, 76, 79}, {67, 71, 74},
            {69, 72, 76}, {65, 69, 72}, {67, 71, 74}, {69, 72, 76}
        };
        int[] bass = {45, 41, 48, 43, 45, 41, 43, 45};
        int[] patA = {0, 1, 2, 1, 2, 1, 0, 1};
        int[] patB = {2, 1, 2, 0, 2, 1, 2, 1};
        int bars = chords.length;
        double[] mix = new double[bars * 8 * eighth];
        java.util.Random r = new java.util.Random(3);
        for (int bar = 0; bar < bars; bar++) {
            int[] pat = bar >= 4 ? patB : patA;
            for (int e = 0; e < 8; e++) {
                int start = (bar * 8 + e) * eighth;
                double fl = midi(chords[bar][pat[e]]);
                double ph = 0;
                for (int i = 0; i < eighth; i++) {
                    double t = i / (double) eighth;
                    ph += fl / RATE;
                    mix[start + i] += 0.15 * Math.exp(-4.5 * t) * square(ph, 0.25);
                }
                if (e % 4 == 0) {
                    double fb = midi(bass[bar]);
                    double pb = 0;
                    int len = eighth * 4;
                    for (int i = 0; i < len && start + i < mix.length; i++) {
                        double t = i / (double) len;
                        pb += fb / RATE;
                        mix[start + i] += 0.26 * Math.exp(-1.6 * t) * triangle(pb);
                    }
                }
                if (e % 2 == 1) {
                    int len = (int) (RATE * 0.03);
                    for (int i = 0; i < len; i++) {
                        mix[start + i] += 0.05 * (1 - i / (double) len) * (r.nextDouble() * 2 - 1);
                    }
                }
            }
        }
        short[] out = new short[mix.length];
        for (int i = 0; i < out.length; i++) out[i] = clip16(mix[i]);
        return out;
    }
}
