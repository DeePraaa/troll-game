import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/**
 * Peta level ditulis sebagai teks (25 kolom x 15 baris).
 *
 *   #  tembok / lantai            .  kosong               P  posisi awal pemain
 *   E  pintu keluar asli          X  pintu keluar palsu (mematikan)
 *   Y  pintu yang kabur ke 'y'    y  tujuan pintu kabur
 *
 *  Duri
 *   ^  duri kelihatan             v  duri menggantung di atap
 *   d  duri palsu (aman)          S  duri tersembunyi (muncul saat didekati)
 *   D  duri atap yang jatuh       p  duri keluar-masuk (ada ritmenya)
 *
 *  Lantai dan blok
 *   F  lantai retak (runtuh pelan)    V  lantai palsu (tampak seperti tembok)
 *   I  blok tak kasat mata            H  tembok palsu (bisa ditembus)
 *   >  papan bergerak mendatar        U  papan naik-turun (4 petak)
 *   W  papan naik-turun (5 petak)     u  papan naik-turun (8 petak)
 *
 *  Bahaya bergerak
 *   O  gergaji mendatar (5 petak)     o  gergaji mendatar (3 petak)
 *   Q  gergaji tegak (5 petak)        q  gergaji tegak (2 petak)
 *   C  penghancur dari atap
 *
 *  Titik simpan
 *   1-9  bendera checkpoint (nomor urut). 5-9 dipakai setelah pintu kabur.
 *
 *  Pad
 *   B  pegas (lompat tinggi)          G  pembalik gravitasi
 *   Z  pembalik kontrol kiri/kanan
 */
class Level {
    static final int TILE = 32, COLS = 25, ROWS = 15;
    static final int ALIVE = 0, DEAD = 1, WON = 2;

    static final String[] TITLES = {
        "Gampang, Kan?", "Awas Langkahmu", "Boing", "Lihat Teliti", "Terbalik", "Tukang Gergaji", "Naik Terus", "Kiri Itu Kanan", "Tembok Bohong", "One More"
    };

    static final String[][] MAPS = {
        // ---- Level 1: Gampang, Kan? ----
        {
            "#########################",
            "#.......................#",
            "#.......................#",
            "#.......................#",
            "#.......................#",
            "#.......................#",
            "#.......................#",
            "#.......................#",
            "#.......................#",
            "#.......................#",
            "#.......................#",
            "#.......................#",
            "#.P.....^..S........X..E#",
            "##############VVV########",
            "##############...########"
        },
        // ---- Level 2: Awas Langkahmu ----
        {
            "#########################",
            "#.......................#",
            "#.......................#",
            "#.......................#",
            "#.......................#",
            "#.......................#",
            "#.......................#",
            "#.......................#",
            "#.......................#",
            "#...............FF......#",
            "#...........FF..........#",
            "#.......FF..............#",
            "#.P.................S.XE#",
            "######.............######",
            "######.............######"
        },
        // ---- Level 3: Boing ----
        {
            "#########################",
            "#....................D..#",
            "#.......................#",
            "#.......................#",
            "#.......................#",
            "#.......................#",
            "#.......................#",
            "#......................E#",
            "#..................######",
            "#.......#...............#",
            "#.......#...............#",
            "#.......#...............#",
            "#.P.B...#.d.d.^.S.B...X.#",
            "#########################",
            "#########################"
        },
        // ---- Level 4: Lihat Teliti ----
        {
            "#########################",
            "#.......................#",
            "#.......................#",
            "#.......................#",
            "#.......................#",
            "#.......................#",
            "#.......................#",
            "#.......................#",
            "#.......................#",
            "#.......................#",
            "#..............II.......#",
            "#..........II...........#",
            "#.P....II..........^.S.E#",
            "######............#######",
            "######............#######"
        },
        // ---- Level 5: Terbalik ----
        {
            "############...##########",
            "#.......v........v..G...#",
            "#.......................#",
            "#.......................#",
            "#.......................#",
            "#.......................#",
            "#.......................#",
            "#.....................SE#",
            "#...#####################",
            "#........v...v....v.....#",
            "#.......................#",
            "#.......................#",
            "#.P.....^.......S....G..#",
            "###########...###########",
            "###########...###########"
        },
        // ---- Level 6: Tukang Gergaji ----
        {
            "#########################",
            "#...........D...........#",
            "#.......................#",
            "#..............ppp..S..E#",
            "#...#####################",
            "#.......................#",
            "#.......................#",
            "#.......................#",
            "#.B.S.^..O..............#",
            "################FFF##...#",
            "#.......................#",
            "#.......................#",
            "#.P..............p.p..B.#",
            "#######>.......##########",
            "#######........##########"
        },
        // ---- Level 7: Naik Terus ----
        {
            "#########################",
            "#.........D......C......#",
            "#.......................#",
            "#....................S.E#",
            "#...#####################",
            "#.......C....C..........#",
            "#.......................#",
            "#.......................#",
            "#.................^.....#",
            "##W.#################...#",
            "#......C....C...........#",
            "#.......................#",
            "#.P..............S.....X#",
            "#####################U.##",
            "#########################"
        },
        // ---- Level 8: Kiri Itu Kanan ----
        {
            "#########################",
            "#.......................#",
            "#.......................#",
            "#.....Z..^...^.ppp.Z.S.E#",
            "#...#####################",
            "#.......................#",
            "#.......................#",
            "#.......................#",
            "#.B.......S...Z..^......#",
            "#####...#############...#",
            "#.......................#",
            "#...............o.......#",
            "#.P.Z..^.......S....^.B.#",
            "##########...############",
            "##########...############"
        },
        // ---- Level 9: Tembok Bohong ----
        {
            "############...##########",
            "#.......v........v.G....#",
            "#.......................#",
            "#....................S.E#",
            "#...#####################",
            "#......v.v..............#",
            "#.......................#",
            "#.......................#",
            "#..........G....^..d....#",
            "#####################...#",
            "#.....H.....H.....H.....#",
            "#.....H.....H.....H.....#",
            "#.P...H..^..H..S.dH...B.#",
            "#########################",
            "#########################"
        },
        // ---- Level 10: One More ----
        {
            "#########################",
            "#.........H.............#",
            "#.........H.............#",
            "#.........H...ppp.o....Y#",
            "#...##################..#",
            "#...............C.......#",
            "#.......................#",
            "#.......................#",
            "#.B..^...O..............#",
            "#####################...#",
            "#.......................#",
            "#.......................#",
            "#yP...ppp.........S.^.B.#",
            "##########>.....#########",
            "##########......#########"
        }
    };

