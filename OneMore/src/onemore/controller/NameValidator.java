package onemore.controller;

import onemore.exception.ValidationException;

// [AI-assisted: aturan validasi nama dibuat dengan bantuan Claude (Anthropic); sudah saya baca dan pahami]
/** Aturan nama pemain. Dipisah supaya mudah diuji. */
public final class NameValidator {
    public static final int MAX_LENGTH = 16;

    private NameValidator() { }

    /**
     * Periksa nama dari form (ketat): tidak boleh kosong, maksimal {@value #MAX_LENGTH} karakter,
     * hanya huruf, angka, spasi, titik, garis bawah, atau strip.
     *
     * @param raw teks mentah dari kolom input
     * @return nama yang sudah dirapikan (spasi tepi dibuang)
     * @throws ValidationException kalau aturan dilanggar
     */
    public static String validate(String raw) throws ValidationException {
        String n = raw == null ? "" : raw.trim();
        if (n.isEmpty()) throw new ValidationException("Nama tidak boleh kosong");
        if (n.length() > MAX_LENGTH) {
            throw new ValidationException("Nama maksimal " + MAX_LENGTH + " karakter");
        }
        for (int i = 0; i < n.length(); i++) {
            char c = n.charAt(i);
            boolean ok = Character.isLetterOrDigit(c) || c == ' ' || c == '_' || c == '-' || c == '.';
            if (!ok) throw new ValidationException("Nama hanya boleh huruf, angka, spasi, titik, _ dan -");
        }
        return n;
    }

    /** Versi longgar untuk layar nama di game: kosong jadi "Pemain", kepanjangan dipotong. */
    public static String normalizeForGame(String raw) {
        String n = raw == null ? "" : raw.trim();
        if (n.length() > MAX_LENGTH) n = n.substring(0, MAX_LENGTH).trim();
        return n.isEmpty() ? "Pemain" : n;
    }
}
