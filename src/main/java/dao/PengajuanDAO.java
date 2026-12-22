package dao;

import util.KoneksiDB;
import model.DetailPeminjamanInventaris;
import model.DetailPeminjamanRuangan;
import model.PengajuanPeminjaman;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Data Access Object untuk pengajuan_peminjaman dan tabel detailnya.
 * Menerapkan transaksi database (commit/rollback) pada pengajuan dan persetujuan.
 */
public class PengajuanDAO {

    private final InventarisDAO inventarisDAO = new InventarisDAO();
    private final RuanganDAO ruanganDAO = new RuanganDAO();

    private PengajuanPeminjaman mapRow(ResultSet rs) throws SQLException {
        PengajuanPeminjaman p = new PengajuanPeminjaman();
        p.setIdPengajuan(rs.getInt("id_pengajuan"));
        p.setIdUser(rs.getInt("id_user"));
        int idPetugasVal = rs.getInt("id_petugas");
        p.setIdPetugas(rs.wasNull() ? null : idPetugasVal);
        p.setNamaPeminjam(rs.getString("nama_peminjam"));
        p.setNamaPetugas(rs.getString("nama_petugas"));
        p.setNamaKegiatan(rs.getString("nama_kegiatan"));
        p.setNamaOrganisasi(rs.getString("nama_organisasi"));
        p.setTujuan(rs.getString("tujuan"));
        Timestamp tPengajuan = rs.getTimestamp("tanggal_pengajuan");
        Timestamp tMulai = rs.getTimestamp("tanggal_mulai");
        Timestamp tSelesai = rs.getTimestamp("tanggal_selesai");
        p.setTanggalPengajuan(tPengajuan != null ? tPengajuan.toLocalDateTime() : null);
        p.setTanggalMulai(tMulai != null ? tMulai.toLocalDateTime() : null);
        p.setTanggalSelesai(tSelesai != null ? tSelesai.toLocalDateTime() : null);
        p.setStatus(rs.getString("status"));
        p.setCatatan(rs.getString("catatan"));
        return p;
    }

    public int createPengajuan(
            PengajuanPeminjaman pengajuan,
            List<DetailPeminjamanInventaris> items,
            List<DetailPeminjamanRuangan> rooms
    ) throws SQLException {
        validatePengajuanInput(pengajuan, items, rooms);

        try (Connection conn = KoneksiDB.getConnection()) {
            conn.setAutoCommit(false);
            try {
                // Validasi ketersediaan awal sebelum menyimpan pengajuan
                for (DetailPeminjamanInventaris item : items) {
                    int tersedia = inventarisDAO.getStokTersedia(
                            conn, item.getIdInventaris(),
                            pengajuan.getTanggalMulai(), pengajuan.getTanggalSelesai(), null);
                    if (tersedia <= 0) {
                        throw new IllegalStateException(
                                "Inventaris '" + item.getNamaInventaris() + "' tidak tersedia atau kondisinya Rusak/Perbaikan pada jadwal tersebut.");
                    }
                    if (item.getJumlah() > tersedia) {
                        throw new IllegalStateException(
                                "Jumlah pengajuan '" + item.getNamaInventaris() + "' (" + item.getJumlah() +
                                ") melebihi stok tersedia (" + tersedia + ").");
                    }
                }

                for (DetailPeminjamanRuangan room : rooms) {
                    boolean tersedia = ruanganDAO.isRuanganTersedia(
                            conn, room.getIdRuangan(),
                            pengajuan.getTanggalMulai(), pengajuan.getTanggalSelesai(), null);
                    if (!tersedia) {
                        throw new IllegalStateException(
                                "Ruangan '" + room.getNamaRuangan() + "' sedang dalam perbaikan atau jadwalnya bentrok dengan peminjaman lain.");
                    }
                }

                String insertSql = "INSERT INTO pengajuan_peminjaman " +
                        "(id_user, nama_kegiatan, nama_organisasi, tujuan, tanggal_pengajuan, tanggal_mulai, tanggal_selesai, status, catatan) " +
                        "VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP, ?, ?, 'Diajukan', ?) RETURNING id_pengajuan";

                int generatedId;
                try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
                    ps.setInt(1, pengajuan.getIdUser());
                    ps.setString(2, pengajuan.getNamaKegiatan().trim());
                    ps.setString(3, pengajuan.getNamaOrganisasi() == null ? "" : pengajuan.getNamaOrganisasi().trim());
                    ps.setString(4, pengajuan.getTujuan() == null ? "" : pengajuan.getTujuan().trim());
                    ps.setTimestamp(5, Timestamp.valueOf(pengajuan.getTanggalMulai()));
                    ps.setTimestamp(6, Timestamp.valueOf(pengajuan.getTanggalSelesai()));
                    ps.setString(7, pengajuan.getCatatan() == null ? "" : pengajuan.getCatatan().trim());
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("Gagal memperoleh ID pengajuan baru.");
                        }
                        generatedId = rs.getInt(1);
                    }
                }

