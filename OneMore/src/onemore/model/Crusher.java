package onemore.model;

import java.awt.Rectangle;

/**
 * Penghancur: turun cepat secara berkala lalu naik lagi. Huruf: C
 * Ada getaran kecil sebelum menghantam, jadi ritmenya bisa dibaca.
 */
public class Crusher extends Trap {
    public static final int WAIT = 80, HOLD = 25;
    public int state = 0, timer;
    public double offY = 0, vel = 0;

    public Crusher(int c, int r, int phase) {
        super(c, r);
        timer = phase % WAIT;
    }

    public void update(Player p) {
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

    public boolean isDeadly() { return true; }
    public Rectangle getBounds() { return new Rectangle(x + 2, y + (int) offY, T - 4, T); }


}

