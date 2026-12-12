import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;

/**
 * Kelas dasar semua jebakan / objek spesial.
 * Mau tambah jebakan baru? Bikin kelas turunan baru di file ini,
 * lalu daftarkan hurufnya di Level.java (method parse).
 */
abstract class Trap implements Cloneable {
    protected static final int T = Level.TILE;
    protected final int x, y;   // posisi awal pojok kiri atas tile (piksel)
    protected Level level;      // level tempat jebakan ini berada

    Trap(int col, int row) {
        this.x = col * T;
        this.y = row * T;
    }

    void preUpdate(Player p) { }          // dipanggil SEBELUM pemain bergerak (dipakai papan bergerak)
    void update(Player p) { }             // dipanggil SESUDAH pemain bergerak
    boolean isSolid() { return false; }   // bisa diinjak / menghalangi
    boolean isDeadly() { return false; }  // membunuh pemain kalau kena
    boolean isExit() { return false; }    // pintu keluar asli
    abstract Rectangle getBounds();
    abstract void draw(Graphics2D g);

    /** Salinan jebakan (dipakai bot penguji level). */
    Trap copy() {
        try {
            return (Trap) clone();
        } catch (CloneNotSupportedException e) {
            throw new IllegalStateException(e);
        }
    }

    static void drawSpike(Graphics2D g, int x, int y, double rise, boolean down) {
        int h = (int) (T * rise);
        int[] xs = {x + 2, x + T / 2, x + T - 2};
        int[] ys = down ? new int[]{y, y + h, y} : new int[]{y + T, y + T - h, y + T};
        g.setColor(new Color(200, 200, 210));
        g.fillPolygon(xs, ys, 3);
        g.setColor(new Color(90, 90, 100));
        g.drawPolygon(xs, ys, 3);
    }

    static void drawDoor(Graphics2D g, int x, int y) {
        g.setColor(new Color(120, 75, 35));
        g.fillRect(x + 3, y, T - 6, T);
        g.setColor(new Color(70, 40, 15));
        g.drawRect(x + 3, y, T - 7, T - 1);
        g.setColor(new Color(250, 210, 60));
        g.fillOval(x + T - 11, y + T / 2, 4, 4);
    }
}

// =====================================================================
//  DURI
// =====================================================================

/** Duri biasa yang kelihatan. Huruf: ^ (menghadap atas) dan v (menggantung di atap) */
class Spike extends Trap {
    private final boolean down;
    Spike(int c, int r, boolean down) { super(c, r); this.down = down; }
    boolean isDeadly() { return true; }
    Rectangle getBounds() {
        return down ? new Rectangle(x + 8, y, T - 16, T - 14)
                    : new Rectangle(x + 8, y + 14, T - 16, T - 14);
    }
    void draw(Graphics2D g) { drawSpike(g, x, y, 1.0, down); }
}

/** Duri palsu: kelihatan berbahaya tapi tidak apa-apa. Huruf: d */
class DecoySpike extends Spike {
    DecoySpike(int c, int r) { super(c, r, false); }
    boolean isDeadly() { return false; }
}

/** Duri tersembunyi: muncul tiba-tiba saat pemain mendekat. Huruf: S */
class HiddenSpike extends Trap {
    private boolean triggered = false;
    private double rise = 0;

    HiddenSpike(int c, int r) { super(c, r); }

    void update(Player p) {
        Rectangle2D.Double r = p.getRect();
        double px = r.x + r.width / 2;
        double cx = x + T / 2.0;
        boolean nearX = Math.abs(px - cx) < 56;
        boolean nearY = Math.abs((r.y + r.height) - (y + T)) < 40;
        if (!triggered && nearX && nearY) triggered = true;
        if (triggered && rise < 1) rise = Math.min(1, rise + 0.25);
    }

    boolean isDeadly() { return rise > 0.5; }

