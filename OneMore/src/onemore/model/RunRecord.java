package onemore.model;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Arrays;
import java.util.Properties;
import onemore.exception.SaveFileException;

// Atribusi AI: dibantu Claude (Anthropic) untuk mengubah Run menjadi RunRecord instance Persistable dengan eksepsi, tanpa catch kosong (syarat 1, 4).
/**
 * Catatan "run" yang sedang berjalan: jumlah mati per level dan lama main.
 *
 * <p>Aturan:</p>
 * <ul>
 *   <li>Mati dan waktu dicatat selama sebuah level belum diselesaikan di run ini.
 *       Keluar dari level lalu masuk lagi tidak menghapus catatan.</li>
 *   <li>Level yang sudah selesai di run ini tidak menambah catatan lagi kalau dimainkan ulang.</li>
 *   <li>Begitu semua level selesai, run dikirim ke papan skor dan catatan dikosongkan.</li>
 *   <li>Catatan disimpan di berkas ({@link Persistable}), jadi permainan bisa dilanjutkan.</li>
 * </ul>
 */
public class RunRecord implements Persistable {
    /** Game berjalan 60 frame per detik; waktu dihitung dari jumlah frame. */
    public static final int FPS = 60;

    private final File file;
    private final int n = Level.count();
    private final int[] deaths = new int[n];
    private final boolean[] done = new boolean[n];
    private long frames = 0;

    public RunRecord(File file) {
        this.file = file;
    }

    public static RunRecord atDefaultLocation() {
        return new RunRecord(new File(System.getProperty("user.home"), ".onemore-run.properties"));
    }

    public synchronized boolean isDone(int level) { return done[level]; }

    public synchronized void addDeath(int level) {
        if (!done[level]) deaths[level]++;
    }

    /** Dipanggil tiap frame main. Hanya dihitung kalau level ini belum selesai di run ini. */
    public synchronized void addFrame(int level) {
        if (!done[level]) frames++;
    }

    public synchronized void markDone(int level) { done[level] = true; }

    public synchronized boolean allDone() {
        for (boolean d : done) if (!d) return false;
        return true;
    }

    public synchronized int totalDeaths() {
        int t = 0;
        for (int d : deaths) t += d;
        return t;
    }

    public synchronized int totalMs() {
        return (int) Math.min(Integer.MAX_VALUE, frames * 1000L / FPS);
    }

    public synchronized int[] perLevel() { return deaths.clone(); }

    /** Kosongkan catatan (setelah run masuk papan skor, atau saat reset progres). */
    public synchronized void reset() {
        Arrays.fill(deaths, 0);
        Arrays.fill(done, false);
        frames = 0;
    }

    @Override
    public synchronized void load() throws SaveFileException {
        reset();
        if (!file.isFile()) return;                     // belum ada catatan: mulai kosong
        Properties p = new Properties();
        try (InputStream in = new FileInputStream(file)) {
            p.load(in);
            String[] d = p.getProperty("deaths", "").split(",");
            String[] f = p.getProperty("done", "").split(",");
            for (int i = 0; i < n; i++) {
                if (i < d.length && !d[i].trim().isEmpty()) deaths[i] = Math.max(0, Integer.parseInt(d[i].trim()));
                if (i < f.length) done[i] = "1".equals(f[i].trim());
            }
            frames = Math.max(0, Long.parseLong(p.getProperty("frames", "0").trim()));
        } catch (IOException | NumberFormatException e) {
            reset();
            throw new SaveFileException("Catatan permainan rusak, run dimulai dari nol.", e);
        }
    }

    @Override
    public synchronized void save() throws SaveFileException {
        StringBuilder d = new StringBuilder(), f = new StringBuilder();
        for (int i = 0; i < n; i++) {
            if (i > 0) { d.append(','); f.append(','); }
            d.append(deaths[i]);
            f.append(done[i] ? '1' : '0');
        }
        Properties p = new Properties();
        p.setProperty("deaths", d.toString());
        p.setProperty("done", f.toString());
        p.setProperty("frames", String.valueOf(frames));
        try (OutputStream out = new FileOutputStream(file)) {
            p.store(out, "One More - current run");
        } catch (IOException e) {
            throw new SaveFileException("Catatan permainan tidak bisa disimpan ke " + file.getName()
                    + ". Catatan hanya berlaku sampai game ditutup.", e);
        }
    }
}