                String invDetailSql = "INSERT INTO detail_peminjaman_inventaris " +
                        "(id_pengajuan, id_inventaris, jumlah, jumlah_kembali, kondisi_kembali) VALUES (?, ?, ?, 0, NULL)";
                try (PreparedStatement ps = conn.prepareStatement(invDetailSql)) {
                    for (DetailPeminjamanInventaris item : items) {
                        ps.setInt(1, generatedId);
                        ps.setInt(2, item.getIdInventaris());
                        ps.setInt(3, item.getJumlah());
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }

                String roomDetailSql = "INSERT INTO detail_peminjaman_ruangan (id_pengajuan, id_ruangan) VALUES (?, ?)";
                try (PreparedStatement ps = conn.prepareStatement(roomDetailSql)) {
                    for (DetailPeminjamanRuangan room : rooms) {
                        ps.setInt(1, generatedId);
                        ps.setInt(2, room.getIdRuangan());
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }

                conn.commit();
                return generatedId;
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

    public List<PengajuanPeminjaman> getAllPengajuan(String keyword, String statusFilter, Integer filterUserId) throws SQLException {
        String kw = "%" + (keyword == null ? "" : keyword.trim()) + "%";
        StringBuilder sql = new StringBuilder(
                "SELECT p.*, u.nama AS nama_peminjam, pt.nama AS nama_petugas " +
                "FROM pengajuan_peminjaman p " +
                "JOIN users u ON p.id_user = u.id_user " +
                "LEFT JOIN users pt ON p.id_petugas = pt.id_user " +
                "WHERE (p.nama_kegiatan ILIKE ? OR p.nama_organisasi ILIKE ? OR u.nama ILIKE ? OR CAST(p.id_pengajuan AS TEXT) ILIKE ?) "
        );
        if (statusFilter != null && !statusFilter.isBlank() && !statusFilter.equalsIgnoreCase("Semua")) {
            sql.append("AND p.status = ? ");
        }
        if (filterUserId != null && filterUserId > 0) {
            sql.append("AND p.id_user = ? ");
        }
        sql.append("ORDER BY p.id_pengajuan DESC");

        List<PengajuanPeminjaman> list = new ArrayList<>();
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            int idx = 1;
            ps.setString(idx++, kw);
            ps.setString(idx++, kw);
            ps.setString(idx++, kw);
            ps.setString(idx++, kw);
            if (statusFilter != null && !statusFilter.isBlank() && !statusFilter.equalsIgnoreCase("Semua")) {
                ps.setString(idx++, statusFilter);
            }
            if (filterUserId != null && filterUserId > 0) {
                ps.setInt(idx, filterUserId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public PengajuanPeminjaman getPengajuanById(int idPengajuan) throws SQLException {
        String sql = "SELECT p.*, u.nama AS nama_peminjam, pt.nama AS nama_petugas " +
                "FROM pengajuan_peminjaman p " +
                "JOIN users u ON p.id_user = u.id_user " +
                "LEFT JOIN users pt ON p.id_petugas = pt.id_user " +
                "WHERE p.id_pengajuan = ?";
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPengajuan);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    public List<DetailPeminjamanInventaris> getDetailInventaris(int idPengajuan) throws SQLException {
        String sql = "SELECT d.id_detail_inventaris, d.id_pengajuan, d.id_inventaris, " +
                "i.nama_inventaris, i.lokasi_penyimpanan, d.jumlah, d.jumlah_kembali, d.kondisi_kembali " +
                "FROM detail_peminjaman_inventaris d " +
                "JOIN inventaris i ON d.id_inventaris = i.id_inventaris " +
                "WHERE d.id_pengajuan = ? ORDER BY d.id_detail_inventaris ASC";
        List<DetailPeminjamanInventaris> list = new ArrayList<>();
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPengajuan);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    DetailPeminjamanInventaris d = new DetailPeminjamanInventaris();
                    d.setIdDetailInventaris(rs.getInt("id_detail_inventaris"));
                    d.setIdPengajuan(rs.getInt("id_pengajuan"));
                    d.setIdInventaris(rs.getInt("id_inventaris"));
                    d.setNamaInventaris(rs.getString("nama_inventaris"));
                    d.setLokasiPenyimpanan(rs.getString("lokasi_penyimpanan"));
                    d.setJumlah(rs.getInt("jumlah"));
                    d.setJumlahKembali(rs.getInt("jumlah_kembali"));
                    d.setKondisiKembali(rs.getString("kondisi_kembali"));
                    list.add(d);
                }
            }
        }
        return list;
    }

    public List<DetailPeminjamanRuangan> getDetailRuangan(int idPengajuan) throws SQLException {
        String sql = "SELECT d.id_detail_ruangan, d.id_pengajuan, d.id_ruangan, " +
                "r.nama_ruangan, r.lokasi, r.kapasitas " +
                "FROM detail_peminjaman_ruangan d " +
                "JOIN ruangan r ON d.id_ruangan = r.id_ruangan " +
                "WHERE d.id_pengajuan = ? ORDER BY d.id_detail_ruangan ASC";
        List<DetailPeminjamanRuangan> list = new ArrayList<>();
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPengajuan);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    DetailPeminjamanRuangan d = new DetailPeminjamanRuangan();
                    d.setIdDetailRuangan(rs.getInt("id_detail_ruangan"));
                    d.setIdPengajuan(rs.getInt("id_pengajuan"));
                    d.setIdRuangan(rs.getInt("id_ruangan"));
                    d.setNamaRuangan(rs.getString("nama_ruangan"));
                    d.setLokasiRuangan(rs.getString("lokasi"));
                    d.setKapasitas(rs.getInt("kapasitas"));
                    list.add(d);
                }
            }
        }
        return list;
    }

    /**
     * Mengubah status dari Diajukan -> Diproses oleh petugas.
     */
    public void tandaiDiproses(int idPengajuan, int idPetugas, String catatan) throws SQLException {
        String sql = "UPDATE pengajuan_peminjaman SET status = 'Diproses', id_petugas = ?, catatan = ? " +
                "WHERE id_pengajuan = ? AND status = 'Diajukan'";
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPetugas);
            ps.setString(2, catatan == null ? "" : catatan.trim());
            ps.setInt(3, idPengajuan);
            int affected = ps.executeUpdate();
            if (affected == 0) {
                throw new IllegalStateException("Hanya pengajuan berstatus 'Diajukan' yang dapat ditandai 'Diproses'.");
            }
        }
    }

    /**
     * Menyetujui pengajuan dalam transaksi database (commit/rollback) dan row lock
     * agar tidak terjadi konflik stok atau bentrok jadwal ruangan saat diproses bersamaan.
     */
    public void setujuiPengajuan(int idPengajuan, int idPetugas, String catatan) throws SQLException {
        try (Connection conn = KoneksiDB.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String lockPengajuanSql = "SELECT id_pengajuan, tanggal_mulai, tanggal_selesai, status " +
                        "FROM pengajuan_peminjaman WHERE id_pengajuan = ? FOR UPDATE";
                LocalDateTime mulai;
                LocalDateTime selesai;
                String status;
                try (PreparedStatement ps = conn.prepareStatement(lockPengajuanSql)) {
                    ps.setInt(1, idPengajuan);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new IllegalStateException("Pengajuan tidak ditemukan.");
                        }
                        mulai = rs.getTimestamp("tanggal_mulai").toLocalDateTime();
                        selesai = rs.getTimestamp("tanggal_selesai").toLocalDateTime();
                        status = rs.getString("status");
                    }
                }

                if (!"Diajukan".equals(status) && !"Diproses".equals(status)) {
                    throw new IllegalStateException("Pengajuan berstatus '" + status + "' tidak dapat disetujui.");
                }
                if (!selesai.isAfter(mulai)) {
                    throw new IllegalStateException("Tanggal selesai tidak boleh lebih awal atau sama dengan tanggal mulai.");
                }

                List<DetailPeminjamanInventaris> invDetails = getDetailInventaris(conn, idPengajuan);
                invDetails.sort(Comparator.comparingInt(DetailPeminjamanInventaris::getIdInventaris));

                // Kunci baris inventaris secara berurutan lalu cek ketersediaan ulang
                String lockInvSql = "SELECT id_inventaris, nama_inventaris, kondisi FROM inventaris WHERE id_inventaris = ? FOR UPDATE";
                for (DetailPeminjamanInventaris item : invDetails) {
                    try (PreparedStatement ps = conn.prepareStatement(lockInvSql)) {
                        ps.setInt(1, item.getIdInventaris());
                        try (ResultSet rs = ps.executeQuery()) {
                            if (!rs.next()) {
                                throw new IllegalStateException("Data inventaris tidak ditemukan.");
                            }
                            String kondisi = rs.getString("kondisi");
                            if (!"Baik".equalsIgnoreCase(kondisi)) {
                                throw new IllegalStateException("Inventaris '" + item.getNamaInventaris() + "' sedang " + kondisi + ".");
                            }
                        }
                    }
                    int tersedia = inventarisDAO.getStokTersedia(conn, item.getIdInventaris(), mulai, selesai, idPengajuan);
                    if (item.getJumlah() > tersedia) {
                        throw new IllegalStateException(
                                "Stok tersedia '" + item.getNamaInventaris() + "' pada jadwal ini tinggal " + tersedia +
                                        " (diminta " + item.getJumlah() + ").");
                    }
                }

                List<DetailPeminjamanRuangan> roomDetails = getDetailRuangan(conn, idPengajuan);
                roomDetails.sort(Comparator.comparingInt(DetailPeminjamanRuangan::getIdRuangan));

                // Kunci baris ruangan secara berurutan lalu cek bentrok jadwal ulang
                String lockRoomSql = "SELECT id_ruangan, nama_ruangan, kondisi FROM ruangan WHERE id_ruangan = ? FOR UPDATE";
                for (DetailPeminjamanRuangan room : roomDetails) {
                    try (PreparedStatement ps = conn.prepareStatement(lockRoomSql)) {
                        ps.setInt(1, room.getIdRuangan());
                        try (ResultSet rs = ps.executeQuery()) {
                            if (!rs.next()) {
                                throw new IllegalStateException("Data ruangan tidak ditemukan.");
                            }
                            String kondisi = rs.getString("kondisi");
                            if (!"Baik".equalsIgnoreCase(kondisi)) {
                                throw new IllegalStateException("Ruangan '" + room.getNamaRuangan() + "' sedang " + kondisi + ".");
                            }
                        }
                    }
                    if (!ruanganDAO.isRuanganTersedia(conn, room.getIdRuangan(), mulai, selesai, idPengajuan)) {
                        throw new IllegalStateException(
                                "Jadwal ruangan '" + room.getNamaRuangan() + "' bentrok dengan pengajuan lain yang sudah disetujui/dipinjam.");
                    }
                }

                String updateSql = "UPDATE pengajuan_peminjaman SET status = 'Disetujui', id_petugas = ?, catatan = ? " +
                        "WHERE id_pengajuan = ?";
                try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
                    ps.setInt(1, idPetugas);
                    ps.setString(2, catatan == null ? "" : catatan.trim());
                    ps.setInt(3, idPengajuan);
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

    public void tolakPengajuan(int idPengajuan, int idPetugas, String catatan) throws SQLException {
        if (catatan == null || catatan.isBlank()) {
            throw new IllegalArgumentException("Harap isi catatan alasan penolakan.");
        }
        String sql = "UPDATE pengajuan_peminjaman SET status = 'Ditolak', id_petugas = ?, catatan = ? " +
                "WHERE id_pengajuan = ? AND status IN ('Diajukan', 'Diproses')";
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPetugas);
            ps.setString(2, catatan.trim());
            ps.setInt(3, idPengajuan);
            int affected = ps.executeUpdate();
            if (affected == 0) {
                throw new IllegalStateException("Hanya pengajuan berstatus 'Diajukan' atau 'Diproses' yang dapat ditolak.");
            }
        }
    }

    public void serahkanSarana(int idPengajuan, int idPetugas, String catatan) throws SQLException {
        String sql = "UPDATE pengajuan_peminjaman SET status = 'Dipinjam', id_petugas = ?, catatan = ? " +
                "WHERE id_pengajuan = ? AND status = 'Disetujui'";
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPetugas);
            ps.setString(2, catatan == null ? "" : catatan.trim());
            ps.setInt(3, idPengajuan);
            int affected = ps.executeUpdate();
            if (affected == 0) {
                throw new IllegalStateException("Hanya pengajuan berstatus 'Disetujui' yang dapat diserahkan (Dipinjam).");
            }
        }
    }

    public void batalkanPengajuan(int idPengajuan, int idUser) throws SQLException {
        String sql = "UPDATE pengajuan_peminjaman SET status = 'Dibatalkan' " +
                "WHERE id_pengajuan = ? AND id_user = ? AND status IN ('Diajukan', 'Diproses', 'Disetujui')";
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPengajuan);
            ps.setInt(2, idUser);
            int affected = ps.executeUpdate();
            if (affected == 0) {
                throw new IllegalStateException("Pengajuan tidak dapat dibatalkan (sudah dipinjam, selesai, atau bukan milik Anda).");
            }
        }
    }

    /**
     * Ringkasan angka untuk halaman Dashboard.
     */
    public Map<String, Integer> getDashboardStats(Integer filterUserId) throws SQLException {
        Map<String, Integer> stats = new HashMap<>();
        try (Connection conn = KoneksiDB.getConnection()) {
            stats.put("inventaris", queryCount(conn, "SELECT COUNT(*) FROM inventaris", null));
            stats.put("ruangan", queryCount(conn, "SELECT COUNT(*) FROM ruangan", null));

            if (filterUserId != null && filterUserId > 0) {
                stats.put("pengajuan", queryCount(conn, "SELECT COUNT(*) FROM pengajuan_peminjaman WHERE id_user = ?", filterUserId));
                stats.put("menunggu", queryCount(conn, "SELECT COUNT(*) FROM pengajuan_peminjaman WHERE id_user = ? AND status IN ('Diajukan', 'Diproses')", filterUserId));
                stats.put("berlangsung", queryCount(conn, "SELECT COUNT(*) FROM pengajuan_peminjaman WHERE id_user = ? AND status IN ('Disetujui', 'Dipinjam')", filterUserId));
            } else {
                stats.put("pengajuan", queryCount(conn, "SELECT COUNT(*) FROM pengajuan_peminjaman", null));
                stats.put("menunggu", queryCount(conn, "SELECT COUNT(*) FROM pengajuan_peminjaman WHERE status IN ('Diajukan', 'Diproses')", null));
                stats.put("berlangsung", queryCount(conn, "SELECT COUNT(*) FROM pengajuan_peminjaman WHERE status IN ('Disetujui', 'Dipinjam')", null));
            }
        }
        return stats;
    }

    private int queryCount(Connection conn, String sql, Integer param) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            if (param != null) {
                ps.setInt(1, param);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private List<DetailPeminjamanInventaris> getDetailInventaris(Connection conn, int idPengajuan) throws SQLException {
        String sql = "SELECT d.id_detail_inventaris, d.id_pengajuan, d.id_inventaris, " +
                "i.nama_inventaris, i.lokasi_penyimpanan, d.jumlah, d.jumlah_kembali, d.kondisi_kembali " +
                "FROM detail_peminjaman_inventaris d " +
                "JOIN inventaris i ON d.id_inventaris = i.id_inventaris " +
                "WHERE d.id_pengajuan = ? ORDER BY d.id_detail_inventaris ASC";
        List<DetailPeminjamanInventaris> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPengajuan);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    DetailPeminjamanInventaris d = new DetailPeminjamanInventaris();
                    d.setIdDetailInventaris(rs.getInt("id_detail_inventaris"));
                    d.setIdPengajuan(rs.getInt("id_pengajuan"));
                    d.setIdInventaris(rs.getInt("id_inventaris"));
                    d.setNamaInventaris(rs.getString("nama_inventaris"));
                    d.setLokasiPenyimpanan(rs.getString("lokasi_penyimpanan"));
                    d.setJumlah(rs.getInt("jumlah"));
                    d.setJumlahKembali(rs.getInt("jumlah_kembali"));
                    d.setKondisiKembali(rs.getString("kondisi_kembali"));
                    list.add(d);
                }
            }
        }
        return list;
    }

    private List<DetailPeminjamanRuangan> getDetailRuangan(Connection conn, int idPengajuan) throws SQLException {
        String sql = "SELECT d.id_detail_ruangan, d.id_pengajuan, d.id_ruangan, " +
                "r.nama_ruangan, r.lokasi, r.kapasitas " +
                "FROM detail_peminjaman_ruangan d " +
                "JOIN ruangan r ON d.id_ruangan = r.id_ruangan " +
                "WHERE d.id_pengajuan = ? ORDER BY d.id_detail_ruangan ASC";
        List<DetailPeminjamanRuangan> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPengajuan);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    DetailPeminjamanRuangan d = new DetailPeminjamanRuangan();
                    d.setIdDetailRuangan(rs.getInt("id_detail_ruangan"));
                    d.setIdPengajuan(rs.getInt("id_pengajuan"));
                    d.setIdRuangan(rs.getInt("id_ruangan"));
                    d.setNamaRuangan(rs.getString("nama_ruangan"));
                    d.setLokasiRuangan(rs.getString("lokasi"));
                    d.setKapasitas(rs.getInt("kapasitas"));
                    list.add(d);
                }
            }
        }
        return list;
    }

    private void validatePengajuanInput(
            PengajuanPeminjaman p,
            List<DetailPeminjamanInventaris> items,
            List<DetailPeminjamanRuangan> rooms
    ) {
        if (p.getIdUser() <= 0) {
            throw new IllegalArgumentException("Peminjam tidak valid.");
        }
        if (p.getNamaKegiatan() == null || p.getNamaKegiatan().isBlank()) {
            throw new IllegalArgumentException("Nama kegiatan wajib diisi.");
        }
        if (p.getTanggalMulai() == null || p.getTanggalSelesai() == null) {
            throw new IllegalArgumentException("Tanggal mulai dan tanggal selesai wajib diisi.");
        }
        if (p.getTanggalSelesai().isBefore(p.getTanggalMulai()) || p.getTanggalSelesai().equals(p.getTanggalMulai())) {
            throw new IllegalArgumentException("Tanggal selesai harus lebih akhir daripada tanggal mulai.");
        }
        boolean hasItems = items != null && !items.isEmpty();
        boolean hasRooms = rooms != null && !rooms.isEmpty();
        if (!hasItems && !hasRooms) {
            throw new IllegalArgumentException("Pilih minimal satu inventaris atau satu ruangan untuk diajukan.");
        }

        if (hasItems) {
            Set<Integer> seenInv = new HashSet<>();
            for (DetailPeminjamanInventaris item : items) {
                if (item.getJumlah() <= 0) {
                    throw new IllegalArgumentException("Jumlah inventaris yang dipinjam harus lebih dari 0.");
                }
                if (!seenInv.add(item.getIdInventaris())) {
                    throw new IllegalArgumentException("Inventaris yang sama tidak boleh ditambahkan dua kali dalam satu pengajuan.");
                }
            }
        }
        if (hasRooms) {
            Set<Integer> seenRoom = new HashSet<>();
            for (DetailPeminjamanRuangan room : rooms) {
                if (!seenRoom.add(room.getIdRuangan())) {
                    throw new IllegalArgumentException("Ruangan yang sama tidak boleh dipilih dua kali dalam satu pengajuan.");
                }
            }
        }
    }
}

