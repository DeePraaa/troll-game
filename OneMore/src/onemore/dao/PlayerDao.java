package onemore.dao;

import java.util.List;
import java.util.Optional;
import onemore.exception.OneMoreException;
import onemore.exception.PlayerNotFoundException;
import onemore.model.PlayerProfile;

// DESIGN PATTERN: DAO (Data Access Object). Alasan (3 kalimat):
// Semua SQL dan format file dikurung di kelas DAO sehingga controller dan view tidak pernah menyentuh JDBC.
// Pemakai cukup bergantung pada interface ini, jadi sumber data bisa diganti tanpa mengubah logika game.
// Itu membuat logika bisa diuji tanpa database sungguhan.
// Dua kemungkinan nyata yang membuatnya perlu:
//   (1) MySQL mati saat bermain: PlayerService otomatis memakai FilePlayerDao sebagai cadangan.
//   (2) Tes JUnit memakai DAO palsu di memori (InMemoryPlayerDao) sehingga tes cepat dan tidak butuh XAMPP.
/**
 * Akses data profil pemain. Dua implementasi: {@link MySqlPlayerDao} (utama)
 * dan {@link FilePlayerDao} (cadangan kalau database mati).
 * Nama dicocokkan tanpa membedakan huruf besar/kecil.
 */
public interface PlayerDao {
    /** Cari pemain berdasarkan nama. */
    Optional<PlayerProfile> find(String name) throws OneMoreException;

    /** Semua pemain, urut nama. */
    List<PlayerProfile> findAll() throws OneMoreException;

    /** Simpan: buat baru kalau belum ada, kalau sudah ada timpa. */
    void save(PlayerProfile profile) throws OneMoreException;

    /** Ganti nama pemain (data ikut pindah). */
    void rename(String oldName, String newName) throws OneMoreException, PlayerNotFoundException;

    /** Hapus pemain. */
    void delete(String name) throws OneMoreException, PlayerNotFoundException;
}
