package onemore.controller;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicReference;
import java.util.logging.Level;
import java.util.logging.Logger;
import onemore.dao.DbConfig;
import onemore.dao.DbConnection;
import onemore.dao.FilePlayerDao;
import onemore.dao.MySqlPlayerDao;
import onemore.dao.MySqlScoreDao;
import onemore.dao.PlayerDao;
import onemore.exception.OneMoreException;
import onemore.exception.PlayerNotFoundException;
import onemore.exception.ValidationException;
import onemore.model.ModelEvents;
import onemore.model.PlayerProfile;

// [AI-assisted: pemisahan DAO dan alur simpan/CRUD dibuat dengan bantuan Claude (Anthropic); sudah saya baca dan pahami]
/**
 * Pusat data pemain: memilih pemain aktif, menyimpan progres otomatis, dan CRUD untuk layar admin.
 *
 * - Nama yang sama (huruf besar/kecil tidak dibedakan) berarti pemain yang sama.
 * - Disimpan ke MySQL ({@code primary}) dan ke file ({@code backup}). Kalau MySQL mati game tetap jalan.
 * - Tiap perubahan menaikkan nomor "rev"; saat memuat, versi dengan rev lebih besar yang dipakai.
 */
public class PlayerService {
    private static final Logger LOG = Logger.getLogger(PlayerService.class.getName());
    private static PlayerService instance;
    private static ScoreService scores;

    private final PlayerDao primary;
    private final PlayerDao backup;

    private final Object lock = new Object();
    private String display = "";
    private String key = "";
    private int rev = 0;
    private volatile String warning = "";

