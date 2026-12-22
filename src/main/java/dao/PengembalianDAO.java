package dao;

import util.KoneksiDB;
import model.DetailPeminjamanInventaris;
import model.Pengembalian;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object untuk tabel pengembalian dan penyelesaian peminjaman.
 */
public class PengembalianDAO {

    /**
     * Memproses pengembalian sarana dalam satu transaksi database.
     * Mencatat 1 baris pengembalian, memperbarui jumlah_kembali dan kondisi_kembali tiap inventaris,
     * serta mengubah status pengajuan menjadi Dikembalikan (atau langsung Selesai).
     */
    public void prosesPengembalian(
            Pengembalian pengembalian,
            List<DetailPeminjamanInventaris> detailKembaliList,
            boolean langsungSelesai
    ) throws SQLException {
        if (pengembalian.getIdPengajuan() <= 0) {
            throw new IllegalArgumentException("ID pengajuan tidak valid.");
        }
        if (pengembalian.getIdPetugas() <= 0) {
            throw new IllegalArgumentException("ID petugas tidak valid.");
        }
        if (pengembalian.getTanggalKembali() == null) {
            throw new IllegalArgumentException("Tanggal pengembalian wajib diisi.");
        }
        if (pengembalian.getStatusKondisi() == null || pengembalian.getStatusKondisi().isBlank()) {
            throw new IllegalArgumentException("Status kondisi pengembalian wajib dipilih.");
        }

        try (Connection conn = KoneksiDB.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String lockSql = "SELECT status FROM pengajuan_peminjaman WHERE id_pengajuan = ? FOR UPDATE";
                try (PreparedStatement ps = conn.prepareStatement(lockSql)) {
                    ps.setInt(1, pengembalian.getIdPengajuan());
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new IllegalStateException("Data pengajuan tidak ditemukan.");
                        }
                        String status = rs.getString("status");
                        if (!"Dipinjam".equals(status)) {
                            throw new IllegalStateException("Hanya pengajuan berstatus 'Dipinjam' yang dapat diproses pengembaliannya.");
                        }
                    }
                }

                String cekDupSql = "SELECT 1 FROM pengembalian WHERE id_pengajuan = ?";
                try (PreparedStatement ps = conn.prepareStatement(cekDupSql)) {
                    ps.setInt(1, pengembalian.getIdPengajuan());
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            throw new IllegalStateException("Pengajuan ini sudah memiliki catatan pengembalian.");
                        }
                    }
                }

                String insertSql = "INSERT INTO pengembalian (id_pengajuan, id_petugas, tanggal_kembali, catatan, status_kondisi) " +
                        "VALUES (?, ?, ?, ?, ?)";
                try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
                    ps.setInt(1, pengembalian.getIdPengajuan());
                    ps.setInt(2, pengembalian.getIdPetugas());
                    ps.setTimestamp(3, Timestamp.valueOf(pengembalian.getTanggalKembali()));
                    ps.setString(4, pengembalian.getCatatan() == null ? "" : pengembalian.getCatatan().trim());
                    ps.setString(5, pengembalian.getStatusKondisi());
                    ps.executeUpdate();
                }

                if (detailKembaliList != null && !detailKembaliList.isEmpty()) {
                    String updateDetailSql = "UPDATE detail_peminjaman_inventaris " +
                            "SET jumlah_kembali = ?, kondisi_kembali = ? " +
                            "WHERE id_detail_inventaris = ? AND id_pengajuan = ?";
                    try (PreparedStatement ps = conn.prepareStatement(updateDetailSql)) {
                        for (DetailPeminjamanInventaris item : detailKembaliList) {
                            if (item.getJumlahKembali() < 0 || item.getJumlahKembali() > item.getJumlah()) {
                                throw new IllegalArgumentException(
                                        "Jumlah kembali '" + item.getNamaInventaris() + "' harus antara 0 dan " + item.getJumlah() + ".");
                            }
                            ps.setInt(1, item.getJumlahKembali());
                            ps.setString(2, item.getKondisiKembali() == null ? "Baik" : item.getKondisiKembali());
                            ps.setInt(3, item.getIdDetailInventaris());
                            ps.setInt(4, pengembalian.getIdPengajuan());
                            ps.addBatch();
                        }
                        ps.executeBatch();
                    }
                }

                String statusBaru = langsungSelesai ? "Selesai" : "Dikembalikan";
                String updateStatusSql = "UPDATE pengajuan_peminjaman SET status = ? WHERE id_pengajuan = ?";
                try (PreparedStatement ps = conn.prepareStatement(updateStatusSql)) {
                    ps.setString(1, statusBaru);
                    ps.setInt(2, pengembalian.getIdPengajuan());
                    ps.executeUpdate();
                }

                conn.commit();
            } catch (Exception ex) {
                conn.rollback();
                if (ex instanceof SQLException sqlEx) {
                    throw sqlEx;
                }
                if (ex instanceof RuntimeException runEx) {
                    throw runEx;
                }
                throw new SQLException(ex.getMessage(), ex);
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    /**
     * Menandai pengajuan berstatus Dikembalikan menjadi Selesai.
     */
    public void selesaikanPengajuan(int idPengajuan) throws SQLException {
        String sql = "UPDATE pengajuan_peminjaman SET status = 'Selesai' " +
                "WHERE id_pengajuan = ? AND status = 'Dikembalikan'";
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPengajuan);
            int affected = ps.executeUpdate();
            if (affected == 0) {
                throw new IllegalStateException("Hanya pengajuan berstatus 'Dikembalikan' yang dapat ditandai 'Selesai'.");
            }
        }
    }

    public Pengembalian getPengembalianByPengajuan(int idPengajuan) throws SQLException {
        String sql = "SELECT pg.*, u.nama AS nama_petugas, p.nama_kegiatan " +
                "FROM pengembalian pg " +
                "JOIN users u ON pg.id_petugas = u.id_user " +
                "JOIN pengajuan_peminjaman p ON pg.id_pengajuan = p.id_pengajuan " +
                "WHERE pg.id_pengajuan = ?";
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPengajuan);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        }
        return null;
    }

    public List<Pengembalian> getAllPengembalian() throws SQLException {
        String sql = "SELECT pg.*, u.nama AS nama_petugas, p.nama_kegiatan " +
                "FROM pengembalian pg " +
                "JOIN users u ON pg.id_petugas = u.id_user " +
                "JOIN pengajuan_peminjaman p ON pg.id_pengajuan = p.id_pengajuan " +
                "ORDER BY pg.id_pengembalian DESC";
        List<Pengembalian> list = new ArrayList<>();
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    private Pengembalian mapRow(ResultSet rs) throws SQLException {
        Pengembalian pg = new Pengembalian();
        pg.setIdPengembalian(rs.getInt("id_pengembalian"));
        pg.setIdPengajuan(rs.getInt("id_pengajuan"));
        pg.setIdPetugas(rs.getInt("id_petugas"));
        pg.setNamaPetugas(rs.getString("nama_petugas"));
        pg.setNamaKegiatan(rs.getString("nama_kegiatan"));
        Timestamp tk = rs.getTimestamp("tanggal_kembali");
        pg.setTanggalKembali(tk != null ? tk.toLocalDateTime() : null);
        pg.setCatatan(rs.getString("catatan"));
        pg.setStatusKondisi(rs.getString("status_kondisi"));
        return pg;
    }
}

