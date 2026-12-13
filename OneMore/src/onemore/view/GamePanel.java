package onemore.view;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.Window;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Random;
import java.util.Set;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import onemore.controller.GameEngine;
import onemore.controller.GameEvent;
import onemore.controller.GameLoop;
import onemore.controller.LeaderboardController;
import onemore.controller.ProfileService;
import onemore.controller.RunSummary;
import onemore.dao.MySqlProfileDao;
import onemore.dao.MySqlScoreDao;
import onemore.exception.InvalidInputException;
import onemore.model.Level;
import onemore.model.ProfileNameValidator;
import onemore.model.Progress;
import onemore.model.RunRecord;
import onemore.model.ScoreEntry;
import onemore.util.Audio;
import onemore.util.CsvExporter;

// Atribusi AI: dibantu Claude (Anthropic) untuk menyambungkan GamePanel ke engine/controller, loop thread terpisah, sinkronisasi, menu PROFIL dan papan skor (syarat 6, 7).
/**
 * Tampilan permainan (view): menggambar layar dan meneruskan masukan pemain.
 *
 * <p>Aturan permainan ada di {@link GameEngine}; panel ini hanya membaca keadaannya lalu menggambar.
 * Loop game berjalan di thread {@code game-loop} ({@link GameLoop}), sedangkan tombol dan mouse
 * datang dari thread Swing. Keduanya berbagi satu kunci (monitor panel ini) lewat method
 * {@code synchronized}, sehingga keadaan tidak pernah dibaca setengah jadi.</p>
 */
public class GamePanel extends JPanel implements KeyListener {
    static final int W = Level.COLS * Level.TILE;
    static final int H = Level.ROWS * Level.TILE;

    private enum Screen { MENU, SELECT, SETTINGS, CONFIRM, PLAYING, PAUSE, LEADERBOARD, NAME }

    private static final Color BG = new Color(215, 225, 240);
    private static final Color NAVY = new Color(60, 65, 90);
    private static final Color NAVY_LIGHT = new Color(85, 92, 125);
    private static final Color INK = new Color(30, 30, 50);
    private static final Color RED = new Color(220, 60, 60);
    private static final Color GREEN = new Color(60, 180, 90);
    private static final Color LOCKED = new Color(170, 178, 200);
    private static final Color LOCKED_TEXT = new Color(120, 128, 155);

    private static final String[] MENU_ITEMS = {"MULAI", "PROFIL", "PENGATURAN", "PERINGKAT"};
    private static final String[] PAUSE_ITEMS = {"LANJUT", "PENGATURAN", "KE MENU"};
    private static final int TILES_PER_ROW = 5;

    private static final String[] TAUNTS = {
        "Bagus. Eh, enggak.", "Satu lagi?", "Serius?", "Hampir. Hampir banget.",
        "Lantainya bilang halo.", "Skill issue.", "Sudah curiga, kan?",
        "Jangan percaya apa pun.", "Lagi!", "Yang itu salahmu."
    };

    private static final int FPS = RunRecord.FPS;
    private final GameEngine engine;
    private final GameLoop loop;
    private final ProfileService profiles = new ProfileService(new MySqlProfileDao());
    private final LeaderboardController board = new LeaderboardController(new MySqlScoreDao(), profiles);
    private final Random rng = new Random();

    // ---- layar dan menu
    private Screen screen = Screen.MENU;
    private int sel = 0;              // item yang sedang dipilih di layar saat ini
    private int tick = 0;             // penghitung frame untuk animasi menu
    private String hint = "";         // pesan kecil di layar pilih level
    private int hintTimer = 0;
    private String notice = "";       // pesan di menu (misal setelah reset)
    private int noticeTimer = 0;
    private boolean settingsFromPause = false;   // settings dibuka dari menu pause?

    // ---- game
    private int flash = 0;
    private int banner = 0;           // lama judul level ditampilkan
    private int tauntTimer = 0;
    private String taunt = "";
    private int cpMsgTimer = 0;

    // ---- profil aktif (nama pemain untuk papan skor)
    private String nameBuf = "";
    private String nameError = "";
    private int nameErrorTimer = 0;

    private int hoverX = -1, hoverY = -1;

    // ---- settings: tab CONTROLS / SOUND
    private int settingsTab = 0;                  // 0 = controls, 1 = sound
    private int soundSel = 0;                     // baris slider terpilih (keyboard)
    private int dragSlider = -1;                  // slider yang sedang diseret mouse
    private static final int SET_BX = 110, SET_BY = 105, SL_X = 300, SL_W = 280;

