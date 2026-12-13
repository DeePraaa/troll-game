package onemore.model;

import java.awt.Rectangle;

/** Tembok palsu: tampak seperti tembok biasa tapi bisa ditembus. Huruf: H */
public class GhostWall extends Trap {
    public boolean touched = false;

    public GhostWall(int c, int r) { super(c, r); }

    public Rectangle getBounds() { return new Rectangle(x, y, T, T); }

    public void update(Player p) {
        if (p.getRect().intersects(getBounds())) touched = true;
    }


}
