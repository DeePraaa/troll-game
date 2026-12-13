package onemore.controller;

import static org.junit.jupiter.api.Assertions.*;

import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

// Atribusi AI: dibantu Claude (Anthropic) untuk membuat kasus uji JUnit (syarat 8).
class GameLoopTest {

    @Test
    void loopBerjalanDiThreadTerpisahDanBerhentiAman() throws Exception {
        AtomicInteger updates = new AtomicInteger();
        final String[] threadName = new String[1];
        GameLoop loop = new GameLoop(() -> {
            updates.incrementAndGet();
            threadName[0] = Thread.currentThread().getName();
        }, () -> { }, 60);
        loop.start();
        Thread.sleep(400);
        loop.stop();
        int after = updates.get();
        assertTrue(after >= 10 && after <= 40, "sekitar 24 langkah dalam 0,4 detik, tapi dapat " + after);
        assertEquals("game-loop", threadName[0]);
        Thread.sleep(150);
        assertEquals(after, updates.get(), "setelah stop() tidak ada langkah lagi");
        assertFalse(loop.isRunning());
    }

    @Test
    void stopDuaKaliTidakMelempar() {
        GameLoop loop = new GameLoop(() -> { }, () -> { }, 30);
        loop.start();
        loop.stop();
        assertDoesNotThrow(loop::stop);
    }

    @Test
    void kesalahanDiSatuFrameTidakMematikanLoop() throws Exception {
        AtomicInteger n = new AtomicInteger();
        GameLoop loop = new GameLoop(() -> {
            if (n.incrementAndGet() == 1) throw new IllegalStateException("uji");
        }, () -> { }, 60);
        loop.start();
        Thread.sleep(200);
        loop.stop();
        assertTrue(n.get() > 1);
    }

    @Test
    void fpsNolDitolak() {
        assertThrows(IllegalArgumentException.class, () -> new GameLoop(() -> { }, () -> { }, 0));
    }
}
