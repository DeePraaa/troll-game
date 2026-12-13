package onemore.dao;

import java.util.List;
import java.util.Optional;
import onemore.exception.DatabaseException;
import onemore.model.PlayerProfile;

// Atribusi AI: dibantu Claude (Anthropic) untuk menyusun pola DAO dengan PreparedStatement dan penerjemahan SQLException ke pesan ramah (syarat 5).
/** Akses data profil pemain (CRUD). Alasan interface sama dengan {@link ScoreDao}. */
public interface ProfileDao {

    PlayerProfile create(String name) throws DatabaseException;

    List<PlayerProfile> findAll() throws DatabaseException;

    Optional<PlayerProfile> findByName(String name) throws DatabaseException;

    void rename(int id, String newName) throws DatabaseException;

    /** Menghapus profil sekaligus semua skornya (ON DELETE CASCADE). */
    void delete(int id) throws DatabaseException;
}
