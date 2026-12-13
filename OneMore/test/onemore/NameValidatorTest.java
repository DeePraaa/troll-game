package onemore;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import onemore.controller.NameValidator;
import onemore.exception.ValidationException;
import org.junit.jupiter.api.Test;

class NameValidatorTest {
    @Test
    void batasBawah_satuKarakterDiterima() throws Exception {
        assertEquals("A", NameValidator.validate("A"));
    }

    @Test
    void batasAtas_enamBelasKarakterDiterima() throws Exception {
        String n = "1234567890123456";
        assertEquals(16, n.length());
        assertEquals(n, NameValidator.validate(n));
    }

    @Test
    void batasAtas_tujuhBelasKarakterDitolak() {
        assertThrows(ValidationException.class, () -> NameValidator.validate("12345678901234567"));
    }

    @Test
    void gagal_namaKosongDitolak() {
        assertThrows(ValidationException.class, () -> NameValidator.validate("   "));
        assertThrows(ValidationException.class, () -> NameValidator.validate(null));
    }

    @Test
    void gagal_karakterTerlarangDitolak() {
        assertThrows(ValidationException.class, () -> NameValidator.validate("a;DROP TABLE"));
    }

    @Test
    void spasiTepiDibuang() throws Exception {
        assertEquals("Budi", NameValidator.validate("  Budi  "));
    }

    @Test
    void layarNamaGame_kosongJadiPemain_kepanjanganDipotong() {
        assertEquals("Pemain", NameValidator.normalizeForGame(""));
        assertEquals(16, NameValidator.normalizeForGame("12345678901234567890").length());
    }
}
