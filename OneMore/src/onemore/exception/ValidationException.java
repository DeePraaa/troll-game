package onemore.exception;

/** Input pengguna tidak valid (nama kosong, terlalu panjang, karakter terlarang, baris CSV rusak). */
public class ValidationException extends OneMoreException {
    private static final long serialVersionUID = 1L;

    public ValidationException(String message) {
        super(message);
    }
}
