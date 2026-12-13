package onemore.view;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.AffineTransform;
import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import onemore.model.Checkpoint;
import onemore.model.Crusher;
import onemore.model.DropSpike;
import onemore.model.ExitDoor;
import onemore.model.FallingFloor;
import onemore.model.GhostWall;
import onemore.model.GravityPad;
import onemore.model.HiddenSpike;
import onemore.model.InvertPad;
import onemore.model.InvisibleBlock;
import onemore.model.Level;
import onemore.model.MovingPlatform;
import onemore.model.Player;
import onemore.model.PulseSpike;
import onemore.model.RunawayExit;
import onemore.model.Saw;
import onemore.model.Spike;
import onemore.model.Spring;
import onemore.model.Trap;

// Atribusi AI: dibantu Claude (Anthropic) untuk memindahkan semua kode gambar dari kelas model, dengan tabel kelas-ke-pelukis (syarat 2, 7).
/**
 * Semua kode gambar untuk objek permainan. Model (Trap, Player, Level) tidak lagi tahu cara
 * menggambar dirinya; view mencari "pelukis" yang cocok untuk tiap jenis jebakan lewat tabel
 * kelas -&gt; pelukis. Kelas turunan yang tampilannya sama dengan induknya (DecoySpike, FakeExit)
 * otomatis memakai pelukis induknya, jadi tidak ada rantai instanceof.
 */
public final class TrapPainters {
    private static final int T = Level.TILE;

    private static final Map<Class<? extends Trap>, BiConsumer<Graphics2D, Trap>> PAINTERS = new HashMap<>();

    private static <X extends Trap> void reg(Class<X> type, BiConsumer<Graphics2D, X> painter) {
        PAINTERS.put(type, (g, t) -> painter.accept(g, type.cast(t)));
    }

    static {
        reg(Spike.class, (g, s) -> drawSpike(g, s.getX(), s.getY(), 1.0, s.isDown()));
        reg(HiddenSpike.class, (g, s) -> {
            if (s.getRise() > 0) drawSpike(g, s.getX(), s.getY(), s.getRise(), false);
        });
        reg(DropSpike.class, (g, s) -> drawSpike(g, s.getX(), s.getY() + (int) s.getOffY(), 1.0, true));
        reg(PulseSpike.class, TrapPainters::paintPulseSpike);
        reg(FallingFloor.class, TrapPainters::paintFallingFloor);
        reg(InvisibleBlock.class, TrapPainters::paintInvisibleBlock);
        reg(GhostWall.class, TrapPainters::paintGhostWall);
        reg(MovingPlatform.class, TrapPainters::paintPlatform);
        reg(Saw.class, TrapPainters::paintSaw);
        reg(Crusher.class, TrapPainters::paintCrusher);
        reg(Spring.class, TrapPainters::paintSpring);
        reg(GravityPad.class, TrapPainters::paintGravityPad);
        reg(InvertPad.class, TrapPainters::paintInvertPad);
        reg(ExitDoor.class, (g, d) -> drawDoor(g, d.getX(), d.getY()));
        reg(Checkpoint.class, TrapPainters::paintCheckpoint);
        reg(RunawayExit.class, (g, d) -> drawDoor(g, (int) Math.round(d.getPx()), (int) Math.round(d.getPy())));
    }

    private TrapPainters() { }

    /** Gambar satu jebakan memakai pelukis kelasnya, atau pelukis kelas induk terdekat. */
    public static void paint(Graphics2D g, Trap trap) {
        for (Class<?> c = trap.getClass(); c != null; c = c.getSuperclass()) {
            BiConsumer<Graphics2D, Trap> p = PAINTERS.get(c);
            if (p != null) {
                p.accept(g, trap);
                return;
            }
        }
    }

    /** Gambar seluruh level: tembok dulu, lalu semua jebakan. */
    public static void paintLevel(Graphics2D g, Level level) {
        for (Rectangle w : level.getWalls()) drawWallTile(g, w.x, w.y);
        for (Trap t : level.getTraps()) paint(g, t);
    }

    public static void drawWallTile(Graphics2D g, int x, int y) {
        g.setColor(new Color(60, 65, 90));
        g.fillRect(x, y, T, T);
        g.setColor(new Color(85, 92, 125));
        g.drawRect(x, y, T - 1, T - 1);
    }

    // ------------------------------------------------------------ pemain

    public static void paintPlayer(Graphics2D g, Player p) {
        paintCharacter(g, p.getX(), p.getY(), p.getFacing(), p.getGravity());
    }

    /** Gambar karakter di posisi (x, y); dipakai juga oleh dekorasi menu. */
    public static void paintCharacter(Graphics2D g, double x, double y, int facing, int gravity) {
        AffineTransform old = g.getTransform();
        int px = (int) Math.round(x), py = (int) Math.round(y);
        if (gravity < 0) {
            g.translate(0, 2 * (py + Player.H / 2.0));
            g.scale(1, -1);
        }
        g.setColor(new Color(220, 60, 60));
        g.fillRoundRect(px, py, Player.W, Player.H, 6, 6);
        g.setColor(Color.WHITE);
        int eyeX = facing > 0 ? px + 11 : px + 3;
        g.fillOval(eyeX, py + 6, 6, 7);
        g.setColor(Color.BLACK);
        g.fillOval(eyeX + (facing > 0 ? 2 : 0), py + 8, 3, 4);
        g.setTransform(old);
    }

    // ------------------------------------------------------------ bantuan umum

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

    // ------------------------------------------------------------ pelukis per jenis