    Rectangle getBounds() {
        int h = (int) (T * rise);
        return new Rectangle(x + 8, y + T - h + 4, T - 16, Math.max(0, h - 4));
    }

    void draw(Graphics2D g) {
        if (rise > 0) drawSpike(g, x, y, rise, false);
    }
}

/** Duri atap yang jatuh begitu pemain lewat di bawahnya. Huruf: D */
class DropSpike extends Trap {
    private boolean falling = false, stuck = false;
    private double offY = 0, vel = 0;

    DropSpike(int c, int r) { super(c, r); }

    void update(Player p) {
        if (!falling && sees(p)) falling = true;
        if (falling && !stuck) {
            vel = Math.min(vel + 0.8, 18);
            offY += vel;
            Rectangle b = getBounds();
            for (Rectangle w : level.walls) {
                if (b.intersects(w)) {
                    offY = w.y - y - T;
                    stuck = true;
                    break;
                }
            }
        }
    }

    /**
     * Pemain harus berada tepat di bawah duri dan tidak ada lantai di antaranya.
     * Dulu hanya jarak mendatar yang dicek, jadi duri bisa jatuh duluan saat pemain
     * lewat di lantai lain, lalu nyangkut di bawah dan tidak berfungsi sebagai jebakan.
     */
    private boolean sees(Player p) {
        if (Math.abs(p.x + Player.W / 2.0 - (x + T / 2.0)) >= 36) return false;
        int top = y + T;
        if (p.y + Player.H / 2.0 <= top) return false;           // pemain di atas duri
        int gap = (int) (p.y - top);
        if (gap <= 0) return true;                                // sudah sejajar
        Rectangle strip = new Rectangle(x + 8, top, T - 16, gap);
        for (Rectangle w : level.walls) if (strip.intersects(w)) return false;
        return true;
    }

    boolean isDeadly() { return true; }
    Rectangle getBounds() { return new Rectangle(x + 8, y + (int) offY + 4, T - 16, T - 4); }
    void draw(Graphics2D g) { drawSpike(g, x, y + (int) offY, 1.0, true); }
}

/**
 * Duri yang keluar-masuk lantai secara berkala. Huruf: p
 * Ada peringatan kecil sebelum duri naik, jadi bisa dihafal ritmenya.
 */
class PulseSpike extends Trap {
    private static final int CYCLE = 110, WARN = 50, UP = 62;
    private int t;

    PulseSpike(int c, int r, int phase) { super(c, r); t = phase % CYCLE; }

    void update(Player p) { t = (t + 1) % CYCLE; }
    boolean isDeadly() { return t >= UP; }
    Rectangle getBounds() { return new Rectangle(x + 8, y + 14, T - 16, T - 14); }

    void draw(Graphics2D g) {
        g.setColor(new Color(70, 70, 80));
        g.fillRect(x + 3, y + T - 4, T - 6, 4);
        g.setColor(new Color(20, 20, 25));
        for (int i = 0; i < 3; i++) g.fillRect(x + 7 + i * 8, y + T - 3, 4, 2);
        if (t >= UP) drawSpike(g, x, y, 1.0, false);
        else if (t >= WARN) drawSpike(g, x, y, 0.3, false);
    }
}

// =====================================================================
//  LANTAI & BLOK
// =====================================================================

/**
 * Lantai runtuh. Huruf: F = retak (kelihatan rapuh, runtuh setelah ~0.5 detik),
 * V = lantai palsu (tampak seperti tembok biasa, langsung hilang saat diinjak).
 */
class FallingFloor extends Trap {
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