    public GamePanel() {
        setPreferredSize(new Dimension(W, H));
        setFocusable(true);
        addKeyListener(this);
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (e.getButton() == MouseEvent.BUTTON1) click(e.getX(), e.getY());
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                releaseMouse();
            }
        });
        addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                hover(e.getX(), e.getY());
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (dragSlider >= 0) setSlider(dragSlider, e.getX());
            }
        });
        engine = new GameEngine(Progress.atDefaultLocation(), RunRecord.atDefaultLocation());
        engine.loadSaved();
        engine.startLevel(0);
        String saveNotice = engine.takeNotice();
        if (!saveNotice.isEmpty()) {
            notice = saveNotice;
            noticeTimer = 300;
        }
        loop = new GameLoop(this::updateFrame, () -> repaint(), FPS);
    }

    private synchronized void releaseMouse() {
        if (dragSlider == 1) Audio.jump();      // contoh bunyi efek setelah slider dilepas
        dragSlider = -1;
    }

    /** Mulai musik dan loop game (thread terpisah). */
    public void start() {
        Audio.startMusic();
        loop.start();
    }

    /** Hentikan loop game dengan aman lalu simpan progres. Dipanggil saat jendela ditutup. */
    public void shutdown() {
        loop.stop();
        synchronized (this) {
            engine.persistAll();
        }
    }

    // =====================================================================
    //  NAVIGASI LAYAR
    // =====================================================================

    private void go(Screen s, int newSel) {
        if (screen == Screen.PLAYING && s != Screen.PLAYING) engine.persistAll();
        screen = s;
        sel = newSel;
        if (s == Screen.SETTINGS && newSel == 0) { settingsTab = 0; soundSel = 0; }
        hint = "";
        hintTimer = 0;
        engine.clearInput();
        SwingUtilities.invokeLater(() -> setCursor(Cursor.getDefaultCursor()));
    }

    private void startLevel(int index) {
        if (!engine.startLevel(index)) {
            hint = engine.takeNotice();
            hintTimer = 220;
            return;
        }
        banner = 110;
        tauntTimer = 0;
        go(Screen.PLAYING, 0);
    }

    /** Dipanggil saat tombol dipilih (klik mouse atau ENTER). */
    private void activate() {
        switch (screen) {
            case MENU:
                if (sel == 0) {
                    go(Screen.NAME, 0);              // tanya nama dulu, baru pilih level
                } else if (sel == 1) {
                    SwingUtilities.invokeLater(this::openProfiles);   // dialog CRUD profil (modal)
                } else if (sel == 2) {
                    settingsFromPause = false;
                    go(Screen.SETTINGS, 0);
                } else {
                    go(Screen.LEADERBOARD, 0);
                    board.load(() -> repaint());
                }
                break;
            case NAME:
                if (sel == 1) go(Screen.MENU, 0);
                else submitName();
                break;
            case SELECT:
                if (sel >= Level.count()) {
                    go(Screen.MENU, 0);
                } else if (engine.getProgress().isUnlocked(sel)) {
                    startLevel(sel);
                } else {
                    hint = "Terkunci! Selesaikan level " + (engine.getProgress().completed() + 1) + " dulu.";
                    hintTimer = 150;
                }
                break;
            case SETTINGS:
                if (sel == 1 && settingsTab == 2 && !settingsFromPause) go(Screen.CONFIRM, 1);   // default BATAL supaya tidak terhapus tidak sengaja
                else leaveSettings();
                break;
            case LEADERBOARD:
                go(Screen.MENU, 3);
                break;
            case PLAYING:
                if (!engine.isWon()) go(Screen.PAUSE, 0);
                break;
            case PAUSE:
                if (sel == 0) {
                    go(Screen.PLAYING, 0);
                } else if (sel == 1) {
                    settingsFromPause = true;
                    go(Screen.SETTINGS, 0);
                } else {
                    go(Screen.MENU, 0);
                }
                break;
            case CONFIRM:
                if (sel == 0) {
                    engine.resetProgress();
                    notice = "Progres direset. Level 2-" + Level.count() + " terkunci lagi.";
                    noticeTimer = 220;
                    go(Screen.MENU, 0);
                } else {
                    go(Screen.SETTINGS, 1);
                }
                break;
            default:
                break;
        }
    }

    private void leaveSettings() {
        if (settingsFromPause) go(Screen.PAUSE, 1);
        else go(Screen.MENU, 2);
    }

    // =====================================================================
    //  PROFIL DAN PAPAN SKOR
    // =====================================================================

    /** Dialog Swing untuk tambah / ubah / hapus profil. Dipanggil di thread Swing, di luar kunci game. */
    private void openProfiles() {
        Window owner = SwingUtilities.getWindowAncestor(this);
        ProfileDialog dialog = new ProfileDialog(owner, profiles, nameBuf);
        dialog.setVisible(true);                 // modal: berhenti di sini sampai dialog ditutup
        String chosen = dialog.getChosenName();
        synchronized (this) {
            if (chosen != null) {
                nameBuf = chosen;
                notice = "Profil aktif: " + chosen;
                noticeTimer = 220;
            }
        }
        requestFocusInWindow();
    }

    private void submitName() {
        try {
            nameBuf = ProfileNameValidator.validate(nameBuf);
        } catch (InvalidInputException e) {
            nameError = e.getMessage();
            nameErrorTimer = 200;
            return;                              // tetap di layar nama, aplikasi tidak berhenti
        }
        go(Screen.SELECT, Math.min(engine.getProgress().completed(), Level.count() - 1));
    }

    private void boardKey(int k) {
        switch (k) {
            case KeyEvent.VK_S:
                board.cycleSort();
                break;
            case KeyEvent.VK_F:
                board.setOnlyPlayer(board.getOnlyPlayer().isEmpty() ? nameBuf : "");
                break;
            case KeyEvent.VK_E:
                Path out = Paths.get(System.getProperty("user.home"), "onemore-skor.csv");
                board.exportVisible(out, () -> repaint());
                break;
            case KeyEvent.VK_ESCAPE: case KeyEvent.VK_ENTER: case KeyEvent.VK_SPACE:
                go(Screen.MENU, 3);
                break;
            default: break;
        }
    }

    // =====================================================================
    //  MOUSE
    // =====================================================================

    private Rectangle menuButton(int i) {
        return new Rectangle((W - 260) / 2, 150 + i * 54, 260, 46);
    }

    private Rectangle tileRect(int i) {
        int col = i % TILES_PER_ROW, row = i / TILES_PER_ROW;
        int gridW = TILES_PER_ROW * 120 + (TILES_PER_ROW - 1) * 16;
        return new Rectangle((W - gridW) / 2 + col * 136, 140 + row * 106, 120, 90);
    }

    private Rectangle pauseButton() {
        return new Rectangle((W - 70) / 2, 5, 70, 22);
    }

    private Rectangle pauseItem(int i) {
        return new Rectangle((W - 260) / 2, 170 + i * 60, 260, 46);
    }

    /** Layar pengaturan: 0 = KEMBALI, 1 = RESET PROGRES (di dalam tab PROGRES). */
    private Rectangle settingsButton(int i) {
        return i == 0 ? backButton() : resetButton();
    }

    private int tabCount() {
        return settingsFromPause ? 2 : 3;
    }

    private Rectangle resetButton() {
        return new Rectangle((W - 260) / 2, SET_BY + 150, 260, 46);
    }

    private Rectangle tabRect(int i) {
        return new Rectangle(SET_BX + 24 + i * 130, SET_BY + 8, 120, 30);
    }

    private int sliderY(int i) {
        return SET_BY + 100 + i * 70;
    }

    private Rectangle sliderRect(int i) {
        return new Rectangle(SL_X - 12, sliderY(i) - 18, SL_W + 24, 36);
    }

    private boolean overSettingsWidget(int mx, int my) {
        for (int i = 0; i < tabCount(); i++) if (tabRect(i).contains(mx, my)) return true;
        if (settingsTab == 2 && !settingsFromPause && resetButton().contains(mx, my)) return true;
        if (settingsTab == 1) for (int i = 0; i < 2; i++) if (sliderRect(i).contains(mx, my)) return true;
        return false;
    }

    /** Klik di tab atau slider pada layar pengaturan. Mengembalikan true kalau ditangani. */
    private boolean settingsPointer(int mx, int my) {
        for (int i = 0; i < tabCount(); i++) {
            if (tabRect(i).contains(mx, my)) {
                settingsTab = i;
                sel = 0;
                return true;
            }
        }
        if (settingsTab == 1) {
            for (int i = 0; i < 2; i++) {
                if (sliderRect(i).contains(mx, my)) {
                    soundSel = i;
                    dragSlider = i;
                    setSlider(i, mx);
                    return true;
                }
            }
        }
        return false;
    }

    private synchronized void setSlider(int i, int mx) {
        int v = (int) Math.round((mx - SL_X) * 100.0 / SL_W);
        v = Math.max(0, Math.min(100, v));
        if (i == 0) Audio.setMusicVolume(v);
        else Audio.setSfxVolume(v);
    }

    private void nudgeSlider(int i, int delta) {
        if (i == 0) Audio.setMusicVolume(Audio.musicVolume() + delta);
        else {
            Audio.setSfxVolume(Audio.sfxVolume() + delta);
            Audio.jump();
        }
    }

    private Rectangle backButton() {
        return new Rectangle((W - 200) / 2, 410, 200, 42);
    }

    private Rectangle confirmButton(int i) {
        return new Rectangle((W - 420) / 2 + 40 + i * 190, 285, 150, 40);
    }

    /** Nomor tombol yang ada di titik (mx, my) pada layar saat ini, atau -1. */
    private int hitTest(int mx, int my) {
        switch (screen) {
            case MENU:
                for (int i = 0; i < MENU_ITEMS.length; i++) {
                    if (menuButton(i).contains(mx, my)) return i;
                }
                return -1;
            case SELECT:
                for (int i = 0; i < Level.count(); i++) {
                    if (tileRect(i).contains(mx, my)) return i;
                }
                return backButton().contains(mx, my) ? Level.count() : -1;
            case SETTINGS:
                if (backButton().contains(mx, my)) return 0;
                if (settingsTab == 2 && !settingsFromPause && resetButton().contains(mx, my)) return 1;
                return -1;
            case LEADERBOARD:
                return backButton().contains(mx, my) ? 0 : -1;
            case NAME:
                if (nameButton().contains(mx, my)) return 0;
                return backButton().contains(mx, my) ? 1 : -1;
            case CONFIRM:
                for (int i = 0; i < 2; i++) {
                    if (confirmButton(i).contains(mx, my)) return i;
                }
                return -1;
            case PAUSE:
                for (int i = 0; i < PAUSE_ITEMS.length; i++) {
                    if (pauseItem(i).contains(mx, my)) return i;
                }
                return -1;
            case PLAYING:
                return (!engine.isWon() && pauseButton().contains(mx, my)) ? 0 : -1;
            default:
                return -1;
        }
    }

    private synchronized void hover(int mx, int my) {
        hoverX = mx;
        hoverY = my;
        int idx = hitTest(mx, my);
        if (idx >= 0) sel = idx;
        boolean over = idx >= 0 || (screen == Screen.SETTINGS && overSettingsWidget(mx, my));
        setCursor(over ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR) : Cursor.getDefaultCursor());
    }

    private synchronized void click(int mx, int my) {
        requestFocusInWindow();
        if (screen == Screen.SETTINGS && settingsPointer(mx, my)) return;
        int idx = hitTest(mx, my);
        if (idx >= 0) {
            sel = idx;
            activate();
        }
    }

    // =====================================================================
    //  GAME
    // =====================================================================

    /** Satu langkah permainan; dipanggil loop game (thread game-loop) 60 kali per detik. */
    private synchronized void updateFrame() {
        tick++;
        if (hintTimer > 0) hintTimer--;
        if (noticeTimer > 0) noticeTimer--;
        if (nameErrorTimer > 0) nameErrorTimer--;
        if (screen != Screen.PLAYING) return;

        Set<GameEvent> events = engine.tick();
        for (GameEvent ev : events) {
            switch (ev) {
                case JUMPED:
                    Audio.jump();
                    break;
                case DIED:
                    Audio.death();
                    flash = 12;
                    taunt = TAUNTS[rng.nextInt(TAUNTS.length)];
                    tauntTimer = 90;
                    break;
                case CHECKPOINT:
                    cpMsgTimer = 80;
                    break;
                case LEVEL_COMPLETE:
                    banner = 110;
                    tauntTimer = 0;
                    break;
                case RUN_COMPLETE:
                    finishRun(engine.takeFinishedRun());
                    break;
                default:
                    break;           // GAME_WON: layar "KAMU TAMAT" digambar dari engine.isWon()
            }
        }
        String saveNotice = engine.takeNotice();
        if (!saveNotice.isEmpty()) {
            notice = saveNotice;
            noticeTimer = 300;
        }
        if (flash > 0) flash--;
        if (banner > 0) banner--;
        if (tauntTimer > 0) tauntTimer--;
        if (cpMsgTimer > 0) cpMsgTimer--;
    }

    /** Seluruh level tamat: tampilkan papan skor dan simpan skor atas nama profil aktif. */
    private void finishRun(RunSummary summary) {
        go(Screen.LEADERBOARD, 0);
        String name = nameBuf.isEmpty() ? "Pemain" : nameBuf;
        board.saveAndLoad(name, summary, () -> repaint());
    }

    // =====================================================================
    //  GAMBAR
    // =====================================================================

    @Override
    protected synchronized void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0;
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        switch (screen) {
            case MENU: paintMenu(g); break;
            case SELECT: paintSelect(g); break;
            case SETTINGS: paintSettings(g); break;
            case CONFIRM: paintSettings(g); paintConfirm(g); break;
            case LEADERBOARD: paintBoard(g); break;
            case NAME: paintName(g); break;
            case PAUSE: paintGame(g); paintPause(g); break;
            default: paintGame(g); break;
        }
    }

    private void paintMenu(Graphics2D g) {
        g.setColor(BG);
        g.fillRect(0, 0, W, H);
        paintDecor(g);

        // judul
        g.setFont(new Font("SansSerif", Font.BOLD, 76));
        String a = "ONE ", b = "MORE";
        int wa = g.getFontMetrics().stringWidth(a), wb = g.getFontMetrics().stringWidth(b);
        int tx = (W - wa - wb) / 2, ty = 100;
        g.setColor(new Color(185, 195, 218));
        g.drawString(a, tx + 4, ty + 4);
        g.drawString(b, tx + wa + 4, ty + 4);
        g.setColor(NAVY);
        g.drawString(a, tx, ty);
        g.setColor(RED);
        g.drawString(b, tx + wa, ty);

        for (int i = 0; i < MENU_ITEMS.length; i++) {
            drawButton(g, menuButton(i), MENU_ITEMS[i], screen == Screen.MENU && sel == i, false);
        }

        if (noticeTimer > 0) {
            g.setFont(new Font("SansSerif", Font.BOLD, 14));
            g.setColor(new Color(30, 130, 60));
            drawCentered(g, notice, 400);
        }
    }

    /** Tanah, duri, dan karakter yang lompat-lompat di menu. */
    private void paintDecor(Graphics2D g) {
        for (int x = 0; x < W; x += Level.TILE) {
            TrapPainters.drawWallTile(g, x, H - 64);
            TrapPainters.drawWallTile(g, x, H - 32);
        }
        int[] spikes = {224, 512};
        for (int sx : spikes) TrapPainters.drawSpike(g, sx, H - 64 - Level.TILE, 1.0, false);

        double px = (tick * 2.4) % (W + 100) - 50;
        double yoff = 0;
        for (int sx : spikes) {
            double d = px - (sx - 46);
            if (d >= 0 && d <= 92) yoff = -50 * Math.sin(Math.PI * d / 92);
        }
        TrapPainters.paintCharacter(g, px, H - 64 - onemore.model.Player.H + yoff, 1, 1);
    }

    private void paintSelect(Graphics2D g) {
        g.setColor(BG);
        g.fillRect(0, 0, W, H);

        g.setFont(new Font("SansSerif", Font.BOLD, 38));
        g.setColor(NAVY);
        drawCentered(g, "PILIH LEVEL", 88);

        for (int i = 0; i < Level.count(); i++) drawTile(g, i);

        g.setFont(new Font("SansSerif", Font.BOLD, 14));
        if (hintTimer > 0) {
            g.setColor(new Color(190, 50, 50));
            drawCentered(g, hint, 378);
        }
        drawButton(g, backButton(), "KEMBALI", sel == Level.count(), false);
    }

    private void drawTile(Graphics2D g, int i) {
        Rectangle r = tileRect(i);
        boolean unlocked = engine.getProgress().isUnlocked(i);
        boolean done = engine.getProgress().isCompleted(i);
        boolean selected = sel == i;

        Color fill = unlocked ? (selected ? NAVY_LIGHT : NAVY) : (selected ? new Color(185, 192, 212) : LOCKED);
        g.setColor(fill);
        g.fillRoundRect(r.x, r.y, r.width, r.height, 16, 16);
        if (selected) {
            g.setStroke(new BasicStroke(3));
            g.setColor(unlocked ? RED : LOCKED_TEXT);
            g.drawRoundRect(r.x, r.y, r.width, r.height, 16, 16);
            g.setStroke(new BasicStroke(1));
        }

        g.setFont(new Font("SansSerif", Font.BOLD, 34));
        g.setColor(unlocked ? Color.WHITE : LOCKED_TEXT);
        drawCenteredIn(g, String.valueOf(i + 1), r, r.y + 50);

        g.setFont(new Font("SansSerif", Font.PLAIN, 11));
        g.setColor(unlocked ? new Color(205, 212, 232) : new Color(135, 142, 167));
        drawCenteredIn(g, unlocked ? Level.title(i) : "Terkunci", r, r.y + r.height - 14);

        if (!unlocked) drawLock(g, r.x + r.width - 28, r.y + 9);
        else if (done) drawCheck(g, r.x + r.width - 28, r.y + 12);
    }

    private void drawLock(Graphics2D g, int x, int y) {
        g.setColor(LOCKED_TEXT);
        g.setStroke(new BasicStroke(2.2f));
        g.drawArc(x + 3, y, 10, 14, 0, 180);
        g.setStroke(new BasicStroke(1));
        g.fillRoundRect(x, y + 8, 16, 12, 4, 4);
    }

    private void drawCheck(Graphics2D g, int x, int y) {
        g.setColor(new Color(110, 220, 140));
        g.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(x, y + 8, x + 5, y + 13);
        g.drawLine(x + 5, y + 13, x + 16, y);
        g.setStroke(new BasicStroke(1));
    }

    private void paintSettings(Graphics2D g) {
        g.setColor(BG);
        g.fillRect(0, 0, W, H);

        g.setFont(new Font("SansSerif", Font.BOLD, 38));
        g.setColor(NAVY);
        drawCentered(g, "PENGATURAN", 80);

        int bx = SET_BX, by = SET_BY, bw = W - 220, bh = 292;
        g.setColor(new Color(245, 248, 252));
        g.fillRoundRect(bx, by, bw, bh, 20, 20);
        g.setColor(new Color(180, 190, 212));
        g.drawRoundRect(bx, by, bw, bh, 20, 20);

        String[] tabs = {"KONTROL", "SUARA", "PROGRES"};
        g.setFont(new Font("SansSerif", Font.BOLD, 18));
        for (int t = 0; t < tabCount(); t++) {
            Rectangle r = tabRect(t);
            boolean on = settingsTab == t;
            g.setColor(on ? RED : new Color(140, 146, 170));
            g.drawString(tabs[t], r.x + 4, r.y + 22);
            if (on) g.fillRect(r.x + 4, r.y + 28, g.getFontMetrics().stringWidth(tabs[t]), 3);
        }

        boolean live = screen == Screen.SETTINGS;
        if (settingsTab == 0) {
            String[] labels = {
                "Gerak kiri", "Gerak kanan", "Lompat", "Ulangi level", "Jeda / lanjut"
            };
            String[][] keys = {
                {"@L", "A"}, {"@R", "D"}, {"@U", "W", "SPASI"}, {"R", "T"}, {"ESC", "P"}
            };
            for (int i = 0; i < labels.length; i++) {
                int ry = by + 58 + i * 38;
                g.setFont(new Font("SansSerif", Font.PLAIN, 17));
                g.setColor(INK);
                g.drawString(labels[i], bx + 28, ry + 21);
                int kx = bx + 340;
                for (String k : keys[i]) kx += drawKeyCap(g, kx, ry, k) + 8;
            }
        } else if (settingsTab == 1) {
            String[] names = {"Musik", "Efek Suara"};
            int[] vals = {Audio.musicVolume(), Audio.sfxVolume()};
            for (int i = 0; i < 2; i++) {
                int cy = sliderY(i);
                if (live && soundSel == i) {
                    g.setColor(new Color(226, 232, 245));
                    g.fillRoundRect(bx + 12, cy - 30, bw - 24, 60, 14, 14);
                }
                g.setFont(new Font("SansSerif", Font.BOLD, 18));
                g.setColor(INK);
                g.drawString(names[i], bx + 28, cy + 6);

                g.setColor(new Color(200, 207, 225));
                g.fillRoundRect(SL_X, cy - 4, SL_W, 8, 8, 8);
                int kx = SL_X + SL_W * vals[i] / 100;
                g.setColor(RED);
                g.fillRoundRect(SL_X, cy - 4, Math.max(0, kx - SL_X), 8, 8, 8);
                g.setColor(Color.WHITE);
                g.fillOval(kx - 10, cy - 10, 20, 20);
                g.setStroke(new BasicStroke(2));
                g.setColor(vals[i] == 0 ? new Color(140, 146, 170) : RED);
                g.drawOval(kx - 10, cy - 10, 20, 20);
                g.setStroke(new BasicStroke(1));

                g.setFont(new Font("SansSerif", Font.BOLD, 16));
                g.setColor(INK);
                g.drawString(vals[i] == 0 ? "MATI" : vals[i] + "%", SL_X + SL_W + 22, cy + 6);
            }
        } else {
            g.setFont(new Font("SansSerif", Font.BOLD, 20));
            g.setColor(INK);
            drawCentered(g, "Kunci lagi level 2-" + Level.count() + "?", by + 100);
            drawButton(g, resetButton(), "RESET PROGRES", live && sel == 1, true);
        }

        drawButton(g, backButton(), "KEMBALI", live && sel == 0, false);
    }



    /** Gambar tutup tombol keyboard; mengembalikan lebarnya. "@L" "@R" "@U" = panah. */
    private int drawKeyCap(Graphics2D g, int x, int y, String label) {
        boolean arrow = label.startsWith("@");
        g.setFont(new Font("SansSerif", Font.BOLD, 13));
        int w = arrow ? 32 : Math.max(32, g.getFontMetrics().stringWidth(label) + 18);
        g.setColor(new Color(225, 230, 240));
        g.fillRoundRect(x, y, w, 30, 8, 8);
        g.setColor(NAVY);
        g.drawRoundRect(x, y, w, 30, 8, 8);
        g.setColor(NAVY);
        if (arrow) {
            int cx = x + w / 2, cy = y + 15;
            int[] ax, ay;
            if (label.equals("@L")) { ax = new int[]{cx + 5, cx - 6, cx + 5}; ay = new int[]{cy - 7, cy, cy + 7}; }
            else if (label.equals("@R")) { ax = new int[]{cx - 5, cx + 6, cx - 5}; ay = new int[]{cy - 7, cy, cy + 7}; }
            else { ax = new int[]{cx - 7, cx, cx + 7}; ay = new int[]{cy + 5, cy - 6, cy + 5}; }
            g.fillPolygon(ax, ay, 3);
        } else {
            int tw = g.getFontMetrics().stringWidth(label);
            g.drawString(label, x + (w - tw) / 2, y + 20);
        }
        return w;
    }

    private void paintConfirm(Graphics2D g) {
        g.setColor(new Color(0, 0, 0, 130));
        g.fillRect(0, 0, W, H);

        int dx = (W - 420) / 2, dy = 150, dw = 420, dh = 190;
        g.setColor(new Color(245, 248, 252));
        g.fillRoundRect(dx, dy, dw, dh, 20, 20);
        g.setColor(NAVY);
        g.setStroke(new BasicStroke(2));
        g.drawRoundRect(dx, dy, dw, dh, 20, 20);
        g.setStroke(new BasicStroke(1));

        g.setFont(new Font("SansSerif", Font.BOLD, 22));
        g.setColor(INK);
        drawCentered(g, "Anda yakin ingin restart?", dy + 50);
        g.setFont(new Font("SansSerif", Font.PLAIN, 14));
        g.setColor(new Color(90, 95, 120));
        drawCentered(g, "Progress dihapus, level 2-" + Level.count() + " terkunci lagi.", dy + 80);

        drawButton(g, confirmButton(0), "YA", sel == 0, true);
        drawButton(g, confirmButton(1), "BATAL", sel == 1, false);
    }

    private static String fmtTime(int ms) {
        return CsvExporter.formatTime(ms);
    }

    private Rectangle nameButton() {
        return new Rectangle((W - 260) / 2, 270, 260, 46);
    }

    private void paintName(Graphics2D g) {
        g.setColor(BG);
        g.fillRect(0, 0, W, H);
        g.setFont(new Font("SansSerif", Font.BOLD, 40));
        g.setColor(NAVY);
        drawCentered(g, "SIAPA YANG MAIN?", 100);

        int bw = 320, bx = (W - bw) / 2, by = 170;
        g.setColor(new Color(245, 248, 252));
        g.fillRoundRect(bx, by, bw, 46, 12, 12);
        g.setStroke(new BasicStroke(2));
        g.setColor(RED);
        g.drawRoundRect(bx, by, bw, 46, 12, 12);
        g.setStroke(new BasicStroke(1));
        g.setFont(new Font("SansSerif", Font.BOLD, 22));
        g.setColor(INK);
        String shown = nameBuf + (((tick / 30) % 2 == 0) ? "|" : "");
        g.drawString(shown, bx + 14, by + 31);

        g.setFont(new Font("SansSerif", Font.PLAIN, 12));
        if (nameErrorTimer > 0) {
            g.setColor(new Color(190, 50, 50));
            drawCentered(g, nameError, by + 72);
        } else {
            g.setColor(new Color(100, 106, 132));
            drawCentered(g, "Huruf, angka, spasi, _ dan -  (maksimal " + ProfileNameValidator.MAX_LENGTH + " karakter)", by + 72);
        }

        drawButton(g, nameButton(), "LANJUT", sel != 1, false);
        drawButton(g, backButton(), "KEMBALI", sel == 1, false);
    }

    private void paintBoard(Graphics2D g) {
        g.setColor(BG);
        g.fillRect(0, 0, W, H);
        g.setFont(new Font("SansSerif", Font.BOLD, 34));
        g.setColor(NAVY);
        drawCentered(g, "PERINGKAT", 62);

        List<ScoreEntry> rows = board.getVisibleRows();
        String status = board.getStatus();

        g.setFont(new Font("SansSerif", Font.PLAIN, 12));
        g.setColor(new Color(100, 106, 132));
        String filter = board.getOnlyPlayer().isEmpty() ? "semua pemain" : board.getOnlyPlayer();
        drawCentered(g, "[S] urut: " + board.getSortMode().label() + "    [F] tampil: " + filter
                + "    [E] ekspor CSV", 92);
        int bx = 30, by = 118, bw = W - 60, bh = 280;
        g.setColor(new Color(245, 248, 252));
        g.fillRoundRect(bx, by, bw, bh, 20, 20);
        g.setColor(new Color(180, 190, 212));
        g.drawRoundRect(bx, by, bw, bh, 20, 20);

        int n = Level.count();
        int xRank = bx + 16, xName = bx + 48;
        int xL0 = bx + 190, colW = 34;                       // kolom L1..L10 (angka rata kanan)
        int xDeaths = xL0 + n * colW + 44, xTime = bx + bw - 18;

        g.setFont(new Font("SansSerif", Font.BOLD, 11));
        g.setColor(RED);
        g.drawString("#", xRank, by + 24);
        g.drawString("NAMA", xName, by + 24);
        for (int k = 0; k < n; k++) drawRight(g, "L" + (k + 1), xL0 + k * colW + 22, by + 24);
        drawRight(g, "TOTAL", xDeaths, by + 24);
        drawRight(g, "WAKTU", xTime, by + 24);

        if (rows != null && !rows.isEmpty()) {
            for (int i = 0; i < rows.size(); i++) {
                ScoreEntry e = rows.get(i);
                int ry = by + 46 + i * 23;
                if (e.getId() == board.getMyId()) {
                    g.setColor(new Color(215, 240, 222));
                    g.fillRoundRect(bx + 8, ry - 16, bw - 16, 22, 8, 8);
                }
                g.setFont(new Font("SansSerif", i < 3 ? Font.BOLD : Font.PLAIN, 14));
                g.setColor(i == 0 ? new Color(190, 140, 20) : INK);
                g.drawString(String.valueOf(i + 1), xRank, ry);
                g.setColor(INK);
                g.drawString(shorten(g, e.getPlayerName(), xL0 - xName - 14), xName, ry);
                g.setFont(new Font("SansSerif", Font.PLAIN, 13));
                for (int k = 0; k < n; k++) {
                    int d = e.getLevelDeaths(k + 1);
                    g.setColor(d == 0 ? new Color(150, 156, 180) : INK);
                    drawRight(g, String.valueOf(d), xL0 + k * colW + 22, ry);
                }
                g.setFont(new Font("SansSerif", Font.BOLD, 14));
                g.setColor(INK);
                drawRight(g, String.valueOf(e.getDeaths()), xDeaths, ry);
                drawRight(g, fmtTime(e.getTimeMs()), xTime, ry);
            }
            if (!status.isEmpty()) {
                g.setFont(new Font("SansSerif", Font.BOLD, 12));
                g.setColor(new Color(190, 50, 50));
                drawCentered(g, status, by + bh - 8);
            }
        } else if (!status.isEmpty()) {
            boolean busy = status.endsWith("...");
            g.setFont(new Font("SansSerif", Font.BOLD, 15));
            g.setColor(busy ? new Color(100, 106, 132) : new Color(190, 50, 50));
            drawCentered(g, status, by + bh / 2 + 5);
        }
        drawButton(g, backButton(), "KEMBALI", true, false);
    }

    /** Potong teks dengan "..." kalau lebih lebar dari maxW. */
    private String shorten(Graphics2D g, String s, int maxW) {
        java.awt.FontMetrics fm = g.getFontMetrics();
        if (fm.stringWidth(s) <= maxW) return s;
        while (s.length() > 1 && fm.stringWidth(s + "...") > maxW) s = s.substring(0, s.length() - 1);
        return s + "...";
    }

    private void drawRight(Graphics2D g, String s, int xRight, int y) {
        g.drawString(s, xRight - g.getFontMetrics().stringWidth(s), y);
    }

    private void paintPause(Graphics2D g) {
        g.setColor(new Color(0, 0, 0, 140));
        g.fillRect(0, 0, W, H);
        g.setFont(new Font("SansSerif", Font.BOLD, 40));
        g.setColor(Color.WHITE);
        drawCentered(g, "DIJEDA", 125);
        for (int i = 0; i < PAUSE_ITEMS.length; i++) {
            drawButton(g, pauseItem(i), PAUSE_ITEMS[i], sel == i, false);
        }
    }

    private void paintGame(Graphics2D g) {
        g.setColor(BG);
        g.fillRect(0, 0, W, H);

        TrapPainters.paintLevel(g, engine.getLevel());
        TrapPainters.paintPlayer(g, engine.getPlayer());

        // HUD di baris atap (tembok gelap, jadi teks putih)
        g.setFont(new Font("SansSerif", Font.BOLD, 14));
        g.setColor(Color.WHITE);
        g.drawString("LEVEL " + (engine.getLevelIndex() + 1) + "/" + Level.count()
                + "  -  " + Level.title(engine.getLevelIndex()), 14, 21);
        String deathText = "Mati: " + engine.getRun().totalDeaths();
        g.drawString(deathText, W - 14 - g.getFontMetrics().stringWidth(deathText), 21);

        if (!engine.isWon()) {
            Rectangle pb = pauseButton();
            boolean on = screen == Screen.PLAYING && sel == 0 && pb.contains(hoverX, hoverY);
            g.setColor(on ? new Color(120, 128, 165) : new Color(85, 92, 125));
            g.fillRoundRect(pb.x, pb.y, pb.width, pb.height, 8, 8);
            g.setColor(Color.WHITE);
            g.fillRect(pb.x + 10, pb.y + 6, 3, 10);
            g.fillRect(pb.x + 16, pb.y + 6, 3, 10);
            g.setFont(new Font("SansSerif", Font.BOLD, 12));
            g.drawString("JEDA", pb.x + 26, pb.y + 16);
        }

        if (engine.getPlayer().isInverted() || engine.getPlayer().getGravity() < 0) {
            g.setFont(new Font("SansSerif", Font.BOLD, 13));
            String s = (engine.getPlayer().isInverted() ? "KONTROL TERBALIK  " : "")
                    + (engine.getPlayer().getGravity() < 0 ? "GRAVITASI TERBALIK" : "");
            g.setColor(new Color(150, 60, 20));
            g.drawString(s.trim(), 14, 52);
        }

        if (screen != Screen.PAUSE && cpMsgTimer > 0) {
            g.setFont(new Font("SansSerif", Font.BOLD, 18));
            g.setColor(new Color(30, 130, 60, Math.min(255, cpMsgTimer * 8)));
            drawCentered(g, "Checkpoint tersimpan!", 120);
        }

        if (screen != Screen.PAUSE && tauntTimer > 0 && banner == 0) {
            g.setFont(new Font("SansSerif", Font.BOLD, 22));
            g.setColor(new Color(30, 30, 50, Math.min(255, tauntTimer * 8)));
            drawCentered(g, taunt, 80);
        }

        if (screen != Screen.PAUSE && banner > 0) {
            g.setFont(new Font("SansSerif", Font.BOLD, 34));
            g.setColor(new Color(30, 30, 50, Math.min(255, banner * 6)));
            drawCentered(g, (engine.getLevelIndex() + 1) + ". " + Level.title(engine.getLevelIndex()), 90);
        }

        if (flash > 0) {
            g.setColor(new Color(255, 0, 0, flash * 10));
            g.fillRect(0, 0, W, H);
        }

        if (noticeTimer > 0 && !notice.isEmpty()) {
            g.setFont(new Font("SansSerif", Font.BOLD, 12));
            g.setColor(new Color(150, 60, 20));
            drawCentered(g, notice, H - 10);
        }

        if (engine.isWon()) {
            g.setColor(new Color(0, 0, 0, 170));
            g.fillRect(0, 0, W, H);
            g.setColor(Color.WHITE);
            g.setFont(new Font("SansSerif", Font.BOLD, 40));
            drawCentered(g, "KAMU TAMAT!", H / 2 - 20);
            g.setFont(new Font("SansSerif", Font.PLAIN, 20));
            drawCentered(g, "Total mati: " + engine.getRun().totalDeaths(), H / 2 + 20);
            drawCentered(g, "Tekan ENTER untuk kembali ke menu", H / 2 + 55);
        }
    }

    // ---- bantuan menggambar

    private void drawButton(Graphics2D g, Rectangle r, String label, boolean selected, boolean danger) {
        Color base = danger ? new Color(150, 60, 60) : NAVY;
        Color lit = danger ? new Color(190, 75, 75) : NAVY_LIGHT;
        g.setColor(new Color(0, 0, 0, 40));
        g.fillRoundRect(r.x + 2, r.y + 4, r.width, r.height, 16, 16);
        g.setColor(selected ? lit : base);
        g.fillRoundRect(r.x, r.y, r.width, r.height, 16, 16);
        if (selected) {
            g.setStroke(new BasicStroke(3));
            g.setColor(danger ? new Color(255, 200, 200) : RED);
            g.drawRoundRect(r.x, r.y, r.width, r.height, 16, 16);
            g.setStroke(new BasicStroke(1));
        }
        g.setFont(new Font("SansSerif", Font.BOLD, 18));
        g.setColor(Color.WHITE);
        drawCenteredIn(g, label, r, r.y + r.height / 2 + 6);
    }

    private void drawCentered(Graphics2D g, String s, int y) {
        int w = g.getFontMetrics().stringWidth(s);
        g.drawString(s, (W - w) / 2, y);
    }

    private void drawCenteredIn(Graphics2D g, String s, Rectangle r, int y) {
        int w = g.getFontMetrics().stringWidth(s);
        g.drawString(s, r.x + (r.width - w) / 2, y);
    }

    // =====================================================================
    //  KEYBOARD
    // =====================================================================

    @Override
    public synchronized void keyPressed(KeyEvent e) {
        int k = e.getKeyCode();
        switch (screen) {
            case PLAYING: gameKey(k); break;
            case PAUSE: pauseKey(k); break;
            case MENU: menuKey(k); break;
            case SELECT: selectKey(k); break;
            case SETTINGS: settingsKey(k); break;
            case LEADERBOARD: boardKey(k); break;
            case NAME: nameKey(k); break;
            case CONFIRM: confirmKey(k); break;
            default: break;
        }
    }

    private void gameKey(int k) {
        switch (k) {
            case KeyEvent.VK_LEFT: case KeyEvent.VK_A: engine.setLeft(true); break;
            case KeyEvent.VK_RIGHT: case KeyEvent.VK_D: engine.setRight(true); break;
            case KeyEvent.VK_UP: case KeyEvent.VK_W: case KeyEvent.VK_SPACE: engine.setJump(true); break;
            case KeyEvent.VK_R: if (!engine.isWon()) engine.respawnAtCheckpoint(); break;                    // dari titik simpan
            case KeyEvent.VK_T: if (!engine.isWon()) engine.startLevel(engine.getLevelIndex()); break;      // dari awal level
            case KeyEvent.VK_ESCAPE: case KeyEvent.VK_P:
                if (engine.isWon()) { engine.clearWon(); go(Screen.MENU, 0); }
                else go(Screen.PAUSE, 0);
                break;
            case KeyEvent.VK_ENTER:
                if (engine.isWon()) { engine.clearWon(); go(Screen.MENU, 0); }
                break;
            default: break;
        }
    }

    private void settingsKey(int k) {
        switch (k) {
            case KeyEvent.VK_ESCAPE: leaveSettings(); break;
            case KeyEvent.VK_TAB:
                settingsTab = (settingsTab + 1) % tabCount();
                sel = 0;
                break;
            case KeyEvent.VK_UP: case KeyEvent.VK_DOWN: case KeyEvent.VK_W: case KeyEvent.VK_S:
                if (settingsTab == 1) soundSel = 1 - soundSel;
                else if (settingsTab == 2) sel = 1 - sel;
                break;
            case KeyEvent.VK_LEFT: case KeyEvent.VK_A:
                if (settingsTab == 1) nudgeSlider(soundSel, -10);
                else if (settingsTab == 2) sel = 1 - sel;
                break;
            case KeyEvent.VK_RIGHT: case KeyEvent.VK_D:
                if (settingsTab == 1) nudgeSlider(soundSel, 10);
                else if (settingsTab == 2) sel = 1 - sel;
                break;
            case KeyEvent.VK_ENTER: case KeyEvent.VK_SPACE: activate(); break;
            default: break;
        }
    }

    private void nameKey(int k) {
        switch (k) {
            case KeyEvent.VK_ENTER: submitName(); break;
            case KeyEvent.VK_ESCAPE: go(Screen.MENU, 0); break;
            case KeyEvent.VK_BACK_SPACE:
                if (!nameBuf.isEmpty()) nameBuf = nameBuf.substring(0, nameBuf.length() - 1);
                break;
            default: break;
        }
    }

    private void pauseKey(int k) {
        int n = PAUSE_ITEMS.length;
        switch (k) {
            case KeyEvent.VK_UP: case KeyEvent.VK_W: sel = (sel + n - 1) % n; break;
            case KeyEvent.VK_DOWN: case KeyEvent.VK_S: sel = (sel + 1) % n; break;
            case KeyEvent.VK_ENTER: case KeyEvent.VK_SPACE: activate(); break;
            case KeyEvent.VK_ESCAPE: case KeyEvent.VK_P: go(Screen.PLAYING, 0); break;
            default: break;
        }
    }

    private void menuKey(int k) {
        int n = MENU_ITEMS.length;
        switch (k) {
            case KeyEvent.VK_UP: case KeyEvent.VK_W: sel = (sel + n - 1) % n; break;
            case KeyEvent.VK_DOWN: case KeyEvent.VK_S: sel = (sel + 1) % n; break;
            case KeyEvent.VK_ENTER: case KeyEvent.VK_SPACE: activate(); break;
            default: break;
        }
    }

    private void selectKey(int k) {
        int n = Level.count();
        switch (k) {
            case KeyEvent.VK_LEFT: case KeyEvent.VK_A:
                if (sel < n && sel % TILES_PER_ROW > 0) sel--;
                break;
            case KeyEvent.VK_RIGHT: case KeyEvent.VK_D:
                if (sel < n - 1 && sel % TILES_PER_ROW < TILES_PER_ROW - 1) sel++;
                break;
            case KeyEvent.VK_UP: case KeyEvent.VK_W:
                if (sel >= n) sel = n - 1 - TILES_PER_ROW / 2;
                else if (sel >= TILES_PER_ROW) sel -= TILES_PER_ROW;
                break;
            case KeyEvent.VK_DOWN: case KeyEvent.VK_S:
                if (sel < n) sel = (sel + TILES_PER_ROW < n) ? sel + TILES_PER_ROW : n;
                break;
            case KeyEvent.VK_ENTER: case KeyEvent.VK_SPACE: activate(); break;
            case KeyEvent.VK_ESCAPE: go(Screen.MENU, 0); break;
            default: break;
        }
    }

    private void confirmKey(int k) {
        switch (k) {
            case KeyEvent.VK_LEFT: case KeyEvent.VK_RIGHT: case KeyEvent.VK_A: case KeyEvent.VK_D:
                sel = 1 - sel;
                break;
            case KeyEvent.VK_ENTER: case KeyEvent.VK_SPACE: activate(); break;
            case KeyEvent.VK_ESCAPE: go(Screen.SETTINGS, 1); break;
            default: break;
        }
    }

    @Override
    public synchronized void keyReleased(KeyEvent e) {
        switch (e.getKeyCode()) {
            case KeyEvent.VK_LEFT: case KeyEvent.VK_A: engine.setLeft(false); break;
            case KeyEvent.VK_RIGHT: case KeyEvent.VK_D: engine.setRight(false); break;
            case KeyEvent.VK_UP: case KeyEvent.VK_W: case KeyEvent.VK_SPACE: engine.setJump(false); break;
            default: break;
        }
    }

    @Override
    public synchronized void keyTyped(KeyEvent e) {
        if (screen != Screen.NAME) return;
        char c = e.getKeyChar();
        if (c >= 32 && c <= 126 && nameBuf.length() < ProfileNameValidator.MAX_LENGTH) nameBuf += c;
    }
}
