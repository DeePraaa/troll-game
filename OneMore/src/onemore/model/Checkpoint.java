package onemore.model;

import java.awt.Rectangle;

/**
 * Titik simpan (bendera). Huruf: angka 1-9 = nomor urut titik simpan di level itu.
 * Angka 5-9 dipakai SETELAH pintu kabur (hanya aktif kalau pintunya sudah kabur).
 * Setelah mati, pemain muncul lagi di titik simpan terakhir, bukan dari awal level.
 */
public class Checkpoint extends Trap {
    public final int stage;

    public Checkpoint(int c, int r, int stage) {
        super(c, r);
        this.stage = stage;
    }

    public Rectangle getBounds() { return new Rectangle(x + 8, y + 2, T - 16, T - 2); }

    public void update(Player p) {
        if (stage > level.reachedStage && p.getRect().intersects(getBounds())
                && (stage < 5 || level.doorTriggered())) {
            level.reachedStage = stage;
        }
    }


}
