CREATE DATABASE IF NOT EXISTS reading_tracker;
USE reading_tracker;

CREATE TABLE IF NOT EXISTS buku (
    id INT AUTO_INCREMENT PRIMARY KEY,
    judul VARCHAR(150) NOT NULL,
    total_halaman INT NOT NULL,
    halaman_terakhir INT NOT NULL DEFAULT 0
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS catatan (
    id INT AUTO_INCREMENT PRIMARY KEY,
    buku_id INT NOT NULL,
    dari INT NOT NULL,
    sampai INT NOT NULL,
    FOREIGN KEY (buku_id) REFERENCES buku(id)
) ENGINE=InnoDB;