    final List<Rectangle> walls;
    final List<Trap> traps;
    int spawnX, spawnY;
    int activeStage = 0;      // titik simpan tempat level ini dimulai (0 = dari awal)
    int reachedStage = 0;     // titik simpan tertinggi yang disentuh pemain di level ini
    final int[] cpCol = new int[10], cpRow = new int[10];

    Level(int index) { this(index, 0); }

    /** Level dimulai dari titik simpan nomor 'stage' (0 = awal level). */
    Level(int index, int stage) {
        walls = new ArrayList<>();
        traps = new ArrayList<>();
        java.util.Arrays.fill(cpCol, -1);
        parse(MAPS[index]);
        activeStage = stage;
        for (Trap t : traps) {
            t.level = this;
            // titik simpan setelah pintu kabur: pintunya sudah ada di tujuan
            if (stage >= 5 && t instanceof RunawayExit) ((RunawayExit) t).finish();
        }
    }

    /** Salinan level (tembok dipakai bersama, jebakan disalin). Dipakai bot penguji. */
    private Level(Level o) {
        walls = o.walls;
        traps = new ArrayList<>();
        spawnX = o.spawnX;
        spawnY = o.spawnY;
        activeStage = o.activeStage;
        reachedStage = o.reachedStage;
        System.arraycopy(o.cpCol, 0, cpCol, 0, cpCol.length);
        System.arraycopy(o.cpRow, 0, cpRow, 0, cpRow.length);
        for (Trap t : o.traps) {
            Trap n = t.copy();
            n.level = this;
            traps.add(n);
        }
    }

    Level copy() { return new Level(this); }

    /** Apakah pintu yang kabur sudah pernah kabur? (dipakai titik simpan 5-9) */
    boolean doorTriggered() {
        for (Trap t : traps) {
            if (t instanceof RunawayExit && ((RunawayExit) t).hasFled()) return true;
        }
        return false;
    }

    /** Taruh pemain di awal level, atau di titik simpan 'stage' dengan gravitasi/kontrol yang tersimpan. */
    void spawn(Player p, int stage, int gravity, boolean invert) {
        p.reset(spawnX, spawnY);
        if (stage > 0 && cpCol[stage] >= 0) {
            p.gravity = gravity;
            p.invert = invert;
            p.x = cpCol[stage] * TILE + (TILE - Player.W) / 2.0;
            p.y = gravity > 0 ? (cpRow[stage] + 1) * TILE - Player.H : cpRow[stage] * TILE;
        }
    }

