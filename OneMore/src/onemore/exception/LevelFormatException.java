package onemore.exception;

// Atribusi AI: dibantu Claude (Anthropic) untuk membuat hierarki eksepsi buatan sendiri dengan pesan ramah pengguna (syarat 4).
/** Peta level tidak sah: ukuran salah, karakter tak dikenal, atau tidak ada titik awal/pintu keluar. */
public class LevelFormatException extends GameException {
    private static final long serialVersionUID = 1L;

    public LevelFormatException(String message) {
        super(message);
    }
}
