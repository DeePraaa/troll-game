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
import java.util.List;
import java.util.Random;
import javax.swing.JPanel;
import onemore.controller.GameLoop;
import onemore.controller.GameSession;
import onemore.controller.PlayerService;
import onemore.exception.OneMoreException;
import onemore.model.Level;
import onemore.model.Player;
import onemore.model.Progress;
import onemore.model.Run;
import onemore.model.ScoreEntry;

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

    private static final String[] MENU_ITEMS = {"MULAI", "PENGATURAN", "PERINGKAT"};
    private static final String[] PAUSE_ITEMS = {"LANJUT", "SIMPAN", "PENGATURAN", "KE MENU"};
    private static final int TILES_PER_ROW = 5;

    private static final String[] TAUNTS = {
        "Bagus. Eh, enggak.", "Satu lagi?", "Serius?", "Hampir. Hampir banget.",
        "Lantainya bilang halo.", "Skill issue.", "Sudah curiga, kan?",
        "Jangan percaya apa pun.", "Lagi!", "Yang itu salahmu."
    };

    private final GameSession session = new GameSession();
    private final GameLoop loop = new GameLoop(this::tick);   // thread terpisah, 60 tick/detik
    private final Random rng = new Random();

    // ---- layar dan menu
    private Screen screen = Screen.MENU;
    private int sel = 0;              // item yang sedang dipilih di layar saat ini
    private int tick = 0;             // penghitung frame untuk animasi menu
    private String hint = "";         // pesan kecil di layar pilih level
    private int hintTimer = 0;
    private volatile String saveMsg = "";
    private volatile int saveMsgTimer = 0;
    private volatile int saveToken = 0;
    private String notice = "";       // pesan di menu (misal setelah reset)
    private int noticeTimer = 0;
    private boolean settingsFromPause = false;   // settings dibuka dari menu pause?

    // ---- game
    private int flash = 0;
    private int banner = 0;           // lama judul level ditampilkan
    private int tauntTimer = 0;
    private String taunt = "";
    private int cpMsgTimer = 0;
    private boolean left, right, jump;

    // ---- run penuh (level 1 sampai 10) untuk leaderboard
    // ---- memuat data pemain setelah nama diisi
    private boolean loadingPlayer = false;
    private volatile boolean playerReady = false;
    private volatile int loadToken = 0;

    private String nameBuf = "";
    private static final int NAME_MAX = 16;

    // ---- leaderboard (dimuat di thread lain supaya game tidak macet)
    private volatile List<ScoreEntry> lbRows = null;
    private volatile String lbStatus = "";
    private volatile int lbMyId = -1;
    private volatile int lbToken = 0;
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
                if (e.getButton() != MouseEvent.BUTTON1) return;
                synchronized (GamePanel.this) { click(e.getX(), e.getY()); }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                synchronized (GamePanel.this) {
                    if (dragSlider == 1) Audio.jump();      // contoh bunyi efek setelah slider dilepas
                    dragSlider = -1;
                }
            }
        });
        addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                synchronized (GamePanel.this) { hover(e.getX(), e.getY()); }
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                synchronized (GamePanel.this) { if (dragSlider >= 0) setSlider(dragSlider, e.getX()); }
            }
        });
        loadLevel(0);
    }

    public void start() {
        Audio.startMusic();
        loop.start();
    }

    /** Hentikan game loop dengan aman (dipanggil saat jendela ditutup). */
    public void stop() {
        loop.stop();
    }

    // =====================================================================
    //  NAVIGASI LAYAR
    // =====================================================================

    private void go(Screen s, int newSel) {
        if (screen == Screen.PLAYING && s != Screen.PLAYING) Run.flush();
        screen = s;
        sel = newSel;
        if (s == Screen.SETTINGS && newSel == 0) { settingsTab = 0; soundSel = 0; }
        hint = "";
        hintTimer = 0;
        left = right = jump = false;
        setCursor(Cursor.getDefaultCursor());
    }

    private void startLevel(int index) {
        loadLevel(index);
        session.clearWon();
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
                    settingsFromPause = false;
                    go(Screen.SETTINGS, 0);
                } else {
                    go(Screen.LEADERBOARD, 0);
                    openBoard(null);
                }
                break;
            case NAME:
                if (sel == 1) { cancelNameLoad(); go(Screen.MENU, 0); }
                else submitName();
                break;
            case SELECT:
                if (sel >= Level.count()) {
                    go(Screen.MENU, 0);
                } else if (Progress.isUnlocked(sel)) {
                    startLevel(sel);
                } else {
                    hint = "Terkunci! Selesaikan level " + (Progress.completed() + 1) + " dulu.";
                    hintTimer = 150;
                }
                break;
            case SETTINGS:
                if (sel == 1 && settingsTab == 2 && !settingsFromPause) go(Screen.CONFIRM, 1);   // default BATAL supaya tidak terhapus tidak sengaja
                else leaveSettings();
                break;
            case LEADERBOARD:
                go(Screen.MENU, 2);
                break;
            case PLAYING:
                if (!session.isWon()) go(Screen.PAUSE, 0);
                break;
            case PAUSE:
                if (sel == 0) {
                    go(Screen.PLAYING, 0);
                } else if (sel == 1) {
                    saveNow();
                } else if (sel == 2) {
                    settingsFromPause = true;
                    go(Screen.SETTINGS, 0);
                } else {
                    go(Screen.MENU, 0);
                }
                break;
            case CONFIRM:
                if (sel == 0) {
                    Progress.reset();
                    Run.reset();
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

    /** Simpan manual: tulis file lokal + kirim ke MySQL di thread lain (UI tidak macet). */
    private void saveNow() {
        saveMsg = "Menyimpan...";
        saveMsgTimer = 240;
        final int tok = ++saveToken;
        Thread t = new Thread(() -> {
            PlayerService.get().flushSync();
            if (tok == saveToken) { saveMsg = "Tersimpan: " + PlayerService.get().displayName(); saveMsgTimer = 180; }
        }, "save-now");
        t.setDaemon(true);
        t.start();
    }

    private void leaveSettings() {
        if (settingsFromPause) go(Screen.PAUSE, 2);
        else go(Screen.MENU, 1);
    }

    // =====================================================================
    //  LEADERBOARD (database)
    // =====================================================================

    /** Muat top 10; kalau saveName tidak null, simpan dulu run yang baru selesai. */
    private void openBoard(final String saveName) {
        final int token = ++lbToken;
        lbRows = null;
        lbMyId = -1;
        lbStatus = saveName != null ? "Menyimpan skor..." : "Memuat...";
        final int d = session.finishDeaths(), ms = session.finishMs();
        final int[] per = session.finishPerLevel();
        Thread t = new Thread(new Runnable() {
            @Override
            public void run() {
                int myId = -1;
                String err = "";
                if (saveName != null) {
                    try {
                        myId = PlayerService.scores().saveRun(saveName, d, ms, per);
                    } catch (OneMoreException e) {
                        err = "Tidak tersimpan: " + e.getMessage();
                    }
                }
                List<ScoreEntry> rows = null;
                String status = err;
                try {
                    rows = PlayerService.scores().top(10);
                    if (rows.isEmpty() && err.isEmpty()) status = "Belum ada skor. Jadilah yang pertama!";
                } catch (OneMoreException e) {
                    if (err.isEmpty()) status = e.getMessage();
                }
                if (token == lbToken) {      // abaikan hasil kalau layar sudah dibuka ulang
                    lbMyId = myId;
                    lbRows = rows;
                    lbStatus = status;
                }
            }
        }, "db-leaderboard");
        t.setDaemon(true);
        t.start();
    }

    private void submitName() {
        if (loadingPlayer) return;
        nameBuf = nameBuf.trim();          // kosong dibiarkan kosong; dipakai sebagai "Pemain"
        final String n = nameBuf.isEmpty() ? "Pemain" : nameBuf;
        final int token = ++loadToken;
        loadingPlayer = true;
        playerReady = false;
        Thread t = new Thread(new Runnable() {
            @Override
            public void run() {
                PlayerService.get().select(n);            // muat progres pemain ini (database / file)
                if (token == loadToken) playerReady = true;
            }
        }, "player-load");
        t.setDaemon(true);
        t.start();
    }

    private void cancelNameLoad() {
        loadToken++;
        loadingPlayer = false;
        playerReady = false;
    }

    // =====================================================================
    //  MOUSE
    // =====================================================================

    private Rectangle menuButton(int i) {
        return new Rectangle((W - 260) / 2, 170 + i * 60, 260, 46);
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

    private void setSlider(int i, int mx) {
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
                return (!session.isWon() && pauseButton().contains(mx, my)) ? 0 : -1;
            default:
                return -1;
        }
    }

    private void hover(int mx, int my) {
        hoverX = mx;
        hoverY = my;
        int idx = hitTest(mx, my);
        if (idx >= 0) sel = idx;
        boolean over = idx >= 0 || (screen == Screen.SETTINGS && overSettingsWidget(mx, my))
                || (screen == Screen.MENU && adminIcon().contains(mx, my));
        setCursor(over ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR) : Cursor.getDefaultCursor());
    }

    /** Ikon orang kecil di pojok kanan atas menu: membuka layar admin (kelola pemain). */
    private Rectangle adminIcon() {
        return new Rectangle(W - 46, 10, 34, 34);
    }

    private void openAdmin() {
        if (java.awt.GraphicsEnvironment.isHeadless()) return;
        // dibuka setelah handler ini selesai, supaya kunci game tidak ditahan dialog
        javax.swing.SwingUtilities.invokeLater(() -> AdminDialog.showFor(this));
    }

    private void paintAdminIcon(Graphics2D g) {
        Rectangle r = adminIcon();
        boolean over = r.contains(hoverX, hoverY);
        g.setColor(over ? new Color(200, 208, 228) : new Color(222, 227, 240));
        g.fillOval(r.x, r.y, r.width, r.height);
        g.setColor(over ? NAVY : new Color(120, 130, 160));
        g.fillOval(r.x + 12, r.y + 6, 10, 10);                      // kepala
        g.fillArc(r.x + 7, r.y + 17, 20, 20, 0, 180);                // bahu
    }

    private void click(int mx, int my) {
        requestFocusInWindow();
        if (screen == Screen.MENU && adminIcon().contains(mx, my)) { openAdmin(); return; }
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

    /** Mulai level dari awal (titik simpan dihapus). */
    private void loadLevel(int index) {
        cpMsgTimer = 0;
        session.load(index);
    }

    private void respawn() {
        session.respawn();
    }

    private void die() {
        handle(session.die());
    }

    private void nextLevel() {
        handle(session.completeLevel());
    }

    /** Terjemahkan kejadian dari GameSession menjadi tampilan dan suara. */
    private void handle(GameSession.Event ev) {
        switch (ev) {
            case DIED:
                Audio.death();
                flash = 12;
                taunt = TAUNTS[rng.nextInt(TAUNTS.length)];
                tauntTimer = 90;
                break;
            case CHECKPOINT:
                cpMsgTimer = 80;
                break;
            case NEXT_LEVEL:
                cpMsgTimer = 0;
                banner = 110;
                tauntTimer = 0;
                break;
            case RUN_FINISHED:
                go(Screen.LEADERBOARD, 0);       // skor otomatis disimpan atas nama pemain
                openBoard(PlayerService.get().displayName());
                break;
            default:
                break;
        }
    }

    /** Satu langkah game (dipanggil thread game loop). Satu kunci dengan input dan gambar. */
    public synchronized void tick() {
        tick++;
        if (hintTimer > 0) hintTimer--;
        if (noticeTimer > 0) noticeTimer--;
        if (saveMsgTimer > 0) saveMsgTimer--;
        if (loadingPlayer && playerReady) {
            loadingPlayer = false;
            playerReady = false;
            if (screen == Screen.NAME) go(Screen.SELECT, Math.min(Progress.completed(), Level.count() - 1));
        }
        if (screen == Screen.PLAYING) {
            if (!session.isWon()) update();
            if (flash > 0) flash--;
            if (banner > 0) banner--;
            if (tauntTimer > 0) tauntTimer--;
            if (cpMsgTimer > 0) cpMsgTimer--;
        }
        repaint();
    }

    private void update() {
        GameSession.Event ev = session.step(left, right, jump);
        if (session.jumped()) Audio.jump();
        handle(ev);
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

        paintAdminIcon(g);

        if (noticeTimer > 0) {
            g.setFont(new Font("SansSerif", Font.BOLD, 14));
            g.setColor(new Color(30, 130, 60));
            drawCentered(g, notice, 372);
        }
    }

    /** Tanah, duri, dan karakter yang lompat-lompat di menu. */
    private void paintDecor(Graphics2D g) {
        for (int x = 0; x < W; x += Level.TILE) {
            Renderer.drawWallTile(g, x, H - 64);
            Renderer.drawWallTile(g, x, H - 32);
        }
        int[] spikes = {224, 512};
        for (int sx : spikes) Renderer.drawSpike(g, sx, H - 64 - Level.TILE, 1.0, false);

        double px = (tick * 2.4) % (W + 100) - 50;
        double yoff = 0;
        for (int sx : spikes) {
            double d = px - (sx - 46);
            if (d >= 0 && d <= 92) yoff = -50 * Math.sin(Math.PI * d / 92);
        }
        Player dp = new Player();
        dp.x = px;
        dp.y = H - 64 - Player.H + yoff;
        Renderer.drawPlayer(g, dp);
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
        boolean unlocked = Progress.isUnlocked(i);
        boolean done = Progress.isCompleted(i);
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
        drawCenteredIn(g, unlocked ? Level.TITLES[i] : "Terkunci", r, r.y + r.height - 14);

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
        int sec = ms / 1000;
        return (sec / 60) + ":" + (sec % 60 < 10 ? "0" : "") + (sec % 60);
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

        drawButton(g, nameButton(), "LANJUT", sel != 1, false);
        drawButton(g, backButton(), "KEMBALI", sel == 1, false);
        if (loadingPlayer) {
            g.setFont(new Font("SansSerif", Font.BOLD, 14));
            g.setColor(new Color(100, 106, 132));
            drawCentered(g, "Memuat data pemain...", 350);
        }
    }

    private void paintBoard(Graphics2D g) {
        g.setColor(BG);
        g.fillRect(0, 0, W, H);
        g.setFont(new Font("SansSerif", Font.BOLD, 34));
        g.setColor(NAVY);
        drawCentered(g, "PERINGKAT", 62);

        List<ScoreEntry> rows = lbRows;
        String status = lbStatus;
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
                if (e.getId() == lbMyId) {
                    g.setColor(new Color(215, 240, 222));
                    g.fillRoundRect(bx + 8, ry - 16, bw - 16, 22, 8, 8);
                }
                g.setFont(new Font("SansSerif", i < 3 ? Font.BOLD : Font.PLAIN, 14));
                g.setColor(i == 0 ? new Color(190, 140, 20) : INK);
                g.drawString(String.valueOf(i + 1), xRank, ry);
                g.setColor(INK);
                g.drawString(shorten(g, e.getName(), xL0 - xName - 14), xName, ry);
                g.setFont(new Font("SansSerif", Font.PLAIN, 13));
                for (int k = 0; k < n; k++) {
                    int d = e.getPerLevel()[k];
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
        if (saveMsgTimer > 0) {
            g.setFont(new Font("SansSerif", Font.BOLD, 16));
            g.setColor(new Color(150, 255, 170));
            drawCentered(g, saveMsg, 140);
        }
    }

    private void paintGame(Graphics2D g) {
        g.setColor(BG);
        g.fillRect(0, 0, W, H);

        Renderer.drawLevel(g, session.level());
        Renderer.drawPlayer(g, session.player());

        // HUD di baris atap (tembok gelap, jadi teks putih)
        g.setFont(new Font("SansSerif", Font.BOLD, 14));
        g.setColor(Color.WHITE);
        g.drawString("LEVEL " + (session.levelIndex() + 1) + "/" + Level.count()
                + "  -  " + Level.TITLES[session.levelIndex()], 14, 21);
        String deathText = "Mati: " + Run.totalDeaths();
        g.drawString(deathText, W - 14 - g.getFontMetrics().stringWidth(deathText), 21);

        if (!session.isWon()) {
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

        if (session.player().invert || session.player().gravity < 0) {
            g.setFont(new Font("SansSerif", Font.BOLD, 13));
            String s = (session.player().invert ? "KONTROL TERBALIK  " : "") + (session.player().gravity < 0 ? "GRAVITASI TERBALIK" : "");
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
            drawCentered(g, (session.levelIndex() + 1) + ". " + Level.TITLES[session.levelIndex()], 90);
        }

        if (flash > 0) {
            g.setColor(new Color(255, 0, 0, flash * 10));
            g.fillRect(0, 0, W, H);
        }

        if (session.isWon()) {
            g.setColor(new Color(0, 0, 0, 170));
            g.fillRect(0, 0, W, H);
            g.setColor(Color.WHITE);
            g.setFont(new Font("SansSerif", Font.BOLD, 40));
            drawCentered(g, "KAMU TAMAT!", H / 2 - 20);
            g.setFont(new Font("SansSerif", Font.PLAIN, 20));
            drawCentered(g, "Total mati: " + Run.totalDeaths(), H / 2 + 20);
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
            case LEADERBOARD:
                if (k == KeyEvent.VK_ESCAPE || k == KeyEvent.VK_ENTER || k == KeyEvent.VK_SPACE) go(Screen.MENU, 2);
                break;
            case NAME: nameKey(k); break;
            case CONFIRM: confirmKey(k); break;
            default: break;
        }
    }

    private void gameKey(int k) {
        switch (k) {
            case KeyEvent.VK_LEFT: case KeyEvent.VK_A: left = true; break;
            case KeyEvent.VK_RIGHT: case KeyEvent.VK_D: right = true; break;
            case KeyEvent.VK_UP: case KeyEvent.VK_W: case KeyEvent.VK_SPACE: jump = true; break;
            case KeyEvent.VK_R: if (!session.isWon()) respawn(); break;      // dari titik simpan
            case KeyEvent.VK_T: if (!session.isWon()) loadLevel(session.levelIndex()); break;    // dari awal level
            case KeyEvent.VK_ESCAPE: case KeyEvent.VK_P:
                if (session.isWon()) { session.clearWon(); go(Screen.MENU, 0); }
                else go(Screen.PAUSE, 0);
                break;
            case KeyEvent.VK_ENTER:
                if (session.isWon()) { session.clearWon(); go(Screen.MENU, 0); }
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
            case KeyEvent.VK_ESCAPE: cancelNameLoad(); go(Screen.MENU, 0); break;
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
            case KeyEvent.VK_LEFT: case KeyEvent.VK_A: left = false; break;
            case KeyEvent.VK_RIGHT: case KeyEvent.VK_D: right = false; break;
            case KeyEvent.VK_UP: case KeyEvent.VK_W: case KeyEvent.VK_SPACE: jump = false; break;
            default: break;
        }
    }

    @Override
    public void keyTyped(KeyEvent e) {
        if (screen != Screen.NAME) return;
        char c = e.getKeyChar();
        if (c >= 32 && c <= 126 && nameBuf.length() < NAME_MAX) nameBuf += c;
    }
}
