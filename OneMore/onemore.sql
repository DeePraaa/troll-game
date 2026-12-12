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
