package onemore.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import onemore.exception.DatabaseException;
import onemore.model.PlayerProfile;

// Atribusi AI: dibantu Claude (Anthropic) untuk menyusun pola DAO dengan PreparedStatement dan penerjemahan SQLException ke pesan ramah (syarat 5).
/** Implementasi {@link ProfileDao} untuk MySQL. Semua query memakai PreparedStatement. */
public class MySqlProfileDao implements ProfileDao {

    @Override
    public PlayerProfile create(String name) throws DatabaseException {
        try (Connection c = DbConnection.open();
             PreparedStatement ps = c.prepareStatement(
                     "INSERT INTO players (name) VALUES (?)", Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("Tidak ada id profil yang dikembalikan");
                return new PlayerProfile(keys.getInt(1), name, LocalDateTime.now());
            }
        } catch (SQLException e) {
            throw DbConnection.translate(e, "membuat profil");
        }
    }

    @Override
    public List<PlayerProfile> findAll() throws DatabaseException {
        List<PlayerProfile> list = new ArrayList<>();
        try (Connection c = DbConnection.open();
             PreparedStatement ps = c.prepareStatement("SELECT id, name, created_at FROM players ORDER BY name ASC");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(read(rs));
        } catch (SQLException e) {
            throw DbConnection.translate(e, "membaca daftar profil");
        }
        return list;
    }

    @Override
    public Optional<PlayerProfile> findByName(String name) throws DatabaseException {
        try (Connection c = DbConnection.open();
             PreparedStatement ps = c.prepareStatement("SELECT id, name, created_at FROM players WHERE name = ?")) {
            ps.setString(1, name);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(read(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw DbConnection.translate(e, "mencari profil");
        }
    }

    @Override
    public void rename(int id, String newName) throws DatabaseException {
        try (Connection c = DbConnection.open();
             PreparedStatement ps = c.prepareStatement("UPDATE players SET name = ? WHERE id = ?")) {
            ps.setString(1, newName);
            ps.setInt(2, id);
            if (ps.executeUpdate() == 0) throw new DatabaseException("Profil itu sudah tidak ada.");
        } catch (SQLException e) {
            throw DbConnection.translate(e, "mengubah nama profil");
        }
    }

    @Override
    public void delete(int id) throws DatabaseException {
        try (Connection c = DbConnection.open();
             PreparedStatement ps = c.prepareStatement("DELETE FROM players WHERE id = ?")) {
            ps.setInt(1, id);
            if (ps.executeUpdate() == 0) throw new DatabaseException("Profil itu sudah tidak ada.");
        } catch (SQLException e) {
            throw DbConnection.translate(e, "menghapus profil");
        }
    }

    private static PlayerProfile read(ResultSet rs) throws SQLException {
        Timestamp ts = rs.getTimestamp(3);
        return new PlayerProfile(rs.getInt(1), rs.getString(2), ts == null ? null : ts.toLocalDateTime());
    }
}
