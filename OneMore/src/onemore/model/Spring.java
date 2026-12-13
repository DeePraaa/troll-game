package onemore.model;

import java.awt.Rectangle;
import java.awt.geom.Rectangle2D;

// Atribusi AI: dibantu Claude (Anthropic) untuk memisahkan logika dari kode gambar: file ini dipecah dari Trap.java asli, draw() dipindah ke view/TrapPainters (syarat 7, syarat khusus game).
/** Penguat lompatan. Huruf: B */
public class Spring extends Trap {
    private int squash = 0;

    Spring(int c, int r) { super(c, r); }

    void update(Player p) {
        if (squash > 0) squash--;
        if (p.getRect().intersects(getBounds()) && p.vy * p.gravity >= 0) {
            p.vy = -15.0 * p.gravity;
            p.onGround = false;
            squash = 10;
        }
    }

    Rectangle getBounds() { return new Rectangle(x + 2, y + T - 10, T - 4, 10); }
    public int getSquash() { return squash; }
}