    private static void paintPulseSpike(Graphics2D g, PulseSpike s) {
        int x = s.getX(), y = s.getY();
        g.setColor(new Color(70, 70, 80));
        g.fillRect(x + 3, y + T - 4, T - 6, 4);
        g.setColor(new Color(20, 20, 25));
        for (int i = 0; i < 3; i++) g.fillRect(x + 7 + i * 8, y + T - 3, 4, 2);
        if (s.getPhase() == 2) drawSpike(g, x, y, 1.0, false);
        else if (s.getPhase() == 1) drawSpike(g, x, y, 0.3, false);
    }

    private static void paintFallingFloor(Graphics2D g, FallingFloor f) {
        if (f.getOffY() > 600) return;
        int dx = (f.getState() == 1 && !f.isDisguised()) ? (f.getTimer() % 4 < 2 ? -1 : 1) : 0;
        int px = f.getX() + dx, py = f.getY() + (int) f.getOffY();
        if (f.isDisguised()) {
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

    private static void paintInvisibleBlock(Graphics2D g, InvisibleBlock b) {
        int x = b.getX(), y = b.getY();
        if (b.isRevealed()) {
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

    private static void paintGhostWall(Graphics2D g, GhostWall w) {
        java.awt.Composite c = g.getComposite();
        if (w.isTouched()) g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.55f));
        drawWallTile(g, w.getX(), w.getY());
        g.setComposite(c);
    }

    private static void paintPlatform(Graphics2D g, MovingPlatform m) {
        int x = m.getX(), y = m.getY();
        int pw = MovingPlatform.WIDTH, ph = MovingPlatform.HEIGHT, range = m.getRange();
        int ix = (int) Math.round(m.getPx()), iy = (int) Math.round(m.getPy());
        g.setColor(new Color(150, 150, 165, 120));
        if (m.isHorizontal()) g.drawLine(x, y + ph / 2, x + range + pw, y + ph / 2);
        else g.drawLine(x + pw / 2, y - range, x + pw / 2, y + ph / 2);
        g.setColor(new Color(95, 150, 110));
        g.fillRoundRect(ix, iy, pw, ph, 6, 6);
        g.setColor(new Color(55, 100, 70));
        g.drawRoundRect(ix, iy, pw - 1, ph - 1, 6, 6);
        g.fillRect(ix + 8, iy + ph - 4, 6, 3);
        g.fillRect(ix + pw - 14, iy + ph - 4, 6, 3);
    }

    private static void paintSaw(Graphics2D g, Saw s) {
        int x = s.getX(), y = s.getY(), range = s.getRange();
        boolean horizontal = s.isHorizontal();
        // rel tempat gergaji lewat
        g.setColor(new Color(120, 120, 135, 110));
        if (horizontal) g.drawLine(x + T / 2, y + T / 2, x + T / 2 + range, y + T / 2);
        else g.drawLine(x + T / 2, y + T / 2, x + T / 2, y + T / 2 + range);

        int off = (int) s.getOffset();
        int ox = horizontal ? off : 0, oy = horizontal ? 0 : off;
        double cx = x + ox + T / 2.0, cy = y + oy + T / 2.0;
        AffineTransform old = g.getTransform();
        g.translate(cx, cy);
        g.rotate(s.getAngle());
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

    private static void paintCrusher(Graphics2D g, Crusher c) {
        int x = c.getX(), y = c.getY();
        int shake = (c.getState() == 0 && c.getTimer() > Crusher.waitFrames() - 15) ? (c.getTimer() % 4 < 2 ? -1 : 1) : 0;
        int bx = x + 2 + shake, by = y + (int) c.getOffY();
        int rodTop = T;
        for (Rectangle w : c.getLevel().getWalls()) {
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

    private static void paintSpring(Graphics2D g, Spring s) {
        int x = s.getX(), y = s.getY();
        int h = s.getSquash() > 0 ? 6 : 14;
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

    private static void paintGravityPad(Graphics2D g, GravityPad p) {
        int x = p.getX(), y = p.getY();
        g.setColor(new Color(150, 90, 220, p.getFlash() > 0 ? 200 : 110));
        g.fillRoundRect(x + 2, y + 2, T - 4, T - 4, 8, 8);
        g.setColor(new Color(100, 50, 170));
        g.drawRoundRect(x + 2, y + 2, T - 5, T - 5, 8, 8);
        g.setColor(Color.WHITE);
        // panah atas dan bawah
        g.fillPolygon(new int[]{x + 10, x + 14, x + 18}, new int[]{y + 15, y + 6, y + 15}, 3);
        g.fillPolygon(new int[]{x + 14, x + 18, x + 22}, new int[]{y + 17, y + 26, y + 17}, 3);
    }

    private static void paintInvertPad(Graphics2D g, InvertPad p) {
        int x = p.getX(), y = p.getY();
        g.setColor(new Color(235, 150, 40, p.getFlash() > 0 ? 210 : 120));
        g.fillRoundRect(x + 2, y + 2, T - 4, T - 4, 8, 8);
        g.setColor(new Color(170, 95, 15));
        g.drawRoundRect(x + 2, y + 2, T - 5, T - 5, 8, 8);
        g.setColor(Color.WHITE);
        // panah kiri dan kanan
        g.fillPolygon(new int[]{x + 15, x + 24, x + 15}, new int[]{y + 6, y + 11, y + 16}, 3);
        g.fillPolygon(new int[]{x + 17, x + 8, x + 17}, new int[]{y + 16, y + 21, y + 26}, 3);
    }

    private static void paintCheckpoint(Graphics2D g, Checkpoint c) {
        int x = c.getX(), y = c.getY();
        boolean active = c.isActive();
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
