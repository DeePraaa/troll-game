package onemore.model;

import java.util.HashMap;
import java.util.Map;
import onemore.exception.LevelFormatException;

// Atribusi AI: dibantu Claude (Anthropic) untuk menerapkan design pattern Factory Method berbasis Map huruf-ke-pembuat (syarat 7).
/**
 * Pabrik jebakan: mengubah huruf pada peta level menjadi objek {@link Trap}.
 *
 * <p><b>Design pattern: Factory Method (dengan tabel huruf -&gt; pembuat).</b>
 * Pola ini dipakai supaya {@link Level} tidak perlu mengenal satu per satu kelas jebakan, cukup
 * menyerahkan huruf dan menerima objek {@code Trap}. Tanpa pabrik, method parse di Level berisi
 * switch raksasa yang harus dibongkar setiap ada jebakan baru. Dengan tabel pembuat, menambah
 * jebakan cukup satu baris {@code register} tanpa menyentuh logika level.
 * Kemungkinan nyata 1: kami menambah jenis jebakan baru di level berikutnya.
 * Kemungkinan nyata 2: peta level kelak dimuat dari berkas buatan pemain, sehingga pembuatan
 * objek dari huruf harus lewat satu pintu terpusat yang juga menolak huruf tak dikenal.</p>
 */
public final class TrapFactory {

    /** Cara membuat satu jenis jebakan dari posisinya; (altCol, altRow) = tujuan pintu kabur. */
    @FunctionalInterface
    public interface TrapCreator {
        Trap create(int col, int row, int altCol, int altRow);
    }

    private static final Map<Character, TrapCreator> CREATORS = new HashMap<>();

    static {
        register('^', (c, r, ac, ar) -> new Spike(c, r, false));
        register('v', (c, r, ac, ar) -> new Spike(c, r, true));
        register('d', (c, r, ac, ar) -> new DecoySpike(c, r));
        register('S', (c, r, ac, ar) -> new HiddenSpike(c, r));
        register('D', (c, r, ac, ar) -> new DropSpike(c, r));
        register('p', (c, r, ac, ar) -> new PulseSpike(c, r, (c / 3) * 37));
        register('F', (c, r, ac, ar) -> new FallingFloor(c, r, 30, false));
        register('V', (c, r, ac, ar) -> new FallingFloor(c, r, 3, true));
        register('I', (c, r, ac, ar) -> new InvisibleBlock(c, r));
        register('H', (c, r, ac, ar) -> new GhostWall(c, r));
        register('>', (c, r, ac, ar) -> new MovingPlatform(c, r, true, 4, 1.2));
        register('U', (c, r, ac, ar) -> new MovingPlatform(c, r, false, 4, 1.2));
        register('W', (c, r, ac, ar) -> new MovingPlatform(c, r, false, 5, 1.3));
        register('u', (c, r, ac, ar) -> new MovingPlatform(c, r, false, 8, 1.6));
        register('O', (c, r, ac, ar) -> new Saw(c, r, true, 5));
        register('o', (c, r, ac, ar) -> new Saw(c, r, true, 3));
        register('Q', (c, r, ac, ar) -> new Saw(c, r, false, 5));
        register('q', (c, r, ac, ar) -> new Saw(c, r, false, 2));
        register('C', (c, r, ac, ar) -> new Crusher(c, r, c * 29));
        register('B', (c, r, ac, ar) -> new Spring(c, r));
        register('G', (c, r, ac, ar) -> new GravityPad(c, r));
        register('Z', (c, r, ac, ar) -> new InvertPad(c, r));
        register('E', (c, r, ac, ar) -> new ExitDoor(c, r));
        register('X', (c, r, ac, ar) -> new FakeExit(c, r));
        register('Y', (c, r, ac, ar) -> new RunawayExit(c, r, ac, ar));
        for (char d = '1'; d <= '9'; d++) {
            final int stage = d - '0';
            register(d, (c, r, ac, ar) -> new Checkpoint(c, r, stage));
        }
    }

    private TrapFactory() { }

    /** Daftarkan (atau timpa) pembuat untuk satu huruf peta. */
    public static void register(char symbol, TrapCreator creator) {
        CREATORS.put(symbol, creator);
    }

    public static boolean knows(char symbol) {
        return CREATORS.containsKey(symbol);
    }

    /** Buat jebakan dari huruf peta; huruf yang tidak dikenal ditolak dengan pesan yang jelas. */
    public static Trap create(char symbol, int col, int row, int altCol, int altRow) throws LevelFormatException {
        TrapCreator creator = CREATORS.get(symbol);
        if (creator == null) {
            throw new LevelFormatException("Huruf '" + symbol + "' di peta (kolom " + (col + 1)
                    + ", baris " + (row + 1) + ") tidak dikenal.");
        }
        return creator.create(col, row, altCol, altRow);
    }
}
