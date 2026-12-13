package onemore.dao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import onemore.exception.DatabaseException;

// Atribusi AI: dibantu Claude (Anthropic) untuk menyusun pola DAO dengan PreparedStatement dan penerjemahan SQLException ke pesan ramah (syarat 5).
/**
 * Pembuka koneksi JDBC ke MySQL / MariaDB (XAMPP memakai MariaDB).
 *
 * <p>Pengaturan bawaan cocok dengan XAMPP. Untuk mengganti tanpa mengubah kode, jalankan dengan
 * {@code java -Donemore.db.host=... -Donemore.db.port=... -Donemore.db.name=...
 * -Donemore.db.user=... -Donemore.db.password=... -jar OneMore.jar}.</p>
 */
public final class DbConnection {
    private static final String[] DRIVERS = {
        "com.mysql.cj.jdbc.Driver", "com.mysql.jdbc.Driver", "org.mariadb.jdbc.Driver"
    };

    private DbConnection() { }

    static String host() { return System.getProperty("onemore.db.host", "127.0.0.1"); }

    static String port() { return System.getProperty("onemore.db.port", "3306"); }

    static String name() { return System.getProperty("onemore.db.name", "onemore_db"); }

    static String url() {
        return "jdbc:mysql://" + host() + ":" + port() + "/" + name()
                + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
                + "&connectTimeout=3000&socketTimeout=5000";
    }

    /** Buka koneksi baru. Pemanggil wajib menutupnya (try-with-resources). */
    public static Connection open() throws DatabaseException {
        loadDriver();
        try {
            return DriverManager.getConnection(url(),
                    System.getProperty("onemore.db.user", "root"),
                    System.getProperty("onemore.db.password", ""));
        } catch (SQLException e) {
            throw translate(e, "menghubungi database");
        }
    }

    private static void loadDriver() throws DatabaseException {
        for (String cls : DRIVERS) {
            try {
                Class.forName(cls);
                return;
            } catch (ClassNotFoundException e) {
                continue;     // coba driver berikutnya
            }
        }
        throw new DatabaseException("Driver MySQL tidak ditemukan. Taruh mysql-connector-j.jar di folder lib/.");
    }

    /** Ubah SQLException teknis menjadi pesan yang bisa dipahami pemain awam. */
    static DatabaseException translate(SQLException e, String doing) {
        String msg = String.valueOf(e.getMessage()).toLowerCase();
        String state = e.getSQLState() == null ? "" : e.getSQLState();
        if (msg.contains("unknown database")) {
            return new DatabaseException("Database '" + name() + "' belum ada. Jalankan onemore.sql dulu.", e);
        }
        if (e.getErrorCode() == 1146 || state.equals("42S02")) {
            return new DatabaseException("Tabel belum ada. Jalankan onemore.sql dulu.", e);
        }
        if (e.getErrorCode() == 1062) {
            return new DatabaseException("Data itu sudah ada (nama tidak boleh kembar).", e);
        }
        if (state.startsWith("08") || msg.contains("communications link") || msg.contains("connection refused")
                || msg.contains("could not connect") || msg.contains("access denied")) {
            return new DatabaseException("Tidak bisa terhubung ke MySQL. Pastikan MySQL di XAMPP sudah menyala.", e);
        }
        return new DatabaseException("Gagal " + doing + ".", e);
    }
}
