package onemore.model;

import java.awt.Rectangle;

/** Penguat lompatan. Huruf: B */
public class Spring extends Trap {
    public int squash = 0;

    public Spring(int c, int r) { super(c, r); }

    public void update(Player p) {
        if (squash > 0) squash--;
        if (p.getRect().intersects(getBounds()) && p.vy * p.gravity >= 0) {
            p.vy = -15.0 * p.gravity;
            p.onGround = false;
            squash = 10;
        }
    }

    public Rectangle getBounds() { return new Rectangle(x + 2, y + T - 10, T - 4, 10); }


}
