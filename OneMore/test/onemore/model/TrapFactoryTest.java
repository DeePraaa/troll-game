package onemore.model;

import static org.junit.jupiter.api.Assertions.*;

import onemore.exception.LevelFormatException;
import org.junit.jupiter.api.Test;

// Atribusi AI: dibantu Claude (Anthropic) untuk membuat kasus uji JUnit (syarat 8).
class TrapFactoryTest {

    @Test
    void hurufDuriMenghasilkanDuriMematikan() throws Exception {
        Trap t = TrapFactory.create('^', 3, 4, -1, -1);
        assertTrue(t.isDeadly());
        assertEquals(3 * Level.TILE, t.getX());
    }

    @Test
    void duriPalsuAmanTapiTetapSejenisDuri() throws Exception {
        Trap t = TrapFactory.create('d', 0, 0, -1, -1);
        assertFalse(t.isDeadly());
        assertTrue(t instanceof Spike);          // pewarisan: DecoySpike adalah Spike
    }

    @Test
    void pintuPalsuBukanPintuKeluar() throws Exception {
        assertTrue(TrapFactory.create('E', 0, 0, -1, -1).isExit());
        assertFalse(TrapFactory.create('X', 0, 0, -1, -1).isExit());
    }

    @Test
    void hurufTakDikenalDitolak() {
        assertFalse(TrapFactory.knows('?'));
        assertThrows(LevelFormatException.class, () -> TrapFactory.create('?', 0, 0, -1, -1));
    }

    @Test
    void jebakanBaruBisaDidaftarkanTanpaMengubahLevel() throws Exception {
        TrapFactory.register('~', (c, r, ac, ar) -> new DecoySpike(c, r));
        assertTrue(TrapFactory.knows('~'));
    }
}
