package onemore.model;

import java.awt.Rectangle;
import java.awt.geom.Rectangle2D;

// Atribusi AI: dibantu Claude (Anthropic) untuk memisahkan logika dari kode gambar: file ini dipecah dari Trap.java asli, draw() dipindah ke view/TrapPainters (syarat 7, syarat khusus game).
/** Pintu keluar asli. Huruf: E */
public class ExitDoor extends Trap {
    ExitDoor(int c, int r) { super(c, r); }
    boolean isExit() { return true; }
    Rectangle getBounds() { return new Rectangle(x + 4, y + 2, T - 8, T - 2); }
}
