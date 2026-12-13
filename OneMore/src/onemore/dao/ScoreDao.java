package onemore.dao;

import java.util.List;
import onemore.exception.DatabaseException;
import onemore.model.ScoreEntry;

// Atribusi AI: dibantu Claude (Anthropic) untuk menyusun pola DAO dengan PreparedStatement dan penerjemahan SQLException ke pesan ramah (syarat 5).
/**
 * Akses data papan skor.
 *
 * <p>Alasan interface: pengendali papan skor hanya bergantung pada kontrak ini, sehingga
 * pengujian JUnit dapat memakai penyimpanan palsu di memori tanpa MySQL, dan penyimpanan
 * bisa diganti tanpa mengubah controller.</p>
 */
public interface ScoreDao {

    /** Simpan satu run penuh milik profil 'profileId'. Mengembalikan id skor baru. */
    int saveRun(int profileId, int totalDeaths, int totalTimeMs, int[] levelDeaths) throws DatabaseException;

    /** Skor terbaik menurut {@link ScoreEntry#BY_RANK}, paling banyak 'limit' baris. */
    List<ScoreEntry> findTop(int limit) throws DatabaseException;
}
