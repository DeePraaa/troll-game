package onemore.model;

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
public class Level {
    public static final int TILE = 32, COLS = 25, ROWS = 15;
    public static final int ALIVE = 0, DEAD = 1, WON = 2;

    public static final String[] TITLES = {
        "Gampang, Kan?", "Awas Langkahmu", "Boing", "Lihat Teliti", "Terbalik", "Tukang Gergaji", "Naik Terus", "Kiri Itu Kanan", "Tembok Bohong", "One More"
    };

    public static final String[][] MAPS = {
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

    public final List<Rectangle> walls;
    public final List<Trap> traps;
    public int spawnX, spawnY;
    public int activeStage = 0;      // titik simpan tempat level ini dimulai (0 = dari awal)
    public int reachedStage = 0;     // titik simpan tertinggi yang disentuh pemain di level ini
    public final int[] cpCol = new int[10], cpRow = new int[10];

    public Level(int index) { this(index, 0); }

    /** Level dimulai dari titik simpan nomor 'stage' (0 = awal level). */
    public Level(int index, int stage) {
        walls = new ArrayList<>();
        traps = new ArrayList<>();
        java.util.Arrays.fill(cpCol, -1);
        parse(MAPS[index]);
        activeStage = stage;
        for (Trap t : traps) {
            t.level = this;
            t.onStageLoaded(stage);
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

    public Level copy() { return new Level(this); }

    /** Apakah pintu yang kabur sudah pernah kabur? (dipakai titik simpan 5-9) */
    public boolean doorTriggered() {
        for (Trap t : traps) {
            if (t.isTriggered()) return true;
        }
        return false;
    }

    /** Taruh pemain di awal level, atau di titik simpan 'stage' dengan gravitasi/kontrol yang tersimpan. */
    public void spawn(Player p, int stage, int gravity, boolean invert) {
        p.reset(spawnX, spawnY);
        if (stage > 0 && cpCol[stage] >= 0) {
            p.gravity = gravity;
            p.invert = invert;
            p.x = cpCol[stage] * TILE + (TILE - Player.W) / 2.0;
            p.y = gravity > 0 ? (cpRow[stage] + 1) * TILE - Player.H : cpRow[stage] * TILE;
        }
    }

    public static int count() { return MAPS.length; }

    private void parse(String[] map) {
        // cari titik tujuan pintu kabur ('y') lebih dulu
        int altC = -1, altR = -1;
        for (int r = 0; r < ROWS; r++) {
            int c = map[r].indexOf('y');
            if (c >= 0) { altC = c; altR = r; }
        }

        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                char ch = map[r].charAt(c);
                if (ch == '#') {
                    walls.add(new Rectangle(c * TILE, r * TILE, TILE, TILE));
                } else if (ch == 'P') {
                    spawnX = c * TILE + (TILE - Player.W) / 2;
                    spawnY = (r + 1) * TILE - Player.H;
                } else {
                    Trap t = TrapFactory.create(ch, c, r, altC, altR);
                    if (t != null) {
                        traps.add(t);
                        if (ch >= '1' && ch <= '9') {
                            cpCol[ch - '0'] = c;
                            cpRow[ch - '0'] = r;
                        }
                    }
                }
            }
        }
    }

    /**
     * Satu langkah permainan (1 frame): gerakkan pemain dan jebakan,
     * lalu cek apakah pemain mati atau sampai di pintu keluar.
     */
    public int step(Player p, boolean left, boolean right, boolean jump) {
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
}
