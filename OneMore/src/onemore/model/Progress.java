package onemore.model;

/**
 * Progres pemain yang sedang aktif: berapa level yang sudah diselesaikan.
 * Level 1 selalu terbuka. Menyelesaikan level N membuka level N+1.
 * Penyimpanan per nama pemain diurus PlayerService (lewat ModelEvents) (database + cadangan file).
 */
public final class Progress {
    private static int completed = 0;

    private Progress() { }

    /** Jumlah level yang sudah selesai (0 sampai jumlah level). */
    public static synchronized int completed() { return completed; }

    /** index mulai dari 0 (level 1 = index 0). */
    public static synchronized boolean isUnlocked(int index) { return index <= completed; }

    public static synchronized boolean isCompleted(int index) { return index < completed; }

    /** Dipanggil PlayerService saat memuat data pemain. */
    public static synchronized void set(int n) { completed = Math.max(0, Math.min(n, Level.count())); }

    /** Dipanggil saat level nomor 'levelNumber' (mulai dari 1) selesai. */
    public static void complete(int levelNumber) {
        synchronized (Progress.class) {
            if (levelNumber <= completed) return;
            completed = Math.min(levelNumber, Level.count());
        }
        ModelEvents.fireChanged();
    }

    /** Kunci lagi semua level kecuali level 1. */
    public static void reset() {
        synchronized (Progress.class) { completed = 0; }
        ModelEvents.fireChanged();
    }
}
