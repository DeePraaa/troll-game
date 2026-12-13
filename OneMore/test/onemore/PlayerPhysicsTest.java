package onemore;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;
import onemore.model.GameObject;
import onemore.model.Player;
import onemore.model.PlayerProfile;
import onemore.model.Trap;
import onemore.model.TrapFactory;
import org.junit.jupiter.api.Test;

class PlayerPhysicsTest {
    private static List<Rectangle> floorAt(int y) {
        List<Rectangle> l = new ArrayList<>();
        l.add(new Rectangle(0, y, 800, 32));
        return l;
    }

    @Test
    void jatuhBebas_kecepatanTidakMelebihiBatasMaksimum() {
        Player p = new Player();
        p.reset(100, 0);
        List<Rectangle> none = new ArrayList<>();
        for (int i = 0; i < 200; i++) p.update(false, false, false, none);
        assertEquals(Player.MAX_FALL, p.vy, 1e-9);
    }

    @Test
    void lompatHanyaBisaSaatDiTanah() {
        Player p = new Player();
        p.reset(100, 400 - Player.H);
        List<Rectangle> floor = floorAt(400);
        p.update(false, false, false, floor);
        assertTrue(p.onGround);
        p.update(false, false, true, floor);
        assertTrue(p.vy < 0, "harus melesat ke atas");
        assertFalse(p.onGround);
        double vy = p.vy;
        p.update(false, false, true, floor);          // di udara: lompat lagi tidak berpengaruh
        assertTrue(p.vy > vy, "di udara hanya gravitasi yang bekerja");
    }

    @Test
    void kontrolTerbalik_tombolKananMenggerakkanKekiri() {
        Player p = new Player();
        p.reset(300, 400 - Player.H);
        p.invert = true;
        double x0 = p.x;
        p.update(false, true, false, floorAt(400));
        assertTrue(p.x < x0);
    }

    @Test
    void pemainDanJebakanSamaSamaGameObject_polimorfisme() {
        List<GameObject> objs = new ArrayList<>();
        objs.add(new Player());
        objs.add(TrapFactory.create('^', 3, 3, -1, -1));
        for (GameObject o : objs) assertTrue(o.getBounds().getWidth() > 0);
    }

    @Test
    void fabrikJebakan_hurufDikenal_dan_hurufAsingNull() {
        Trap spike = TrapFactory.create('^', 2, 5, -1, -1);
        assertEquals("Spike", spike.getClass().getSimpleName());
        assertEquals("Checkpoint", TrapFactory.create('3', 0, 0, -1, -1).getClass().getSimpleName());
        assertEquals(null, TrapFactory.create('#', 0, 0, -1, -1));
        assertFalse(TrapFactory.knows('?'));
    }

    @Test
    void profil_dataDiluarBatasDirapikan() {
        PlayerProfile p = new PlayerProfile("Ana");
        p.setGameData(99, new int[] {-5, 3}, null, -10);
        assertEquals(PlayerProfile.N, p.getCompleted());
        assertEquals(0, p.getDeaths()[0]);
        assertEquals(3, p.getDeaths()[1]);
        assertEquals(0, p.getFrames());
    }

    @Test
    void profil_angkaRusakDianggapNol() {
        int[] a = PlayerProfile.parseInts("1,abc,3");
        assertEquals(1, a[0]);
        assertEquals(0, a[1]);
        assertEquals(3, a[2]);
    }
}
