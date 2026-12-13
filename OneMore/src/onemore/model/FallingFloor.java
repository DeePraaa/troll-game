package onemore.model;

import java.awt.Rectangle;
import java.awt.geom.Rectangle2D;

// Atribusi AI: dibantu Claude (Anthropic) untuk memisahkan logika dari kode gambar: file ini dipecah dari Trap.java asli, draw() dipindah ke view/TrapPainters (syarat 7, syarat khusus game).
/**
 * Lantai runtuh. Huruf: F = retak (kelihatan rapuh, runtuh setelah ~0.5 detik),
 * V = lantai palsu (tampak seperti tembok biasa, langsung hilang saat diinjak).
 */
public class FallingFloor extends Trap {
    private final int delay;
    private final boolean disguised;
    private int state = 0; // 0 diam, 1 bergetar, 2 jatuh
    private int timer = 0;
    private double offY = 0, fallV = 0;

    FallingFloor(int c, int r, int delay, boolean disguised) {
        super(c, r);
        this.delay = delay;
        this.disguised = disguised;
    }

    void update(Player p) {
        if (state == 0) {
            Rectangle2D.Double r = p.getRect();
            if (r.y + r.height >= y - 1 && r.y + r.height <= y + 4
                    && r.x + r.width > x && r.x < x + T) {
                state = 1;
            }
        } else if (state == 1) {
            timer++;
            if (timer >= delay) state = 2;
        } else {
            fallV += 0.8;
            offY += fallV;
        }
    }

    boolean isSolid() { return state < 2; }
    Rectangle getBounds() { return new Rectangle(x, y, T, T); }
    public boolean isDisguised() { return disguised; }
    /** 0 diam, 1 bergetar, 2 jatuh. */
    public int getState() { return state; }
    public int getTimer() { return timer; }
    public double getOffY() { return offY; }
}
