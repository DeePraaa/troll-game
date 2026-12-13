package onemore.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import onemore.exception.DatabaseException;
import onemore.model.ScoreEntry;

// [AI-assisted: query PreparedStatement dibuat dengan bantuan Claude (Anthropic); sudah saya baca dan pahami]
/** ScoreDao ke tabel {@code scores} dan {@code level_stats}. */
public class MySqlScoreDao implements ScoreDao {
    private final DbConnection db;

    public MySqlScoreDao(DbConnection db) {
        this.db = db;
    }

    @Override
    public int save(String name, int totalDeaths, int totalTimeMs, int[] levelDeaths) throws DatabaseException {
        try (Connection c = db.open()) {
            c.setAutoCommit(false);
            try {
                int id = insertScore(c, name, totalDeaths, totalTimeMs);
                insertLevels(c, id, levelDeaths);
                c.commit();
                return id;
            } catch (SQLException e) {
                rollbackQuietly(c);
                throw new DatabaseException("Skor gagal disimpan (tabel belum ada? jalankan onemore.sql)", e);
            }
        } catch (SQLException e) {
            throw new DatabaseException("Skor gagal disimpan", e);
        }
    }

    private static int insertScore(Connection c, String name, int deaths, int ms) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO scores (player_name, total_deaths, total_time_ms) VALUES (?, ?, ?)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);
            ps.setInt(2, deaths);
            ps.setInt(3, ms);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("id skor tidak dikembalikan");
                return keys.getInt(1);
            }
        }
    }

    private static void insertLevels(Connection c, int id, int[] levelDeaths) throws SQLException {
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
    }

    private static void rollbackQuietly(Connection c) {
        try {
            c.rollback();
        } catch (SQLException e) {
            System.err.println("rollback gagal: " + e.getMessage());
        }
    }

    @Override
    public List<ScoreEntry> findTop(int limit) throws DatabaseException {
        List<ScoreEntry> list = new ArrayList<>();
        try (Connection c = db.open();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT id, player_name, total_deaths, total_time_ms FROM scores "
                     + "ORDER BY total_deaths ASC, total_time_ms ASC, id ASC LIMIT ?")) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new ScoreEntry(rs.getInt(1), rs.getString(2), rs.getInt(3), rs.getInt(4)));
                }
            }
            if (!list.isEmpty()) fillLevels(c, list);
        } catch (SQLException e) {
            throw new DatabaseException("Skor gagal dibaca (tabel belum ada? jalankan onemore.sql)", e);
        }
        return list;
    }

    /** Jumlah mati per level untuk semua baris sekaligus (satu query). */
    private static void fillLevels(Connection c, List<ScoreEntry> list) throws SQLException {
        Map<Integer, ScoreEntry> byId = new HashMap<>();
        StringBuilder q = new StringBuilder("SELECT score_id, level_no, deaths FROM level_stats WHERE score_id IN (");
        for (int i = 0; i < list.size(); i++) {
            q.append(i == 0 ? "?" : ",?");
            byId.put(list.get(i).getId(), list.get(i));
        }
        q.append(")");
        try (PreparedStatement ps = c.prepareStatement(q.toString())) {
            for (int i = 0; i < list.size(); i++) ps.setInt(i + 1, list.get(i).getId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ScoreEntry e = byId.get(rs.getInt(1));
                    if (e != null) e.setLevelDeaths(rs.getInt(2), rs.getInt(3));
                }
            }
        }
    }

    @Override
    public void delete(int id) throws DatabaseException {
        try (Connection c = db.open();
             PreparedStatement ps = c.prepareStatement("DELETE FROM scores WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Skor gagal dihapus", e);
        }
    }
}
