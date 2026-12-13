-- One More: database leaderboard
-- Cara pakai: phpMyAdmin -> tab "SQL" -> paste semua isi file ini -> klik "Kirim" / "Go".

CREATE DATABASE IF NOT EXISTS onemore_db
    CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;

USE onemore_db;

-- Satu baris = satu run penuh (level 1 sampai 10 tamat)
CREATE TABLE IF NOT EXISTS scores (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    player_name   VARCHAR(20) NOT NULL,
    total_deaths  INT NOT NULL,
    total_time_ms INT NOT NULL,
    created_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_rank (total_deaths, total_time_ms)
) ENGINE=InnoDB;

-- Rincian jumlah mati per level untuk tiap run (10 baris per run)
CREATE TABLE IF NOT EXISTS level_stats (
    id        INT AUTO_INCREMENT PRIMARY KEY,
    score_id  INT NOT NULL,
    level_no  TINYINT NOT NULL,
    deaths    INT NOT NULL,
    CONSTRAINT fk_level_score FOREIGN KEY (score_id)
        REFERENCES scores (id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- Data tiap pemain (dicari berdasarkan nama, huruf besar/kecil dianggap sama):
-- level yang sudah terbuka dan catatan mati/waktu run yang sedang berjalan.
-- "rev" naik tiap data berubah, dipakai untuk memilih data terbaru kalau ada cadangan file.
CREATE TABLE IF NOT EXISTS players (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(20) NOT NULL UNIQUE,
    completed   TINYINT NOT NULL DEFAULT 0,
    run_deaths  VARCHAR(64) NOT NULL DEFAULT '0,0,0,0,0,0,0,0,0,0',
    run_done    VARCHAR(32) NOT NULL DEFAULT '0,0,0,0,0,0,0,0,0,0',
    run_frames  BIGINT NOT NULL DEFAULT 0,
    rev         INT NOT NULL DEFAULT 0,
    updated_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- =====================================================================
-- DATA CONTOH (boleh dihapus). Supaya leaderboard tidak kosong saat demo.
-- =====================================================================
INSERT INTO scores (player_name, total_deaths, total_time_ms)
SELECT v.n, v.d, v.t FROM (
    SELECT 'Contoh Budi' n, 41 d, 512000 t
    UNION ALL SELECT 'Contoh Sari', 58, 640000
    UNION ALL SELECT 'Contoh Andi', 73, 701000
) v WHERE NOT EXISTS (SELECT 1 FROM scores x WHERE x.player_name = v.n);

INSERT INTO level_stats (score_id, level_no, deaths)
SELECT s.id, v.n, v.d FROM scores s JOIN (SELECT 1 n, 2 d UNION ALL SELECT 2, 4 UNION ALL SELECT 3, 3 UNION ALL SELECT 4, 6 UNION ALL SELECT 5, 5 UNION ALL SELECT 6, 8 UNION ALL SELECT 7, 4 UNION ALL SELECT 8, 3 UNION ALL SELECT 9, 2 UNION ALL SELECT 10, 4) v
WHERE s.player_name = 'Contoh Budi'
  AND NOT EXISTS (SELECT 1 FROM level_stats l WHERE l.score_id = s.id);

INSERT INTO level_stats (score_id, level_no, deaths)
SELECT s.id, v.n, v.d FROM scores s JOIN (SELECT 1 n, 3 d UNION ALL SELECT 2, 5 UNION ALL SELECT 3, 4 UNION ALL SELECT 4, 7 UNION ALL SELECT 5, 6 UNION ALL SELECT 6, 12 UNION ALL SELECT 7, 6 UNION ALL SELECT 8, 5 UNION ALL SELECT 9, 4 UNION ALL SELECT 10, 6) v
WHERE s.player_name = 'Contoh Sari'
  AND NOT EXISTS (SELECT 1 FROM level_stats l WHERE l.score_id = s.id);

INSERT INTO level_stats (score_id, level_no, deaths)
SELECT s.id, v.n, v.d FROM scores s JOIN (SELECT 1 n, 4 d UNION ALL SELECT 2, 6 UNION ALL SELECT 3, 5 UNION ALL SELECT 4, 9 UNION ALL SELECT 5, 8 UNION ALL SELECT 6, 14 UNION ALL SELECT 7, 9 UNION ALL SELECT 8, 7 UNION ALL SELECT 9, 5 UNION ALL SELECT 10, 6) v
WHERE s.player_name = 'Contoh Andi'
  AND NOT EXISTS (SELECT 1 FROM level_stats l WHERE l.score_id = s.id);

INSERT IGNORE INTO players (name, completed, run_deaths, run_done, run_frames, rev) VALUES
    ('Contoh Budi', 3, '2,4,3,0,0,0,0,0,0,0', '1,1,1,0,0,0,0,0,0,0', 5400, 1);
