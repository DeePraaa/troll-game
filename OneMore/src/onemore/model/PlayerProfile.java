package onemore.model;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Profil lengkap seorang pemain: nama, level yang sudah selesai, dan catatan run yang sedang berjalan.
 * Nama dibandingkan tanpa membedakan huruf besar/kecil ({@link #key()}).
 * [AI-assisted: kerangka kelas ini dibantu Claude, isinya sudah saya baca dan pahami]
 */
public class PlayerProfile implements Exportable {
    public static final int N = Level.count();

    private final String name;
    private int completed;
    private int[] deaths = new int[N];
    private boolean[] done = new boolean[N];
    private long frames;
    private int rev;

    public PlayerProfile(String name) {
        this.name = name;
    }

    public String getName() { return name; }
    public int getCompleted() { return completed; }
    public int[] getDeaths() { return deaths.clone(); }
    public boolean[] getDone() { return done.clone(); }
    public long getFrames() { return frames; }
    public int getRev() { return rev; }
    public void setRev(int rev) { this.rev = rev; }

    /** Kunci unik nama: huruf kecil. "Depraa" dan "depraa" adalah pemain yang sama. */
    public String key() { return keyOf(name); }

    public static String keyOf(String name) {
        return name == null ? "" : name.trim().toLowerCase(Locale.ROOT);
    }

    /** Isi data permainan; nilai di luar batas dirapikan (mati tidak negatif, level 0..N). */
    public void setGameData(int completed, int[] d, boolean[] f, long frames) {
        this.completed = Math.max(0, Math.min(completed, N));
        for (int i = 0; i < N; i++) {
            deaths[i] = (d != null && i < d.length) ? Math.max(0, d[i]) : 0;
            done[i] = f != null && i < f.length && f[i];
        }
        this.frames = Math.max(0, frames);
    }

    public int totalDeaths() {
        int t = 0;
        for (int d : deaths) t += d;
        return t;
    }

    /** Ambil data pemain yang sedang aktif dari Progress dan Run. */
    public static PlayerProfile snapshot(String name, int rev) {
        PlayerProfile p = new PlayerProfile(name);
        p.setGameData(Progress.completed(), Run.perLevel(), Run.doneFlags(), Run.frames());
        p.rev = rev;
        return p;
    }

    /** Pasang data profil ini ke Progress dan Run (dipanggil saat pemain dipilih). */
    public void applyToGame() {
        Progress.set(completed);
        Run.set(deaths, done, frames);
    }

    // ------------------------------------------------------------ format teks "1,0,2,..."

    public static String joinInts(int[] a) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < N; i++) {
            if (i > 0) sb.append(',');
            sb.append(i < a.length ? a[i] : 0);
        }
        return sb.toString();
    }

    public static String joinFlags(boolean[] a) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < N; i++) {
            if (i > 0) sb.append(',');
            sb.append(i < a.length && a[i] ? '1' : '0');
        }
        return sb.toString();
    }

    /** Angka yang rusak dianggap 0. */
    public static int[] parseInts(String s) {
        int[] a = new int[N];
        String[] parts = s == null ? new String[0] : s.split(",");
        for (int i = 0; i < N && i < parts.length; i++) {
            try {
                a[i] = Math.max(0, Integer.parseInt(parts[i].trim()));
            } catch (NumberFormatException e) {
                a[i] = 0;   // data rusak: anggap belum pernah mati di level itu
            }
        }
        return a;
    }

    public static boolean[] parseFlags(String s) {
        boolean[] a = new boolean[N];
        String[] parts = s == null ? new String[0] : s.split(",");
        for (int i = 0; i < N && i < parts.length; i++) a[i] = "1".equals(parts[i].trim());
        return a;
    }

    // ------------------------------------------------------------ Exportable

    @Override
    public List<String> csvHeader() {
        return Arrays.asList("name", "completed", "deaths", "done", "frames");
    }

    @Override
    public List<String> toCsvFields() {
        List<String> f = new ArrayList<>();
        f.add(name);
        f.add(String.valueOf(completed));
        f.add(joinInts(deaths).replace(',', ';'));
        f.add(joinFlags(done).replace(',', ';'));
        f.add(String.valueOf(frames));
        return f;
    }

    @Override
    public String toString() {
        return name + " (level " + completed + "/" + N + ", mati " + totalDeaths() + ")";
    }
}
