package onemore.dao;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

// [AI-assisted: pembacaan konfigurasi dibuat dengan bantuan Claude (Anthropic); sudah saya baca dan pahami]
/**
 * Pengaturan koneksi MySQL. Bawaan = XAMPP (root tanpa sandi).
 * Untuk mengganti tanpa mengubah kode (dan tanpa menaruh sandi di repo), buat file
 * ~/.onemore/db.properties berisi: host, port, name, user, password.
 */
public final class DbConfig {
    public final String host;
    public final int port;
    public final String name;
    public final String user;
    public final String password;

    public DbConfig(String host, int port, String name, String user, String password) {
        this.host = host;
        this.port = port;
        this.name = name;
        this.user = user;
        this.password = password;
    }

    /** Bawaan XAMPP. */
    public static DbConfig defaults() {
        return new DbConfig("127.0.0.1", 3306, "onemore_db", "root", "");
    }

    /** Baca ~/.onemore/db.properties kalau ada; nilai yang hilang/rusak memakai bawaan. */
    public static DbConfig load() {
        DbConfig d = defaults();
        File f = new File(System.getProperty("user.home"), ".onemore/db.properties");
        if (!f.isFile()) return d;
        Properties p = new Properties();
        try (InputStream in = new FileInputStream(f)) {
            p.load(in);
        } catch (IOException e) {
            System.err.println("db.properties tidak terbaca, memakai bawaan: " + e.getMessage());
            return d;
        }
        int port = d.port;
        try {
            port = Integer.parseInt(p.getProperty("port", String.valueOf(d.port)).trim());
        } catch (NumberFormatException e) {
            System.err.println("port di db.properties bukan angka, memakai " + d.port);
        }
        return new DbConfig(p.getProperty("host", d.host).trim(), port,
                p.getProperty("name", d.name).trim(), p.getProperty("user", d.user).trim(),
                p.getProperty("password", d.password));
    }

    String jdbcUrl() {
        return "jdbc:mysql://" + host + ":" + port + "/" + name
                + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
                + "&connectTimeout=3000&socketTimeout=5000";
    }
}
