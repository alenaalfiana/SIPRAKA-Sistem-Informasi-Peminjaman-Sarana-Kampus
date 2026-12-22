-- ============================================================================
-- SIPRAKA - Sistem Informasi Peminjaman Sarana Kampus
-- Script Pembuatan Tabel Database PostgreSQL (sipraka_db)
-- ============================================================================
-- Cara menjalankan di psql:
--   1. Buat database (jalankan saat terhubung ke database postgres):
--      CREATE DATABASE sipraka_db WITH ENCODING 'UTF8';
--   2. Hubungkan ke sipraka_db (\c sipraka_db) lalu jalankan script ini.
-- ============================================================================

-- 1. Tabel users
CREATE TABLE IF NOT EXISTS users (
    id_user SERIAL PRIMARY KEY,
    nama VARCHAR(100) NOT NULL,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL CHECK (role IN ('admin', 'petugas', 'peminjam')),
    no_hp VARCHAR(20)
);

-- 2. Tabel kategori_sarana
CREATE TABLE IF NOT EXISTS kategori_sarana (
    id_kategori SERIAL PRIMARY KEY,
    nama_kategori VARCHAR(100) NOT NULL UNIQUE,
    deskripsi TEXT
);

-- 3. Tabel inventaris
CREATE TABLE IF NOT EXISTS inventaris (
    id_inventaris SERIAL PRIMARY KEY,
    id_kategori INT NOT NULL,
    nama_inventaris VARCHAR(100) NOT NULL,
    stok INT NOT NULL DEFAULT 0 CHECK (stok >= 0),
    kondisi VARCHAR(50) NOT NULL CHECK (kondisi IN ('Baik', 'Rusak', 'Perbaikan')),
    lokasi_penyimpanan VARCHAR(100),
    CONSTRAINT fk_inventaris_kategori
        FOREIGN KEY (id_kategori) REFERENCES kategori_sarana(id_kategori)
        ON UPDATE CASCADE ON DELETE RESTRICT
);

-- 4. Tabel ruangan
CREATE TABLE IF NOT EXISTS ruangan (
    id_ruangan SERIAL PRIMARY KEY,
    nama_ruangan VARCHAR(100) NOT NULL UNIQUE,
    kapasitas INT NOT NULL DEFAULT 0 CHECK (kapasitas >= 0),
    fasilitas TEXT,
    kondisi VARCHAR(50) NOT NULL CHECK (kondisi IN ('Baik', 'Perbaikan')),
    lokasi VARCHAR(100)
);

-- 5. Tabel pengajuan_peminjaman
CREATE TABLE IF NOT EXISTS pengajuan_peminjaman (
    id_pengajuan SERIAL PRIMARY KEY,
    id_user INT NOT NULL,
    id_petugas INT NULL,
    nama_kegiatan VARCHAR(150) NOT NULL,
    nama_organisasi VARCHAR(100),
    tujuan TEXT,
    tanggal_pengajuan TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    tanggal_mulai TIMESTAMP NOT NULL,
    tanggal_selesai TIMESTAMP NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'Diajukan' CHECK (
        status IN (
            'Diajukan',
            'Diproses',
            'Disetujui',
            'Ditolak',
            'Dipinjam',
            'Dikembalikan',
            'Selesai',
            'Dibatalkan'
        )
    ),
    catatan TEXT,
    CONSTRAINT chk_tanggal_pengajuan CHECK (tanggal_selesai >= tanggal_mulai),
    CONSTRAINT fk_pengajuan_user
        FOREIGN KEY (id_user) REFERENCES users(id_user)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_pengajuan_petugas
        FOREIGN KEY (id_petugas) REFERENCES users(id_user)
        ON UPDATE CASCADE ON DELETE SET NULL
);

-- 6. Tabel detail_peminjaman_inventaris
CREATE TABLE IF NOT EXISTS detail_peminjaman_inventaris (
    id_detail_inventaris SERIAL PRIMARY KEY,
    id_pengajuan INT NOT NULL,
    id_inventaris INT NOT NULL,
    jumlah INT NOT NULL CHECK (jumlah > 0),
    jumlah_kembali INT NOT NULL DEFAULT 0 CHECK (jumlah_kembali >= 0),
    kondisi_kembali VARCHAR(50),
    CONSTRAINT fk_detail_inv_pengajuan
        FOREIGN KEY (id_pengajuan) REFERENCES pengajuan_peminjaman(id_pengajuan)
        ON UPDATE CASCADE ON DELETE CASCADE,
    CONSTRAINT fk_detail_inv_inventaris
        FOREIGN KEY (id_inventaris) REFERENCES inventaris(id_inventaris)
        ON UPDATE CASCADE ON DELETE RESTRICT
);

