package onemore.dao;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Properties;
import onemore.exception.PlayerNotFoundException;
import onemore.exception.StorageException;
import onemore.model.PlayerProfile;

// [AI-assisted: penyimpanan file dibuat dengan bantuan Claude (Anthropic); sudah saya baca dan pahami]
/**
 * PlayerDao cadangan: satu file .properties per pemain di folder yang diberikan
 * (bawaan ~/.onemore/players). Ini juga yang membuat fitur simpan/lanjut lewat file bekerja
 * saat MySQL mati.
 */
public class FilePlayerDao implements PlayerDao {
    private final File dir;

    public FilePlayerDao(File dir) {
        this.dir = dir;
    }

    public static File defaultDir() {
        return new File(System.getProperty("user.home"), ".onemore/players");
    }

    @Override
    public Optional<PlayerProfile> find(String name) throws StorageException {
        File f = fileFor(name);
        return f.isFile() ? Optional.of(read(f)) : Optional.empty();
    }

    @Override
    public List<PlayerProfile> findAll() throws StorageException {
        List<PlayerProfile> list = new ArrayList<>();
        File[] files = dir.listFiles((d, n) -> n.endsWith(".properties"));
        if (files != null) {
            for (File f : files) list.add(read(f));
        }
        list.sort(Comparator.comparing(p -> p.getName().toLowerCase()));
        return list;
    }

    @Override
    public void save(PlayerProfile p) throws StorageException {
        Properties props = new Properties();
        props.setProperty("name", p.getName());
        props.setProperty("completed", String.valueOf(p.getCompleted()));
        props.setProperty("deaths", PlayerProfile.joinInts(p.getDeaths()));
        props.setProperty("done", PlayerProfile.joinFlags(p.getDone()));
        props.setProperty("frames", String.valueOf(p.getFrames()));
        props.setProperty("rev", String.valueOf(p.getRev()));
        if (!dir.isDirectory() && !dir.mkdirs()) {
            throw new StorageException("Folder data pemain tidak bisa dibuat: " + dir);
        }
        try (OutputStream out = new FileOutputStream(fileFor(p.getName()))) {
            props.store(out, "One More - player data");
        } catch (IOException e) {
            throw new StorageException("Data pemain gagal ditulis ke file", e);
        }
    }

    @Override
    public void rename(String oldName, String newName) throws StorageException, PlayerNotFoundException {
        PlayerProfile old = find(oldName).orElseThrow(() -> new PlayerNotFoundException(oldName));
        PlayerProfile moved = new PlayerProfile(newName);
        moved.setGameData(old.getCompleted(), old.getDeaths(), old.getDone(), old.getFrames());
        moved.setRev(old.getRev() + 1);
        save(moved);
        if (!PlayerProfile.keyOf(oldName).equals(PlayerProfile.keyOf(newName))) delete(oldName);
    }

    @Override
    public void delete(String name) throws StorageException, PlayerNotFoundException {
        File f = fileFor(name);
        if (!f.isFile()) throw new PlayerNotFoundException(name);
        if (!f.delete()) throw new StorageException("File pemain tidak bisa dihapus: " + f.getName());
    }

    /** Nama file aman: huruf kecil/angka/'-' apa adanya, lainnya jadi _kodehex_. */
    File fileFor(String name) {
        String k = PlayerProfile.keyOf(name);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < k.length(); i++) {
            char c = k.charAt(i);
            if ((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '-') sb.append(c);
            else sb.append('_').append(Integer.toHexString(c)).append('_');
        }
        return new File(dir, sb + ".properties");
    }

    private static PlayerProfile read(File f) throws StorageException {
        Properties p = new Properties();
        try (InputStream in = new FileInputStream(f)) {
            p.load(in);
            PlayerProfile pr = new PlayerProfile(p.getProperty("name", ""));
            pr.setGameData(Integer.parseInt(p.getProperty("completed", "0").trim()),
                    PlayerProfile.parseInts(p.getProperty("deaths", "")),
                    PlayerProfile.parseFlags(p.getProperty("done", "")),
                    Long.parseLong(p.getProperty("frames", "0").trim()));
            pr.setRev(Integer.parseInt(p.getProperty("rev", "0").trim()));
            return pr;
        } catch (IOException | NumberFormatException e) {
            throw new StorageException("File pemain rusak: " + f.getName(), e);
        }
    }
}
