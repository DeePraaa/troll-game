package onemore.controller;

// Atribusi AI: dibantu Claude (Anthropic) untuk menyusun lapisan controller (syarat 7).
/** Kejadian yang terjadi dalam satu frame permainan. View memakainya untuk bunyi dan animasi. */
public enum GameEvent {
    /** Pemain melompat dari tanah. */
    JUMPED,
    /** Pemain mati dan sudah dimunculkan lagi di titik simpan. */
    DIED,
    /** Pemain menyentuh bendera titik simpan yang baru. */
    CHECKPOINT,
    /** Level selesai dan level berikutnya sudah dimuat. */
    LEVEL_COMPLETE,
    /** Seluruh level selesai dalam satu run; hasilnya ada di {@link GameEngine#takeFinishedRun()}. */
    RUN_COMPLETE,
    /** Level terakhir selesai tetapi run belum lengkap (ada level lain yang belum ditamatkan di run ini). */
    GAME_WON
}
