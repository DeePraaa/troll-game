package onemore.model;

import java.awt.Rectangle;
import java.awt.geom.Rectangle2D;

// Atribusi AI: dibantu Claude (Anthropic) untuk memisahkan logika dari kode gambar: file ini dipecah dari Trap.java asli, draw() dipindah ke view/TrapPainters (syarat 7, syarat khusus game).
/**
 * Duri yang keluar-masuk lantai secara berkala. Huruf: p
 * Ada peringatan kecil sebelum duri naik, jadi bisa dihafal ritmenya.
 */
public class PulseSpike extends Trap {
    private static final int CYCLE = 110, WARN = 50, UP = 62;
    private int t;

    PulseSpike(int c, int r, int phase) { super(c, r); t = phase % CYCLE; }

    void update(Player p) { t = (t + 1) % CYCLE; }
    boolean isDeadly() { return t >= UP; }
    Rectangle getBounds() { return new Rectangle(x + 8, y + 14, T - 16, T - 14); }
    /** 0 = tersembunyi, 1 = peringatan (duri kecil), 2 = duri naik penuh. */
    public int getPhase() { return t >= UP ? 2 : (t >= WARN ? 1 : 0); }
}
