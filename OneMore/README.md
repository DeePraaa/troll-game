# ONE MORE (Game)

Game platformer "troll" ala *Level Devil*: 10 level penuh jebakan, mati berkali-kali, dan satu tujuan,
sampai ke pintu keluar. Dibuat dengan Java 17, Swing/Java2D (tanpa game engine), dan MySQL.
Proyek mandiri mata kuliah PBO II, Politeknik Negeri Medan.

![Diagram kelas](docs/class-diagram.png)

## 1. Deskripsi

**Masalah:** game platformer "troll" sering dibuat tanpa catatan: pemain tidak tahu sudah mati berapa kali di tiap level
dan tidak bisa membandingkan hasil dengan orang lain. **Solusi:** ONE MORE adalah game 2D (Java 17, Swing/Java2D tanpa
game engine, MySQL) dengan 10 level penuh jebakan, profil pemain per nama, dan papan skor di database: mati paling sedikit
dulu, lalu waktu tercepat. **Pengguna:** pemain santai di PC, dan admin yang mengelola data pemain lewat layar admin.

Proyek mandiri mata kuliah PBO II, Prodi D-4 TRPL, Politeknik Negeri Medan. Kategori: Game.

![Diagram kelas](docs/class-diagram.png)

## 2. Fitur

- 10 level, 18 jenis jebakan (duri palsu, lantai runtuh, pintu kabur, pembalik gravitasi/kontrol, gergaji, dll.).
- Profil pemain per nama (huruf besar/kecil dianggap sama): level terbuka, mati per level, dan waktu tersimpan di MySQL dengan cadangan file.
- Simpan dan lanjutkan: tombol **SIMPAN** di menu jeda dan simpan otomatis ke berkas `~/.onemore/players/`; progres terbaca lagi saat nama yang sama dimasukkan.
- Leaderboard dari database, lengkap dengan mati per level.
- **Layar admin** (ikon orang kecil di pojok kanan atas menu): tambah, lihat, ubah nama, hapus pemain dengan validasi, serta ekspor dan impor CSV.
- Pengaturan kontrol dan suara (musik dan efek), seluruh tampilan berbahasa Indonesia.

## 3. Cara menjalankan

Kebutuhan: JDK 17, NetBeans, XAMPP (MySQL), MySQL Connector/J (JAR driver), JUnit 5 (untuk tes).

1. Nyalakan MySQL di XAMPP. Buka phpMyAdmin, tab **SQL**, tempel seluruh isi `sql/onemore.sql` (sudah berisi data contoh), klik **Kirim**.
2. Buka proyek di NetBeans (File > Open Project). Klik kanan **Libraries** > Add JAR/Folder > pilih `mysql-connector-j-*.jar`.
3. Klik kanan proyek > **Run** (main class `onemore.Main`). Atau **Clean and Build**, lalu `java -jar dist/OneMore.jar` (folder `dist/lib` harus ikut di sebelahnya).
4. Tes: tambahkan JUnit 5 ke **Test Libraries**, lalu klik kanan proyek > **Test**.
5. Pengaturan database selain bawaan XAMPP (root, tanpa sandi): buat `~/.onemore/db.properties` berisi `host`, `port`, `name`, `user`, `password`. File ini tidak masuk repo.

Kalau MySQL mati atau driver belum ditambahkan, game tetap bisa dimainkan: data pemain disimpan di berkas dan hanya leaderboard yang tidak tersedia.
Kontrol bisa dilihat dan diubah di menu Pengaturan (tab KONTROL).

## 4. Struktur paket

Paket mengikuti MVC (`src/main/java/onemore/`):

