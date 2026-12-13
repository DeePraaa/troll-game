package onemore.model;

import java.awt.Rectangle;
import java.awt.geom.Rectangle2D;

/** Duri tersembunyi: muncul tiba-tiba saat pemain mendekat. Huruf: S */
public class HiddenSpike extends Trap {
    public boolean triggered = false;
    public double rise = 0;

    public HiddenSpike(int c, int r) { super(c, r); }

    public void update(Player p) {
        Rectangle2D.Double r = p.getRect();
        double px = r.x + r.width / 2;
        double cx = x + T / 2.0;
        boolean nearX = Math.abs(px - cx) < 56;
        boolean nearY = Math.abs((r.y + r.height) - (y + T)) < 40;
        if (!triggered && nearX && nearY) triggered = true;
        if (triggered && rise < 1) rise = Math.min(1, rise + 0.25);
    }

    public boolean isDeadly() { return rise > 0.5; }

    public Rectangle getBounds() {
        int h = (int) (T * rise);
        return new Rectangle(x + 8, y + T - h + 4, T - 16, Math.max(0, h - 4));
    }


}
