package onemore.controller;

import onemore.util.AppLog;

// Atribusi AI: dibantu Claude (Anthropic) untuk membuat game loop thread terpisah, fixed timestep, aman dihentikan (syarat 6, syarat khusus game).
/**
 * Loop game di thread terpisah dengan langkah waktu tetap (fixed timestep).
 *
 * <p>Logika diperbarui tepat {@code fps} kali per detik walaupun gambar sesekali terlambat,
 * sehingga kecepatan permainan sama di komputer cepat maupun lambat. Loop aman dihentikan:
 * {@link #stop()} menurunkan penanda {@code running}, membangunkan thread yang sedang tidur,
 * lalu menunggunya selesai.</p>
 */
public final class GameLoop implements Runnable {
    private static final int MAX_CATCH_UP = 5;     // paling banyak 5 langkah susulan per putaran

    private final Runnable update;
    private final Runnable render;
    private final long periodNanos;
    private volatile boolean running = false;
    private Thread thread;

    /**
     * @param update dipanggil tepat 'fps' kali per detik (di thread loop)
     * @param render dipanggil sekali per putaran setelah update (biasanya repaint())
     */
    public GameLoop(Runnable update, Runnable render, int fps) {
        if (fps <= 0) throw new IllegalArgumentException("fps harus positif");
        this.update = update;
        this.render = render;
        this.periodNanos = 1_000_000_000L / fps;
    }

    public synchronized void start() {
        if (thread != null) return;
        running = true;
        thread = new Thread(this, "game-loop");
        thread.setDaemon(true);
        thread.start();
    }

    public boolean isRunning() { return running; }

    /** Hentikan loop dan tunggu threadnya selesai (maksimal 1 detik). Aman dipanggil berkali-kali. */
    public void stop() {
        Thread t;
        synchronized (this) {
            running = false;
            t = thread;
            thread = null;
        }
        if (t == null || t == Thread.currentThread()) return;
        t.interrupt();
        try {
            t.join(1000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @Override
    public void run() {
        long last = System.nanoTime();
        long accumulator = 0;
        while (running) {
            long now = System.nanoTime();
            accumulator += now - last;
            last = now;

            int steps = 0;
            while (accumulator >= periodNanos && steps < MAX_CATCH_UP) {
                safely(update);
                accumulator -= periodNanos;
                steps++;
            }
            if (steps == MAX_CATCH_UP) accumulator = 0;   // terlalu tertinggal: lupakan sisanya
            safely(render);

            long sleepNanos = periodNanos - accumulator - (System.nanoTime() - now);
            if (sleepNanos > 0) {
                try {
                    Thread.sleep(sleepNanos / 1_000_000L, (int) (sleepNanos % 1_000_000L));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;                                // dibangunkan oleh stop()
                }
            }
        }
    }

    /** Kesalahan di satu frame dicatat, tetapi tidak boleh mematikan loop. */
    private void safely(Runnable r) {
        try {
            r.run();
        } catch (RuntimeException e) {
            AppLog.error("Kesalahan pada satu frame permainan", e);
        }
    }
}
