package onemore.model;

import java.awt.Rectangle;
import java.awt.geom.Rectangle2D;

/**
 * Lantai runtuh. Huruf: F = retak (kelihatan rapuh, runtuh setelah ~0.5 detik),
 * V = lantai palsu (tampak seperti tembok biasa, langsung hilang saat diinjak).
 */
public class FallingFloor extends Trap {
    public final int delay;
    public final boolean disguised;
    public int state = 0; // 0 diam, 1 bergetar, 2 jatuh
    public int timer = 0;
    public double offY = 0, fallV = 0;

    public FallingFloor(int c, int r, int delay, boolean disguised) {
        super(c, r);
        this.delay = delay;
        this.disguised = disguised;
    }

    public void update(Player p) {
        if (state == 0) {
            Rectangle2D.Double r = p.getRect();
            if (r.y + r.height >= y - 1 && r.y + r.height <= y + 4
                    && r.x + r.width > x && r.x < x + T) {
                state = 1;
            }
        } else if (state == 1) {
            timer++;
            if (timer >= delay) state = 2;
        } else {
            fallV += 0.8;
            offY += fallV;
        }
    }

    public boolean isSolid() { return state < 2; }
    public Rectangle getBounds() { return new Rectangle(x, y, T, T); }


}
