package onemore;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import onemore.model.Level;
import onemore.model.Player;
import onemore.model.Trap;
import org.junit.jupiter.api.Test;

class LevelTest {
    @Test
    void semuaLevelPunyaPintuKeluarAsliDanTempatAwal() {
        for (int i = 0; i < Level.count(); i++) {
            Level lv = new Level(i);
            boolean hasExit = false;
            for (Trap t : lv.traps) hasExit |= t.isExit();
            assertTrue(hasExit, "level " + (i + 1) + " harus punya pintu keluar");
            assertTrue(lv.spawnX > 0 && lv.spawnY > 0, "level " + (i + 1) + " harus punya posisi awal");
        }
    }

    @Test
    void pemainDiTempatAwalMasihHidup() {
        Level lv = new Level(0);
        Player p = new Player();
        lv.spawn(p, 0, 1, false);
        assertEquals(Level.ALIVE, lv.step(p, false, false, false));
    }

    @Test
    void batasLayar_jatuhJauhDiBawahLevelMati() {
        Level lv = new Level(0);
        Player p = new Player();
        lv.spawn(p, 0, 1, false);
        p.y = Level.ROWS * Level.TILE + 200;       // jauh di bawah batas (ROWS*TILE + 40)
        assertEquals(Level.DEAD, lv.step(p, false, false, false));
    }

    @Test
    void batasLayar_diAtasAtapTerlaluTinggiMati() {
        Level lv = new Level(0);
        Player p = new Player();
        lv.spawn(p, 0, 1, false);
        p.y = -300;
        p.vy = -5;
        assertEquals(Level.DEAD, lv.step(p, false, false, false));
    }

    @Test
    void menyentuhDuriMembunuh() {
        Level lv = new Level(0);
        Trap spike = null;
        for (Trap t : lv.traps) if (t.isDeadly() && t.getBounds().getHeight() > 0) { spike = t; break; }
        Player p = new Player();
        lv.spawn(p, 0, 1, false);
        p.x = spike.getBounds().getX();
        p.y = spike.getBounds().getY();
        assertEquals(Level.DEAD, lv.step(p, false, false, false));
    }

    @Test
    void salinanLevelTidakBerbagiJebakan() {
        Level a = new Level(1);
        Level b = a.copy();
        assertEquals(a.traps.size(), b.traps.size());
        assertFalse(a.traps.get(0) == b.traps.get(0));
    }
}