-- 7. Tabel detail_peminjaman_ruangan
CREATE TABLE IF NOT EXISTS detail_peminjaman_ruangan (
    id_detail_ruangan SERIAL PRIMARY KEY,
    id_pengajuan INT NOT NULL,
    id_ruangan INT NOT NULL,
    CONSTRAINT fk_detail_rng_pengajuan
        FOREIGN KEY (id_pengajuan) REFERENCES pengajuan_peminjaman(id_pengajuan)
        ON UPDATE CASCADE ON DELETE CASCADE,
    CONSTRAINT fk_detail_rng_ruangan
        FOREIGN KEY (id_ruangan) REFERENCES ruangan(id_ruangan)
        ON UPDATE CASCADE ON DELETE RESTRICT
);

-- 8. Tabel pengembalian (maksimal 1 catatan pengembalian per pengajuan)
CREATE TABLE IF NOT EXISTS pengembalian (
    id_pengembalian SERIAL PRIMARY KEY,
    id_pengajuan INT NOT NULL UNIQUE,
    id_petugas INT NOT NULL,
    tanggal_kembali TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    catatan TEXT,
    status_kondisi VARCHAR(50) NOT NULL,
    CONSTRAINT fk_pengembalian_pengajuan
        FOREIGN KEY (id_pengajuan) REFERENCES pengajuan_peminjaman(id_pengajuan)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_pengembalian_petugas
        FOREIGN KEY (id_petugas) REFERENCES users(id_user)
        ON UPDATE CASCADE ON DELETE RESTRICT
);

-- Indeks untuk mempercepat pengecekan jadwal & pencarian
CREATE INDEX IF NOT EXISTS idx_pengajuan_status ON pengajuan_peminjaman(status);
CREATE INDEX IF NOT EXISTS idx_pengajuan_jadwal ON pengajuan_peminjaman(tanggal_mulai, tanggal_selesai);
CREATE INDEX IF NOT EXISTS idx_detail_inv_pengajuan ON detail_peminjaman_inventaris(id_pengajuan);
CREATE INDEX IF NOT EXISTS idx_detail_rng_pengajuan ON detail_peminjaman_ruangan(id_pengajuan);

-- ============================================================================
-- Data Awal (Seed Data) - Aman dijalankan ulang (Idempotent)
-- Password default (BCrypt):
--   admin    -> admin123
--   petugas  -> petugas123
--   peminjam -> peminjam123
-- ============================================================================
INSERT INTO users (nama, username, password, role, no_hp) VALUES
    ('Administrator Kampus', 'admin', '$2a$10$lnQf/Izpngkvz/8ITqSM/OHvYXucXaFoo8A4odTpZ8fMJ53J7jMO6', 'admin', '081100000001'),
    ('Petugas Sarana Kampus', 'petugas', '$2a$10$E2e700VpehsWG4HWrpYb2O7Y.BJnEUb8qulEgXqk1EmnU5s1nsuZ6', 'petugas', '081100000002'),
    ('Mahasiswa Peminjam', 'peminjam', '$2a$10$xwK/V/qz1JKSINhwc.uO/uZD01rQ3kqWNSlBS3PKvA7yl8s7RfoFu', 'peminjam', '081100000003')
ON CONFLICT (username) DO NOTHING;

INSERT INTO kategori_sarana (nama_kategori, deskripsi) VALUES
    ('Elektronik & Multimedia', 'Proyektor, kamera, dan perangkat presentasi'),
    ('Kabel & Kelistrikan', 'Kabel HDMI, VGA, LAN, terminal/stop kontak, dan kabel roll'),
    ('Audio & Sound System', 'Speaker aktif, mikrofon wireless, dan mixer audio'),
    ('Perlengkapan Acara', 'Meja, kursi tambahan, papan tulis, dan tenda kegiatan')
ON CONFLICT (nama_kategori) DO NOTHING;

