# One More

Game platformer 2D bergaya "troll": level terlihat gampang, tetapi lantai, pintu, dan duri sering berbohong.
Proyek mandiri PBO II (kategori **Game**), Politeknik Negeri Medan, Semester Ganjil 2026/2027.

## 1. Deskripsi

Pemain menamatkan 10 level dengan jumlah mati sesedikit dan waktu secepat mungkin. Setiap level berisi
jebakan yang berperilaku berbeda (duri tersembunyi, lantai runtuh, pintu kabur, gravitasi terbalik, dan lain-lain).
Begitu 10 level tamat dalam satu run, skor masuk papan skor di MySQL atas nama profil pemain.

Aplikasi desktop Java 17, antarmuka Swing + Java2D (tanpa game engine), basis data MySQL lewat JDBC.

## 2. Fitur

- 10 level, 18 jenis jebakan/objek, titik simpan (bendera), pegas, pembalik gravitasi dan kontrol.
- Game loop di thread terpisah (60 langkah/detik, fixed timestep) yang aman dihentikan saat jendela ditutup.
- **Profil pemain di MySQL**: tambah, lihat, ubah nama, hapus (menu PROFIL, dialog Swing + validasi nama).
- **Papan skor di MySQL**: urut peringkat / waktu / nama (tombol S), saring per pemain (F), **ekspor CSV** (E, ke `~/onemore-skor.csv`).
- **Simpan dan lanjutkan** memakai berkas di folder pengguna (progres level dan catatan run berjalan).
- Pengaturan volume musik dan efek suara. Jika MySQL mati, game tetap bisa dimainkan; hanya profil dan papan skor yang menampilkan pesan ramah.

Kontrol: panah/A-D bergerak, W/Spasi/panah atas lompat, R ulang dari titik simpan, T ulang level, P/Esc jeda.

## 3. Cara Menjalankan

Kebutuhan: JDK 17+, MySQL/MariaDB (XAMPP cukup), driver JDBC.

1. Nyalakan MySQL di XAMPP, buka phpMyAdmin, tab **SQL**, tempel isi `onemore.sql`, klik Kirim.
   (Skrip membuat ulang tabel dan mengisi data contoh.)
2. Taruh driver JDBC di folder `lib/` (lihat `lib/LIHAT-DULU.txt`): `mysql-connector-j.jar` atau `mariadb-java-client.jar`.
3. Build + uji + JAR: `scripts/build.sh` (hasil: `dist/OneMore.jar`). Atau buka folder ini di NetBeans (Java 17).
4. Jalankan: `java -jar dist/OneMore.jar` (folder `lib/` harus sejajar dengan JAR).

Pengaturan database lain: `java -Donemore.db.host=... -Donemore.db.port=... -Donemore.db.name=... -Donemore.db.user=... -Donemore.db.password=... -jar OneMore.jar`

Pengujian: `scripts/build.sh` menjalankan 49 kasus uji JUnit 5 (uji integrasi MySQL dilewati otomatis bila MySQL mati).

## 4. Struktur Paket

```
src/onemore/
├── Main.java                titik masuk
├── exception/               GameException (induk) + InvalidInput, Database, SaveFile, LevelFormat
├── model/                   Trap (abstract) + 18 turunan, Level, Player, TrapFactory, Persistable (interface),
│                            Progress, RunRecord, PlayerProfile, ScoreEntry, ProfileNameValidator  (logika murni, tanpa kode gambar)
├── dao/                     ScoreDao, ProfileDao (interface), MySqlScoreDao, MySqlProfileDao, DbConnection
├── controller/              GameEngine, GameLoop, LeaderboardController, ProfileService, GameEvent, RunSummary
├── view/                    GamePanel, ProfileDialog, TrapPainters
└── util/                    Audio, CsvExporter, AppLog
test/onemore/...             JUnit 5
docs/class-diagram.md        class diagram akhir (Mermaid)
```

Class diagram akhir: [`docs/class-diagram.md`](docs/class-diagram.md).

Ringkasan pemenuhan 8 syarat teknis:

| # | Syarat | Wujud di kode |
|---|---|---|
| 1 | Abstract class + interface | `Trap` (18 turunan override `update/getBounds/isDeadly/...`); `Persistable` dipakai `Progress` dan `RunRecord`; `ScoreDao`/`ProfileDao` dipakai implementasi MySQL dan DAO palsu pada uji |
| 2 | Polimorfisme + relasi | `Level.step` memproses `List<Trap>` lewat method virtual, tanpa `instanceof`; `TrapPainters` memilih pelukis lewat tabel kelas; 7+ kelas domain (lihat diagram) |
| 3 | Generic + Collection | `List`, `Map<Character,TrapCreator>`, `Map<Class,BiConsumer>`; `Comparator`/lambda di `ScoreEntry`, `LeaderboardController.arrange` |
| 4 | Eksepsi | `GameException` + 4 turunan; pesan ramah; tidak ada `catch` kosong |
| 5 | Berkas + DB | MySQL via JDBC, DAO, `PreparedStatement`; ekspor CSV; simpan/lanjut lewat berkas |
| 6 | GUI + thread | Swing + validasi; CRUD profil di `ProfileDialog`; `SwingWorker`; `GameLoop` thread aman berhenti |
| 7 | MVC + pattern | paket `model`/`dao`/`controller`/`view`; **Factory Method** di `TrapFactory` (komentar alasan + 2 kemungkinan nyata) |
| 8 | Uji + dokumentasi + rilis | 49 uji JUnit (batas + keadaan gagal), JavaDoc, README ini, class diagram, JAR di GitHub Releases |

## 5. Atribusi AI

Claude (Anthropic) membantu pada versi ini. Setiap file Java yang dibantu memuat komentar `// Atribusi AI: ...`
tepat di atas kelasnya yang menyebut bagian dan tujuannya. Ringkasannya:

- Merombak kode awal (semua dalam satu paket default) menjadi paket `exception/model/dao/controller/view/util`.
- Memecah `Trap.java` menjadi satu file per kelas dan memindahkan kode gambar ke `view/TrapPainters`.
- Menulis `GameEngine`, `GameLoop`, `LeaderboardController`, `ProfileService`, DAO MySQL, `ProfileDialog`, `CsvExporter`.
- Menghapus `instanceof` dari `Level`, mengganti `catch` kosong dengan eksepsi/log, menambah `TrapFactory`.
- Menulis 49 kasus uji JUnit, skrip `onemore.sql` baru, dan dokumen ini.

Ide game, desain level, dan kode awal (`Level`, `Trap`, `Player`, `GamePanel`, `Audio`, `Database`) adalah karya pemilik proyek.
