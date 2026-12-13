package onemore.model;

import java.awt.Rectangle;
import java.awt.geom.Rectangle2D;

// Atribusi AI: dibantu Claude (Anthropic) untuk memisahkan logika dari kode gambar: file ini dipecah dari Trap.java asli, draw() dipindah ke view/TrapPainters (syarat 7, syarat khusus game).
/** Pad pembalik kontrol. Huruf: Z. Kiri dan kanan jadi tertukar sampai pad berikutnya. */
public class InvertPad extends Trap {
    private boolean inside = false;
    private int flash = 0;

    InvertPad(int c, int r) { super(c, r); }

    Rectangle getBounds() { return new Rectangle(x + 6, y + 6, T - 12, T - 12); }

    void update(Player p) {
        boolean now = p.getRect().intersects(getBounds());
        if (now && !inside) {
            p.invert = !p.invert;
            flash = 14;
        }
        inside = now;
        if (flash > 0) flash--;
    }
    public int getFlash() { return flash; }
}
