package onemore.model;

import java.awt.Rectangle;

/** Papan yang bergerak bolak-balik dan membawa pemain. Huruf: > (mendatar) dan U (naik-turun) */
public class MovingPlatform extends Trap {
    public static final int PW = 2 * T, PH = 14;
    public final boolean horizontal;
    public final int range;
    public final double speed;
    public double off = 0, dir = 1;
    public double px, py;

    public MovingPlatform(int c, int r, boolean horizontal, int rangeTiles, double speed) {
        super(c, r);
        this.horizontal = horizontal;
        this.range = rangeTiles * T;
        this.speed = speed;
        this.px = x;
        this.py = y;
    }

    /**
     * Papan digerakkan SEBELUM pemain, supaya tabrakan pemain selalu dihitung terhadap
     * posisi papan yang terbaru. Pemain yang sedang berdiri di atasnya ikut terbawa
     * dan kakinya langsung dipasang tepat di permukaan papan.
     */
    public void preUpdate(Player p) {
        double ox = px;
        int oldTop = (int) Math.round(py);
        boolean standing = p.gravity > 0 && p.vy >= 0
                && Math.abs(p.y + Player.H - oldTop) < 2.5
                && p.x + Player.W > px && p.x < px + PW;
        off += dir * speed;
        if (off >= range) { off = range; dir = -1; }
        else if (off <= 0) { off = 0; dir = 1; }
        if (horizontal) px = x + off; else py = y - off;
        if (standing) {
            p.x += px - ox;
            p.y = Math.round(py) - Player.H;
        }
    }

    public boolean isSolid() { return true; }
    public Rectangle getBounds() { return new Rectangle((int) Math.round(px), (int) Math.round(py), PW, PH); }


}

