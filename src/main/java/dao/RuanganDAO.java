package dao;

import util.KoneksiDB;
import model.Ruangan;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object untuk tabel ruangan dan pengecekan bentrok jadwal.
 */
public class RuanganDAO {

    private Ruangan mapRow(ResultSet rs) throws SQLException {
        return new Ruangan(
                rs.getInt("id_ruangan"),
                rs.getString("nama_ruangan"),
                rs.getInt("kapasitas"),
                rs.getString("fasilitas"),
                rs.getString("kondisi"),
                rs.getString("lokasi")
        );
    }

    public List<Ruangan> getAllRuangan() throws SQLException {
        return searchRuangan("", null);
    }

    public List<Ruangan> searchRuangan(String keyword, String kondisi) throws SQLException {
        String kw = "%" + (keyword == null ? "" : keyword.trim()) + "%";
        StringBuilder sql = new StringBuilder(
                "SELECT id_ruangan, nama_ruangan, kapasitas, fasilitas, kondisi, lokasi " +
                "FROM ruangan " +
                "WHERE (nama_ruangan ILIKE ? OR fasilitas ILIKE ? OR lokasi ILIKE ?) "
        );
        if (kondisi != null && !kondisi.isBlank() && !kondisi.equalsIgnoreCase("Semua")) {
            sql.append("AND kondisi = ? ");
        }
        sql.append("ORDER BY id_ruangan ASC");

        List<Ruangan> list = new ArrayList<>();
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            ps.setString(1, kw);
            ps.setString(2, kw);
            ps.setString(3, kw);
            if (kondisi != null && !kondisi.isBlank() && !kondisi.equalsIgnoreCase("Semua")) {
                ps.setString(4, kondisi);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public boolean isNamaExists(String namaRuangan, Integer excludeId) throws SQLException {
        String sql = excludeId == null
                ? "SELECT 1 FROM ruangan WHERE LOWER(nama_ruangan) = LOWER(?)"
                : "SELECT 1 FROM ruangan WHERE LOWER(nama_ruangan) = LOWER(?) AND id_ruangan <> ?";
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, namaRuangan.trim());
            if (excludeId != null) {
                ps.setInt(2, excludeId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public void insertRuangan(Ruangan r) throws SQLException {
        validateRuangan(r);
        if (isNamaExists(r.getNamaRuangan(), null)) {
            throw new IllegalArgumentException("Nama ruangan '" + r.getNamaRuangan().trim() + "' sudah terdaftar.");
        }
        String sql = "INSERT INTO ruangan (nama_ruangan, kapasitas, fasilitas, kondisi, lokasi) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, r.getNamaRuangan().trim());
            ps.setInt(2, r.getKapasitas());
            ps.setString(3, r.getFasilitas() == null ? "" : r.getFasilitas().trim());
            ps.setString(4, r.getKondisi());
            ps.setString(5, r.getLokasi() == null ? "" : r.getLokasi().trim());
            ps.executeUpdate();
        }
    }

    public void updateRuangan(Ruangan r) throws SQLException {
        validateRuangan(r);
        if (isNamaExists(r.getNamaRuangan(), r.getIdRuangan())) {
            throw new IllegalArgumentException("Nama ruangan sudah digunakan ruangan lain.");
        }
        String sql = "UPDATE ruangan SET nama_ruangan = ?, kapasitas = ?, fasilitas = ?, kondisi = ?, lokasi = ? " +
                "WHERE id_ruangan = ?";
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, r.getNamaRuangan().trim());
            ps.setInt(2, r.getKapasitas());
            ps.setString(3, r.getFasilitas() == null ? "" : r.getFasilitas().trim());
            ps.setString(4, r.getKondisi());
            ps.setString(5, r.getLokasi() == null ? "" : r.getLokasi().trim());
            ps.setInt(6, r.getIdRuangan());
            ps.executeUpdate();
        }
    }

    public void deleteRuangan(int idRuangan) throws SQLException {
        String checkSql = "SELECT 1 FROM detail_peminjaman_ruangan WHERE id_ruangan = ? LIMIT 1";
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement checkPs = conn.prepareStatement(checkSql)) {
            checkPs.setInt(1, idRuangan);
            try (ResultSet rs = checkPs.executeQuery()) {
                if (rs.next()) {
                    throw new IllegalStateException("Ruangan tidak dapat dihapus karena masih memiliki riwayat peminjaman.");
                }
            }
        }

        String sql = "DELETE FROM ruangan WHERE id_ruangan = ?";
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idRuangan);
            ps.executeUpdate();
        }
    }

    /**
     * Memeriksa apakah ruangan berstatus Baik dan tidak memiliki jadwal bentrok
     * dengan pengajuan berstatus Disetujui atau Dipinjam.
     */
    public boolean isRuanganTersedia(int idRuangan, LocalDateTime mulai, LocalDateTime selesai, Integer excludeIdPengajuan) throws SQLException {
        try (Connection conn = KoneksiDB.getConnection()) {
            return isRuanganTersedia(conn, idRuangan, mulai, selesai, excludeIdPengajuan);
        }
    }

    public boolean isRuanganTersedia(Connection conn, int idRuangan, LocalDateTime mulai, LocalDateTime selesai, Integer excludeIdPengajuan) throws SQLException {
        String roomSql = "SELECT kondisi FROM ruangan WHERE id_ruangan = ?";
        try (PreparedStatement ps = conn.prepareStatement(roomSql)) {
            ps.setInt(1, idRuangan);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return false;
                }
                if (!"Baik".equalsIgnoreCase(rs.getString("kondisi"))) {
                    return false;
                }
            }
        }

        StringBuilder conflictSql = new StringBuilder(
                "SELECT 1 FROM detail_peminjaman_ruangan d " +
                "JOIN pengajuan_peminjaman p ON d.id_pengajuan = p.id_pengajuan " +
                "WHERE d.id_ruangan = ? " +
                "AND p.status IN ('Disetujui', 'Dipinjam') " +
                "AND p.tanggal_mulai < ? AND p.tanggal_selesai > ? "
        );
        if (excludeIdPengajuan != null) {
            conflictSql.append("AND p.id_pengajuan <> ? ");
        }
        conflictSql.append("LIMIT 1");

        try (PreparedStatement ps = conn.prepareStatement(conflictSql.toString())) {
            ps.setInt(1, idRuangan);
            ps.setTimestamp(2, Timestamp.valueOf(selesai));
            ps.setTimestamp(3, Timestamp.valueOf(mulai));
            if (excludeIdPengajuan != null) {
                ps.setInt(4, excludeIdPengajuan);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return !rs.next();
            }
        }
    }

    private void validateRuangan(Ruangan r) {
        if (r.getNamaRuangan() == null || r.getNamaRuangan().isBlank()) {
            throw new IllegalArgumentException("Nama ruangan wajib diisi.");
        }
        if (r.getKapasitas() < 0) {
            throw new IllegalArgumentException("Kapasitas ruangan tidak boleh negatif.");
        }
        if (r.getKondisi() == null || (!r.getKondisi().equals("Baik") && !r.getKondisi().equals("Perbaikan"))) {
            throw new IllegalArgumentException("Kondisi ruangan harus Baik atau Perbaikan.");
        }
    }
}

