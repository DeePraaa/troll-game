package onemore.model;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Properties;
import onemore.exception.SaveFileException;

// Atribusi AI: dibantu Claude (Anthropic) untuk mengubah Progress dari static menjadi instance Persistable dengan eksepsi, tanpa catch kosong (syarat 1, 4).
/**
 * Progres pemain: berapa level yang sudah diselesaikan.
 * Level 1 selalu terbuka. Menyelesaikan level N membuka level N+1.
 * Disimpan di berkas di folder pengguna (lihat {@link Persistable}).
 */
public class Progress implements Persistable {
    private final File file;
    private int completed = 0;

    public Progress(File file) {
        this.file = file;
    }

    /** Berkas bawaan di folder pengguna. */
    public static Progress atDefaultLocation() {
        return new Progress(new File(System.getProperty("user.home"), ".onemore-progress.properties"));
    }

    /** Jumlah level yang sudah selesai (0 sampai jumlah level). */
    public int completed() { return completed; }

    /** index mulai dari 0 (level 1 = index 0). */
    public boolean isUnlocked(int index) { return index <= completed; }

    public boolean isCompleted(int index) { return index < completed; }

    /** Dipanggil saat level nomor 'levelNumber' (mulai dari 1) selesai. */
    public void complete(int levelNumber) {
        if (levelNumber > completed) {
            completed = Math.min(levelNumber, Level.count());
        }
    }

    /** Kunci lagi semua level kecuali level 1. */
    public void reset() { completed = 0; }

    @Override
    public void load() throws SaveFileException {
        completed = 0;
        if (!file.isFile()) return;                     // belum pernah menyimpan: mulai dari awal
        Properties p = new Properties();
        try (InputStream in = new FileInputStream(file)) {
            p.load(in);
            int n = Integer.parseInt(p.getProperty("completed", "0").trim());
            completed = Math.max(0, Math.min(n, Level.count()));
        } catch (IOException | NumberFormatException e) {
            completed = 0;
            throw new SaveFileException("Berkas progres rusak, progres dimulai dari awal.", e);
        }
    }

    @Override
    public void save() throws SaveFileException {
        Properties p = new Properties();
        p.setProperty("completed", String.valueOf(completed));
        try (OutputStream out = new FileOutputStream(file)) {
            p.store(out, "One More - progress");
        } catch (IOException e) {
            throw new SaveFileException("Progres tidak bisa disimpan ke " + file.getName()
                    + ". Progres hanya berlaku sampai game ditutup.", e);
        }
    }
}