    static int count() { return MAPS.length; }

    private void parse(String[] map) {
        // cari titik tujuan pintu kabur ('y') lebih dulu
        int altC = -1, altR = -1;
        for (int r = 0; r < ROWS; r++) {
            int c = map[r].indexOf('y');
            if (c >= 0) { altC = c; altR = r; }
        }

        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                switch (map[r].charAt(c)) {
                    case '#': walls.add(new Rectangle(c * TILE, r * TILE, TILE, TILE)); break;
                    case 'P':
                        spawnX = c * TILE + (TILE - Player.W) / 2;
                        spawnY = (r + 1) * TILE - Player.H;
                        break;
                    case '^': traps.add(new Spike(c, r, false)); break;
                    case 'v': traps.add(new Spike(c, r, true)); break;
                    case 'd': traps.add(new DecoySpike(c, r)); break;
                    case 'S': traps.add(new HiddenSpike(c, r)); break;
                    case 'D': traps.add(new DropSpike(c, r)); break;
                    case 'p': traps.add(new PulseSpike(c, r, (c / 3) * 37)); break;
                    case 'F': traps.add(new FallingFloor(c, r, 30, false)); break;
                    case 'V': traps.add(new FallingFloor(c, r, 3, true)); break;
                    case 'I': traps.add(new InvisibleBlock(c, r)); break;
                    case 'H': traps.add(new GhostWall(c, r)); break;
                    case '>': traps.add(new MovingPlatform(c, r, true, 4, 1.2)); break;
                    case 'U': traps.add(new MovingPlatform(c, r, false, 4, 1.2)); break;
                    case 'W': traps.add(new MovingPlatform(c, r, false, 5, 1.3)); break;
                    case 'u': traps.add(new MovingPlatform(c, r, false, 8, 1.6)); break;
                    case 'O': traps.add(new Saw(c, r, true, 5)); break;
                    case 'o': traps.add(new Saw(c, r, true, 3)); break;
                    case 'Q': traps.add(new Saw(c, r, false, 5)); break;
                    case 'q': traps.add(new Saw(c, r, false, 2)); break;
                    case 'C': traps.add(new Crusher(c, r, c * 29)); break;
                    case 'B': traps.add(new Spring(c, r)); break;
                    case 'G': traps.add(new GravityPad(c, r)); break;
                    case 'Z': traps.add(new InvertPad(c, r)); break;
                    case 'E': traps.add(new ExitDoor(c, r)); break;
                    case 'X': traps.add(new FakeExit(c, r)); break;
                    case 'Y': traps.add(new RunawayExit(c, r, altC, altR)); break;
                    default:
                        if (map[r].charAt(c) >= '1' && map[r].charAt(c) <= '9') {
                            int n = map[r].charAt(c) - '0';
                            traps.add(new Checkpoint(c, r, n));
                            cpCol[n] = c;
                            cpRow[n] = r;
                        }
                        break;
                }
            }
        }
    }

    /**
     * Satu langkah permainan (1 frame): gerakkan pemain dan jebakan,
     * lalu cek apakah pemain mati atau sampai di pintu keluar.
     */
    int step(Player p, boolean left, boolean right, boolean jump) {
        for (Trap t : traps) t.preUpdate(p);   // papan bergerak lebih dulu
        List<Rectangle> solids = new ArrayList<>(walls);
        for (Trap t : traps) {
            if (t.isSolid()) solids.add(t.getBounds());
        }

        p.update(left, right, jump, solids);
        for (Trap t : traps) t.update(p);

        Rectangle2D.Double pr = p.getRect();
        for (Trap t : traps) {
            if (t.isDeadly() && pr.intersects(t.getBounds())) return DEAD;
        }
        for (Trap t : traps) {
            if (t.isExit() && pr.intersects(t.getBounds())) return WON;
        }
        if (p.y > ROWS * TILE + 40 || p.y < -80) return DEAD; // jatuh keluar layar
        return ALIVE;
    }

    static void drawWallTile(Graphics2D g, int x, int y) {
        g.setColor(new Color(60, 65, 90));
        g.fillRect(x, y, TILE, TILE);
        g.setColor(new Color(85, 92, 125));
        g.drawRect(x, y, TILE - 1, TILE - 1);
    }

    void draw(Graphics2D g) {
        for (Rectangle w : walls) drawWallTile(g, w.x, w.y);
        for (Trap t : traps) t.draw(g);
    }
}
