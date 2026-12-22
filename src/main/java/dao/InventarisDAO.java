package dao;

import util.KoneksiDB;
import model.Inventaris;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object untuk tabel inventaris dan pengecekan stok tersedia.
 */
public class InventarisDAO {

    private Inventaris mapRow(ResultSet rs) throws SQLException {
        Inventaris inv = new Inventaris(
                rs.getInt("id_inventaris"),
                rs.getInt("id_kategori"),
                rs.getString("nama_inventaris"),
                rs.getInt("stok"),
                rs.getString("kondisi"),
                rs.getString("lokasi_penyimpanan")
        );
        inv.setNamaKategori(rs.getString("nama_kategori"));
        return inv;
    }

    public List<Inventaris> getAllInventaris() throws SQLException {
        return searchInventaris("", null, null);
    }

    public List<Inventaris> searchInventaris(String keyword, Integer idKategori, String kondisi) throws SQLException {
        String kw = "%" + (keyword == null ? "" : keyword.trim()) + "%";
        StringBuilder sql = new StringBuilder(
                "SELECT i.id_inventaris, i.id_kategori, k.nama_kategori, i.nama_inventaris, " +
                "i.stok, i.kondisi, i.lokasi_penyimpanan " +
                "FROM inventaris i " +
                "JOIN kategori_sarana k ON i.id_kategori = k.id_kategori " +
                "WHERE (i.nama_inventaris ILIKE ? OR i.lokasi_penyimpanan ILIKE ? OR k.nama_kategori ILIKE ?) "
        );
        if (idKategori != null && idKategori > 0) {
            sql.append("AND i.id_kategori = ? ");
        }
        if (kondisi != null && !kondisi.isBlank() && !kondisi.equalsIgnoreCase("Semua")) {
            sql.append("AND i.kondisi = ? ");
        }
        sql.append("ORDER BY i.id_inventaris ASC");

        List<Inventaris> list = new ArrayList<>();
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            int idx = 1;
            ps.setString(idx++, kw);
            ps.setString(idx++, kw);
            ps.setString(idx++, kw);
            if (idKategori != null && idKategori > 0) {
                ps.setInt(idx++, idKategori);
            }
            if (kondisi != null && !kondisi.isBlank() && !kondisi.equalsIgnoreCase("Semua")) {
                ps.setString(idx, kondisi);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public void insertInventaris(Inventaris inv) throws SQLException {
        validateInventaris(inv);
        String sql = "INSERT INTO inventaris (id_kategori, nama_inventaris, stok, kondisi, lokasi_penyimpanan) " +
                "VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, inv.getIdKategori());
            ps.setString(2, inv.getNamaInventaris().trim());
            ps.setInt(3, inv.getStok());
            ps.setString(4, inv.getKondisi());
            ps.setString(5, inv.getLokasiPenyimpanan() == null ? "" : inv.getLokasiPenyimpanan().trim());
            ps.executeUpdate();
        }
    }

    public void updateInventaris(Inventaris inv) throws SQLException {
        validateInventaris(inv);
        String sql = "UPDATE inventaris SET id_kategori = ?, nama_inventaris = ?, stok = ?, kondisi = ?, lokasi_penyimpanan = ? " +
                "WHERE id_inventaris = ?";
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, inv.getIdKategori());
            ps.setString(2, inv.getNamaInventaris().trim());
            ps.setInt(3, inv.getStok());
            ps.setString(4, inv.getKondisi());
            ps.setString(5, inv.getLokasiPenyimpanan() == null ? "" : inv.getLokasiPenyimpanan().trim());
            ps.setInt(6, inv.getIdInventaris());
            ps.executeUpdate();
        }
    }

    public void deleteInventaris(int idInventaris) throws SQLException {
        String checkSql = "SELECT 1 FROM detail_peminjaman_inventaris WHERE id_inventaris = ? LIMIT 1";
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement checkPs = conn.prepareStatement(checkSql)) {
            checkPs.setInt(1, idInventaris);
            try (ResultSet rs = checkPs.executeQuery()) {
                if (rs.next()) {
                    throw new IllegalStateException("Inventaris tidak dapat dihapus karena masih memiliki riwayat peminjaman.");
                }
            }
        }

        String sql = "DELETE FROM inventaris WHERE id_inventaris = ?";
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idInventaris);
            ps.executeUpdate();
        }
    }

    /**
     * Menghitung stok inventaris yang tersedia pada rentang waktu tertentu.
     * Pengajuan dengan status Diajukan atau Diproses belum mengurangi ketersediaan.
     * Hanya status Disetujui dan Dipinjam pada periode bertabrakan yang diperhitungkan.
     */
    public int getStokTersedia(int idInventaris, LocalDateTime mulai, LocalDateTime selesai, Integer excludeIdPengajuan) throws SQLException {
        try (Connection conn = KoneksiDB.getConnection()) {
            return getStokTersedia(conn, idInventaris, mulai, selesai, excludeIdPengajuan);
        }
    }

    public int getStokTersedia(Connection conn, int idInventaris, LocalDateTime mulai, LocalDateTime selesai, Integer excludeIdPengajuan) throws SQLException {
        String invSql = "SELECT stok, kondisi FROM inventaris WHERE id_inventaris = ?";
        int stokFisik = 0;
        String kondisi = null;
        try (PreparedStatement ps = conn.prepareStatement(invSql)) {
            ps.setInt(1, idInventaris);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return 0;
                }
                stokFisik = rs.getInt("stok");
                kondisi = rs.getString("kondisi");
            }
        }

        if (!"Baik".equalsIgnoreCase(kondisi)) {
            return 0;
        }

        StringBuilder usedSql = new StringBuilder(
                "SELECT COALESCE(SUM(d.jumlah), 0) AS terpakai " +
                "FROM detail_peminjaman_inventaris d " +
                "JOIN pengajuan_peminjaman p ON d.id_pengajuan = p.id_pengajuan " +
                "WHERE d.id_inventaris = ? " +
                "AND p.status IN ('Disetujui', 'Dipinjam') " +
                "AND p.tanggal_mulai < ? AND p.tanggal_selesai > ? "
        );
        if (excludeIdPengajuan != null) {
            usedSql.append("AND p.id_pengajuan <> ? ");
        }

        int terpakai = 0;
        try (PreparedStatement ps = conn.prepareStatement(usedSql.toString())) {
            ps.setInt(1, idInventaris);
            ps.setTimestamp(2, Timestamp.valueOf(selesai));
            ps.setTimestamp(3, Timestamp.valueOf(mulai));
            if (excludeIdPengajuan != null) {
                ps.setInt(4, excludeIdPengajuan);
            }
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    terpakai = rs.getInt("terpakai");
                }
            }
        }
        return Math.max(0, stokFisik - terpakai);
    }

    private void validateInventaris(Inventaris inv) {
        if (inv.getIdKategori() <= 0) {
            throw new IllegalArgumentException("Kategori inventaris wajib dipilih.");
        }
        if (inv.getNamaInventaris() == null || inv.getNamaInventaris().isBlank()) {
            throw new IllegalArgumentException("Nama inventaris wajib diisi.");
        }
        if (inv.getStok() < 0) {
            throw new IllegalArgumentException("Stok tidak boleh negatif.");
        }
        if (inv.getKondisi() == null || (!inv.getKondisi().equals("Baik")
                && !inv.getKondisi().equals("Rusak")
                && !inv.getKondisi().equals("Perbaikan"))) {
            throw new IllegalArgumentException("Kondisi harus Baik, Rusak, atau Perbaikan.");
        }
    }
}

