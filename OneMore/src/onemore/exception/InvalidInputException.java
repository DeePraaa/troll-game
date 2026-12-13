package onemore.exception;

// Atribusi AI: dibantu Claude (Anthropic) untuk membuat hierarki eksepsi buatan sendiri dengan pesan ramah pengguna (syarat 4).
/** Masukan pemain tidak sah, misalnya nama profil kosong atau memakai karakter terlarang. */
public class InvalidInputException extends GameException {
    private static final long serialVersionUID = 1L;

    public InvalidInputException(String message) {
        super(message);
    }
}
