package onemore.model;

import java.awt.Rectangle;

/**
 * Pintu yang kabur saat didekati lalu pindah ke titik 'y' di peta. Huruf: Y
 * Setelah sampai di tujuan, pintu ini menjadi pintu keluar asli.
 */
public class RunawayExit extends Trap {
    public final double tx, ty;
    public double px, py;
    public boolean fleeing = false;
    public boolean done;
    public boolean triggered = false;

    public RunawayExit(int c, int r, int tc, int tr) {
        super(c, r);
        px = x;
        py = y;
        done = tc < 0;
        tx = tc * T;
        ty = tr * T;
    }

    public void update(Player p) {
        if (!done && !fleeing) {
            double dx = p.x + Player.W / 2.0 - (px + T / 2.0);
            double dy = p.y + Player.H / 2.0 - (py + T / 2.0);
            if (Math.abs(dx) < 96 && Math.abs(dy) < 48) { fleeing = true; triggered = true; }
        }
        if (fleeing) {
            double dx = tx - px, dy = ty - py;
            double d = Math.hypot(dx, dy);
            if (d <= 7) {
                px = tx;
                py = ty;
                fleeing = false;
                done = true;
            } else {
                px += dx / d * 7;
                py += dy / d * 7;
            }
        }
    }

    public boolean hasFled() { return triggered; }

    /** Langsung pindahkan pintu ke tujuan (dipakai saat pemain muncul dari titik simpan setelah pintu kabur). */
    public void finish() {
        px = tx;
        py = ty;
        fleeing = false;
        done = true;
        triggered = true;
    }

    @Override public void onStageLoaded(int stage) { if (stage >= 5) finish(); }   // pintunya sudah di tujuan
    @Override public boolean isTriggered() { return hasFled(); }
    public boolean isExit() { return !fleeing; }   // saat kabur, pintu tidak bisa dimasuki
    public Rectangle getBounds() { return new Rectangle((int) px + 4, (int) py + 2, T - 8, T - 2); }

}
