package onemore.controller;

import onemore.model.Level;
import onemore.model.Player;
import onemore.model.Progress;
import onemore.model.Run;

/**
 * Alur permainan satu sesi: level yang dimainkan, pemain, titik simpan, mati, dan pindah level.
 * Kelas ini tidak menggambar dan tidak memutar suara; ia hanya mengembalikan {@link Event}
 * dan lapisan view yang memutuskan apa yang ditampilkan/diputar.
 * [AI-assisted: pemisahan dari GamePanel dibantu Claude; logikanya dipindah tanpa mengubah aturan main]
 */
public class GameSession {
    /** Kejadian yang terjadi pada satu langkah permainan. */
    public enum Event { NONE, DIED, CHECKPOINT, NEXT_LEVEL, RUN_FINISHED, GAME_WON }

    private final Player player = new Player();
    private Level level;
    private int levelIndex = 0;
    private int cpStage = 0;           // titik simpan terakhir (0 = awal level)
    private int cpGravity = 1;         // gravitasi dan kontrol saat titik simpan disentuh
    private boolean cpInvert = false;
    private boolean won = false;
    private boolean jumped = false;    // langkah terakhir adalah lompatan?

    private int finishDeaths = 0;
    private int finishMs = 0;
    private int[] finishPer = new int[Level.count()];

    public GameSession() {
        load(0);
    }

    public Player player() { return player; }
    public Level level() { return level; }
    public int levelIndex() { return levelIndex; }
    public boolean isWon() { return won; }
    public void clearWon() { won = false; }
    /** Apakah langkah terakhir adalah lompatan dari tanah (untuk efek suara)? */
    public boolean jumped() { return jumped; }

    /** Hasil run yang baru tamat (valid setelah {@link Event#RUN_FINISHED}). */
    public int finishDeaths() { return finishDeaths; }
    public int finishMs() { return finishMs; }
    public int[] finishPerLevel() { return finishPer.clone(); }

    /** Mulai level dari awal (titik simpan dihapus). */
    public void load(int index) {
        cpStage = 0;
        cpGravity = 1;
        cpInvert = false;
        respawn(index);
    }

    /** Muncul lagi di titik simpan terakhir (atau awal level kalau belum ada). */
    public void respawn() {
        respawn(levelIndex);
    }

    private void respawn(int index) {
        levelIndex = index;
        level = new Level(index, cpStage);
        level.spawn(player, cpStage, cpGravity, cpInvert);
    }

    /**
     * Satu langkah permainan (satu frame).
     *
     * @return kejadian yang terjadi (mati, pindah level, dst.), atau NONE
     */
    public Event step(boolean left, boolean right, boolean jump) {
        Run.addFrame(levelIndex);
        boolean wasGround = player.onGround;
        int result = level.step(player, left, right, jump);
        jumped = jump && wasGround && player.vy * player.gravity < 0;
        if (result == Level.DEAD) return die();
        if (result == Level.WON) return completeLevel();
        if (level.reachedStage > cpStage) {
            // menyentuh bendera baru: simpan posisi, gravitasi, dan arah kontrol
            cpStage = level.reachedStage;
            cpGravity = player.gravity;
            cpInvert = player.invert;
            return Event.CHECKPOINT;
        }
        return Event.NONE;
    }

    /** Pemain mati: catat, lalu langsung muncul lagi di titik simpan. */
    public Event die() {
        Run.addDeath(levelIndex);
        respawn(levelIndex);
        return Event.DIED;
    }

    /** Level selesai: buka level berikutnya dan tentukan apa yang terjadi sesudahnya. */
    public Event completeLevel() {
        Progress.complete(levelIndex + 1);   // level berikutnya terbuka
        Run.markDone(levelIndex);
        if (Run.allDone()) {
            finishDeaths = Run.totalDeaths();
            finishMs = Run.totalMs();
            finishPer = Run.perLevel();
            Run.reset();                     // run berikutnya mulai dari nol
            return Event.RUN_FINISHED;
        }
        if (levelIndex + 1 < Level.count()) {
            load(levelIndex + 1);
            return Event.NEXT_LEVEL;
        }
        won = true;
        return Event.GAME_WON;
    }
}
