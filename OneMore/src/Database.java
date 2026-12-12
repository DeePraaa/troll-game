import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Koneksi ke MySQL (XAMPP) dan query leaderboard.
 *
 * Syarat: MySQL menyala, database "onemore_db" sudah dibuat dengan file onemore.sql,
 * dan library "MySQL JDBC Driver" (Connector/J) ada di classpath proyek.
 * Kalau salah satunya tidak ada, game tetap jalan: hanya leaderboard yang tidak bisa dipakai.
 *
 * Ganti HOST / PORT / DB_NAME / USER / PASSWORD di bawah kalau pengaturan XAMPP kamu beda.
 */
final class Database {
    static final String HOST = "127.0.0.1";
    static final int PORT = 3306;
    static final String DB_NAME = "onemore_db";
    static final String USER = "root";
    static final String PASSWORD = "";          // XAMPP bawaan: kosong

    private static final String URL = "jdbc:mysql://" + HOST + ":" + PORT + "/" + DB_NAME
            + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
            + "&connectTimeout=3000&socketTimeout=5000";

    private Database() { }

    /** Kesalahan dengan pesan yang sudah siap ditampilkan ke pemain. */
    private static final class UserMsg extends SQLException {
        UserMsg(String m) { super(m); }
    }

    /** Satu baris leaderboard. */
    static final class Entry {
        final int id;
        final String name;
        final int deaths;
        final int timeMs;
        final int[] perLevel;       // mati di level 1..10

        Entry(int id, String name, int deaths, int timeMs) {
            this.id = id;
            this.name = name;
            this.deaths = deaths;
            this.timeMs = timeMs;
            this.perLevel = new int[Level.count()];
        }
    }

    private static Connection connect() throws SQLException {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            try {
                Class.forName("com.mysql.jdbc.Driver");      // Connector/J versi lama
            } catch (ClassNotFoundException e2) {
                throw new UserMsg("Driver MySQL JDBC tidak ditemukan (tambahkan ke Libraries)");
            }
        }
        try {
            return DriverManager.getConnection(URL, USER, PASSWORD);
        } catch (SQLException e) {
            String m = String.valueOf(e.getMessage());
            if (m.toLowerCase().contains("unknown database")) {
                throw new UserMsg("Database '" + DB_NAME + "' tidak ditemukan (jalankan onemore.sql dulu)");
            }
            throw new UserMsg("Tidak bisa terhubung ke MySQL (MySQL di XAMPP sudah menyala?)");
        }
    }

    /** Simpan satu run penuh. levelDeaths[i] = jumlah mati di level i+1. Mengembalikan id skor. */
    static int saveRun(String name, int totalDeaths, int totalTimeMs, int[] levelDeaths) throws SQLException {
        try (Connection c = connect()) {
            c.setAutoCommit(false);
            try {
                int id;
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO scores (player_name, total_deaths, total_time_ms) VALUES (?, ?, ?)",
                        Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, name);
                    ps.setInt(2, totalDeaths);
                    ps.setInt(3, totalTimeMs);
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (!keys.next()) throw new SQLException("No id returned");
                        id = keys.getInt(1);
                    }
                }
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO level_stats (score_id, level_no, deaths) VALUES (?, ?, ?)")) {
                    for (int i = 0; i < levelDeaths.length; i++) {
                        ps.setInt(1, id);
                        ps.setInt(2, i + 1);
                        ps.setInt(3, levelDeaths[i]);
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }
                c.commit();
                return id;
            } catch (SQLException e) {
                c.rollback();
                if (e instanceof UserMsg) throw e;
                throw new UserMsg("Skor gagal disimpan (tabel belum ada? jalankan onemore.sql)");
            }
        }
    }

    /** Skor terbaik: mati paling sedikit dulu, kalau sama yang paling cepat. */
    static List<Entry> top(int limit) throws SQLException {
        List<Entry> list = new ArrayList<>();
        try (Connection c = connect();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT id, player_name, total_deaths, total_time_ms FROM scores "
                     + "ORDER BY total_deaths ASC, total_time_ms ASC, id ASC LIMIT ?")) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new Entry(rs.getInt(1), rs.getString(2), rs.getInt(3), rs.getInt(4)));
                }
            }
            if (!list.isEmpty()) {
                // jumlah mati per level untuk semua baris di atas, dalam satu query
                StringBuilder q = new StringBuilder(
                        "SELECT score_id, level_no, deaths FROM level_stats WHERE score_id IN (");
                for (int i = 0; i < list.size(); i++) q.append(i == 0 ? "?" : ",?");
                q.append(")");
                try (PreparedStatement ps2 = c.prepareStatement(q.toString())) {
                    for (int i = 0; i < list.size(); i++) ps2.setInt(i + 1, list.get(i).id);
                    try (ResultSet rs = ps2.executeQuery()) {
                        while (rs.next()) {
                            for (Entry e : list) {
                                int lv = rs.getInt(2);
                                if (e.id == rs.getInt(1) && lv >= 1 && lv <= e.perLevel.length) {
                                    e.perLevel[lv - 1] = rs.getInt(3);
                                }
                            }
                        }
                    }
                }
            }
        } catch (SQLException e) {
            if (e instanceof UserMsg) throw e;
            throw new UserMsg("Skor gagal dibaca (tabel belum ada? jalankan onemore.sql)");
        }
        return list;
    }
}
