package onemore.model;

import java.awt.Rectangle;
import java.awt.geom.Rectangle2D;

// Atribusi AI: dibantu Claude (Anthropic) untuk memisahkan logika dari kode gambar: file ini dipecah dari Trap.java asli, draw() dipindah ke view/TrapPainters (syarat 7, syarat khusus game).
/**
 * Blok tak kasat mata. Huruf: I
 * Padat seperti tembok, tapi hanya terlihat samar. Setelah disentuh, bentuknya muncul.
 */
public class InvisibleBlock extends Trap {
    private boolean revealed = false;

    InvisibleBlock(int c, int r) { super(c, r); }

    boolean isSolid() { return true; }
    Rectangle getBounds() { return new Rectangle(x, y, T, T); }

    void update(Player p) {
        Rectangle2D.Double r = p.getRect();
        Rectangle2D.Double grown = new Rectangle2D.Double(r.x - 2, r.y - 2, r.width + 4, r.height + 4);
        if (grown.intersects(getBounds())) revealed = true;
    }
    public boolean isRevealed() { return revealed; }
}
