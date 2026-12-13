package onemore.model;

import onemore.exception.InvalidInputException;

// Atribusi AI: dibantu Claude (Anthropic) untuk membuat aturan validasi nama profil (syarat 4, 6).
/** Aturan nama profil pemain: 1 sampai {@value #MAX_LENGTH} karakter, hanya huruf, angka, spasi, _ dan -. */
public final class ProfileNameValidator {
    public static final int MAX_LENGTH = 16;

    private ProfileNameValidator() { }

    /** Mengembalikan nama yang sudah dirapikan (spasi ujung dibuang) atau melempar pesan yang mudah dipahami. */
    public static String validate(String raw) throws InvalidInputException {
        String name = raw == null ? "" : raw.trim();
        if (name.isEmpty()) {
            throw new InvalidInputException("Nama tidak boleh kosong.");
        }
        if (name.length() > MAX_LENGTH) {
            throw new InvalidInputException("Nama terlalu panjang. Maksimal " + MAX_LENGTH + " karakter.");
        }
        if (!name.matches("[\\p{L}\\p{N} _-]+")) {
            throw new InvalidInputException("Nama hanya boleh berisi huruf, angka, spasi, garis bawah, dan strip.");
        }
        return name;
    }
}
