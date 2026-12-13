package onemore.model;

import java.awt.Rectangle;

/** Pad pembalik gravitasi. Huruf: G. Setiap kali dimasuki, gravitasi berbalik. */
public class GravityPad extends Trap {
    public boolean inside = false;
    public int flash = 0;

    public GravityPad(int c, int r) { super(c, r); }

    public Rectangle getBounds() { return new Rectangle(x + 6, y + 6, T - 12, T - 12); }

    public void update(Player p) {
        boolean now = p.getRect().intersects(getBounds());
        if (now && !inside) {
            p.gravity = -p.gravity;
            p.onGround = false;
            flash = 14;
        }
        inside = now;
        if (flash > 0) flash--;
    }


}