    void draw(Graphics2D g) {
        if (offY > 600) return;
        int dx = (state == 1 && !disguised) ? (timer % 4 < 2 ? -1 : 1) : 0;
        int px = x + dx, py = y + (int) offY;
        if (disguised) {
            Level.drawWallTile(g, px, py);
        } else {
            g.setColor(new Color(170, 120, 70));
            g.fillRect(px, py, T, T);
            g.setColor(new Color(110, 70, 40));
            g.drawRect(px, py, T - 1, T - 1);
            g.drawLine(px + 6, py, px + 12, py + 14);
            g.drawLine(px + 12, py + 14, px + 8, py + T);
            g.drawLine(px + 22, py, px + 18, py + 12);
        }
    }
}

/**
 * Blok tak kasat mata. Huruf: I
 * Padat seperti tembok, tapi hanya terlihat samar. Setelah disentuh, bentuknya muncul.
 */
class InvisibleBlock extends Trap {
    private boolean revealed = false;

    InvisibleBlock(int c, int r) { super(c, r); }

    boolean isSolid() { return true; }
    Rectangle getBounds() { return new Rectangle(x, y, T, T); }

    void update(Player p) {
        Rectangle2D.Double r = p.getRect();
        Rectangle2D.Double grown = new Rectangle2D.Double(r.x - 2, r.y - 2, r.width + 4, r.height + 4);
        if (grown.intersects(getBounds())) revealed = true;
    }

    void draw(Graphics2D g) {
        if (revealed) {
            g.setColor(new Color(130, 105, 175));
            g.fillRect(x, y, T, T);
            g.setColor(new Color(85, 65, 125));
            g.drawRect(x, y, T - 1, T - 1);
        } else {
            g.setColor(new Color(60, 65, 90, 28));
            g.fillRect(x, y, T, T);
            g.setColor(new Color(60, 65, 90, 60));
            g.drawRect(x, y, T - 1, T - 1);
        }
    }
}

/** Tembok palsu: tampak seperti tembok biasa tapi bisa ditembus. Huruf: H */
class GhostWall extends Trap {
    private boolean touched = false;

    GhostWall(int c, int r) { super(c, r); }

    Rectangle getBounds() { return new Rectangle(x, y, T, T); }

    void update(Player p) {
        if (p.getRect().intersects(getBounds())) touched = true;
    }

    void draw(Graphics2D g) {
        java.awt.Composite c = g.getComposite();
        if (touched) g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.55f));
        Level.drawWallTile(g, x, y);
        g.setComposite(c);
    }
}

/** Papan yang bergerak bolak-balik dan membawa pemain. Huruf: > (mendatar) dan U (naik-turun) */
class MovingPlatform extends Trap {
    private static final int PW = 2 * T, PH = 14;
    private final boolean horizontal;
    private final int range;
    private final double speed;
    private double off = 0, dir = 1;
    private double px, py;

    MovingPlatform(int c, int r, boolean horizontal, int rangeTiles, double speed) {
        super(c, r);
        this.horizontal = horizontal;
        this.range = rangeTiles * T;
        this.speed = speed;
        this.px = x;
        this.py = y;
    }

    /**
     * Papan digerakkan SEBELUM pemain, supaya tabrakan pemain selalu dihitung terhadap
     * posisi papan yang terbaru. Pemain yang sedang berdiri di atasnya ikut terbawa
     * dan kakinya langsung dipasang tepat di permukaan papan.
     */
    void preUpdate(Player p) {
        double ox = px;
        int oldTop = (int) Math.round(py);
        boolean standing = p.gravity > 0 && p.vy >= 0
                && Math.abs(p.y + Player.H - oldTop) < 2.5
                && p.x + Player.W > px && p.x < px + PW;
        off += dir * speed;
        if (off >= range) { off = range; dir = -1; }
        else if (off <= 0) { off = 0; dir = 1; }
        if (horizontal) px = x + off; else py = y - off;
        if (standing) {
            p.x += px - ox;
            p.y = Math.round(py) - Player.H;
        }
    }

    boolean isSolid() { return true; }
    Rectangle getBounds() { return new Rectangle((int) Math.round(px), (int) Math.round(py), PW, PH); }

