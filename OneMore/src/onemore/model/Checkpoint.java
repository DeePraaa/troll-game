package onemore.model;

import java.awt.Rectangle;
import java.awt.geom.Rectangle2D;

// Atribusi AI: dibantu Claude (Anthropic) untuk memisahkan logika dari kode gambar: file ini dipecah dari Trap.java asli, draw() dipindah ke view/TrapPainters (syarat 7, syarat khusus game).
/**
 * Titik simpan (bendera). Huruf: angka 1-9 = nomor urut titik simpan di level itu.
 * Angka 5-9 dipakai SETELAH pintu kabur (hanya aktif kalau pintunya sudah kabur).
 * Setelah mati, pemain muncul lagi di titik simpan terakhir, bukan dari awal level.
 */
public class Checkpoint extends Trap {
    final int stage;

    Checkpoint(int c, int r, int stage) {
        super(c, r);
        this.stage = stage;
    }

    Rectangle getBounds() { return new Rectangle(x + 8, y + 2, T - 16, T - 2); }

    void update(Player p) {
        if (stage > level.reachedStage && p.getRect().intersects(getBounds())
                && (stage < 5 || level.doorTriggered())) {
            level.reachedStage = stage;
        }
    }
    int checkpointStage() { return stage; }

    /** Bendera sudah aktif kalau titik simpan ini dipakai level atau sudah disentuh. */
    public boolean isActive() { return Math.max(level.activeStage, level.reachedStage) >= stage; }
}
