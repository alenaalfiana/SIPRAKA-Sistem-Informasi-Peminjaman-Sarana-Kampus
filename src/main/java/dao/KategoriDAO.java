package dao;

import util.KoneksiDB;
import model.KategoriSarana;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object untuk tabel kategori_sarana.
 */
public class KategoriDAO {

    private KategoriSarana mapRow(ResultSet rs) throws SQLException {
        return new KategoriSarana(
                rs.getInt("id_kategori"),
                rs.getString("nama_kategori"),
                rs.getString("deskripsi")
        );
    }

    public List<KategoriSarana> getAllKategori() throws SQLException {
        String sql = "SELECT id_kategori, nama_kategori, deskripsi FROM kategori_sarana ORDER BY id_kategori ASC";
        List<KategoriSarana> list = new ArrayList<>();
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    public List<KategoriSarana> searchKategori(String keyword) throws SQLException {
        String kw = "%" + (keyword == null ? "" : keyword.trim()) + "%";
        String sql = "SELECT id_kategori, nama_kategori, deskripsi FROM kategori_sarana " +
                "WHERE nama_kategori ILIKE ? OR deskripsi ILIKE ? ORDER BY id_kategori ASC";
        List<KategoriSarana> list = new ArrayList<>();
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, kw);
            ps.setString(2, kw);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public boolean isNamaExists(String namaKategori, Integer excludeId) throws SQLException {
        String sql = excludeId == null
                ? "SELECT 1 FROM kategori_sarana WHERE LOWER(nama_kategori) = LOWER(?)"
                : "SELECT 1 FROM kategori_sarana WHERE LOWER(nama_kategori) = LOWER(?) AND id_kategori <> ?";
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, namaKategori.trim());
            if (excludeId != null) {
                ps.setInt(2, excludeId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public void insertKategori(KategoriSarana kategori) throws SQLException {
        if (kategori.getNamaKategori() == null || kategori.getNamaKategori().isBlank()) {
            throw new IllegalArgumentException("Nama kategori wajib diisi.");
        }
        if (isNamaExists(kategori.getNamaKategori(), null)) {
            throw new IllegalArgumentException("Kategori '" + kategori.getNamaKategori().trim() + "' sudah ada.");
        }
        String sql = "INSERT INTO kategori_sarana (nama_kategori, deskripsi) VALUES (?, ?)";
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, kategori.getNamaKategori().trim());
            ps.setString(2, kategori.getDeskripsi() == null ? "" : kategori.getDeskripsi().trim());
            ps.executeUpdate();
        }
    }

    public void updateKategori(KategoriSarana kategori) throws SQLException {
        if (kategori.getNamaKategori() == null || kategori.getNamaKategori().isBlank()) {
            throw new IllegalArgumentException("Nama kategori wajib diisi.");
        }
        if (isNamaExists(kategori.getNamaKategori(), kategori.getIdKategori())) {
            throw new IllegalArgumentException("Nama kategori sudah digunakan.");
        }
        String sql = "UPDATE kategori_sarana SET nama_kategori = ?, deskripsi = ? WHERE id_kategori = ?";
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, kategori.getNamaKategori().trim());
            ps.setString(2, kategori.getDeskripsi() == null ? "" : kategori.getDeskripsi().trim());
            ps.setInt(3, kategori.getIdKategori());
            ps.executeUpdate();
        }
    }

    public void deleteKategori(int idKategori) throws SQLException {
        String checkSql = "SELECT 1 FROM inventaris WHERE id_kategori = ? LIMIT 1";
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement checkPs = conn.prepareStatement(checkSql)) {
            checkPs.setInt(1, idKategori);
            try (ResultSet rs = checkPs.executeQuery()) {
                if (rs.next()) {
                    throw new IllegalStateException("Kategori tidak dapat dihapus karena masih digunakan oleh data inventaris.");
                }
            }
        }

        String sql = "DELETE FROM kategori_sarana WHERE id_kategori = ?";
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idKategori);
            ps.executeUpdate();
        }
    }
}

