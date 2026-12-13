package onemore.controller;

import java.util.List;
import java.util.Optional;
import onemore.dao.ProfileDao;
import onemore.exception.DatabaseException;
import onemore.exception.GameException;
import onemore.exception.InvalidInputException;
import onemore.model.PlayerProfile;
import onemore.model.ProfileNameValidator;

// Atribusi AI: dibantu Claude (Anthropic) untuk menyusun lapisan controller (syarat 7).
/** Aturan bisnis profil pemain: validasi nama, cegah nama kembar, lalu serahkan ke {@link ProfileDao}. */
public class ProfileService {
    private final ProfileDao dao;

    public ProfileService(ProfileDao dao) {
        this.dao = dao;
    }

    public List<PlayerProfile> list() throws DatabaseException {
        return dao.findAll();
    }

    public PlayerProfile add(String rawName) throws GameException {
        String name = ProfileNameValidator.validate(rawName);
        if (dao.findByName(name).isPresent()) {
            throw new InvalidInputException("Nama \"" + name + "\" sudah dipakai profil lain.");
        }
        return dao.create(name);
    }

    public void rename(int id, String rawName) throws GameException {
        String name = ProfileNameValidator.validate(rawName);
        Optional<PlayerProfile> other = dao.findByName(name);
        if (other.isPresent() && other.get().getId() != id) {
            throw new InvalidInputException("Nama \"" + name + "\" sudah dipakai profil lain.");
        }
        dao.rename(id, name);
    }

    public void remove(int id) throws DatabaseException {
        dao.delete(id);
    }

    /** Ambil profil bernama 'rawName'; buat baru kalau belum ada. */
    public PlayerProfile findOrCreate(String rawName) throws GameException {
        String name = ProfileNameValidator.validate(rawName);
        Optional<PlayerProfile> found = dao.findByName(name);
        return found.isPresent() ? found.get() : dao.create(name);
    }
}
