package onemore.dao;

import java.util.List;
import onemore.exception.OneMoreException;
import onemore.model.ScoreEntry;

/** Akses data leaderboard. */
public interface ScoreDao {
    /** Simpan satu run penuh; mengembalikan id baris baru. */
    int save(String name, int totalDeaths, int totalTimeMs, int[] levelDeaths) throws OneMoreException;

    /** Skor terbaik, sudah urut peringkat, maksimal {@code limit} baris. */
    List<ScoreEntry> findTop(int limit) throws OneMoreException;

    /** Hapus satu skor (dipakai layar admin). */
    void delete(int id) throws OneMoreException;
}
