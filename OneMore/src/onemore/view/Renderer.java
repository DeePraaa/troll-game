package onemore.view;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.AffineTransform;
import java.util.HashMap;
import java.util.Map;
import onemore.model.*;

/**
 * VIEW: semua kode menggambar ada di sini. Kelas model (Player, Trap, Level)
 * tidak lagi mengenal Graphics2D, jadi logikanya bisa diuji JUnit tanpa layar.
 * Pemilihan pelukis memakai tabel kelas -> pelukis (polimorfisme, tanpa rantai instanceof).
 * [AI-assisted: pemisahan ini dibantu Claude; kode gambarnya dipindah dari Trap.draw()]
 */
public final class Renderer {
    private Renderer() { }

    static final int T = Level.TILE;

    interface Painter { void paint(Graphics2D g, Trap o); }

    private static final Map<Class<?>, Painter> PAINTERS = new HashMap<>();
    private static void reg(Class<?> c, Painter p) { PAINTERS.put(c, p); }

    static {
        reg(Spike.class, (g, o) -> paintSpike(g, (Spike) o));
        reg(HiddenSpike.class, (g, o) -> paintHiddenSpike(g, (HiddenSpike) o));
        reg(DropSpike.class, (g, o) -> paintDropSpike(g, (DropSpike) o));
        reg(PulseSpike.class, (g, o) -> paintPulseSpike(g, (PulseSpike) o));
        reg(FallingFloor.class, (g, o) -> paintFallingFloor(g, (FallingFloor) o));
        reg(InvisibleBlock.class, (g, o) -> paintInvisibleBlock(g, (InvisibleBlock) o));
        reg(GhostWall.class, (g, o) -> paintGhostWall(g, (GhostWall) o));
        reg(MovingPlatform.class, (g, o) -> paintMovingPlatform(g, (MovingPlatform) o));
        reg(Saw.class, (g, o) -> paintSaw(g, (Saw) o));
        reg(Crusher.class, (g, o) -> paintCrusher(g, (Crusher) o));
        reg(Spring.class, (g, o) -> paintSpring(g, (Spring) o));
        reg(GravityPad.class, (g, o) -> paintGravityPad(g, (GravityPad) o));
        reg(InvertPad.class, (g, o) -> paintInvertPad(g, (InvertPad) o));
        reg(ExitDoor.class, (g, o) -> paintExitDoor(g, (ExitDoor) o));
        reg(Checkpoint.class, (g, o) -> paintCheckpoint(g, (Checkpoint) o));
        reg(RunawayExit.class, (g, o) -> paintRunawayExit(g, (RunawayExit) o));
    }

    /** Gambar satu jebakan; cari pelukis dari kelasnya, naik ke kelas induk kalau belum ada. */
    static void drawTrap(Graphics2D g, Trap t) {
        for (Class<?> c = t.getClass(); c != null; c = c.getSuperclass()) {
            Painter p = PAINTERS.get(c);
            if (p != null) { p.paint(g, t); return; }
        }
    }

    static void drawLevel(Graphics2D g, Level lv) {
        for (Rectangle w : lv.walls) drawWallTile(g, w.x, w.y);
        for (Trap t : lv.traps) drawTrap(g, t);
    }

    static void drawWallTile(Graphics2D g, int x, int y) {
        g.setColor(new Color(60, 65, 90));
        g.fillRect(x, y, T, T);
        g.setColor(new Color(85, 92, 125));
        g.drawRect(x, y, T - 1, T - 1);
    }

