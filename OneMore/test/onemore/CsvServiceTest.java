package onemore;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import onemore.controller.CsvService;
import onemore.exception.StorageException;
import onemore.exception.ValidationException;
import onemore.model.Level;
import onemore.model.PlayerProfile;
import org.junit.jupiter.api.Test;

class CsvServiceTest {
    private static List<String> header() {
        return new PlayerProfile("x").csvHeader();
    }

    private static List<List<String>> rows(String... lines) {
        List<List<String>> r = new ArrayList<>();
        r.add(header());
        for (String l : lines) r.add(Arrays.asList(l.split(",", -1)));
        return r;
    }

    @Test
    void tulisLaluBaca_hasilSama() throws Exception {
        File f = Files.createTempFile("onemore", ".csv").toFile();
        f.deleteOnExit();
        PlayerProfile p = new PlayerProfile("Budi Hebat");
        p.setGameData(4, new int[] {1, 2, 3, 4}, new boolean[] {true, true, true, true}, 1234);
        List<PlayerProfile> in = new ArrayList<>();
        in.add(p);
        CsvService.write(f, header(), in);

        CsvService.ImportResult res = CsvService.toProfiles(CsvService.read(f));
        assertEquals(1, res.valid.size());
        PlayerProfile q = res.valid.get(0);
        assertEquals("Budi Hebat", q.getName());
        assertEquals(4, q.getCompleted());
        assertEquals(10, q.totalDeaths());
        assertEquals(1234, q.getFrames());
    }

    @Test
    void namaBerisiKutipDitulisAmanTapiDitolakValidatorSaatImpor() throws Exception {
        File f = Files.createTempFile("onemore", ".csv").toFile();
        f.deleteOnExit();
        List<PlayerProfile> in = new ArrayList<>();
        in.add(new PlayerProfile("Bu\"di, x"));
        CsvService.write(f, header(), in);
        CsvService.ImportResult res = CsvService.toProfiles(CsvService.read(f));
        assertEquals(0, res.valid.size());
        assertEquals(1, res.errors.size());
    }

    @Test
    void impor_barisSahDiterima() throws Exception {
        CsvService.ImportResult r = CsvService.toProfiles(rows("Ana,3,1;2;3;0;0;0;0;0;0;0,1;1;1;0;0;0;0;0;0;0,500"));
        assertEquals(1, r.valid.size());
        assertEquals(3, r.valid.get(0).getCompleted());
        assertEquals(6, r.valid.get(0).totalDeaths());
    }

    @Test
    void batas_completedNolDanSepuluhDiterima_sebelasDitolak() throws Exception {
        String z = "0;0;0;0;0;0;0;0;0;0";
        assertEquals(1, CsvService.toProfiles(rows("A,0," + z + "," + z + ",0")).valid.size());
        assertEquals(1, CsvService.toProfiles(rows("B," + Level.count() + "," + z + "," + z + ",0")).valid.size());
        CsvService.ImportResult bad = CsvService.toProfiles(rows("C," + (Level.count() + 1) + "," + z + "," + z + ",0"));
        assertEquals(0, bad.valid.size());
        assertEquals(1, bad.errors.size());
    }

    @Test
    void gagal_headerSalahMelempasValidationException() {
        List<List<String>> r = new ArrayList<>();
        r.add(Arrays.asList("foo", "bar"));
        assertThrows(ValidationException.class, () -> CsvService.toProfiles(r));
    }

    @Test
    void gagal_fileKosongDanFileHilang() {
        assertThrows(ValidationException.class, () -> CsvService.toProfiles(new ArrayList<>()));
        assertThrows(StorageException.class, () -> CsvService.read(new File("/tidak/ada/file.csv")));
    }

    @Test
    void barisRusakTidakMenghentikanImpor() throws Exception {
        String z = "0;0;0;0;0;0;0;0;0;0";
        CsvService.ImportResult r = CsvService.toProfiles(rows(
                "Ana,1," + z + "," + z + ",0",
                "Rusak,abc," + z + "," + z + ",0",
                "kolomkurang,1",
                "Budi,2," + z + "," + z + ",0"));
        assertEquals(2, r.valid.size());
        assertEquals(2, r.errors.size());
        assertTrue(r.errors.get(0).startsWith("Baris 3"));
    }
}
