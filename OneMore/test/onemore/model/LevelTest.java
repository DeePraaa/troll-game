package onemore.model;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;
import onemore.exception.LevelFormatException;
import org.junit.jupiter.api.Test;

// Atribusi AI: dibantu Claude (Anthropic) untuk membuat kasus uji JUnit (syarat 8).
class LevelTest {

    private static String[] emptyRoom() {
        String[] m = new String[Level.ROWS];
        for (int r = 0; r < Level.ROWS; r++) {
            char[] row = new char[Level.COLS];
            Arrays.fill(row, '.');
            row[0] = '#';
            row[Level.COLS - 1] = '#';
            m[r] = new String(row);
        }
        m[Level.ROWS - 1] = "#".repeat(Level.COLS);
        m[Level.ROWS - 2] = "#.P" + ".".repeat(Level.COLS - 6) + "E.#";
        return m;
    }

    @Test
    void semuaLevelBawaanValid() throws Exception {
        for (int i = 0; i < Level.count(); i++) {
            Level lv = Level.create(i, 0);
            assertFalse(lv.getWalls().isEmpty(), "level " + (i + 1) + " harus punya tembok");
        }
    }

    @Test
    void hurufTakDikenalDitolakDenganPesanJelas() {
        String[] m = emptyRoom();
        m[3] = "#.....?" + m[3].substring(7);
        LevelFormatException e = assertThrows(LevelFormatException.class, () -> Level.fromMap(m, 0));
        assertTrue(e.getMessage().contains("'?'"));
    }

    @Test
    void petaTanpaTitikAwalDitolak() {
        String[] m = emptyRoom();
        m[Level.ROWS - 2] = m[Level.ROWS - 2].replace('P', '.');
        assertThrows(LevelFormatException.class, () -> Level.fromMap(m, 0));
    }

    @Test
    void jumlahBarisSalahDitolak() {
        assertThrows(LevelFormatException.class, () -> Level.fromMap(new String[]{"###"}, 0));
    }

    /** Batas: jatuh tepat 40 piksel di bawah layar masih hidup, lebih sedikit lagi mati. */
    @Test
    void batasJatuhKeluarLayar() throws Exception {
        Level lv = Level.fromMap(emptyRoom(), 0);
        Player p = new Player();
        p.reset(100, 0);
        p.y = Level.ROWS * Level.TILE + 40;
        p.vy = -1;                                // satu langkah gravitasi tidak melewati batas
        p.vx = 0;
        // letakkan pemain di ruang kosong supaya tidak menabrak tembok
        p.x = 3 * Level.TILE;
        p.y = Level.ROWS * Level.TILE + 40 - 0.6;
        assertEquals(Level.ALIVE, afterStep(lv, p, Level.ROWS * Level.TILE + 40));
        assertEquals(Level.DEAD, afterStep(lv, p, Level.ROWS * Level.TILE + 41));
    }

    private static int afterStep(Level lv, Player p, double yAfter) {
        // langsung menguji aturan "jatuh keluar layar" dari hasil step
        p.y = yAfter - 0.6;      // gravitasi menambah 0.6 sebelum cek
        p.vy = 0;
        p.onGround = false;
        return lv.step(p, false, false, false);
    }

    @Test
    void pemainMendaratDiLantaiDanBisaLompat() throws Exception {
        Level lv = Level.fromMap(emptyRoom(), 0);
        Player p = new Player();
        lv.spawn(p, 0, 1, false);
        for (int i = 0; i < 30; i++) lv.step(p, false, false, false);
        assertTrue(p.isOnGround());
        double y0 = p.getY();
        lv.step(p, false, false, true);
        assertTrue(p.getY() < y0, "setelah menekan lompat, pemain naik");
    }

    @Test
    void salinanLevelTidakBerbagiJebakan() throws Exception {
        Level a = Level.create(0, 0);
        Level b = a.copy();
        assertEquals(a.getTraps().size(), b.getTraps().size());
        assertNotSame(a.getTraps().get(0), b.getTraps().get(0));
    }
}
