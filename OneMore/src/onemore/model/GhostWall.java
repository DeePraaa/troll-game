package onemore.model;

import java.awt.Rectangle;
import java.awt.geom.Rectangle2D;

// Atribusi AI: dibantu Claude (Anthropic) untuk memisahkan logika dari kode gambar: file ini dipecah dari Trap.java asli, draw() dipindah ke view/TrapPainters (syarat 7, syarat khusus game).
/** Tembok palsu: tampak seperti tembok biasa tapi bisa ditembus. Huruf: H */
public class GhostWall extends Trap {
    private boolean touched = false;

    GhostWall(int c, int r) { super(c, r); }

    Rectangle getBounds() { return new Rectangle(x, y, T, T); }

    void update(Player p) {
        if (p.getRect().intersects(getBounds())) touched = true;
    }
    public boolean isTouched() { return touched; }
}
