package onemore.model;

import java.awt.Rectangle;

/** Pad pembalik kontrol. Huruf: Z. Kiri dan kanan jadi tertukar sampai pad berikutnya. */
public class InvertPad extends Trap {
    public boolean inside = false;
    public int flash = 0;

    public InvertPad(int c, int r) { super(c, r); }

    public Rectangle getBounds() { return new Rectangle(x + 6, y + 6, T - 12, T - 12); }

    public void update(Player p) {
        boolean now = p.getRect().intersects(getBounds());
        if (now && !inside) {
            p.invert = !p.invert;
            flash = 14;
        }
        inside = now;
        if (flash > 0) flash--;
    }


}

