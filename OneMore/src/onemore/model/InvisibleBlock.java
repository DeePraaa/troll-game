package onemore.model;

import java.awt.Rectangle;
import java.awt.geom.Rectangle2D;

/**
 * Blok tak kasat mata. Huruf: I
 * Padat seperti tembok, tapi hanya terlihat samar. Setelah disentuh, bentuknya muncul.
 */
public class InvisibleBlock extends Trap {
    public boolean revealed = false;

    public InvisibleBlock(int c, int r) { super(c, r); }

    public boolean isSolid() { return true; }
    public Rectangle getBounds() { return new Rectangle(x, y, T, T); }

    public void update(Player p) {
        Rectangle2D.Double r = p.getRect();
        Rectangle2D.Double grown = new Rectangle2D.Double(r.x - 2, r.y - 2, r.width + 4, r.height + 4);
        if (grown.intersects(getBounds())) revealed = true;
    }


}
