package onemore.model;

/** Duri palsu: kelihatan berbahaya tapi tidak apa-apa. Huruf: d */
public class DecoySpike extends Spike {
    public DecoySpike(int c, int r) { super(c, r, false); }
    public boolean isDeadly() { return false; }
}
