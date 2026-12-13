package onemore.model;

import java.awt.Rectangle;
import java.awt.geom.Rectangle2D;

// Atribusi AI: dibantu Claude (Anthropic) untuk memisahkan logika dari kode gambar: file ini dipecah dari Trap.java asli, draw() dipindah ke view/TrapPainters (syarat 7, syarat khusus game).
/** Duri biasa yang kelihatan. Huruf: ^ (menghadap atas) dan v (menggantung di atap) */
public class Spike extends Trap {
    private final boolean down;
    Spike(int c, int r, boolean down) { super(c, r); this.down = down; }
    boolean isDeadly() { return true; }
    Rectangle getBounds() {
        return down ? new Rectangle(x + 8, y, T - 16, T - 14)
                    : new Rectangle(x + 8, y + 14, T - 16, T - 14);
    }
    public boolean isDown() { return down; }
}
