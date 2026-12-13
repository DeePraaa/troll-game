package onemore.model;

/**
 * Catatan "run" yang sedang berjalan: jumlah mati per level dan lama main.
 *
 * Aturan:
 * - Mati dan waktu dicatat selama sebuah level belum diselesaikan di run ini.
 *   Keluar dari level lalu masuk lagi tidak menghapus catatan.
 * - Level yang sudah selesai di run ini tidak menambah catatan lagi kalau dimainkan ulang.
 * - Begitu semua level selesai, run dikirim ke leaderboard dan catatan dikosongkan.
 * - Catatan milik pemain yang sedang aktif; penyimpanannya diurus PlayerService (database + file).
 */
public final class Run {
    private static final int N = Level.count();

    private static final int[] deaths = new int[N];
    private static final boolean[] done = new boolean[N];
    private static long frames = 0;

    private Run() { }

    public static synchronized boolean isDone(int level) { return done[level]; }

    public static synchronized void addDeath(int level) {
        if (done[level]) return;
        deaths[level]++;
        ModelEvents.fireChanged();
    }

    /** Dipanggil tiap frame main. Hanya dihitung kalau level ini belum selesai di run ini. */
    public static synchronized void addFrame(int level) {
        if (!done[level]) frames++;
    }

    public static synchronized void markDone(int level) {
        done[level] = true;
        ModelEvents.fireChanged();
    }

    public static synchronized boolean allDone() {
        for (boolean d : done) if (!d) return false;
        return true;
    }

    public static synchronized int totalDeaths() {
        int t = 0;
        for (int d : deaths) t += d;
        return t;
    }

    public static synchronized int totalMs() {
        return (int) Math.min(Integer.MAX_VALUE, frames * 1000L / 60);
    }

    public static synchronized int[] perLevel() { return deaths.clone(); }

    /** Kosongkan catatan (setelah run masuk leaderboard, atau saat reset progres). */
    public static synchronized void reset() {
        java.util.Arrays.fill(deaths, 0);
        java.util.Arrays.fill(done, false);
        frames = 0;
        ModelEvents.fireChanged();
    }

    /** Simpan sekarang (dipanggil saat keluar dari layar main). */
    public static void flush() { ModelEvents.fireChanged(); }

    public static synchronized boolean[] doneFlags() { return done.clone(); }

    public static synchronized long frames() { return frames; }

    /** Dipanggil PlayerService saat memuat data pemain. */
    public static synchronized void set(int[] d, boolean[] f, long fr) {
        for (int i = 0; i < N; i++) {
            deaths[i] = (d != null && i < d.length) ? Math.max(0, d[i]) : 0;
            done[i] = f != null && i < f.length && f[i];
        }
        frames = Math.max(0, fr);
    }
}
