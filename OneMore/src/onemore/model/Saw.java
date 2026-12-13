package onemore.model;

import java.awt.Rectangle;

/** Gergaji yang bolak-balik. Huruf: O (mendatar 5 petak), o (mendatar 3 petak), Q (tegak 4 petak ke bawah) */
public class Saw extends Trap {
    public static final double SPEED = 2.0;
    public final boolean horizontal;
    public final int range;
    public double off = 0, dir = 1, ang = 0;

    public Saw(int c, int r, boolean horizontal, int rangeTiles) {
        super(c, r);
        this.horizontal = horizontal;
        this.range = rangeTiles * T;
    }

    public void update(Player p) {
        off += dir * SPEED;
        if (off >= range) { off = range; dir = -1; }
        else if (off <= 0) { off = 0; dir = 1; }
        ang += 0.45;
    }

    public boolean isDeadly() { return true; }

    public Rectangle getBounds() {
        int ox = horizontal ? (int) off : 0, oy = horizontal ? 0 : (int) off;
        return new Rectangle(x + ox + 6, y + oy + 6, T - 12, T - 12);
    }


}
