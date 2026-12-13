package onemore.model;

import java.awt.Rectangle;
import java.awt.geom.Rectangle2D;

// Atribusi AI: dibantu Claude (Anthropic) untuk memisahkan logika dari kode gambar: file ini dipecah dari Trap.java asli, draw() dipindah ke view/TrapPainters (syarat 7, syarat khusus game).
/** Duri palsu: kelihatan berbahaya tapi tidak apa-apa. Huruf: d */
public class DecoySpike extends Spike {
    DecoySpike(int c, int r) { super(c, r, false); }
    boolean isDeadly() { return false; }
}
