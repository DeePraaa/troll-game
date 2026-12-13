package onemore.exception;

/** Kesalahan file: gagal membaca/menulis data pemain, ekspor atau impor CSV. */
public class StorageException extends OneMoreException {
    private static final long serialVersionUID = 1L;

    public StorageException(String message) {
        super(message);
    }

    public StorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
