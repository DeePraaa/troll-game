package onemore;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.nio.file.Files;
import java.util.List;
import onemore.controller.PlayerService;
import onemore.dao.FilePlayerDao;
import onemore.exception.PlayerNotFoundException;
import onemore.exception.ValidationException;
import onemore.model.PlayerProfile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PlayerServiceTest {
    private InMemoryPlayerDao db;
    private InMemoryPlayerDao file;
    private PlayerService service;

    @BeforeEach
    void setUp() {
        db = new InMemoryPlayerDao();
        file = new InMemoryPlayerDao();
        service = new PlayerService(db, file);
    }

    @Test
    void tambahPemain_tersimpanDiDatabaseDanFile() throws Exception {
        service.create("Ana");
        assertTrue(db.data.containsKey("ana"));
        assertTrue(file.data.containsKey("ana"));
    }

    @Test
    void gagal_namaSamaHurufBedaDitolak() throws Exception {
        service.create("Ana");
        assertThrows(ValidationException.class, () -> service.create("ANA"));
        assertEquals(1, service.listPlayers().size());
    }

    @Test
    void gagal_namaKosongDitolakDanProgramTetapJalan() throws Exception {
        assertThrows(ValidationException.class, () -> service.create(""));
        service.create("Budi");                     // sesudah input salah, input benar tetap bisa
        assertEquals(1, service.listPlayers().size());
    }

    @Test
    void ubahNama_dataPindah() throws Exception {
        service.create("Ana");
        service.rename("Ana", "Anita");
        List<PlayerProfile> all = service.listPlayers();
        assertEquals(1, all.size());
        assertEquals("Anita", all.get(0).getName());
    }

    @Test
    void gagal_ubahNamaKeNamaOrangLain() throws Exception {
        service.create("Ana");
        service.create("Budi");
        assertThrows(ValidationException.class, () -> service.rename("Ana", "budi"));
    }

    @Test
    void hapus_lalu_hapusLagiMelempar_PlayerNotFound() throws Exception {
        service.create("Ana");
        service.delete("ana");
        assertEquals(0, service.listPlayers().size());
        assertThrows(PlayerNotFoundException.class, () -> service.delete("Ana"));
    }

    @Test
    void databaseMati_daftarTetapAdaDariFile_danAdaPeringatan() throws Exception {
        service.create("Ana");
        db.down = true;
        List<PlayerProfile> all = service.listPlayers();
        assertEquals(1, all.size());
        assertFalse(service.lastWarning().isEmpty());
    }

    @Test
    void databaseMati_tambahPemainTetapBerhasilKeFile() throws Exception {
        db.down = true;
        service.create("Budi");
        assertTrue(file.data.containsKey("budi"));
    }

    @Test
    void versiDenganRevLebihBesarMenang() throws Exception {
        PlayerProfile lama = new PlayerProfile("Ana");
        lama.setGameData(1, null, null, 0);
        lama.setRev(1);
        PlayerProfile baru = new PlayerProfile("Ana");
        baru.setGameData(5, null, null, 0);
        baru.setRev(9);
        db.save(lama);
        file.save(baru);
        assertEquals(5, service.listPlayers().get(0).getCompleted());
    }

    @Test
    void ekspor_lalu_impor_kePemainBaru() throws Exception {
        service.create("Ana");
        service.create("Budi");
        File f = Files.createTempFile("onemore", ".csv").toFile();
        f.deleteOnExit();
        assertEquals(2, service.exportCsv(f));

        PlayerService lain = new PlayerService(new InMemoryPlayerDao(), new InMemoryPlayerDao());
        assertEquals(2, lain.importCsv(f).valid.size());
        assertEquals(2, lain.listPlayers().size());
    }

    @Test
    void daoFile_simpanCari_ubahNama_hapus() throws Exception {
        File dir = Files.createTempDirectory("onemore-players").toFile();
        FilePlayerDao dao = new FilePlayerDao(dir);
        PlayerProfile p = new PlayerProfile("Depraa");
        p.setGameData(3, new int[] {1, 2, 3}, null, 99);
        dao.save(p);
        assertEquals(3, dao.find("depraa").get().getCompleted());      // huruf kecil = pemain yang sama
        dao.rename("Depraa", "Dede");
        assertFalse(dao.find("Depraa").isPresent());
        assertEquals(99, dao.find("Dede").get().getFrames());
        dao.delete("Dede");
        assertThrows(PlayerNotFoundException.class, () -> dao.delete("Dede"));
        for (File f : dir.listFiles()) f.delete();
        dir.delete();
    }
}
