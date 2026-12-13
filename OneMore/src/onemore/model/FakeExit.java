package onemore.model;

/** Pintu palsu: tampilannya sama persis, tapi mematikan. Huruf: X */
public class FakeExit extends ExitDoor {
    public FakeExit(int c, int r) { super(c, r); }
    public boolean isExit() { return false; }
    public boolean isDeadly() { return true; }
}