    void draw(Graphics2D g) {
        int ix = (int) Math.round(px), iy = (int) Math.round(py);
        g.setColor(new Color(150, 150, 165, 120));
        if (horizontal) g.drawLine(x, y + PH / 2, x + range + PW, y + PH / 2);
        else g.drawLine(x + PW / 2, y - range, x + PW / 2, y + PH / 2);
        g.setColor(new Color(95, 150, 110));
        g.fillRoundRect(ix, iy, PW, PH, 6, 6);
        g.setColor(new Color(55, 100, 70));
        g.drawRoundRect(ix, iy, PW - 1, PH - 1, 6, 6);
        g.fillRect(ix + 8, iy + PH - 4, 6, 3);
        g.fillRect(ix + PW - 14, iy + PH - 4, 6, 3);
    }
}

// =====================================================================
//  BAHAYA BERGERAK
// =====================================================================

/** Gergaji yang bolak-balik. Huruf: O (mendatar 5 petak), o (mendatar 3 petak), Q (tegak 4 petak ke bawah) */
class Saw extends Trap {
    private static final double SPEED = 2.0;
    private final boolean horizontal;
    private final int range;
    private double off = 0, dir = 1, ang = 0;

    Saw(int c, int r, boolean horizontal, int rangeTiles) {
        super(c, r);
        this.horizontal = horizontal;
        this.range = rangeTiles * T;
    }

    void update(Player p) {
        off += dir * SPEED;
        if (off >= range) { off = range; dir = -1; }
        else if (off <= 0) { off = 0; dir = 1; }
        ang += 0.45;
    }

    boolean isDeadly() { return true; }

    Rectangle getBounds() {
        int ox = horizontal ? (int) off : 0, oy = horizontal ? 0 : (int) off;
        return new Rectangle(x + ox + 6, y + oy + 6, T - 12, T - 12);
    }

    void draw(Graphics2D g) {
        // rel tempat gergaji lewat
        g.setColor(new Color(120, 120, 135, 110));
        if (horizontal) g.drawLine(x + T / 2, y + T / 2, x + T / 2 + range, y + T / 2);
        else g.drawLine(x + T / 2, y + T / 2, x + T / 2, y + T / 2 + range);

        int ox = horizontal ? (int) off : 0, oy = horizontal ? 0 : (int) off;
        double cx = x + ox + T / 2.0, cy = y + oy + T / 2.0;
        AffineTransform old = g.getTransform();
        g.translate(cx, cy);
        g.rotate(ang);
        g.setColor(new Color(190, 195, 210));
        int teeth = 8;
        int[] px = new int[teeth * 2], py = new int[teeth * 2];
        for (int i = 0; i < teeth * 2; i++) {
            double a = Math.PI * i / teeth;
            double rad = (i % 2 == 0) ? 15 : 10;
            px[i] = (int) Math.round(Math.cos(a) * rad);
            py[i] = (int) Math.round(Math.sin(a) * rad);
        }
        g.fillPolygon(px, py, teeth * 2);
        g.setColor(new Color(90, 90, 105));
        g.drawPolygon(px, py, teeth * 2);
        g.setColor(new Color(220, 60, 60));
        g.fillOval(-3, -3, 6, 6);
        g.setTransform(old);
    }
}

/**
 * Penghancur: turun cepat secara berkala lalu naik lagi. Huruf: C
 * Ada getaran kecil sebelum menghantam, jadi ritmenya bisa dibaca.
 */
class Crusher extends Trap {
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

