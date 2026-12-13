package onemore.exception;

// Atribusi AI: dibantu Claude (Anthropic) untuk membuat hierarki eksepsi buatan sendiri dengan pesan ramah pengguna (syarat 4).
/** Gagal bicara dengan MySQL (server mati, tabel belum ada, atau query ditolak). */
public class DatabaseException extends GameException {
    private static final long serialVersionUID = 1L;

    public DatabaseException(String message) {
        super(message);
    }

    public DatabaseException(String message, Throwable cause) {
        super(message, cause);
    }
}
