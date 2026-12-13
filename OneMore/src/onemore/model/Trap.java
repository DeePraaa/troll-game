package onemore.model;

import java.awt.Rectangle;

/**
 * Kelas dasar semua jebakan / objek spesial.
 * Mau tambah jebakan baru? Bikin kelas turunan baru (satu file),
 * lalu daftarkan hurufnya di TrapFactory.
 */
public abstract class Trap extends GameObject implements Cloneable {
    public static final int T = Level.TILE;
    public final int x, y;   // posisi awal pojok kiri atas tile (piksel)
    public Level level;      // level tempat jebakan ini berada

    public Trap(int col, int row) {
        this.x = col * T;
        this.y = row * T;
    }

    /** Dipanggil saat level dimuat dari titik simpan tahap 'stage' (bawaan: tidak melakukan apa-apa). */
    public void onStageLoaded(int stage) { }
    /** Apakah objek ini sudah "beraksi" sehingga pintu dianggap terpicu? (bawaan: tidak) */
    public boolean isTriggered() { return false; }

    public void preUpdate(Player p) { }          // dipanggil SEBELUM pemain bergerak (dipakai papan bergerak)
    public void update(Player p) { }             // dipanggil SESUDAH pemain bergerak
    public boolean isSolid() { return false; }   // bisa diinjak / menghalangi
    public boolean isDeadly() { return false; }  // membunuh pemain kalau kena
    public boolean isExit() { return false; }    // pintu keluar asli
    public abstract Rectangle getBounds();

    /** Salinan jebakan (dipakai bot penguji level). */
    public Trap copy() {
        try {
            return (Trap) clone();
        } catch (CloneNotSupportedException e) {
            throw new IllegalStateException(e);
        }
    }
}

