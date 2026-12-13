package onemore.model;

import java.util.Comparator;

// Atribusi AI: dibantu Claude (Anthropic) untuk membuat model skor dengan Comparator (syarat 3).
/** Satu baris papan skor: satu run penuh (level 1 sampai tamat) milik satu profil. */
public class ScoreEntry {
    /** Peringkat resmi: mati paling sedikit dulu, kalau sama yang paling cepat, lalu yang lebih dulu masuk. */
    public static final Comparator<ScoreEntry> BY_RANK = Comparator
            .comparingInt(ScoreEntry::getDeaths)
            .thenComparingInt(ScoreEntry::getTimeMs)
            .thenComparingInt(ScoreEntry::getId);

    /** Waktu tercepat dulu. */
    public static final Comparator<ScoreEntry> BY_TIME = Comparator
            .comparingInt(ScoreEntry::getTimeMs)
            .thenComparing(BY_RANK);

    /** Urut abjad nama pemain, tanpa membedakan huruf besar/kecil. */
    public static final Comparator<ScoreEntry> BY_NAME = Comparator
            .comparing(ScoreEntry::getPlayerName, String.CASE_INSENSITIVE_ORDER)
            .thenComparing(BY_RANK);

    private final int id;
    private final String playerName;
    private final int deaths;
    private final int timeMs;
    private final int[] perLevel = new int[Level.count()];

    public ScoreEntry(int id, String playerName, int deaths, int timeMs) {
        this.id = id;
        this.playerName = playerName;
        this.deaths = deaths;
        this.timeMs = timeMs;
    }

    public int getId() { return id; }

    public String getPlayerName() { return playerName; }

    public int getDeaths() { return deaths; }

    public int getTimeMs() { return timeMs; }

    /** Jumlah mati di level nomor 'levelNo' (mulai dari 1). Nomor di luar jangkauan diabaikan. */
    public void setLevelDeaths(int levelNo, int value) {
        if (levelNo >= 1 && levelNo <= perLevel.length) perLevel[levelNo - 1] = value;
    }

    public int getLevelDeaths(int levelNo) {
        return (levelNo >= 1 && levelNo <= perLevel.length) ? perLevel[levelNo - 1] : 0;
    }

    public int[] getPerLevel() { return perLevel.clone(); }
}
