package onemore.controller;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import onemore.exception.LevelFormatException;
import onemore.exception.SaveFileException;
import onemore.model.Level;
import onemore.model.Persistable;
import onemore.model.Player;
import onemore.model.Progress;
import onemore.model.RunRecord;

// Atribusi AI: dibantu Claude (Anthropic) untuk memindahkan logika permainan dari GamePanel agar bisa diuji JUnit (syarat 7, syarat khusus game).
/**
 * Pengendali jalannya permainan: level aktif, pemain, titik simpan, mati, dan pindah level.
 *
 * <p>Kelas ini tidak menggambar apa pun dan tidak mengenal Swing, jadi seluruh aturan permainan
 * (skor, tabrakan lewat {@link Level#step}, titik simpan) bisa diuji JUnit tanpa layar.
 * Kelas ini <b>tidak thread-safe</b>: pemanggil (GamePanel) wajib memakai satu kunci yang sama
 * untuk loop game dan penanganan tombol.</p>
 */
public class GameEngine {
    private final Player player = new Player();
    private final RunRecord run;
    private final Progress progress;
    private final List<Persistable> persistables = new ArrayList<>();

    private Level level;
    private int levelIndex = 0;
    private int cpStage = 0;          // titik simpan terakhir (0 = awal level)
    private int cpGravity = 1;        // gravitasi dan kontrol saat titik simpan disentuh
    private boolean cpInvert = false;
    private boolean won = false;
    private boolean left, right, jump;
    private RunSummary finishedRun;
    private String notice = "";

    public GameEngine(Progress progress, RunRecord run) {
        this.progress = progress;
        this.run = run;
        persistables.add(progress);
        persistables.add(run);
    }

    // ------------------------------------------------------------ berkas simpanan

    /** Muat progres dan catatan run dari berkas. Kalau ada yang rusak, pesannya tersedia lewat {@link #takeNotice()}. */
    public void loadSaved() {
        for (Persistable p : persistables) {
            try {
                p.load();
            } catch (SaveFileException e) {
                notice = e.getMessage();
            }
        }
    }

    /** Simpan semua yang bisa disimpan. Satu berkas gagal tidak menghentikan yang lain. */
    public void persistAll() {
        for (Persistable p : persistables) {
            try {
                p.save();
            } catch (SaveFileException e) {
                notice = e.getMessage();
            }
        }
    }

    /** Ambil pesan kesalahan terakhir (berkas simpanan) lalu kosongkan. String kosong kalau tidak ada. */
    public String takeNotice() {
        String n = notice;
        notice = "";
        return n;
    }

    // ------------------------------------------------------------ level

    /** Mulai level dari awal (titik simpan dihapus). Mengembalikan false kalau peta level rusak. */
    public boolean startLevel(int index) {
        cpStage = 0;
        cpGravity = 1;
        cpInvert = false;
        won = false;
        return respawn(index);
    }

    /** Muncul lagi di titik simpan terakhir tanpa dihitung mati (tombol R). */
    public boolean respawnAtCheckpoint() {
        return respawn(levelIndex);
    }

    private boolean respawn(int index) {
        try {
            level = Level.create(index, cpStage);
        } catch (LevelFormatException e) {
            notice = e.getMessage();
            return false;
        }
        levelIndex = index;
        level.spawn(player, cpStage, cpGravity, cpInvert);
        return true;
    }

    /**
     * Satu frame permainan. Mengembalikan kejadian yang terjadi pada frame ini
     * (kosong kalau tidak ada). Tidak melakukan apa-apa setelah pemain menamatkan permainan.
     */
    public Set<GameEvent> tick() {
        Set<GameEvent> events = EnumSet.noneOf(GameEvent.class);
        if (won || level == null) return events;

        run.addFrame(levelIndex);
        boolean wasGround = player.isOnGround();
        int result = level.step(player, left, right, jump);
        if (jump && wasGround && player.getGravity() * player.getVy() < 0) {
            events.add(GameEvent.JUMPED);
        }

        if (result == Level.DEAD) {
            die(events);
        } else if (result == Level.WON) {
            nextLevel(events);
        } else if (level.getReachedStage() > cpStage) {
            // menyentuh bendera baru: simpan posisi, gravitasi, dan arah kontrol
            cpStage = level.getReachedStage();
            cpGravity = player.getGravity();
            cpInvert = player.isInverted();
            events.add(GameEvent.CHECKPOINT);
        }
        return events;
    }

    private void die(Set<GameEvent> events) {
        run.addDeath(levelIndex);
        persistAll();
        respawn(levelIndex);          // respawn instan di titik simpan
        events.add(GameEvent.DIED);
    }

    private void nextLevel(Set<GameEvent> events) {
        progress.complete(levelIndex + 1);          // level berikutnya terbuka
        run.markDone(levelIndex);
        if (run.allDone()) {
            finishedRun = new RunSummary(run.totalDeaths(), run.totalMs(), run.perLevel());
            run.reset();                            // run berikutnya mulai dari nol
            persistAll();
            events.add(GameEvent.RUN_COMPLETE);
        } else if (levelIndex + 1 < Level.count()) {
            persistAll();
            if (startLevel(levelIndex + 1)) events.add(GameEvent.LEVEL_COMPLETE);
        } else {
            won = true;
            persistAll();
            events.add(GameEvent.GAME_WON);
        }
    }

    /** Ambil hasil run yang baru tamat (sekali saja), atau null kalau tidak ada. */
    public RunSummary takeFinishedRun() {
        RunSummary r = finishedRun;
        finishedRun = null;
        return r;
    }

    /** Kunci lagi semua level dan kosongkan catatan run. */
    public void resetProgress() {
        progress.reset();
        run.reset();
        persistAll();
    }

    // ------------------------------------------------------------ masukan

    public void setLeft(boolean v) { left = v; }

    public void setRight(boolean v) { right = v; }

    public void setJump(boolean v) { jump = v; }

    public void clearInput() { left = right = jump = false; }

    // ------------------------------------------------------------ keadaan (hanya baca)

    public Level getLevel() { return level; }

    public Player getPlayer() { return player; }

    public int getLevelIndex() { return levelIndex; }

    public int getCheckpointStage() { return cpStage; }

    public boolean isWon() { return won; }

    public void clearWon() { won = false; }

    public Progress getProgress() { return progress; }

    public RunRecord getRun() { return run; }

    /** Daftar objek yang disimpan ke berkas (hanya baca). */
    public List<Persistable> getPersistables() { return Collections.unmodifiableList(persistables); }
}
