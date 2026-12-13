package onemore.controller;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import onemore.dao.ScoreDao;
import onemore.exception.OneMoreException;
import onemore.model.ScoreEntry;

// [AI-assisted: logika leaderboard (Comparator/stream) dibuat dengan bantuan Claude (Anthropic); sudah saya baca dan pahami]
/** Logika leaderboard: simpan run, ambil peringkat, saring dan kelompokkan. */
public class ScoreService {
    private final ScoreDao dao;

    public ScoreService(ScoreDao dao) {
        this.dao = dao;
    }

    /** Simpan satu run penuh dan kembalikan id barisnya. */
    public int saveRun(String name, int deaths, int timeMs, int[] perLevel) throws OneMoreException {
        return dao.save(name, deaths, timeMs, perLevel);
    }

    /** Peringkat teratas; diurutkan ulang di sini dengan {@link ScoreEntry#RANKING} supaya urutan pasti. */
    public List<ScoreEntry> top(int limit) throws OneMoreException {
        List<ScoreEntry> rows = new ArrayList<>(dao.findTop(limit));
        rows.sort(ScoreEntry.RANKING);
        return rows;
    }

    public void delete(int id) throws OneMoreException {
        dao.delete(id);
    }

    /** Saring baris yang namanya mengandung {@code text} (huruf besar/kecil diabaikan). */
    public static List<ScoreEntry> filterByName(List<ScoreEntry> rows, String text) {
        String q = text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
        return rows.stream()
                .filter(e -> e.getName().toLowerCase(Locale.ROOT).contains(q))
                .collect(Collectors.toList());
    }

    /** Skor terbaik tiap pemain (kunci = nama huruf kecil), urutan peringkat dipertahankan. */
    public static Map<String, ScoreEntry> bestPerPlayer(List<ScoreEntry> rows) {
        List<ScoreEntry> sorted = new ArrayList<>(rows);
        sorted.sort(ScoreEntry.RANKING);
        Map<String, ScoreEntry> best = new LinkedHashMap<>();
        for (ScoreEntry e : sorted) best.putIfAbsent(e.getName().toLowerCase(Locale.ROOT), e);
        return best;
    }
}