    static void drawPlayer(Graphics2D g, Player p) {
        AffineTransform old = g.getTransform();
        int px = (int) Math.round(p.x), py = (int) Math.round(p.y);
        if (p.gravity < 0) {
            g.translate(0, 2 * (py + Player.H / 2.0));
            g.scale(1, -1);
        }
        g.setColor(new Color(220, 60, 60));
        g.fillRoundRect(px, py, Player.W, Player.H, 6, 6);
        g.setColor(Color.WHITE);
        int eyeX = p.facing > 0 ? px + 11 : px + 3;
        g.fillOval(eyeX, py + 6, 6, 7);
        g.setColor(Color.BLACK);
        g.fillOval(eyeX + (p.facing > 0 ? 2 : 0), py + 8, 3, 4);
        g.setTransform(old);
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


    static void paintSpike(Graphics2D g, Spike o) { drawSpike(g, o.x, o.y, 1.0, o.down); }

    static void paintHiddenSpike(Graphics2D g, HiddenSpike o) {
        if (o.rise > 0) drawSpike(g, o.x, o.y, o.rise, false);
    }

    static void paintDropSpike(Graphics2D g, DropSpike o) { drawSpike(g, o.x, o.y + (int) o.offY, 1.0, true); }

    static void paintPulseSpike(Graphics2D g, PulseSpike o) {
        g.setColor(new Color(70, 70, 80));
        g.fillRect(o.x + 3, o.y + T - 4, T - 6, 4);
        g.setColor(new Color(20, 20, 25));
        for (int i = 0; i < 3; i++) g.fillRect(o.x + 7 + i * 8, o.y + T - 3, 4, 2);
        if (o.t >= PulseSpike.UP) drawSpike(g, o.x, o.y, 1.0, false);
        else if (o.t >= PulseSpike.WARN) drawSpike(g, o.x, o.y, 0.3, false);
    }

    static void paintFallingFloor(Graphics2D g, FallingFloor o) {
        if (o.offY > 600) return;
        int dx = (o.state == 1 && !o.disguised) ? (o.timer % 4 < 2 ? -1 : 1) : 0;
        int px = o.x + dx, py = o.y + (int) o.offY;
        if (o.disguised) {
            drawWallTile(g, px, py);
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

    static void paintInvisibleBlock(Graphics2D g, InvisibleBlock o) {
        if (o.revealed) {
            g.setColor(new Color(130, 105, 175));
            g.fillRect(o.x, o.y, T, T);
            g.setColor(new Color(85, 65, 125));
            g.drawRect(o.x, o.y, T - 1, T - 1);
        } else {
            g.setColor(new Color(60, 65, 90, 28));
            g.fillRect(o.x, o.y, T, T);
            g.setColor(new Color(60, 65, 90, 60));
            g.drawRect(o.x, o.y, T - 1, T - 1);
        }
    }

    static void paintGhostWall(Graphics2D g, GhostWall o) {
        java.awt.Composite c = g.getComposite();
        if (o.touched) g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.55f));
        drawWallTile(g, o.x, o.y);
        g.setComposite(c);
    }

    static void paintMovingPlatform(Graphics2D g, MovingPlatform o) {
        int ix = (int) Math.round(o.px), iy = (int) Math.round(o.py);
        g.setColor(new Color(150, 150, 165, 120));
        if (o.horizontal) g.drawLine(o.x, o.y + MovingPlatform.PH / 2, o.x + o.range + MovingPlatform.PW, o.y + MovingPlatform.PH / 2);
        else g.drawLine(o.x + MovingPlatform.PW / 2, o.y - o.range, o.x + MovingPlatform.PW / 2, o.y + MovingPlatform.PH / 2);
        g.setColor(new Color(95, 150, 110));
        g.fillRoundRect(ix, iy, MovingPlatform.PW, MovingPlatform.PH, 6, 6);
        g.setColor(new Color(55, 100, 70));
        g.drawRoundRect(ix, iy, MovingPlatform.PW - 1, MovingPlatform.PH - 1, 6, 6);
        g.fillRect(ix + 8, iy + MovingPlatform.PH - 4, 6, 3);
        g.fillRect(ix + MovingPlatform.PW - 14, iy + MovingPlatform.PH - 4, 6, 3);
    }

    static void paintSaw(Graphics2D g, Saw o) {
        // rel tempat gergaji lewat
        g.setColor(new Color(120, 120, 135, 110));
        if (o.horizontal) g.drawLine(o.x + T / 2, o.y + T / 2, o.x + T / 2 + o.range, o.y + T / 2);
        else g.drawLine(o.x + T / 2, o.y + T / 2, o.x + T / 2, o.y + T / 2 + o.range);

        int ox = o.horizontal ? (int) o.off : 0, oy = o.horizontal ? 0 : (int) o.off;
        double cx = o.x + ox + T / 2.0, cy = o.y + oy + T / 2.0;
        AffineTransform old = g.getTransform();
        g.translate(cx, cy);
        g.rotate(o.ang);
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

    static void paintCrusher(Graphics2D g, Crusher o) {
        int shake = (o.state == 0 && o.timer > Crusher.WAIT - 15) ? (o.timer % 4 < 2 ? -1 : 1) : 0;
        int bx = o.x + 2 + shake, by = o.y + (int) o.offY;
        int rodTop = T;
        for (Rectangle w : o.level.walls) {
            if (w.x == o.x && w.y + T <= o.y && w.y + T > rodTop) rodTop = w.y + T;
        }
        g.setColor(new Color(110, 110, 125));
        g.fillRect(o.x + T / 2 - 2, rodTop, 4, by - rodTop);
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

    static void paintSpring(Graphics2D g, Spring o) {
        int h = o.squash > 0 ? 6 : 14;
        int top = o.y + T - h;
        g.setColor(new Color(150, 150, 165));
        g.fillRect(o.x + 4, o.y + T - 4, T - 8, 4);
        g.setStroke(new BasicStroke(2));
        g.setColor(new Color(110, 110, 125));
        int steps = 3;
        for (int i = 0; i < steps; i++) {
            int yy = o.y + T - 4 - (h - 4) * i / steps;
            g.drawLine(o.x + 7, yy, o.x + T - 7, yy - (h - 4) / steps);
        }
        g.setStroke(new BasicStroke(1));
        g.setColor(new Color(240, 190, 50));
        g.fillRoundRect(o.x + 3, top - 4, T - 6, 5, 4, 4);
    }

    static void paintGravityPad(Graphics2D g, GravityPad o) {
        g.setColor(new Color(150, 90, 220, o.flash > 0 ? 200 : 110));
        g.fillRoundRect(o.x + 2, o.y + 2, T - 4, T - 4, 8, 8);
        g.setColor(new Color(100, 50, 170));
        g.drawRoundRect(o.x + 2, o.y + 2, T - 5, T - 5, 8, 8);
        g.setColor(Color.WHITE);
        // panah atas dan bawah
        g.fillPolygon(new int[]{o.x + 10, o.x + 14, o.x + 18}, new int[]{o.y + 15, o.y + 6, o.y + 15}, 3);
        g.fillPolygon(new int[]{o.x + 14, o.x + 18, o.x + 22}, new int[]{o.y + 17, o.y + 26, o.y + 17}, 3);
    }

    static void paintInvertPad(Graphics2D g, InvertPad o) {
        g.setColor(new Color(235, 150, 40, o.flash > 0 ? 210 : 120));
        g.fillRoundRect(o.x + 2, o.y + 2, T - 4, T - 4, 8, 8);
        g.setColor(new Color(170, 95, 15));
        g.drawRoundRect(o.x + 2, o.y + 2, T - 5, T - 5, 8, 8);
        g.setColor(Color.WHITE);
        // panah kiri dan kanan
        g.fillPolygon(new int[]{o.x + 15, o.x + 24, o.x + 15}, new int[]{o.y + 6, o.y + 11, o.y + 16}, 3);
        g.fillPolygon(new int[]{o.x + 17, o.x + 8, o.x + 17}, new int[]{o.y + 16, o.y + 21, o.y + 26}, 3);
    }

    static void paintExitDoor(Graphics2D g, ExitDoor o) { drawDoor(g, o.x, o.y); }

    static void paintCheckpoint(Graphics2D g, Checkpoint o) {
        boolean active = Math.max(o.level.activeStage, o.level.reachedStage) >= o.stage;
        g.setColor(new Color(90, 90, 100));
        g.fillRect(o.x + 10, o.y + 3, 3, T - 3);
        int[] fx = {o.x + 13, o.x + 28, o.x + 13};
        int[] fy = {o.y + 4, o.y + 10, o.y + 16};
        g.setColor(active ? new Color(60, 180, 90) : new Color(245, 245, 250));
        g.fillPolygon(fx, fy, 3);
        g.setColor(active ? new Color(30, 110, 55) : new Color(120, 120, 135));
        g.drawPolygon(fx, fy, 3);
    }

    static void paintRunawayExit(Graphics2D g, RunawayExit o) { drawDoor(g, (int) Math.round(o.px), (int) Math.round(o.py)); }
}
