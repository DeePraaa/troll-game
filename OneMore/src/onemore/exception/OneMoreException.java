package onemore.exception;

/**
 * Induk semua kesalahan aplikasi One More.
 * Pesannya selalu sudah siap ditampilkan ke pemain (bahasa Indonesia),
 * jadi lapisan tampilan cukup memakai {@link #getMessage()}.
 */
public class OneMoreException extends Exception {
    private static final long serialVersionUID = 1L;

    public OneMoreException(String message) {
        super(message);
    }

    public OneMoreException(String message, Throwable cause) {
        super(message, cause);
    }
}
