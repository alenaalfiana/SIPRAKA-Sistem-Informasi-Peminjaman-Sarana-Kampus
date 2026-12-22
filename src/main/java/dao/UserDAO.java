package dao;

import util.KoneksiDB;
import model.Admin;
import model.Peminjam;
import model.Petugas;
import model.User;
import util.PasswordUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object untuk tabel users.
 * Seluruh query menggunakan PreparedStatement.
 */
public class UserDAO {

    /**
     * Membuat instance subclass User sesuai role (Polymorphism).
     */
    public static User createUserByRole(int idUser, String nama, String username, String password, String role, String noHp) {
        if (role == null) {
            throw new IllegalArgumentException("Role pengguna tidak boleh kosong.");
        }
        return switch (role.toLowerCase()) {
            case "admin" -> new Admin(idUser, nama, username, password, noHp);
            case "petugas" -> new Petugas(idUser, nama, username, password, noHp);
            case "peminjam" -> new Peminjam(idUser, nama, username, password, noHp);
            default -> throw new IllegalArgumentException("Role tidak dikenali: " + role);
        };
    }

    private User mapRow(ResultSet rs) throws SQLException {
        return createUserByRole(
                rs.getInt("id_user"),
                rs.getString("nama"),
                rs.getString("username"),
                rs.getString("password"),
                rs.getString("role"),
                rs.getString("no_hp")
        );
    }

    /**
     * Autentikasi pengguna menggunakan username dan password (BCrypt).
     */
    public User login(String username, String plainPassword) throws SQLException {
        if (username == null || username.isBlank() || plainPassword == null || plainPassword.isBlank()) {
            return null;
        }
        String sql = "SELECT id_user, nama, username, password, role, no_hp FROM users WHERE username = ?";
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String hashed = rs.getString("password");
                    if (PasswordUtil.verifyPassword(plainPassword, hashed)) {
                        return mapRow(rs);
                    }
                }
            }
        }
        return null;
    }

    /**
     * Registrasi mandiri khusus role peminjam.
     */
    public void registerPeminjam(String nama, String username, String plainPassword, String noHp) throws SQLException {
        User peminjam = new Peminjam();
        peminjam.setNama(nama);
        peminjam.setUsername(username);
        peminjam.setNoHp(noHp);
        insertUser(peminjam, plainPassword);
    }

    public List<User> getAllUsers() throws SQLException {
        String sql = "SELECT id_user, nama, username, password, role, no_hp FROM users ORDER BY id_user ASC";
        List<User> list = new ArrayList<>();
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    public List<User> searchUsers(String keyword) throws SQLException {
        String kw = "%" + (keyword == null ? "" : keyword.trim()) + "%";
        String sql = "SELECT id_user, nama, username, password, role, no_hp FROM users " +
                "WHERE nama ILIKE ? OR username ILIKE ? OR role ILIKE ? ORDER BY id_user ASC";
        List<User> list = new ArrayList<>();
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, kw);
            ps.setString(2, kw);
            ps.setString(3, kw);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public boolean isUsernameExists(String username, Integer excludeIdUser) throws SQLException {
        String sql = excludeIdUser == null
                ? "SELECT 1 FROM users WHERE LOWER(username) = LOWER(?)"
                : "SELECT 1 FROM users WHERE LOWER(username) = LOWER(?) AND id_user <> ?";
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username.trim());
            if (excludeIdUser != null) {
                ps.setInt(2, excludeIdUser);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public void insertUser(User user, String plainPassword) throws SQLException {
        validateUserFields(user, true, plainPassword);
        if (isUsernameExists(user.getUsername(), null)) {
            throw new IllegalArgumentException("Username '" + user.getUsername().trim() + "' sudah digunakan.");
        }

        String hashed = PasswordUtil.hashPassword(plainPassword);
        String sql = "INSERT INTO users (nama, username, password, role, no_hp) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, user.getNama().trim());
            ps.setString(2, user.getUsername().trim());
            ps.setString(3, hashed);
            ps.setString(4, user.getRole().toLowerCase());
            ps.setString(5, user.getNoHp() == null ? "" : user.getNoHp().trim());
            ps.executeUpdate();
        }
    }

    public void updateUser(User user, String newPlainPassword) throws SQLException {
        validateUserFields(user, false, newPlainPassword);
        if (isUsernameExists(user.getUsername(), user.getIdUser())) {
            throw new IllegalArgumentException("Username '" + user.getUsername().trim() + "' sudah digunakan pengguna lain.");
        }

        boolean updatePass = newPlainPassword != null && !newPlainPassword.isBlank();
        String sql = updatePass
                ? "UPDATE users SET nama = ?, username = ?, password = ?, role = ?, no_hp = ? WHERE id_user = ?"
                : "UPDATE users SET nama = ?, username = ?, role = ?, no_hp = ? WHERE id_user = ?";

        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, user.getNama().trim());
            ps.setString(2, user.getUsername().trim());
            int idx = 3;
            if (updatePass) {
                ps.setString(idx++, PasswordUtil.hashPassword(newPlainPassword));
            }
            ps.setString(idx++, user.getRole().toLowerCase());
            ps.setString(idx++, user.getNoHp() == null ? "" : user.getNoHp().trim());
            ps.setInt(idx, user.getIdUser());
            ps.executeUpdate();
        }
    }

    public void deleteUser(int idUser) throws SQLException {
        if (hasRelations(idUser)) {
            throw new IllegalStateException("Pengguna tidak dapat dihapus karena masih memiliki riwayat pengajuan atau pengembalian.");
        }
        String sql = "DELETE FROM users WHERE id_user = ?";
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idUser);
            ps.executeUpdate();
        }
    }

    private boolean hasRelations(int idUser) throws SQLException {
        String sql = "SELECT 1 FROM pengajuan_peminjaman WHERE id_user = ? OR id_petugas = ? " +
                "UNION ALL SELECT 1 FROM pengembalian WHERE id_petugas = ? LIMIT 1";
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idUser);
            ps.setInt(2, idUser);
            ps.setInt(3, idUser);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private void validateUserFields(User user, boolean requirePassword, String plainPassword) {
        if (user.getNama() == null || user.getNama().isBlank()) {
            throw new IllegalArgumentException("Nama pengguna wajib diisi.");
        }
        if (user.getUsername() == null || user.getUsername().isBlank()) {
            throw new IllegalArgumentException("Username wajib diisi.");
        }
        if (user.getUsername().trim().length() < 3) {
            throw new IllegalArgumentException("Username minimal 3 karakter.");
        }
        if (user.getRole() == null || (!user.getRole().equalsIgnoreCase("admin")
                && !user.getRole().equalsIgnoreCase("petugas")
                && !user.getRole().equalsIgnoreCase("peminjam"))) {
            throw new IllegalArgumentException("Role harus admin, petugas, atau peminjam.");
        }
        if (requirePassword) {
            if (plainPassword == null || plainPassword.isBlank()) {
                throw new IllegalArgumentException("Password wajib diisi.");
            }
            if (plainPassword.length() < 4) {
                throw new IllegalArgumentException("Password minimal 4 karakter.");
            }
        } else if (plainPassword != null && !plainPassword.isBlank() && plainPassword.length() < 4) {
            throw new IllegalArgumentException("Password baru minimal 4 karakter.");
        }
    }
}

