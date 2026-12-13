package onemore.model;

import onemore.exception.SaveFileException;

// Atribusi AI: dibantu Claude (Anthropic) untuk membuat interface Persistable untuk Progress dan RunRecord (syarat 1).
/**
 * Objek yang keadaannya disimpan ke berkas di folder pengguna supaya tetap ada setelah game ditutup.
 *
 * <p>Alasan interface ini ada: {@link Progress} (level yang sudah terbuka) dan {@link RunRecord}
 * (catatan mati dan waktu run berjalan) sama-sama harus disimpan dan dimuat, sehingga
 * GameEngine cukup memegang satu daftar {@code Persistable} dan menyimpan semuanya lewat
 * satu perulangan tanpa peduli jenisnya. Kelas lain (Player, Trap, Level) sengaja tidak
 * memakainya karena keadaannya tidak perlu bertahan antar sesi.</p>
 */
public interface Persistable {

    /** Tulis keadaan sekarang ke berkas. */
    void save() throws SaveFileException;

    /**
     * Baca keadaan dari berkas. Berkas yang belum ada bukan kesalahan (mulai dari kosong);
     * berkas yang rusak melempar {@link SaveFileException} dan keadaan dikembalikan ke kosong.
     */
    void load() throws SaveFileException;
}
