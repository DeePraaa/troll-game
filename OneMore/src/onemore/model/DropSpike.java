package onemore.model;

import java.awt.Rectangle;

/** Duri atap yang jatuh begitu pemain lewat di bawahnya. Huruf: D */
public class DropSpike extends Trap {
    public boolean falling = false, stuck = false;
    public double offY = 0, vel = 0;

    public DropSpike(int c, int r) { super(c, r); }

    public void update(Player p) {
        if (!falling && sees(p)) falling = true;
        if (falling && !stuck) {
            vel = Math.min(vel + 0.8, 18);
            offY += vel;
            Rectangle b = getBounds();
            for (Rectangle w : level.walls) {
                if (b.intersects(w)) {
                    offY = w.y - y - T;
                    stuck = true;
                    break;
                }
            }
        }
    }

    /**
     * Pemain harus berada tepat di bawah duri dan tidak ada lantai di antaranya.
     * Dulu hanya jarak mendatar yang dicek, jadi duri bisa jatuh duluan saat pemain
     * lewat di lantai lain, lalu nyangkut di bawah dan tidak berfungsi sebagai jebakan.
     */
    private boolean sees(Player p) {
        if (Math.abs(p.x + Player.W / 2.0 - (x + T / 2.0)) >= 36) return false;
        int top = y + T;
        if (p.y + Player.H / 2.0 <= top) return false;           // pemain di atas duri
        int gap = (int) (p.y - top);
        if (gap <= 0) return true;                                // sudah sejajar
        Rectangle strip = new Rectangle(x + 8, top, T - 16, gap);
        for (Rectangle w : level.walls) if (strip.intersects(w)) return false;
        return true;
    }

    public boolean isDeadly() { return true; }
    public Rectangle getBounds() { return new Rectangle(x + 8, y + (int) offY + 4, T - 16, T - 4); }

}
