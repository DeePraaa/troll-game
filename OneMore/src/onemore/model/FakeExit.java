package onemore.model;

import java.awt.Rectangle;
import java.awt.geom.Rectangle2D;

// Atribusi AI: dibantu Claude (Anthropic) untuk memisahkan logika dari kode gambar: file ini dipecah dari Trap.java asli, draw() dipindah ke view/TrapPainters (syarat 7, syarat khusus game).
/** Pintu palsu: tampilannya sama persis, tapi mematikan. Huruf: X */
public class FakeExit extends ExitDoor {
    FakeExit(int c, int r) { super(c, r); }
    boolean isExit() { return false; }
    boolean isDeadly() { return true; }
}