    void draw(Graphics2D g) {
        int shake = (state == 0 && timer > WAIT - 15) ? (timer % 4 < 2 ? -1 : 1) : 0;
        int bx = x + 2 + shake, by = y + (int) offY;
        int rodTop = T;
        for (Rectangle w : level.walls) {
            if (w.x == x && w.y + T <= y && w.y + T > rodTop) rodTop = w.y + T;
        }
        g.setColor(new Color(110, 110, 125));
        g.fillRect(x + T / 2 - 2, rodTop, 4, by - rodTop);
        g.setColor(new Color(75, 75, 90));
        g.fillRect(bx, by, T - 4, T);
        g.setColor(new Color(40, 40, 50));
        g.drawRect(bx, by, T - 5, T - 1);
        // wajah marah
        g.setColor(new Color(240, 90, 80));
        g.fillRect(bx + 5, by + 8, 6, 5);
        g.fillRect(bx + T - 15, by + 8, 6, 5);
        g.setColor(new Color(30, 30, 35));
        g.fillRect(bx + 7, by + 19, T - 18, 3);
    }
}

// =====================================================================
//  PAD MEKANIK
// =====================================================================

/** Penguat lompatan. Huruf: B */
class Spring extends Trap {
    private int squash = 0;

    Spring(int c, int r) { super(c, r); }

    void update(Player p) {
        if (squash > 0) squash--;
        if (p.getRect().intersects(getBounds()) && p.vy * p.gravity >= 0) {
            p.vy = -15.0 * p.gravity;
            p.onGround = false;
            squash = 10;
        }
    }

    Rectangle getBounds() { return new Rectangle(x + 2, y + T - 10, T - 4, 10); }

    void draw(Graphics2D g) {
        int h = squash > 0 ? 6 : 14;
        int top = y + T - h;
        g.setColor(new Color(150, 150, 165));
        g.fillRect(x + 4, y + T - 4, T - 8, 4);
        g.setStroke(new BasicStroke(2));
        g.setColor(new Color(110, 110, 125));
        int steps = 3;
        for (int i = 0; i < steps; i++) {
            int yy = y + T - 4 - (h - 4) * i / steps;
            g.drawLine(x + 7, yy, x + T - 7, yy - (h - 4) / steps);
        }
        g.setStroke(new BasicStroke(1));
        g.setColor(new Color(240, 190, 50));
        g.fillRoundRect(x + 3, top - 4, T - 6, 5, 4, 4);
    }
}

/** Pad pembalik gravitasi. Huruf: G. Setiap kali dimasuki, gravitasi berbalik. */
class GravityPad extends Trap {
    private boolean inside = false;
    private int flash = 0;

    GravityPad(int c, int r) { super(c, r); }

    Rectangle getBounds() { return new Rectangle(x + 6, y + 6, T - 12, T - 12); }

    void update(Player p) {
        boolean now = p.getRect().intersects(getBounds());
        if (now && !inside) {
            p.gravity = -p.gravity;
            p.onGround = false;
            flash = 14;
        }
        inside = now;
        if (flash > 0) flash--;
    }

    void draw(Graphics2D g) {
        g.setColor(new Color(150, 90, 220, flash > 0 ? 200 : 110));
        g.fillRoundRect(x + 2, y + 2, T - 4, T - 4, 8, 8);
        g.setColor(new Color(100, 50, 170));
        g.drawRoundRect(x + 2, y + 2, T - 5, T - 5, 8, 8);
        g.setColor(Color.WHITE);
        // panah atas dan bawah
        g.fillPolygon(new int[]{x + 10, x + 14, x + 18}, new int[]{y + 15, y + 6, y + 15}, 3);
        g.fillPolygon(new int[]{x + 14, x + 18, x + 22}, new int[]{y + 17, y + 26, y + 17}, 3);
    }
}

/** Pad pembalik kontrol. Huruf: Z. Kiri dan kanan jadi tertukar sampai pad berikutnya. */
class InvertPad extends Trap {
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

