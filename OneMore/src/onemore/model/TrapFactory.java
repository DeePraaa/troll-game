package onemore.model;

import java.util.HashMap;
import java.util.Map;

// DESIGN PATTERN: Factory Method. Alasan (3 kalimat):
// Peta level ditulis sebagai teks, jadi tiap huruf harus diubah menjadi objek jebakan yang berbeda-beda.
// Dengan pabrik ini, Level tidak perlu mengenal 18 kelas jebakan dan tidak ada switch panjang yang harus diubah tiap ada jebakan baru.
// Pembuatan objek terkumpul di satu tempat sehingga mudah dibaca, diuji, dan diganti.
// Dua kemungkinan nyata yang membuatnya perlu:
//   (1) Menambah jenis jebakan baru untuk level berikutnya: cukup satu kelas baru + satu baris CREATORS.put(...).
//   (2) Peta dimuat dari sumber lain (file level atau editor peta) yang isinya huruf yang sama: Level tetap tidak berubah.
/**
 * Pola desain FACTORY METHOD: membuat objek jebakan dari huruf di peta level.
 * Level tidak perlu tahu kelas konkret apa pun. Mau jebakan baru? Daftarkan satu baris di blok static.
 * [AI-assisted: pola ini dibantu Claude; tabel huruf dipindah dari switch lama di Level.parse]
 */
public final class TrapFactory {
    /** Cara membuat satu jebakan di kolom c, baris r; (altC, altR) = tujuan pintu kabur. */
    @FunctionalInterface
    interface Creator {
        Trap create(int c, int r, int altC, int altR);
    }

    private static final Map<Character, Creator> CREATORS = new HashMap<>();

    static {
        CREATORS.put('^', (c, r, ac, ar) -> new Spike(c, r, false));
        CREATORS.put('v', (c, r, ac, ar) -> new Spike(c, r, true));
        CREATORS.put('d', (c, r, ac, ar) -> new DecoySpike(c, r));
        CREATORS.put('S', (c, r, ac, ar) -> new HiddenSpike(c, r));
        CREATORS.put('D', (c, r, ac, ar) -> new DropSpike(c, r));
        CREATORS.put('p', (c, r, ac, ar) -> new PulseSpike(c, r, (c / 3) * 37));
        CREATORS.put('F', (c, r, ac, ar) -> new FallingFloor(c, r, 30, false));
        CREATORS.put('V', (c, r, ac, ar) -> new FallingFloor(c, r, 3, true));
        CREATORS.put('I', (c, r, ac, ar) -> new InvisibleBlock(c, r));
        CREATORS.put('H', (c, r, ac, ar) -> new GhostWall(c, r));
        CREATORS.put('>', (c, r, ac, ar) -> new MovingPlatform(c, r, true, 4, 1.2));
        CREATORS.put('U', (c, r, ac, ar) -> new MovingPlatform(c, r, false, 4, 1.2));
        CREATORS.put('W', (c, r, ac, ar) -> new MovingPlatform(c, r, false, 5, 1.3));
        CREATORS.put('u', (c, r, ac, ar) -> new MovingPlatform(c, r, false, 8, 1.6));
        CREATORS.put('O', (c, r, ac, ar) -> new Saw(c, r, true, 5));
        CREATORS.put('o', (c, r, ac, ar) -> new Saw(c, r, true, 3));
        CREATORS.put('Q', (c, r, ac, ar) -> new Saw(c, r, false, 5));
        CREATORS.put('q', (c, r, ac, ar) -> new Saw(c, r, false, 2));
        CREATORS.put('C', (c, r, ac, ar) -> new Crusher(c, r, c * 29));
        CREATORS.put('B', (c, r, ac, ar) -> new Spring(c, r));
        CREATORS.put('G', (c, r, ac, ar) -> new GravityPad(c, r));
        CREATORS.put('Z', (c, r, ac, ar) -> new InvertPad(c, r));
        CREATORS.put('E', (c, r, ac, ar) -> new ExitDoor(c, r));
        CREATORS.put('X', (c, r, ac, ar) -> new FakeExit(c, r));
        CREATORS.put('Y', (c, r, ac, ar) -> new RunawayExit(c, r, ac, ar));
        for (char d = '1'; d <= '9'; d++) {
            final int n = d - '0';
            CREATORS.put(d, (c, r, ac, ar) -> new Checkpoint(c, r, n));
        }
    }

    private TrapFactory() { }

    /** Apakah huruf ini mewakili jebakan? */
    public static boolean knows(char symbol) {
        return CREATORS.containsKey(symbol);
    }

    /**
     * Buat jebakan dari huruf peta.
     *
     * @param symbol huruf di peta, misal '^' untuk duri
     * @return jebakan baru, atau {@code null} kalau huruf itu bukan jebakan (tembok, kosong, dll.)
     */
    public static Trap create(char symbol, int col, int row, int altCol, int altRow) {
        Creator c = CREATORS.get(symbol);
        return c == null ? null : c.create(col, row, altCol, altRow);
    }
}
