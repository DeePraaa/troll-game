package onemore.model;

import java.awt.geom.Rectangle2D;

/**
 * Kelas dasar abstrak semua objek di dunia game (Player dan Trap).
 * Murni model: tidak ada kode gambar di sini.
 * [AI-assisted: kerangka kelas ini dibantu Claude]
 */
public abstract class GameObject {
    /** Kotak tabrakan objek saat ini. */
    public abstract Rectangle2D getBounds();

    /** Apakah kotak tabrakan objek ini beririsan dengan objek lain? */
    public boolean collidesWith(GameObject other) {
        return getBounds().intersects(other.getBounds());
    }
}
