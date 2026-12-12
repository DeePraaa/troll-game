import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Properties;

/**
 * Catatan "run" yang sedang berjalan: jumlah mati per level dan lama main.
 *
 * Aturan:
 * - Mati dan waktu dicatat selama sebuah level belum diselesaikan di run ini.
 *   Keluar dari level lalu masuk lagi tidak menghapus catatan.
 * - Level yang sudah selesai di run ini tidak menambah catatan lagi kalau dimainkan ulang.
 * - Begitu semua level selesai, run dikirim ke leaderboard dan catatan dikosongkan.
 * - Catatan disimpan di file di folder user, jadi tetap ada setelah game ditutup.
 */
final class Run {
    private static final File FILE = new File(System.getProperty("user.home"), ".onemore-run.properties");
    private static final int N = Level.count();

    private static final int[] deaths = new int[N];
    private static final boolean[] done = new boolean[N];
    private static long frames = 0;

    static {
        load();
        Runtime.getRuntime().addShutdownHook(new Thread(new Runnable() {
            @Override
            public void run() { save(); }
        }, "run-save"));
    }

    private Run() { }

    static synchronized boolean isDone(int level) { return done[level]; }

    static synchronized void addDeath(int level) {
        if (done[level]) return;
        deaths[level]++;
        save();
    }

    /** Dipanggil tiap frame main. Hanya dihitung kalau level ini belum selesai di run ini. */
    static synchronized void addFrame(int level) {
        if (!done[level]) frames++;
    }

    static synchronized void markDone(int level) {
        done[level] = true;
        save();
    }

    static synchronized boolean allDone() {
        for (boolean d : done) if (!d) return false;
        return true;
    }

    static synchronized int totalDeaths() {
        int t = 0;
        for (int d : deaths) t += d;
        return t;
    }

    static synchronized int totalMs() {
        return (int) Math.min(Integer.MAX_VALUE, frames * 1000L / 60);
    }

    static synchronized int[] perLevel() { return deaths.clone(); }

    /** Kosongkan catatan (setelah run masuk leaderboard, atau saat reset progres). */
    static synchronized void reset() {
        java.util.Arrays.fill(deaths, 0);
        java.util.Arrays.fill(done, false);
        frames = 0;
        save();
    }

    /** Simpan sekarang (dipanggil saat keluar dari layar main). */
    static synchronized void flush() { save(); }

    private static void load() {
        Properties p = new Properties();
        try (InputStream in = new FileInputStream(FILE)) {
            p.load(in);
            String[] d = p.getProperty("deaths", "").split(",");
            String[] f = p.getProperty("done", "").split(",");
            for (int i = 0; i < N; i++) {
                if (i < d.length && !d[i].trim().isEmpty()) deaths[i] = Math.max(0, Integer.parseInt(d[i].trim()));
                if (i < f.length) done[i] = "1".equals(f[i].trim());
            }
            frames = Math.max(0, Long.parseLong(p.getProperty("frames", "0").trim()));
        } catch (IOException | NumberFormatException e) {
            java.util.Arrays.fill(deaths, 0);
            java.util.Arrays.fill(done, false);
            frames = 0;      // belum ada file atau rusak: mulai kosong
        }
    }

    private static void save() {
        StringBuilder d = new StringBuilder(), f = new StringBuilder();
        for (int i = 0; i < N; i++) {
            if (i > 0) { d.append(','); f.append(','); }
            d.append(deaths[i]);
            f.append(done[i] ? '1' : '0');
        }
        Properties p = new Properties();
        p.setProperty("deaths", d.toString());
        p.setProperty("done", f.toString());
        p.setProperty("frames", String.valueOf(frames));
        try (OutputStream out = new FileOutputStream(FILE)) {
            p.store(out, "One More - current run");
        } catch (IOException e) {
            // gagal menyimpan: catatan hanya berlaku sampai game ditutup
        }
    }
}
