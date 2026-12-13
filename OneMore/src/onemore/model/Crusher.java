package onemore.model;

import java.awt.Rectangle;
import java.awt.geom.Rectangle2D;

// Atribusi AI: dibantu Claude (Anthropic) untuk memisahkan logika dari kode gambar: file ini dipecah dari Trap.java asli, draw() dipindah ke view/TrapPainters (syarat 7, syarat khusus game).
/**
 * Penghancur: turun cepat secara berkala lalu naik lagi. Huruf: C
 * Ada getaran kecil sebelum menghantam, jadi ritmenya bisa dibaca.
 */
public class Crusher extends Trap {
    private static final int WAIT = 80, HOLD = 25;
    private int state = 0, timer;
    private double offY = 0, vel = 0;

    Crusher(int c, int r, int phase) {
        super(c, r);
        timer = phase % WAIT;
    }

    void update(Player p) {
        switch (state) {
            case 0:
                if (++timer >= WAIT) { state = 1; vel = 0; }
                break;
            case 1:
                vel = Math.min(vel + 1.5, 22);
                offY += vel;
                Rectangle b = getBounds();
                for (Rectangle w : level.walls) {
                    if (b.intersects(w)) {
                        offY = w.y - y - T;
                        state = 2;
                        timer = 0;
                        break;
                    }
                }
                break;
            case 2:
                if (++timer >= HOLD) state = 3;
                break;
            default:
                offY -= 2;
                if (offY <= 0) { offY = 0; state = 0; timer = 0; }
                break;
        }
    }

    boolean isDeadly() { return true; }
    Rectangle getBounds() { return new Rectangle(x + 2, y + (int) offY, T - 4, T); }
    public int getState() { return state; }
    public int getTimer() { return timer; }
    public double getOffY() { return offY; }
    public static int waitFrames() { return WAIT; }
}
