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

// Atribusi AI: dibantu Claude (Anthropic) untuk menyusun pola DAO dengan PreparedStatement dan penerjemahan SQLException ke pesan ramah (syarat 5).
/** Implementasi {@link ScoreDao} untuk MySQL. Semua query memakai PreparedStatement. */
public class MySqlScoreDao implements ScoreDao {

    @Override
    public int saveRun(int profileId, int totalDeaths, int totalTimeMs, int[] levelDeaths) throws DatabaseException {
        try (Connection c = DbConnection.open()) {
            c.setAutoCommit(false);
            try {
                int id;
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO scores (player_id, total_deaths, total_time_ms) VALUES (?, ?, ?)",
                        Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, profileId);
                    ps.setInt(2, totalDeaths);
                    ps.setInt(3, totalTimeMs);
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (!keys.next()) throw new SQLException("Tidak ada id skor yang dikembalikan");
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
                throw e;
            }
        } catch (SQLException e) {
            throw DbConnection.translate(e, "menyimpan skor");
        }
    }

    @Override
    public List<ScoreEntry> findTop(int limit) throws DatabaseException {
        List<ScoreEntry> list = new ArrayList<>();
        try (Connection c = DbConnection.open()) {
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT s.id, p.name, s.total_deaths, s.total_time_ms FROM scores s "
                    + "JOIN players p ON p.id = s.player_id "
                    + "ORDER BY s.total_deaths ASC, s.total_time_ms ASC, s.id ASC LIMIT ?")) {
                ps.setInt(1, limit);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        list.add(new ScoreEntry(rs.getInt(1), rs.getString(2), rs.getInt(3), rs.getInt(4)));
                    }
                }
            }
            if (!list.isEmpty()) fillLevelStats(c, list);
        } catch (SQLException e) {
            throw DbConnection.translate(e, "membaca skor");
        }
        return list;
    }

    /** Jumlah mati per level untuk semua baris sekaligus, dalam satu query. */
    private void fillLevelStats(Connection c, List<ScoreEntry> list) throws SQLException {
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
}
