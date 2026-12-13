package onemore;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import onemore.controller.GameSession;
import onemore.controller.GameSession.Event;
import onemore.model.Level;
import onemore.model.Progress;
import onemore.model.Run;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Menguji alur permainan tanpa layar (logika dipisah dari kode gambar). */
class GameSessionTest {
    @BeforeEach
    void reset() {
        Progress.set(0);
        Run.set(null, null, 0);
    }

    @Test
    void mati_tercatatDanPemainMunculLagi() {
        GameSession s = new GameSession();
        assertEquals(Event.DIED, s.die());
        assertEquals(1, Run.totalDeaths());
        assertEquals(0, s.levelIndex());
    }

    @Test
    void selesaiLevel_membukaLevelBerikutnyaDanPindah() {
        GameSession s = new GameSession();
        assertEquals(Event.NEXT_LEVEL, s.completeLevel());
        assertEquals(1, s.levelIndex());
        assertEquals(1, Progress.completed());
        assertTrue(Progress.isUnlocked(1));
    }

    @Test
    void batas_levelTerakhir_runLengkapMasukLeaderboardDanDikosongkan() {
        GameSession s = new GameSession();
        for (int i = 0; i < Level.count() - 1; i++) s.completeLevel();
        s.die();
        s.die();
        assertEquals(Event.RUN_FINISHED, s.completeLevel());
        assertEquals(2, s.finishDeaths());
        assertEquals(0, Run.totalDeaths(), "run baru mulai dari nol");
    }

    @Test
    void batas_levelTerakhirTanpaRunLengkap_menang() {
        GameSession s = new GameSession();
        s.load(Level.count() - 1);
        assertEquals(Event.GAME_WON, s.completeLevel());
        assertTrue(s.isWon());
        s.clearWon();
        assertFalse(s.isWon());
    }

    @Test
    void matiDiLevelYangSudahSelesaiTidakMenambahCatatan() {
        GameSession s = new GameSession();
        s.completeLevel();            // level 1 selesai, pindah ke level 2
        s.load(0);
        s.die();
        assertEquals(0, Run.totalDeaths());
    }

    @Test
    void langkahDiAwalLevelTidakMembuatKejadian() {
        GameSession s = new GameSession();
        assertEquals(Event.NONE, s.step(false, false, false));
    }
}
