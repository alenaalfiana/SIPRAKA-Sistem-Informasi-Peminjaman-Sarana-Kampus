package util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Pusat konfigurasi dan pembukaan koneksi JDBC ke database PostgreSQL sipraka_db.
 */
public class KoneksiDB {

    private static final String URL = "jdbc:postgresql://localhost:5432/sipraka_db";
    private static final String USER = "postgres";
    private static final String PASSWORD = "postgres";

    static {
        try {
            Class.forName("org.postgresql.Driver");
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("Driver JDBC PostgreSQL tidak ditemukan.", e);
        }
    }

    private KoneksiDB() {
        // Utility class, tidak perlu diinstansiasi
    }

    /**
     * Membuka koneksi baru ke database sipraka_db.
     * Pemanggil wajib menutup Connection menggunakan try-with-resources.
     */
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    /**
     * Menguji apakah koneksi ke database berhasil dibuat.
     */
    public static boolean testConnection() {
        try (Connection conn = getConnection()) {
            return conn != null && !conn.isClosed();
        } catch (SQLException e) {
            System.err.println("Gagal terhubung ke database PostgreSQL: " + e.getMessage());
            return false;
        }
    }
}

