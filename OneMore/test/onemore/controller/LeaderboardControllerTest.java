package onemore.controller;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import onemore.controller.LeaderboardController.SortMode;
import onemore.model.ScoreEntry;
import org.junit.jupiter.api.Test;

// Atribusi AI: dibantu Claude (Anthropic) untuk membuat kasus uji JUnit (syarat 8).
class LeaderboardControllerTest {

    private static List<ScoreEntry> sample() {
        List<ScoreEntry> l = new ArrayList<>();
        l.add(new ScoreEntry(1, "Citra", 10, 90_000));
        l.add(new ScoreEntry(2, "andi", 4, 120_000));
        l.add(new ScoreEntry(3, "Budi", 4, 80_000));
        l.add(new ScoreEntry(4, "Andi", 20, 50_000));
        return l;
    }

    @Test
    void peringkatMatiTersedikitLaluTercepat() {
        List<ScoreEntry> r = LeaderboardController.arrange(sample(), SortMode.RANK, "");
        assertEquals(3, r.get(0).getId());          // Budi: 4 mati, 80 detik
        assertEquals(2, r.get(1).getId());          // andi: 4 mati, 120 detik
        assertEquals(4, r.get(3).getId());
    }

    @Test
    void urutWaktuDanNamaTanpaMembedakanHurufBesar() {
        assertEquals(4, LeaderboardController.arrange(sample(), SortMode.TIME, "").get(0).getId());
        List<ScoreEntry> byName = LeaderboardController.arrange(sample(), SortMode.NAME, "");
        assertEquals("andi", byName.get(0).getPlayerName());   // nama sama (beda huruf besar): yang matinya lebih sedikit dulu
        assertEquals("Andi", byName.get(1).getPlayerName());
        assertEquals("Budi", byName.get(2).getPlayerName());
    }

    @Test
    void saringanHanyaSatuPemain() {
        List<ScoreEntry> r = LeaderboardController.arrange(sample(), SortMode.RANK, "ANDI");
        assertEquals(2, r.size());
        assertTrue(r.stream().allMatch(e -> e.getPlayerName().equalsIgnoreCase("andi")));
    }

    @Test
    void daftarMasukanTidakDiubah() {
        List<ScoreEntry> in = sample();
        LeaderboardController.arrange(in, SortMode.TIME, "Budi");
        assertEquals(4, in.size());
        assertEquals(1, in.get(0).getId());
    }

    @Test
    void daftarKosongTidakMelempar() {
        assertTrue(LeaderboardController.arrange(new ArrayList<>(), SortMode.RANK, "x").isEmpty());
    }
}
