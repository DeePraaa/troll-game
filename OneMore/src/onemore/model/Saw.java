package onemore.model;

import java.awt.Rectangle;
import java.awt.geom.Rectangle2D;

// Atribusi AI: dibantu Claude (Anthropic) untuk memisahkan logika dari kode gambar: file ini dipecah dari Trap.java asli, draw() dipindah ke view/TrapPainters (syarat 7, syarat khusus game).
/** Gergaji yang bolak-balik. Huruf: O (mendatar 5 petak), o (mendatar 3 petak), Q (tegak 4 petak ke bawah) */
public class Saw extends Trap {
    private static final double SPEED = 2.0;
    private final boolean horizontal;
    private final int range;
    private double off = 0, dir = 1, ang = 0;

    Saw(int c, int r, boolean horizontal, int rangeTiles) {
        super(c, r);
        this.horizontal = horizontal;
        this.range = rangeTiles * T;
    }

    void update(Player p) {
        off += dir * SPEED;
        if (off >= range) { off = range; dir = -1; }
        else if (off <= 0) { off = 0; dir = 1; }
        ang += 0.45;
    }

    boolean isDeadly() { return true; }

    Rectangle getBounds() {
        int ox = horizontal ? (int) off : 0, oy = horizontal ? 0 : (int) off;
        return new Rectangle(x + ox + 6, y + oy + 6, T - 12, T - 12);
    }
    public boolean isHorizontal() { return horizontal; }
    public int getRange() { return range; }
    public double getOffset() { return off; }
    public double getAngle() { return ang; }
}
