package onemore;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import onemore.dao.PlayerDao;
import onemore.exception.DatabaseException;
import onemore.exception.PlayerNotFoundException;
import onemore.model.PlayerProfile;

/** DAO palsu di memori untuk tes. {@code down = true} meniru database yang mati. */
class InMemoryPlayerDao implements PlayerDao {
    final Map<String, PlayerProfile> data = new TreeMap<>();
    boolean down = false;

    private void check() throws DatabaseException {
        if (down) throw new DatabaseException("database mati (tiruan)");
    }

    @Override
    public Optional<PlayerProfile> find(String name) throws DatabaseException {
        check();
        return Optional.ofNullable(data.get(PlayerProfile.keyOf(name)));
    }

    @Override
    public List<PlayerProfile> findAll() throws DatabaseException {
        check();
        return new ArrayList<>(data.values());
    }

    @Override
    public void save(PlayerProfile p) throws DatabaseException {
        check();
        data.put(p.key(), p);
    }

    @Override
    public void rename(String oldName, String newName) throws DatabaseException, PlayerNotFoundException {
        check();
        PlayerProfile old = data.remove(PlayerProfile.keyOf(oldName));
        if (old == null) throw new PlayerNotFoundException(oldName);
        PlayerProfile moved = new PlayerProfile(newName);
        moved.setGameData(old.getCompleted(), old.getDeaths(), old.getDone(), old.getFrames());
        moved.setRev(old.getRev());
        data.put(moved.key(), moved);
    }

    @Override
    public void delete(String name) throws DatabaseException, PlayerNotFoundException {
        check();
        if (data.remove(PlayerProfile.keyOf(name)) == null) throw new PlayerNotFoundException(name);
    }
}
