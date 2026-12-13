package onemore.controller;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.nio.file.Path;
import java.util.Set;
import onemore.model.Level;
import onemore.model.Progress;
import onemore.model.RunRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

// Atribusi AI: dibantu Claude (Anthropic) untuk membuat kasus uji JUnit (syarat 8).
class GameEngineTest {
    @TempDir
    Path dir;
    GameEngine engine;

    @BeforeEach
    void setUp() {
        engine = new GameEngine(new Progress(new File(dir.toFile(), "p")), new RunRecord(new File(dir.toFile(), "r")));
        assertTrue(engine.startLevel(0));
    }

    @Test
    void melompatMenghasilkanEventJumped() {
        for (int i = 0; i < 20; i++) engine.tick();           // mendarat dulu
        engine.setJump(true);
        Set<GameEvent> ev = engine.tick();
        assertTrue(ev.contains(GameEvent.JUMPED));
    }

    @Test
    void kenaDuriMenambahMatiDanRespawn() {
        engine.setRight(true);
        boolean died = false;
        for (int i = 0; i < 400 && !died; i++) died = engine.tick().contains(GameEvent.DIED);
        assertTrue(died, "level 1 punya duri di jalur; berjalan lurus pasti mati");
        assertEquals(1, engine.getRun().totalDeaths());
    }

    @Test
    void levelDiLuarJangkauanDitolakTanpaMelempar() {
        assertFalse(engine.startLevel(99));
        assertFalse(engine.takeNotice().isEmpty());
        assertEquals("", engine.takeNotice(), "pesan hanya diambil sekali");
    }

    @Test
    void catatanRunBaruLengkapSetelahSemuaLevelDitandaiSelesai() {
        RunRecord run = engine.getRun();
        run.addDeath(3);                                  // mati dicatat selama level belum selesai
        for (int i = 0; i < Level.count(); i++) run.markDone(i);
        assertTrue(run.allDone());
        assertEquals(1, run.totalDeaths());
    }

    @Test
    void resetProgressMengunciLagiLevel() {
        engine.getProgress().complete(5);
        engine.resetProgress();
        assertEquals(0, engine.getProgress().completed());
    }
}
