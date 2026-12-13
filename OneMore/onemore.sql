-- One More: database profil pemain dan papan skor
-- Cara pakai: phpMyAdmin -> tab "SQL" -> paste semua isi file ini -> klik "Kirim" / "Go".
-- PERHATIAN: skrip ini membuat ulang tabel (DROP TABLE) dan mengisi data contoh.
-- Kalau kamu sudah punya skor dari versi lama, data lama akan hilang.

CREATE DATABASE IF NOT EXISTS onemore_db
    CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;

USE onemore_db;

DROP TABLE IF EXISTS level_stats;
DROP TABLE IF EXISTS scores;
DROP TABLE IF EXISTS players;

-- Profil pemain (CRUD lewat menu PROFIL). Nama unik, tanpa membedakan huruf besar/kecil.
CREATE TABLE players (
    id         INT AUTO_INCREMENT PRIMARY KEY,
    name       VARCHAR(16) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_player_name UNIQUE (name)
) ENGINE=InnoDB;

-- Satu baris = satu run penuh (level 1 sampai 10 tamat) milik satu profil.
-- Menghapus profil ikut menghapus skornya.
CREATE TABLE scores (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    player_id     INT NOT NULL,
    total_deaths  INT NOT NULL,
    total_time_ms INT NOT NULL,
    created_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_rank (total_deaths, total_time_ms),
    CONSTRAINT fk_score_player FOREIGN KEY (player_id)
        REFERENCES players (id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- Rincian jumlah mati per level untuk tiap run (10 baris per run).
CREATE TABLE level_stats (
    id        INT AUTO_INCREMENT PRIMARY KEY,
    score_id  INT NOT NULL,
    level_no  TINYINT NOT NULL,
    deaths    INT NOT NULL,
    CONSTRAINT fk_level_score FOREIGN KEY (score_id)
        REFERENCES scores (id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ---------------------------------------------------------------- data contoh
INSERT INTO players (name) VALUES ('Rani'), ('Budi'), ('Citra');

INSERT INTO scores (player_id, total_deaths, total_time_ms) VALUES
    (1, 38, 412000),
    (2, 61, 530000),
    (3, 24, 365000);

INSERT INTO level_stats (score_id, level_no, deaths) VALUES
    (1,1,2),(1,2,3),(1,3,4),(1,4,5),(1,5,3),(1,6,6),(1,7,5),(1,8,4),(1,9,3),(1,10,3),
    (2,1,4),(2,2,6),(2,3,7),(2,4,8),(2,5,5),(2,6,9),(2,7,7),(2,8,6),(2,9,5),(2,10,4),
    (3,1,1),(3,2,2),(3,3,3),(3,4,3),(3,5,2),(3,6,4),(3,7,3),(3,8,3),(3,9,2),(3,10,1);
