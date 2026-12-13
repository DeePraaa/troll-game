package onemore.model;

import java.awt.Rectangle;

/** Pintu keluar asli. Huruf: E */
public class ExitDoor extends Trap {
    public ExitDoor(int c, int r) { super(c, r); }
    public boolean isExit() { return true; }
    public Rectangle getBounds() { return new Rectangle(x + 4, y + 2, T - 8, T - 2); }

}
