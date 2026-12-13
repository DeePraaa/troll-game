package onemore.model;

import java.awt.Rectangle;

/** Duri biasa yang kelihatan. Huruf: ^ (menghadap atas) dan v (menggantung di atap) */
public class Spike extends Trap {
    public final boolean down;
    public Spike(int c, int r, boolean down) { super(c, r); this.down = down; }
    public boolean isDeadly() { return true; }
    public Rectangle getBounds() {
        return down ? new Rectangle(x + 8, y, T - 16, T - 14)
                    : new Rectangle(x + 8, y + 14, T - 16, T - 14);
    }

}
