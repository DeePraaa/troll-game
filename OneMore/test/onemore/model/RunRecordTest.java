package onemore.model;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import onemore.exception.SaveFileException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

// Atribusi AI: dibantu Claude (Anthropic) untuk membuat kasus uji JUnit (syarat 8).
class RunRecordTest {

    @TempDir
    Path dir;

    @Test
    void levelSelesaiTidakMenambahCatatanLagi() {
        RunRecord r = new RunRecord(new File(dir.toFile(), "run.properties"));
        r.addDeath(0);
        r.addFrame(0);
        r.markDone(0);
        r.addDeath(0);
        r.addFrame(0);
        assertEquals(1, r.totalDeaths());
        assertEquals(1000 / RunRecord.FPS, r.totalMs());
    }

    @Test
    void simpanLalu_muatMengembalikanCatatan() throws Exception {
        File f = new File(dir.toFile(), "run.properties");
        RunRecord a = new RunRecord(f);
        a.addDeath(2);
        a.addDeath(2);
        a.markDone(1);
        a.save();
        RunRecord b = new RunRecord(f);
        b.load();
        assertEquals(2, b.totalDeaths());
        assertTrue(b.isDone(1));
        assertFalse(b.isDone(0));
    }

    @Test
    void berkasBelumAdaBukanKesalahan() throws Exception {
        RunRecord r = new RunRecord(new File(dir.toFile(), "tidak-ada.properties"));
        r.load();
        assertEquals(0, r.totalDeaths());
    }

    /** Keadaan gagal: berkas rusak melempar eksepsi berpesan jelas dan catatan kembali kosong. */
    @Test
    void berkasRusakMelemparSaveFileException() throws Exception {
        File f = new File(dir.toFile(), "rusak.properties");
        Files.writeString(f.toPath(), "deaths=abc,xyz\nframes=bukan-angka\n");
        RunRecord r = new RunRecord(f);
        SaveFileException e = assertThrows(SaveFileException.class, r::load);
        assertTrue(e.getMessage().contains("rusak"));
        assertEquals(0, r.totalDeaths());
    }

    @Test
    void progressTidakMelewatiJumlahLevel() {
        Progress p = new Progress(new File(dir.toFile(), "p.properties"));
        p.complete(Level.count() + 5);                // batas atas
        assertEquals(Level.count(), p.completed());
        assertTrue(p.isUnlocked(Level.count() - 1));
        p.reset();
        assertFalse(p.isUnlocked(1));
        assertTrue(p.isUnlocked(0));                  // level 1 selalu terbuka
    }
}