| Paket | Isi |
|---|---|
| `model` | `GameObject` (abstrak) -> `Player`, `Trap` -> 18 jebakan; `Level`, `TrapFactory`, `PlayerProfile`, `ScoreEntry`, `Exportable`, `Run`, `Progress`, `ModelEvents` |
| `dao` | interface `PlayerDao`, `ScoreDao`; `MySqlPlayerDao`, `FilePlayerDao`, `MySqlScoreDao`; `DbConnection`, `DbConfig` |
| `controller` | `GameSession` (alur permainan), `GameLoop` (thread game loop), `PlayerService`, `ScoreService`, `CsvService`, `NameValidator` |
| `view` | `GamePanel`, `Renderer` (semua kode gambar), `AdminDialog`, `Audio` |
| `exception` | `OneMoreException` -> `DatabaseException`, `StorageException`, `ValidationException`, `PlayerNotFoundException` |

Lokasi tiap syarat teknis:

| Syarat | Di mana |
|---|---|
| 1. Abstract class + interface | `GameObject` (diturunkan `Player`, `Trap`, keduanya meng-override `getBounds()`); `Exportable` (`PlayerProfile`, `ScoreEntry`, untuk CSV); `PlayerDao` (dua implementasi) |
| 2. Polimorfisme + relasi | `Level` memproses `List<Trap>` lewat `isDeadly()/update()/onStageLoaded()` tanpa `instanceof`; `Renderer` memilih pelukis lewat tabel kelas. Domain: Player, Trap, Level, PlayerProfile, ScoreEntry, Run |
| 3. Generic + Comparator/lambda | `ScoreEntry.RANKING`, `ScoreService.filterByName` (stream + lambda), `bestPerPlayer` (`Map`) |
| 4. Eksepsi | induk `OneMoreException` + 4 turunan, pesan berbahasa Indonesia, tanpa `catch` kosong, input salah hanya menampilkan pesan |
| 5. MySQL + DAO + berkas | `MySqlPlayerDao`, `MySqlScoreDao` dengan `PreparedStatement`; ekspor/impor CSV di `CsvService` |
| 6. GUI + thread | `AdminDialog` (CRUD + validasi, semua lewat `SwingWorker`); `GameLoop` di thread terpisah yang aman dihentikan |
| 7. MVC + pola desain | paket di atas; pola Factory Method (`TrapFactory`), DAO (`PlayerDao`), Observer (`ModelEvents`), masing-masing dengan komentar alasan di kodenya |
| 8. Tes + dokumentasi | 48 tes JUnit di `src/test/java/onemore`, JavaDoc, diagram kelas, README ini |

**Pola desain** (alasan tiga kalimat dan dua kemungkinan nyata ada di komentar atas kelasnya):
`TrapFactory` (jebakan baru cukup satu kelas dan satu baris, dan peta bisa datang dari sumber lain),
`PlayerDao` (MySQL mati diganti file, dan tes memakai DAO palsu), `ModelEvents` (simpan otomatis tanpa model mengenal database).

**Pengujian** (klik kanan proyek > Test): batas nama 1 dan 16/17 karakter, nama kosong dan karakter terlarang (kasus gagal), peringkat skor,
fisika pemain, pembuatan level, CSV (batas `completed` 0/10/11, header salah, baris rusak), `PlayerService` dengan DAO palsu
(nama kembar, ubah, hapus, database mati), dan `GameSession` (mati, pindah level, tamat run).

## 5. Atribusi AI

Proyek ini dikerjakan dengan bantuan **Claude (Anthropic)**. Komentar `[AI-assisted: ...]` ada di atas kelas yang dibantu AI.

- Kerangka awal game: fisika, level, jebakan, menu, perbaikan bug, terjemahan tampilan, musik dan efek suara.
- Rancangan MVC, DAO, hierarki eksepsi, `GameSession`, `GameLoop`, `Renderer`, layar admin, CSV, `TrapFactory`, dan tes JUnit.

Saya menentukan konsep game, aturan main, dan alur fitur, serta menjalankan dan menguji hasilnya sendiri.
Musik latar: "Carefree" oleh Kevin MacLeod (incompetech.com), lisensi CC BY 4.0.
