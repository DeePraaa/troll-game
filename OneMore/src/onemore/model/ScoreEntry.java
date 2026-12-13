package onemore.model;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * Satu baris leaderboard: satu run penuh (level 1 sampai 10 tamat).
 * Peringkat: mati paling sedikit dulu, kalau sama yang paling cepat.
 */
public class ScoreEntry implements Exportable {
    /** Urutan peringkat: mati sedikit, lalu waktu cepat, lalu id kecil (yang lebih dulu). */
    public static final Comparator<ScoreEntry> RANKING =
            Comparator.comparingInt(ScoreEntry::getDeaths)
                      .thenComparingInt(ScoreEntry::getTimeMs)
                      .thenComparingInt(ScoreEntry::getId);

    private final int id;
    private final String name;
    private final int deaths;
    private final int timeMs;
    private final int[] perLevel = new int[Level.count()];   // mati di level 1..10

    public ScoreEntry(int id, String name, int deaths, int timeMs) {
        this.id = id;
        this.name = name;
        this.deaths = deaths;
        this.timeMs = timeMs;
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public int getDeaths() { return deaths; }
    public int getTimeMs() { return timeMs; }

    /** Salinan jumlah mati per level. */
    public int[] getPerLevel() { return perLevel.clone(); }

    /** Isi jumlah mati level ke-{@code levelNo} (mulai dari 1); nomor di luar batas diabaikan. */
    public void setLevelDeaths(int levelNo, int count) {
        if (levelNo >= 1 && levelNo <= perLevel.length) perLevel[levelNo - 1] = count;
    }

    @Override
    public List<String> csvHeader() {
        return Arrays.asList("id", "name", "deaths", "time_ms");
    }

    @Override
    public List<String> toCsvFields() {
        List<String> f = new ArrayList<>();
        f.add(String.valueOf(id));
        f.add(name);
        f.add(String.valueOf(deaths));
        f.add(String.valueOf(timeMs));
        return f;
    }
}
