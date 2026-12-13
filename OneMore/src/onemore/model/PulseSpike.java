package onemore.model;

import java.awt.Rectangle;

/**
 * Duri yang keluar-masuk lantai secara berkala. Huruf: p
 * Ada peringatan kecil sebelum duri naik, jadi bisa dihafal ritmenya.
 */
public class PulseSpike extends Trap {
    public static final int CYCLE = 110, WARN = 50, UP = 62;
    public int t;

    public PulseSpike(int c, int r, int phase) { super(c, r); t = phase % CYCLE; }

    public void update(Player p) { t = (t + 1) % CYCLE; }
    public boolean isDeadly() { return t >= UP; }
    public Rectangle getBounds() { return new Rectangle(x + 8, y + 14, T - 16, T - 14); }


}

