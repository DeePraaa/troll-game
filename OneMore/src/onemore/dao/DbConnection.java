package onemore.dao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import onemore.exception.DatabaseException;

// [AI-assisted: penanganan error koneksi dibuat dengan bantuan Claude (Anthropic); sudah saya baca dan pahami]
/** Membuka koneksi JDBC dan mengubah kegagalan teknis menjadi pesan yang ramah. */
public class DbConnection {
    private final DbConfig config;

    public DbConnection(DbConfig config) {
        this.config = config;
    }

    public Connection open() throws DatabaseException {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new DatabaseException("Driver MySQL JDBC tidak ditemukan (pakai JAR lengkap atau tambahkan Connector/J)", e);
        }
        try {
            return DriverManager.getConnection(config.jdbcUrl(), config.user, config.password);
        } catch (SQLException e) {
            String m = String.valueOf(e.getMessage()).toLowerCase();
            if (m.contains("unknown database")) {
                throw new DatabaseException("Database '" + config.name + "' tidak ditemukan (jalankan onemore.sql dulu)", e);
            }
            throw new DatabaseException("Tidak bisa terhubung ke MySQL (MySQL di XAMPP sudah menyala?)", e);
        }
    }
}
