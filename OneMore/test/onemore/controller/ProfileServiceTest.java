package onemore.controller;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import onemore.dao.ProfileDao;
import onemore.exception.DatabaseException;
import onemore.exception.InvalidInputException;
import onemore.model.PlayerProfile;
import org.junit.jupiter.api.Test;

// Atribusi AI: dibantu Claude (Anthropic) untuk membuat kasus uji JUnit (syarat 8).
/** ProfileDao palsu di memori: bukti bahwa controller tidak bergantung pada MySQL. */
class ProfileServiceTest {

    static class InMemoryProfileDao implements ProfileDao {
        final List<PlayerProfile> data = new ArrayList<>();
        int next = 1;

        public PlayerProfile create(String name) {
            PlayerProfile p = new PlayerProfile(next++, name, LocalDateTime.now());
            data.add(p);
            return p;
        }

        public List<PlayerProfile> findAll() { return new ArrayList<>(data); }

        public Optional<PlayerProfile> findByName(String name) {
            return data.stream().filter(p -> p.getName().equalsIgnoreCase(name)).findFirst();
        }

        public void rename(int id, String newName) throws DatabaseException {
            for (int i = 0; i < data.size(); i++) {
                if (data.get(i).getId() == id) {
                    data.set(i, new PlayerProfile(id, newName, data.get(i).getCreatedAt()));
                    return;
                }
            }
            throw new DatabaseException("Profil itu sudah tidak ada.");
        }

        public void delete(int id) { data.removeIf(p -> p.getId() == id); }
    }

    @Test
    void tambahLaluCariProfil() throws Exception {
        ProfileService s = new ProfileService(new InMemoryProfileDao());
        PlayerProfile p = s.add("  Rani ");
        assertEquals("Rani", p.getName());
        assertEquals(1, s.list().size());
    }

    @Test
    void namaKembarDitolakTermasukBedaHurufBesar() throws Exception {
        ProfileService s = new ProfileService(new InMemoryProfileDao());
        s.add("Rani");
        assertThrows(InvalidInputException.class, () -> s.add("rani"));
    }

    @Test
    void ubahNamaBoleh_samaDenganNamaSendiri() throws Exception {
        ProfileService s = new ProfileService(new InMemoryProfileDao());
        PlayerProfile p = s.add("Rani");
        s.rename(p.getId(), "Rani");                       // nama sendiri bukan kembar
        s.rename(p.getId(), "Rani 2");
        assertEquals("Rani 2", s.list().get(0).getName());
    }

    @Test
    void ubahNamaKeNamaOrangLainDitolak() throws Exception {
        ProfileService s = new ProfileService(new InMemoryProfileDao());
        s.add("A");
        PlayerProfile b = s.add("B");
        assertThrows(InvalidInputException.class, () -> s.rename(b.getId(), "A"));
    }

    @Test
    void hapusProfil() throws Exception {
        ProfileService s = new ProfileService(new InMemoryProfileDao());
        PlayerProfile p = s.add("X");
        s.remove(p.getId());
        assertTrue(s.list().isEmpty());
    }

    @Test
    void findOrCreateMembuatHanyaSekali() throws Exception {
        InMemoryProfileDao dao = new InMemoryProfileDao();
        ProfileService s = new ProfileService(dao);
        s.findOrCreate("Pemain");
        s.findOrCreate("Pemain");
        assertEquals(1, dao.data.size());
    }
}