INSERT INTO inventaris (id_kategori, nama_inventaris, stok, kondisi, lokasi_penyimpanan)
SELECT k.id_kategori, v.nama_inventaris, v.stok, v.kondisi, v.lokasi_penyimpanan
FROM (VALUES
    ('Elektronik & Multimedia', 'Proyektor Epson EB-X500', 5, 'Baik', 'Gudang Sarana Lt. 1'),
    ('Audio & Sound System', 'Speaker Aktif Portable', 4, 'Baik', 'Ruang Audio Lt. 1'),
    ('Audio & Sound System', 'Mikrofon Wireless', 8, 'Baik', 'Ruang Audio Lt. 1'),
    ('Elektronik & Multimedia', 'Kamera DSLR Dokumentasi', 2, 'Perbaikan', 'Ruang Teknisi'),
    ('Perlengkapan Acara', 'Meja Lipat Panitia', 15, 'Baik', 'Gudang Umum'),
    ('Kabel & Kelistrikan', 'Kabel HDMI 5 Meter', 10, 'Baik', 'Gudang Sarana Lt. 1'),
    ('Kabel & Kelistrikan', 'Kabel HDMI 10 Meter', 6, 'Baik', 'Gudang Sarana Lt. 1'),
    ('Kabel & Kelistrikan', 'Kabel VGA 5 Meter', 8, 'Baik', 'Gudang Sarana Lt. 1'),
    ('Kabel & Kelistrikan', 'Terminal / Stop Kontak 4 Lubang', 12, 'Baik', 'Gudang Sarana Lt. 1'),
    ('Kabel & Kelistrikan', 'Kabel Roll / Extension 15 Meter', 6, 'Baik', 'Gudang Sarana Lt. 1'),
    ('Kabel & Kelistrikan', 'Kabel LAN / UTP Cat6 10 Meter', 10, 'Baik', 'Ruang Teknisi'),
    ('Kabel & Kelistrikan', 'Converter HDMI to VGA', 8, 'Baik', 'Gudang Sarana Lt. 1'),
    ('Kabel & Kelistrikan', 'Kabel Audio Jack 3.5mm to RCA', 5, 'Baik', 'Ruang Audio Lt. 1')
) AS v(nama_kategori, nama_inventaris, stok, kondisi, lokasi_penyimpanan)
JOIN kategori_sarana k ON k.nama_kategori = v.nama_kategori
WHERE NOT EXISTS (
    SELECT 1 FROM inventaris i WHERE i.nama_inventaris = v.nama_inventaris
);

INSERT INTO ruangan (nama_ruangan, kapasitas, fasilitas, kondisi, lokasi) VALUES
    ('Auditorium', 300, 'Panggung, Sound System Utama, AC Sentral, Proyektor Ganda', 'Baik', 'Kampus B2'),
    ('A-401', 40, 'Proyektor, Papan Tulis, AC, Kursi Kuliah', 'Baik', 'Kampus A Lt. 4'),
    ('A-402', 40, 'Proyektor, Papan Tulis, AC, Kursi Kuliah', 'Baik', 'Kampus A Lt. 4'),
    ('A-301', 40, 'Proyektor, Papan Tulis, AC, Kursi Kuliah', 'Baik', 'Kampus A Lt. 3'),
    ('A-101', 40, 'Proyektor, Papan Tulis, AC, Kursi Kuliah', 'Baik', 'Kampus A Lt. 1'),
    ('A-102', 40, 'Proyektor, Papan Tulis, AC, Kursi Kuliah', 'Baik', 'Kampus A Lt. 1'),
    ('B1 101-102', 80, 'Proyektor, Sound System, Papan Tulis, AC, Kursi Kuliah', 'Baik', 'Kampus B1 Lt. 1'),
    ('B3-101', 40, 'Proyektor, Papan Tulis, AC, Kursi Kuliah', 'Baik', 'Kampus B3 Lt. 1'),
    ('B3-102', 40, 'Proyektor, Papan Tulis, AC, Kursi Kuliah', 'Baik', 'Kampus B3 Lt. 1'),
    ('B3-201', 40, 'Proyektor, Papan Tulis, AC, Kursi Kuliah', 'Baik', 'Kampus B3 Lt. 2'),
    ('B3-301', 40, 'Proyektor, Papan Tulis, AC, Kursi Kuliah', 'Baik', 'Kampus B3 Lt. 3'),
    ('B3-302', 40, 'Proyektor, Papan Tulis, AC, Kursi Kuliah', 'Baik', 'Kampus B3 Lt. 3')
ON CONFLICT (nama_ruangan) DO NOTHING;

