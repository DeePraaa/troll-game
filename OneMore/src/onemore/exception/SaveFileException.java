package onemore.exception;

// Atribusi AI: dibantu Claude (Anthropic) untuk membuat hierarki eksepsi buatan sendiri dengan pesan ramah pengguna (syarat 4).
/** Gagal membaca atau menulis berkas (simpan progres, ekspor CSV). */
public class SaveFileException extends GameException {
    private static final long serialVersionUID = 1L;

    public SaveFileException(String message, Throwable cause) {
        super(message, cause);
    }
}
