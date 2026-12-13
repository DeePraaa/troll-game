package onemore.model;

import java.awt.Rectangle;
import java.awt.geom.Rectangle2D;
import java.util.List;

// Atribusi AI: dibantu Claude (Anthropic) untuk memisahkan logika dari kode gambar: file ini dipecah dari Trap.java asli, draw() dipindah ke view/TrapPainters (syarat 7, syarat khusus game).
/** Pemain: posisi, kecepatan, arah gravitasi, dan fisika tabrakan. Tidak tahu cara menggambar dirinya. */
public class Player {
    public static final int W = 20, H = 28;
    static final double SPEED = 3.5;
    static final double GRAVITY = 0.6;
    static final double JUMP = -11;
    static final double MAX_FALL = 14;

    double x, y, vx, vy;
    boolean onGround;
    int facing = 1;
    int gravity = 1;          // 1 = normal, -1 = terbalik (jatuh ke atas)
    boolean invert = false;   // true = tombol kiri/kanan tertukar

    void reset(double sx, double sy) {
        x = sx;
        y = sy;
        vx = 0;
        vy = 0;
        onGround = false;
        facing = 1;
        gravity = 1;
        invert = false;
    }

    Player copy() {
        Player p = new Player();
        p.x = x; p.y = y; p.vx = vx; p.vy = vy;
        p.onGround = onGround; p.facing = facing;
        p.gravity = gravity; p.invert = invert;
        return p;
    }

    Rectangle2D.Double getRect() {
        return new Rectangle2D.Double(x, y, W, H);
    }

    void update(boolean left, boolean right, boolean jump, List<Rectangle> solids) {
        if (invert) { boolean t = left; left = right; right = t; }

        vx = 0;
        if (left) { vx = -SPEED; facing = -1; }
        if (right) { vx = SPEED; facing = 1; }

        if (jump && onGround) {
            vy = JUMP * gravity;
            onGround = false;
        }
        vy += GRAVITY * gravity;
        if (gravity > 0) vy = Math.min(vy, MAX_FALL);
        else vy = Math.max(vy, -MAX_FALL);

        // gerak horizontal + tabrakan
        x += vx;
        Rectangle2D.Double r = getRect();
        for (Rectangle s : solids) {
            if (r.intersects(s)) {
                // permukaan benda cuma sedikit di atas kaki (misal papan yang sedang naik):
                // itu bukan tabrakan samping, biarkan fase vertikal mendaratkan pemain
                double depth = gravity > 0 ? (r.y + r.height) - s.y : (s.y + s.height) - r.y;
                if (depth <= 4 && vy * gravity >= 0) continue;
                if (r.getCenterX() < s.getCenterX()) x = s.x - W;
                else x = s.x + s.width;
                r = getRect();
            }
        }

        // gerak vertikal + tabrakan
        y += vy;
        onGround = false;
        r = getRect();
        for (Rectangle s : solids) {
            if (r.intersects(s)) {
                boolean landing = vy * gravity > 0;   // bergerak ke arah "lantai"
                if (landing) {
                    y = gravity > 0 ? s.y - H : s.y + s.height;
                    onGround = true;
                } else {
                    y = gravity > 0 ? s.y + s.height : s.y - H;
                }
                vy = 0;
                r = getRect();
            }
        }
    }

    public double getX() { return x; }
    public double getY() { return y; }
    public double getVy() { return vy; }
    public int getFacing() { return facing; }
    public int getGravity() { return gravity; }
    public boolean isInverted() { return invert; }
    public boolean isOnGround() { return onGround; }
}
