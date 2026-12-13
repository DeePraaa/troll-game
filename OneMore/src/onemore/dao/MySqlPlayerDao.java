package onemore.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import onemore.exception.DatabaseException;
import onemore.exception.PlayerNotFoundException;
import onemore.model.PlayerProfile;

// [AI-assisted: query PreparedStatement dibuat dengan bantuan Claude (Anthropic); sudah saya baca dan pahami]
/** PlayerDao ke tabel {@code players} di MySQL. Semua query memakai PreparedStatement. */
public class MySqlPlayerDao implements PlayerDao {
    private static final String COLS = "name, completed, run_deaths, run_done, run_frames, rev";
    private final DbConnection db;

    public MySqlPlayerDao(DbConnection db) {
        this.db = db;
    }

    @Override
    public Optional<PlayerProfile> find(String name) throws DatabaseException {
        try (Connection c = db.open();
             PreparedStatement ps = c.prepareStatement("SELECT " + COLS + " FROM players WHERE name = ?")) {
            ps.setString(1, name);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw fail("dibaca", e);
        }
    }

    @Override
    public List<PlayerProfile> findAll() throws DatabaseException {
        List<PlayerProfile> list = new ArrayList<>();
        try (Connection c = db.open();
             PreparedStatement ps = c.prepareStatement("SELECT " + COLS + " FROM players ORDER BY name");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        } catch (SQLException e) {
            throw fail("dibaca", e);
        }
        return list;
    }

    @Override
    public void save(PlayerProfile p) throws DatabaseException {
        try (Connection c = db.open();
             PreparedStatement ps = c.prepareStatement(
                     "INSERT INTO players (" + COLS + ") VALUES (?, ?, ?, ?, ?, ?) "
                     + "ON DUPLICATE KEY UPDATE completed = VALUES(completed), run_deaths = VALUES(run_deaths), "
                     + "run_done = VALUES(run_done), run_frames = VALUES(run_frames), rev = VALUES(rev)")) {
            ps.setString(1, p.getName());
            ps.setInt(2, p.getCompleted());
            ps.setString(3, PlayerProfile.joinInts(p.getDeaths()));
            ps.setString(4, PlayerProfile.joinFlags(p.getDone()));
            ps.setLong(5, p.getFrames());
            ps.setInt(6, p.getRev());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw fail("disimpan", e);
        }
    }

    @Override
    public void rename(String oldName, String newName) throws DatabaseException, PlayerNotFoundException {
        try (Connection c = db.open();
             PreparedStatement ps = c.prepareStatement("UPDATE players SET name = ? WHERE name = ?")) {
            ps.setString(1, newName);
            ps.setString(2, oldName);
            if (ps.executeUpdate() == 0) throw new PlayerNotFoundException(oldName);
        } catch (SQLException e) {
            throw fail("diubah (nama sudah dipakai?)", e);
        }
    }

    @Override
    public void delete(String name) throws DatabaseException, PlayerNotFoundException {
        try (Connection c = db.open();
             PreparedStatement ps = c.prepareStatement("DELETE FROM players WHERE name = ?")) {
            ps.setString(1, name);
            if (ps.executeUpdate() == 0) throw new PlayerNotFoundException(name);
        } catch (SQLException e) {
            throw fail("dihapus", e);
        }
    }

    private static PlayerProfile map(ResultSet rs) throws SQLException {
        PlayerProfile p = new PlayerProfile(rs.getString(1));
        p.setGameData(rs.getInt(2), PlayerProfile.parseInts(rs.getString(3)),
                PlayerProfile.parseFlags(rs.getString(4)), rs.getLong(5));
        p.setRev(rs.getInt(6));
        return p;
    }

    private static DatabaseException fail(String what, SQLException e) {
        return new DatabaseException("Data pemain gagal " + what + " (tabel belum ada? jalankan onemore.sql)", e);
    }
}
