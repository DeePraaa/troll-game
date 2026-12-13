package onemore.exception;

/** Kesalahan database: MySQL mati, driver hilang, tabel belum dibuat, query gagal. */
public class DatabaseException extends OneMoreException {
    private static final long serialVersionUID = 1L;

    public DatabaseException(String message) {
        super(message);
    }

    public DatabaseException(String message, Throwable cause) {
        super(message, cause);
    }
}
