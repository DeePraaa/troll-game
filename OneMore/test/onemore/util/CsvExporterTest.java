package onemore.util;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import onemore.exception.SaveFileException;
import onemore.model.ScoreEntry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

// Atribusi AI: dibantu Claude (Anthropic) untuk membuat kasus uji JUnit (syarat 8).
class CsvExporterTest {
    @TempDir
    Path dir;

    @Test
    void menulisJudulDanSatuBarisPerSkor() throws Exception {
        Path f = dir.resolve("skor.csv");
        ScoreEntry e = new ScoreEntry(1, "Budi", 7, 125_000);
        e.setLevelDeaths(1, 3);
        CsvExporter.write(List.of(e), f);
        List<String> lines = Files.readAllLines(f);
        assertEquals(2, lines.size());
        assertTrue(lines.get(0).startsWith("peringkat,nama,total_mati"));
        assertTrue(lines.get(1).startsWith("1,Budi,7,125000,2:05,3,"));
    }

    @Test
    void waktuBatasMenitDanDetik() {
        assertEquals("0:00", CsvExporter.formatTime(0));
        assertEquals("0:59", CsvExporter.formatTime(59_999));
        assertEquals("1:00", CsvExporter.formatTime(60_000));
    }

    @Test
    void selDenganKomaDikutip() {
        assertEquals("\"a,b\"", CsvExporter.escape("a,b"));
        assertEquals("\"a\"\"b\"", CsvExporter.escape("a\"b"));
    }

    /** Keadaan gagal: folder tujuan tidak ada, aplikasi tidak berhenti, pesan jelas. */
    @Test
    void folderTidakAdaMelemparSaveFileException() {
        Path bad = dir.resolve("tidak/ada/skor.csv");
        SaveFileException e = assertThrows(SaveFileException.class, () -> CsvExporter.write(List.of(), bad));
        assertTrue(e.getMessage().contains("tidak bisa diekspor"));
    }
}
