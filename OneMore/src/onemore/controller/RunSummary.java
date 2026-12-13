package onemore.controller;

// Atribusi AI: dibantu Claude (Anthropic) untuk menyusun lapisan controller (syarat 7).
/** Hasil satu run penuh: total mati, total waktu, dan mati per level. Tidak bisa diubah. */
public final class RunSummary {
    private final int deaths;
    private final int timeMs;
    private final int[] perLevel;

    public RunSummary(int deaths, int timeMs, int[] perLevel) {
        this.deaths = deaths;
        this.timeMs = timeMs;
        this.perLevel = perLevel.clone();
    }

    public int getDeaths() { return deaths; }

    public int getTimeMs() { return timeMs; }

    public int[] getPerLevel() { return perLevel.clone(); }
}
