package onemore.model;

import java.awt.Rectangle;
import java.awt.geom.Rectangle2D;

// Atribusi AI: dibantu Claude (Anthropic) untuk memisahkan logika dari kode gambar: file ini dipecah dari Trap.java asli, draw() dipindah ke view/TrapPainters (syarat 7, syarat khusus game).
/** Duri atap yang jatuh begitu pemain lewat di bawahnya. Huruf: D */
public class DropSpike extends Trap {
    private boolean falling = false, stuck = false;
    private double offY = 0, vel = 0;

    DropSpike(int c, int r) { super(c, r); }

    void update(Player p) {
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

    boolean isDeadly() { return true; }
    Rectangle getBounds() { return new Rectangle(x + 8, y + (int) offY + 4, T - 16, T - 4); }
    public double getOffY() { return offY; }
}
