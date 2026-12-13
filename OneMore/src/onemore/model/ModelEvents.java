package onemore.model;

// DESIGN PATTERN: Observer. Alasan (3 kalimat):
// Run dan Progress harus memicu penyimpanan setiap kali data berubah, tetapi model tidak boleh mengenal database atau file.
// Dengan satu pendengar yang didaftarkan dari luar, arah ketergantungan tetap view -> controller -> model.
// Model jadi bisa dipakai dan diuji sendirian.
// Dua kemungkinan nyata yang membuatnya perlu:
//   (1) Simpan otomatis ke file dan MySQL tiap pemain mati atau menyelesaikan level (PlayerService.changed).
//   (2) Pendengar tambahan nanti, misalnya statistik atau notifikasi, tanpa mengubah Run dan Progress.
/**
 * Pengamat perubahan data model (pola Observer sederhana).
 * Progress dan Run memanggil {@link #fireChanged()} tiap data berubah;
 * lapisan controller mendaftarkan pendengar yang menyimpan data pemain.
 * Dengan begini model tidak perlu mengenal database atau file.
 */
public final class ModelEvents {
    private static volatile Runnable listener;

    private ModelEvents() { }

    /** Daftarkan pendengar perubahan (null = lepas). */
    public static void setListener(Runnable l) { listener = l; }

    /** Beri tahu pendengar bahwa data pemain berubah. */
    public static void fireChanged() {
        Runnable l = listener;
        if (l != null) l.run();
    }
}
