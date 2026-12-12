import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Properties;

/**
 * Progres pemain: berapa level yang sudah diselesaikan.
 * Level 1 selalu terbuka. Menyelesaikan level N membuka level N+1.
 * Disimpan di file di folder user, jadi tetap ada setelah game ditutup.
 */
final class Progress {
    private static final File FILE = new File(System.getProperty("user.home"), ".onemore-progress.properties");
    private static int completed = load();

    private Progress() { }

    /** Jumlah level yang sudah selesai (0 sampai jumlah level). */
    static int completed() { return completed; }

    /** index mulai dari 0 (level 1 = index 0). */
    static boolean isUnlocked(int index) { return index <= completed; }

    static boolean isCompleted(int index) { return index < completed; }

    /** Dipanggil saat level nomor 'levelNumber' (mulai dari 1) selesai. */
    static void complete(int levelNumber) {
        if (levelNumber > completed) {
            completed = Math.min(levelNumber, Level.count());
            save();
        }
    }

    /** Kunci lagi semua level kecuali level 1. */
    static void reset() {
        completed = 0;
        save();
    }

    private static int load() {
        Properties p = new Properties();
        try (InputStream in = new FileInputStream(FILE)) {
            p.load(in);
            int n = Integer.parseInt(p.getProperty("completed", "0").trim());
            return Math.max(0, Math.min(n, Level.count()));
        } catch (IOException | NumberFormatException e) {
            return 0;   // belum ada file atau isinya rusak: mulai dari awal
        }
    }

    private static void save() {
        Properties p = new Properties();
        p.setProperty("completed", String.valueOf(completed));
        try (OutputStream out = new FileOutputStream(FILE)) {
            p.store(out, "One More - progress");
        } catch (IOException e) {
            // gagal menyimpan: game tetap jalan, progres hanya berlaku sampai game ditutup
        }
    }
}