    void draw(Graphics2D g) {
        g.setColor(new Color(235, 150, 40, flash > 0 ? 210 : 120));
        g.fillRoundRect(x + 2, y + 2, T - 4, T - 4, 8, 8);
        g.setColor(new Color(170, 95, 15));
        g.drawRoundRect(x + 2, y + 2, T - 5, T - 5, 8, 8);
        g.setColor(Color.WHITE);
        // panah kiri dan kanan
        g.fillPolygon(new int[]{x + 15, x + 24, x + 15}, new int[]{y + 6, y + 11, y + 16}, 3);
        g.fillPolygon(new int[]{x + 17, x + 8, x + 17}, new int[]{y + 16, y + 21, y + 26}, 3);
    }
}

// =====================================================================
//  PINTU KELUAR
// =====================================================================

/** Pintu keluar asli. Huruf: E */
class ExitDoor extends Trap {
    ExitDoor(int c, int r) { super(c, r); }
    boolean isExit() { return true; }
    Rectangle getBounds() { return new Rectangle(x + 4, y + 2, T - 8, T - 2); }
    void draw(Graphics2D g) { drawDoor(g, x, y); }
}

/** Pintu palsu: tampilannya sama persis, tapi mematikan. Huruf: X */
class FakeExit extends ExitDoor {
    FakeExit(int c, int r) { super(c, r); }
    boolean isExit() { return false; }
    boolean isDeadly() { return true; }
}

// =====================================================================
//  TITIK SIMPAN
// =====================================================================

/**
 * Titik simpan (bendera). Huruf: angka 1-9 = nomor urut titik simpan di level itu.
 * Angka 5-9 dipakai SETELAH pintu kabur (hanya aktif kalau pintunya sudah kabur).
 * Setelah mati, pemain muncul lagi di titik simpan terakhir, bukan dari awal level.
 */
class Checkpoint extends Trap {
    final int stage;

    Checkpoint(int c, int r, int stage) {
        super(c, r);
        this.stage = stage;
    }

    Rectangle getBounds() { return new Rectangle(x + 8, y + 2, T - 16, T - 2); }

    void update(Player p) {
        if (stage > level.reachedStage && p.getRect().intersects(getBounds())
                && (stage < 5 || level.doorTriggered())) {
            level.reachedStage = stage;
        }
    }

    void draw(Graphics2D g) {
        boolean active = Math.max(level.activeStage, level.reachedStage) >= stage;
        g.setColor(new Color(90, 90, 100));
        g.fillRect(x + 10, y + 3, 3, T - 3);
        int[] fx = {x + 13, x + 28, x + 13};
        int[] fy = {y + 4, y + 10, y + 16};
        g.setColor(active ? new Color(60, 180, 90) : new Color(245, 245, 250));
        g.fillPolygon(fx, fy, 3);
        g.setColor(active ? new Color(30, 110, 55) : new Color(120, 120, 135));
        g.drawPolygon(fx, fy, 3);
    }
}

/**
 * Pintu yang kabur saat didekati lalu pindah ke titik 'y' di peta. Huruf: Y
 * Setelah sampai di tujuan, pintu ini menjadi pintu keluar asli.
 */
class RunawayExit extends Trap {
    private final double tx, ty;
    private double px, py;
    private boolean fleeing = false;
    private boolean done;
    private boolean triggered = false;

    RunawayExit(int c, int r, int tc, int tr) {
        super(c, r);
        px = x;
        py = y;
        done = tc < 0;
        tx = tc * T;
        ty = tr * T;
    }

    void update(Player p) {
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

    boolean hasFled() { return triggered; }

    /** Langsung pindahkan pintu ke tujuan (dipakai saat pemain muncul dari titik simpan setelah pintu kabur). */
    void finish() {
        px = tx;
        py = ty;
        fleeing = false;
        done = true;
        triggered = true;
    }

    boolean isExit() { return !fleeing; }   // saat kabur, pintu tidak bisa dimasuki
    Rectangle getBounds() { return new Rectangle((int) px + 4, (int) py + 2, T - 8, T - 2); }
    void draw(Graphics2D g) { drawDoor(g, (int) Math.round(px), (int) Math.round(py)); }
}
