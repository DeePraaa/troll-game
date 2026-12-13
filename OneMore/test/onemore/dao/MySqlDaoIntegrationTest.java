package onemore.dao;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.util.List;
import onemore.exception.DatabaseException;
import onemore.model.PlayerProfile;
import onemore.model.ScoreEntry;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

// Atribusi AI: dibantu Claude (Anthropic) untuk membuat kasus uji JUnit (syarat 8).
/**
 * Uji integrasi ke MySQL sungguhan (onemore_db dari onemore.sql).
 * Dilewati otomatis kalau MySQL tidak menyala, jadi aman dijalankan di komputer mana pun.
 */
class MySqlDaoIntegrationTest {
    private static boolean available;

    @BeforeAll
    static void cekDatabase() {
        try {
            DbConnection.open().close();
            available = true;
        } catch (DatabaseException | java.sql.SQLException e) {
            available = false;
        }
    }

    @Test
    void siklusCrudProfil() throws Exception {
        assumeTrue(available, "MySQL tidak menyala, uji dilewati");
        MySqlProfileDao dao = new MySqlProfileDao();
        String nama = "uji" + (System.nanoTime() % 100000);
        PlayerProfile p = dao.create(nama);
        try {
            assertTrue(dao.findByName(nama).isPresent());
            dao.rename(p.getId(), nama + "x");
            assertTrue(dao.findByName(nama + "x").isPresent());
            assertTrue(dao.findAll().stream().anyMatch(q -> q.getId() == p.getId()));
        } finally {
            dao.delete(p.getId());
        }
        assertFalse(dao.findByName(nama + "x").isPresent());
    }

    @Test
    void namaKembarDitolakDenganPesanRamah() throws Exception {
        assumeTrue(available, "MySQL tidak menyala, uji dilewati");
        MySqlProfileDao dao = new MySqlProfileDao();
        PlayerProfile p = dao.create("kembar" + (System.nanoTime() % 100000));
        try {
            DatabaseException e = assertThrows(DatabaseException.class, () -> dao.create(p.getName()));
            assertTrue(e.getMessage().contains("sudah ada"));
        } finally {
            dao.delete(p.getId());
        }
    }

    @Test
    void simpanSkorLaluBacaDanHapusProfilMenghapusSkor() throws Exception {
        assumeTrue(available, "MySQL tidak menyala, uji dilewati");
        MySqlProfileDao profiles = new MySqlProfileDao();
        MySqlScoreDao scores = new MySqlScoreDao();
        PlayerProfile p = profiles.create("skor" + (System.nanoTime() % 100000));
        int[] per = {1, 2, 3, 4, 5, 6, 7, 8, 9, 10};
        int id = scores.saveRun(p.getId(), 0, 1, per);       // 0 mati: pasti masuk top
        List<ScoreEntry> top = scores.findTop(50);
        ScoreEntry mine = top.stream().filter(e -> e.getId() == id).findFirst().orElse(null);
        assertNotNull(mine);
        assertEquals(p.getName(), mine.getPlayerName());
        assertEquals(7, mine.getLevelDeaths(7));
        profiles.delete(p.getId());                           // ON DELETE CASCADE
        assertTrue(scores.findTop(50).stream().noneMatch(e -> e.getId() == id));
    }

    @Test
    void hapusProfilYangTidakAdaMelaporkanDenganJelas() throws Exception {
        assumeTrue(available, "MySQL tidak menyala, uji dilewati");
        DatabaseException e = assertThrows(DatabaseException.class, () -> new MySqlProfileDao().delete(-1));
        assertEquals("Profil itu sudah tidak ada.", e.getMessage());
    }
}