    private final AtomicReference<PlayerProfile> pending = new AtomicReference<>();
    private final ExecutorService worker = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "player-db");
        t.setDaemon(true);
        return t;
    });

    public PlayerService(PlayerDao primary, PlayerDao backup) {
        this.primary = primary;
        this.backup = backup;
    }

    /** Layanan bawaan aplikasi (MySQL + file). Dibuat sekali, otomatis dihubungkan ke model. */
    public static synchronized PlayerService get() {
        if (instance == null) {
            DbConnection db = new DbConnection(DbConfig.load());
            instance = new PlayerService(new MySqlPlayerDao(db), new FilePlayerDao(FilePlayerDao.defaultDir()));
            scores = new ScoreService(new MySqlScoreDao(db));
            instance.install();
        }
        return instance;
    }

    /** Layanan leaderboard bawaan aplikasi. */
    public static synchronized ScoreService scores() {
        get();
        return scores;
    }

    /** Hubungkan ke model (simpan otomatis saat data berubah) dan simpan terakhir saat program keluar. */
    public void install() {
        ModelEvents.setListener(this::changed);
        Runtime.getRuntime().addShutdownHook(new Thread(this::flushSync, "player-save"));
    }

    /** Pesan peringatan terakhir (misal "MySQL mati, memakai file"), kosong kalau aman. */
    public String lastWarning() { return warning; }

    public String displayName() {
        synchronized (lock) { return display.isEmpty() ? "Pemain" : display; }
    }

    public boolean hasPlayer() {
        synchronized (lock) { return !key.isEmpty(); }
    }

    // ---------------------------------------------------------------- pilih pemain (alur game)

    /** Pilih pemain dan muat datanya. Memblokir sebentar (database), jadi panggil dari thread lain. */
    public void select(String rawName) {
        if (hasPlayer()) changed();                       // simpan pemain sebelumnya dulu
        String n = NameValidator.normalizeForGame(rawName);

        PlayerProfile fromDb = tryFind(primary, n);
        PlayerProfile fromFile = tryFind(backup, n);
        PlayerProfile use = fromDb;
        if (fromFile != null && (fromDb == null || fromFile.getRev() > fromDb.getRev())) use = fromFile;
        if (use == null) use = new PlayerProfile(n);

        synchronized (lock) {
            display = use.getName().isEmpty() ? n : use.getName();
            key = PlayerProfile.keyOf(n);
            rev = use.getRev();
        }
        use.applyToGame();
        changed();                                        // daftarkan pemain baru / sinkronkan
    }

    private PlayerProfile tryFind(PlayerDao dao, String name) {
        try {
            return dao.find(name).orElse(null);
        } catch (OneMoreException e) {
            LOG.log(Level.FINE, "Sumber data tidak bisa dibaca: {0}", e.getMessage());
            return null;
        }
    }

    // ---------------------------------------------------------------- simpan otomatis

    /** Dipanggil tiap data berubah. Cepat: file lokal + antrean database. */
    public void changed() {
        PlayerProfile s;
        synchronized (lock) {
            if (key.isEmpty()) return;
            rev++;
            s = PlayerProfile.snapshot(display, rev);
        }
        saveTo(backup, s);
        pending.set(s);
        worker.execute(() -> {
            PlayerProfile x = pending.getAndSet(null);
            if (x != null) saveTo(primary, x);
        });
    }

    /** Simpan sekarang juga, termasuk ke database (dipakai tombol SIMPAN dan saat game ditutup). */
    public void flushSync() {
        PlayerProfile s;
        synchronized (lock) {
            if (key.isEmpty()) return;
            s = PlayerProfile.snapshot(display, rev);
        }
        saveTo(backup, s);
        pending.set(null);
        saveTo(primary, s);
    }

    private void saveTo(PlayerDao dao, PlayerProfile p) {
        try {
            dao.save(p);
            if (dao == primary) warning = "";
        } catch (OneMoreException e) {
            if (dao == primary) warning = e.getMessage();
            LOG.log(Level.FINE, "Simpan gagal: {0}", e.getMessage());
        }
    }

    // ---------------------------------------------------------------- CRUD (layar admin)

    /** Semua pemain dari database dan file digabung; kalau dua-duanya ada, yang rev-nya lebih besar dipakai. */
    public List<PlayerProfile> listPlayers() throws OneMoreException {
        Map<String, PlayerProfile> merged = new TreeMap<>();
        OneMoreException primaryError = null;
        try {
            for (PlayerProfile p : primary.findAll()) merged.put(p.key(), p);
        } catch (OneMoreException e) {
            primaryError = e;
        }
        for (PlayerProfile p : backup.findAll()) {
            PlayerProfile have = merged.get(p.key());
            if (have == null || p.getRev() > have.getRev()) merged.put(p.key(), p);
        }
        warning = primaryError == null ? "" : primaryError.getMessage();
        return new ArrayList<>(merged.values());
    }

    private boolean exists(String name) throws OneMoreException {
        String k = PlayerProfile.keyOf(name);
        for (PlayerProfile p : listPlayers()) if (p.key().equals(k)) return true;
        return false;
    }

    /** Tambah pemain baru (progres kosong). */
    public PlayerProfile create(String rawName) throws OneMoreException {
        String n = NameValidator.validate(rawName);
        if (exists(n)) throw new ValidationException("Nama '" + n + "' sudah dipakai");
        PlayerProfile p = new PlayerProfile(n);
        p.setRev(1);
        saveBoth(p);
        return p;
    }

    /** Ganti nama pemain. */
    public void rename(String oldName, String rawNew) throws OneMoreException {
        String n = NameValidator.validate(rawNew);
        boolean sameKey = PlayerProfile.keyOf(oldName).equals(PlayerProfile.keyOf(n));
        if (!sameKey && exists(n)) throw new ValidationException("Nama '" + n + "' sudah dipakai");
        boolean found = renameIn(primary, oldName, n);
        found |= renameIn(backup, oldName, n);
        if (!found) throw new PlayerNotFoundException(oldName);
        synchronized (lock) {
            if (key.equals(PlayerProfile.keyOf(oldName))) {
                display = n;
                key = PlayerProfile.keyOf(n);
            }
        }
    }

    private boolean renameIn(PlayerDao dao, String oldName, String newName) throws OneMoreException {
        try {
            dao.rename(oldName, newName);
            return true;
        } catch (PlayerNotFoundException e) {
            return false;                      // pemain tidak ada di sumber ini, wajar
        }
    }

    /** Hapus pemain dari database dan file. */
    public void delete(String name) throws OneMoreException {
        boolean found = deleteIn(primary, name);
        found |= deleteIn(backup, name);
        if (!found) throw new PlayerNotFoundException(name);
        synchronized (lock) {
            if (key.equals(PlayerProfile.keyOf(name))) key = "";   // jangan dibuat ulang oleh simpan otomatis
        }
    }

    private boolean deleteIn(PlayerDao dao, String name) throws OneMoreException {
        try {
            dao.delete(name);
            return true;
        } catch (PlayerNotFoundException e) {
            return false;
        }
    }

    private void saveBoth(PlayerProfile p) throws OneMoreException {
        backup.save(p);                        // file harus berhasil
        try {
            primary.save(p);
        } catch (OneMoreException e) {
            warning = e.getMessage();          // database mati: file sudah aman
        }
    }

    // ---------------------------------------------------------------- CSV

    /** Ekspor semua pemain ke CSV. Mengembalikan jumlah baris. */
    public int exportCsv(File file) throws OneMoreException {
        List<PlayerProfile> all = listPlayers();
        CsvService.write(file, new PlayerProfile("x").csvHeader(), all);
        return all.size();
    }

    /** Impor pemain dari CSV (menimpa yang namanya sama). Baris rusak dilewati dan dicatat. */
    public CsvService.ImportResult importCsv(File file) throws OneMoreException {
        CsvService.ImportResult res = CsvService.toProfiles(CsvService.read(file));
        for (PlayerProfile p : res.valid) {
            p.setRev(p.getRev() + 1);
            saveBoth(p);
        }
        return res;
    }

    /** Cari satu pemain di gabungan sumber data. */
    public Optional<PlayerProfile> find(String name) throws OneMoreException {
        String k = PlayerProfile.keyOf(name);
        return listPlayers().stream().filter(p -> p.key().equals(k)).findFirst();
    }
}
