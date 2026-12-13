package onemore.controller;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import javax.swing.SwingWorker;
import onemore.dao.ScoreDao;
import onemore.exception.GameException;
import onemore.model.PlayerProfile;
import onemore.model.ScoreEntry;
import onemore.util.CsvExporter;

// Atribusi AI: dibantu Claude (Anthropic) untuk membuat pengendali papan skor dengan SwingWorker, Comparator, dan ekspor CSV (syarat 3, 5, 6).
/**
 * Pengendali papan skor. Pekerjaan berat (MySQL dan berkas) dijalankan di {@link SwingWorker}
 * supaya game tidak macet; hasilnya diterapkan kembali di thread Swing (EDT).
 */
public class LeaderboardController {

    /** Cara mengurutkan papan skor. Masing-masing membawa {@link Comparator}-nya sendiri. */
    public enum SortMode {
        RANK("PERINGKAT", ScoreEntry.BY_RANK),
        TIME("WAKTU", ScoreEntry.BY_TIME),
        NAME("NAMA", ScoreEntry.BY_NAME);

        private final String label;
        private final Comparator<ScoreEntry> comparator;

        SortMode(String label, Comparator<ScoreEntry> comparator) {
            this.label = label;
            this.comparator = comparator;
        }

        public String label() { return label; }

        public Comparator<ScoreEntry> comparator() { return comparator; }

        public SortMode next() {
            SortMode[] all = values();
            return all[(ordinal() + 1) % all.length];
        }
    }

    /** Hasil satu pekerjaan latar belakang. */
    static final class Outcome {
        final List<ScoreEntry> rows;
        final int myId;
        final String status;

        Outcome(List<ScoreEntry> rows, int myId, String status) {
            this.rows = rows;
            this.myId = myId;
            this.status = status;
        }
    }

    public static final int TOP = 10;

    private final ScoreDao scoreDao;
    private final ProfileService profiles;

    private volatile List<ScoreEntry> allRows = null;     // null = belum/sedang dimuat
    private volatile List<ScoreEntry> visible = null;
    private volatile String status = "";
    private volatile int myId = -1;
    private volatile int token = 0;
    private volatile SortMode sortMode = SortMode.RANK;
    private volatile String onlyPlayer = "";               // kosong = semua pemain

    public LeaderboardController(ScoreDao scoreDao, ProfileService profiles) {
        this.scoreDao = scoreDao;
        this.profiles = profiles;
    }

    // ------------------------------------------------------------ keadaan untuk view

    public List<ScoreEntry> getVisibleRows() { return visible; }

    public String getStatus() { return status; }

    public int getMyId() { return myId; }

    public SortMode getSortMode() { return sortMode; }

    public String getOnlyPlayer() { return onlyPlayer; }

    // ------------------------------------------------------------ urut dan saring

    /**
     * Saring baris milik 'onlyPlayer' (kosong = semua) lalu urutkan dengan 'mode'.
     * Fungsi murni: tidak mengubah daftar masukan.
     */
    public static List<ScoreEntry> arrange(List<ScoreEntry> rows, SortMode mode, String onlyPlayer) {
        List<ScoreEntry> out = new ArrayList<>();
        for (ScoreEntry e : rows) {
            if (onlyPlayer == null || onlyPlayer.isEmpty() || e.getPlayerName().equalsIgnoreCase(onlyPlayer)) {
                out.add(e);
            }
        }
        out.sort(mode.comparator());
        return out;
    }

    private void refreshVisible() {
        List<ScoreEntry> rows = allRows;
        visible = rows == null ? null : Collections.unmodifiableList(arrange(rows, sortMode, onlyPlayer));
    }

    public void cycleSort() {
        sortMode = sortMode.next();
        refreshVisible();
    }

    /** Saring papan ke satu pemain; null atau kosong mematikan saringan. */
    public void setOnlyPlayer(String name) {
        onlyPlayer = name == null ? "" : name;
        refreshVisible();
    }

    // ------------------------------------------------------------ pekerjaan latar belakang

    /** Muat papan skor. {@code onChange} dipanggil di EDT setelah hasil masuk (untuk repaint). */
    public void load(Runnable onChange) {
        start("Memuat...", null, null, onChange);
    }

    /** Simpan run yang baru tamat atas nama 'playerName', lalu muat papan skor. */
    public void saveAndLoad(String playerName, RunSummary run, Runnable onChange) {
        start("Menyimpan skor...", playerName, run, onChange);
    }

    private void start(String busyText, final String playerName, final RunSummary run, final Runnable onChange) {
        final int myToken = ++token;
        allRows = null;
        visible = null;
        myId = -1;
        status = busyText;

        new SwingWorker<Outcome, Void>() {
            @Override
            protected Outcome doInBackground() {
                return fetch(playerName, run);
            }

            @Override
            protected void done() {
                if (myToken != token) return;          // layar sudah dibuka ulang: abaikan hasil lama
                try {
                    Outcome o = get();
                    allRows = o.rows;
                    myId = o.myId;
                    status = o.status;
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    status = "Pemuatan dibatalkan.";
                } catch (java.util.concurrent.ExecutionException e) {
                    status = "Papan skor gagal dimuat.";
                }
                refreshVisible();
                if (onChange != null) onChange.run();
            }
        }.execute();
    }

    /** Pekerjaan sebenarnya (sinkron). Dipisah dari SwingWorker supaya bisa diuji. */
    Outcome fetch(String playerName, RunSummary run) {
        int id = -1;
        String err = "";
        if (playerName != null && run != null) {
            try {
                PlayerProfile p = profiles.findOrCreate(playerName);
                id = scoreDao.saveRun(p.getId(), run.getDeaths(), run.getTimeMs(), run.getPerLevel());
            } catch (GameException e) {
                err = "Tidak tersimpan: " + e.getMessage();
            }
        }
        List<ScoreEntry> rows = null;
        String st = err;
        try {
            rows = scoreDao.findTop(TOP);
            if (rows.isEmpty() && err.isEmpty()) st = "Belum ada skor. Jadilah yang pertama!";
        } catch (GameException e) {
            if (err.isEmpty()) st = e.getMessage();
        }
        return new Outcome(rows, id, st);
    }

    /** Ekspor baris yang sedang tampil ke 'file' (CSV). Hasilnya jadi {@link #getStatus()}. */
    public void exportVisible(final Path file, final Runnable onChange) {
        final List<ScoreEntry> rows = visible;
        if (rows == null || rows.isEmpty()) {
            status = "Belum ada skor untuk diekspor.";
            if (onChange != null) onChange.run();
            return;
        }
        final String before = status;
        status = "Mengekspor...";
        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() {
                try {
                    CsvExporter.write(rows, file);
                    return "Tersimpan: " + file;
                } catch (GameException e) {
                    return e.getMessage();
                }
            }

            @Override
            protected void done() {
                try {
                    status = get();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    status = before;
                } catch (java.util.concurrent.ExecutionException e) {
                    status = "Ekspor gagal.";
                }
                if (onChange != null) onChange.run();
            }
        }.execute();
    }
}
