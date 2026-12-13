package onemore.controller;

/**
 * Game loop di thread sendiri (bukan Swing Timer).
 * Memakai langkah waktu tetap 60 kali per detik (akumulator System.nanoTime),
 * dan bisa dihentikan dengan aman lewat stop(): flag volatile + interrupt + join.
 * [AI-assisted: pola fixed-timestep ini dibantu Claude]
 */
public final class GameLoop implements Runnable {
    public static final long STEP_NANOS = 1_000_000_000L / 60;

    private final Runnable tick;
    private volatile boolean running;
    private Thread thread;

    public GameLoop(Runnable tick) { this.tick = tick; }

    public synchronized void start() {
        if (running) return;
        running = true;
        thread = new Thread(this, "game-loop");
        thread.setDaemon(true);
        thread.start();
    }

    /** Hentikan loop dan tunggu thread selesai (maks 1 detik). Aman dipanggil berkali-kali. */
    public void stop() {
        Thread t;
        synchronized (this) {
            running = false;
            t = thread;
            thread = null;
        }
        if (t != null && t != Thread.currentThread()) {
            t.interrupt();
            try {
                t.join(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    public boolean isRunning() { return running; }

    @Override
    public void run() {
        long last = System.nanoTime();
        long acc = 0;
        while (running) {
            long now = System.nanoTime();
            acc += now - last;
            last = now;
            if (acc > 10 * STEP_NANOS) acc = 10 * STEP_NANOS;   // jangan mengejar ketinggalan terlalu lama
            while (acc >= STEP_NANOS && running) {
                try {
                    tick.run();
                } catch (RuntimeException e) {
                    e.printStackTrace();                         // satu tick error jangan mematikan game
                }
                acc -= STEP_NANOS;
            }
            try {
                Thread.sleep(2);
            } catch (InterruptedException e) {
                break;                                           // stop() memanggil interrupt
            }
        }
    }
}
