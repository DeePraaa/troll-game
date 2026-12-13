package onemore.exception;

/** Pemain yang dicari (untuk diubah atau dihapus) tidak ada. */
public class PlayerNotFoundException extends OneMoreException {
    private static final long serialVersionUID = 1L;

    public PlayerNotFoundException(String name) {
        super("Pemain '" + name + "' tidak ditemukan");
    }
}
