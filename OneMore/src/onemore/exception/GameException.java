package onemore.exception;

// Atribusi AI: dibantu Claude (Anthropic) untuk membuat hierarki eksepsi buatan sendiri dengan pesan ramah pengguna (syarat 4).
/**
 * Induk semua eksepsi buatan sendiri di game One More.
 *
 * <p>Pesan ({@link #getMessage()}) selalu ditulis dalam bahasa sehari-hari supaya
 * bisa langsung ditampilkan ke pemain tanpa perlu diterjemahkan lagi.
 * Turunannya: {@link InvalidInputException}, {@link DatabaseException},
 * {@link SaveFileException}, dan {@link LevelFormatException}.</p>
 */
public class GameException extends Exception {
    private static final long serialVersionUID = 1L;

    public GameException(String message) {
        super(message);
    }

    public GameException(String message, Throwable cause) {
        super(message, cause);
    }
}
