package onemore.model;

import java.awt.Rectangle;
import java.awt.geom.Rectangle2D;

// Atribusi AI: dibantu Claude (Anthropic) untuk memisahkan logika dari kode gambar: file ini dipecah dari Trap.java asli, draw() dipindah ke view/TrapPainters (syarat 7, syarat khusus game).
/**
 * Kelas dasar semua jebakan / objek spesial.
 * Mau tambah jebakan baru? Bikin kelas turunan baru di file ini,
 * lalu daftarkan hurufnya di Level.java (method parse).
 */
public abstract class Trap implements Cloneable {
    public static final int T = Level.TILE;
    protected final int x, y;   // posisi awal pojok kiri atas tile (piksel)
    protected Level level;      // level tempat jebakan ini berada

    Trap(int col, int row) {
        this.x = col * T;
        this.y = row * T;
    }

    void preUpdate(Player p) { }          // dipanggil SEBELUM pemain bergerak (dipakai papan bergerak)
    void update(Player p) { }             // dipanggil SESUDAH pemain bergerak
    boolean isSolid() { return false; }   // bisa diinjak / menghalangi
    boolean isDeadly() { return false; }  // membunuh pemain kalau kena
    boolean isExit() { return false; }    // pintu keluar asli
    abstract Rectangle getBounds();

    /** Salinan jebakan (dipakai bot penguji level). */
    Trap copy() {
        try {
            return (Trap) clone();
        } catch (CloneNotSupportedException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Hook: dipanggil Level saat level dimulai dari titik simpan 'stage'. Bawaan: tidak melakukan apa-apa. */
    void onStageStart(int stage) { }

    /** Hook: true kalau jebakan ini adalah pintu kabur yang sudah pernah kabur. */
    boolean hasTriggeredDoor() { return false; }

    /** Hook: nomor titik simpan (1-9) kalau objek ini bendera checkpoint, selain itu 0. */
    int checkpointStage() { return 0; }

    public int getX() { return x; }

    public int getY() { return y; }

    public Level getLevel() { return level; }
}
