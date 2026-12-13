package onemore;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import onemore.controller.ScoreService;
import onemore.model.ScoreEntry;
import org.junit.jupiter.api.Test;

class ScoreRankingTest {
    private static List<ScoreEntry> sample() {
        List<ScoreEntry> l = new ArrayList<>();
        l.add(new ScoreEntry(1, "Ana", 30, 500));
        l.add(new ScoreEntry(2, "Budi", 20, 900));
        l.add(new ScoreEntry(3, "Cici", 20, 700));   // mati sama dengan Budi, tapi lebih cepat
        l.add(new ScoreEntry(4, "ana", 25, 100));    // Ana lagi (huruf kecil)
        return l;
    }

    @Test
    void urutanPeringkat_matiSedikitDulu_laluWaktuCepat() {
        List<ScoreEntry> l = sample();
        l.sort(ScoreEntry.RANKING);
        assertEquals("Cici", l.get(0).getName());
        assertEquals("Budi", l.get(1).getName());
        assertEquals("ana", l.get(2).getName());
        assertEquals("Ana", l.get(3).getName());
    }

    @Test
    void saring_namaDenganHurufBesarKecilBebas() {
        assertEquals(2, ScoreService.filterByName(sample(), "ANA").size());
        assertEquals(4, ScoreService.filterByName(sample(), "").size());
    }

    @Test
    void terbaikPerPemain_namaSamaHanyaSatuYangTerbaik() {
        Map<String, ScoreEntry> best = ScoreService.bestPerPlayer(sample());
        assertEquals(3, best.size());
        assertEquals(25, best.get("ana").getDeaths());
    }

    @Test
    void nomorLevelDiLuarBatasDiabaikan() {
        ScoreEntry e = new ScoreEntry(1, "X", 0, 0);
        e.setLevelDeaths(0, 9);
        e.setLevelDeaths(11, 9);
        e.setLevelDeaths(1, 4);
        assertEquals(4, e.getPerLevel()[0]);
        assertEquals(0, e.getPerLevel()[9]);
    }
}
