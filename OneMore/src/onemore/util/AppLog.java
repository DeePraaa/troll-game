package onemore.util;

import java.util.logging.Level;
import java.util.logging.Logger;

// Atribusi AI: dibantu Claude (Anthropic) untuk membuat utilitas log dan ekspor CSV (syarat 4, 5).
/** Pencatat log sederhana. Dipakai supaya setiap eksepsi yang "ditelan" tetap meninggalkan jejak. */
public final class AppLog {
    private static final Logger LOG = Logger.getLogger("onemore");

    private AppLog() { }

    public static void info(String message, Throwable cause) {
        LOG.log(Level.INFO, message, cause);
    }

    public static void warn(String message, Throwable cause) {
        LOG.log(Level.WARNING, message, cause);
    }

    public static void error(String message, Throwable cause) {
        LOG.log(Level.SEVERE, message, cause);
    }
}
