package onemore.model;

import static org.junit.jupiter.api.Assertions.*;

import onemore.exception.InvalidInputException;
import org.junit.jupiter.api.Test;

// Atribusi AI: dibantu Claude (Anthropic) untuk membuat kasus uji JUnit (syarat 8).
class ProfileNameValidatorTest {

    @Test
    void namaSatuKarakterDiterima() throws Exception {          // batas bawah
        assertEquals("A", ProfileNameValidator.validate("A"));
    }

    @Test
    void namaPalingPanjangDiterimaDanSatuLebihDitolak() throws Exception {   // batas atas
        String max = "a".repeat(ProfileNameValidator.MAX_LENGTH);
        assertEquals(max, ProfileNameValidator.validate(max));
        assertThrows(InvalidInputException.class, () -> ProfileNameValidator.validate(max + "b"));
    }

    @Test
    void spasiUjungDibuang() throws Exception {
        assertEquals("Budi Santoso", ProfileNameValidator.validate("  Budi Santoso  "));
    }

    /** Keadaan gagal: nama kosong atau berisi karakter terlarang harus ditolak dengan pesan ramah. */
    @Test
    void namaKosongDanKarakterTerlarangDitolak() {
        InvalidInputException kosong = assertThrows(InvalidInputException.class, () -> ProfileNameValidator.validate("   "));
        assertEquals("Nama tidak boleh kosong.", kosong.getMessage());
        assertThrows(InvalidInputException.class, () -> ProfileNameValidator.validate("a'; DROP TABLE players;--"));
        assertThrows(InvalidInputException.class, () -> ProfileNameValidator.validate(null));
    }
}
