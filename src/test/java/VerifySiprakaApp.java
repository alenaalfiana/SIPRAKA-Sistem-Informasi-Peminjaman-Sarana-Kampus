import config.KoneksiDB;
import dao.InventarisDAO;
import dao.KategoriDAO;
import dao.PengajuanDAO;
import dao.PengembalianDAO;
import dao.RuanganDAO;
import dao.UserDAO;
import model.Admin;
import model.DetailPeminjamanInventaris;
import model.DetailPeminjamanRuangan;
import model.Inventaris;
import model.KategoriSarana;
import model.Peminjam;
import model.PengajuanPeminjaman;
import model.Pengembalian;
import model.Petugas;
import model.Ruangan;
import model.User;
import util.PasswordUtil;
import view.DashboardFrame;
import view.InventarisFrame;
import view.KategoriFrame;
import view.LoginFrame;
import view.PengajuanFrame;
import view.PengembalianFrame;
import view.PenggunaFrame;
import view.PersetujuanFrame;
import view.RiwayatFrame;
import view.RuanganFrame;

import javax.swing.SwingUtilities;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Pengujian terpadu end-to-end SIPRAKA terhadap database PostgreSQL nyata
 * serta verifikasi inisialisasi seluruh class Swing.
 */
public class VerifySiprakaApp {

    private static void assertTrue(boolean cond, String msg) {
        if (!cond) {
            throw new AssertionError("GAGAL: " + msg);
        }
    }

    private static void assertThrows(Runnable action, String msg) {
        boolean threw = false;
        try {
            action.run();
        } catch (Throwable t) {
            threw = true;
        }
        if (!threw) {
            throw new AssertionError("SEHARUSNYA GAGAL TAPI BERHASIL: " + msg);
        }
    }

    public static void main(String[] args) throws Exception {
        System.out.println("=== MULAI VERIFIKASI END-TO-END SIPRAKA ===");

        // 1. Koneksi DB
        assertTrue(KoneksiDB.testConnection(), "KoneksiDB.testConnection() harus true");
        System.out.println("[OK] 1. Koneksi PostgreSQL sipraka_db berhasil.");

        // 2. Uji Hash & Login 3 Role + Polymorphism
        UserDAO userDAO = new UserDAO();
        User admin = userDAO.login("admin", "admin123");
        User petugas = userDAO.login("petugas", "petugas123");
        User peminjam = userDAO.login("peminjam", "peminjam123");
        assertTrue(admin instanceof Admin, "Login admin harus menghasilkan instance Admin");
        assertTrue(petugas instanceof Petugas, "Login petugas harus menghasilkan instance Petugas");
        assertTrue(peminjam instanceof Peminjam, "Login peminjam harus menghasilkan instance Peminjam");
        assertTrue(userDAO.login("admin", "salah") == null, "Password salah harus ditolak");

        admin.tampilkanMenu();
        petugas.tampilkanMenu();
        peminjam.tampilkanMenu();
        assertTrue(!admin.getMenuList().equals(peminjam.getMenuList()), "Menu Admin dan Peminjam harus berbeda");
        System.out.println("[OK] 2. Login BCrypt & Polymorphism 3 role berhasil.");

        // 3. CRUD Pengguna + Registrasi Peminjam + Proteksi Duplikat
        String testUser = "uji_mhs_" + System.currentTimeMillis();
        userDAO.registerPeminjam("Mahasiswa Uji", testUser, "pass1234", "081234567890");
        User loggedTestUser = userDAO.login(testUser, "pass1234");
        assertTrue(loggedTestUser instanceof Peminjam, "Registrasi peminjam harus bisa login sebagai Peminjam");
        assertThrows(() -> {
            try {
                userDAO.registerPeminjam("Dup", testUser, "pass1234", "081");
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }, "Username duplikat harus ditolak");

        loggedTestUser.setNama("Mahasiswa Uji Diedit");
        userDAO.updateUser(loggedTestUser, "baru1234");
        assertTrue(userDAO.login(testUser, "baru1234") != null, "Password baru setelah update harus berlaku");
        System.out.println("[OK] 3. CRUD & Registrasi Pengguna berhasil.");

        // 4. CRUD Kategori, Inventaris, Ruangan
        KategoriDAO kategoriDAO = new KategoriDAO();
        InventarisDAO inventarisDAO = new InventarisDAO();
        RuanganDAO ruanganDAO = new RuanganDAO();

        String katNama = "Kategori Uji " + System.currentTimeMillis();
        kategoriDAO.insertKategori(new KategoriSarana(0, katNama, "Deskripsi uji"));
        KategoriSarana katUji = kategoriDAO.searchKategori(katNama).get(0);

        String invNama = "Proyektor Uji " + System.currentTimeMillis();
        inventarisDAO.insertInventaris(new Inventaris(0, katUji.getIdKategori(), invNama, 5, "Baik", "Gudang Uji"));
        Inventaris invUji = inventarisDAO.searchInventaris(invNama, null, null).get(0);

        String invRusakNama = "Speaker Rusak Uji " + System.currentTimeMillis();
        inventarisDAO.insertInventaris(new Inventaris(0, katUji.getIdKategori(), invRusakNama, 2, "Rusak", "Gudang Uji"));
        Inventaris invRusak = inventarisDAO.searchInventaris(invRusakNama, null, null).get(0);

        String roomNama = "Aula Uji " + System.currentTimeMillis();
        ruanganDAO.insertRuangan(new Ruangan(0, roomNama, 100, "AC, Proyektor", "Baik", "Gedung A"));
        Ruangan roomUji = ruanganDAO.searchRuangan(roomNama, null).get(0);

        // Kategori yang dipakai inventaris tidak boleh dihapus
        assertThrows(() -> {
            try {
                kategoriDAO.deleteKategori(katUji.getIdKategori());
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }, "Kategori yang masih dipakai inventaris tidak boleh dihapus");
        System.out.println("[OK] 4. CRUD Kategori, Inventaris, Ruangan & proteksi relasi berhasil.");

        // 5. Pengajuan Peminjaman + Validasi Bisnis & Ketersediaan
        PengajuanDAO pengajuanDAO = new PengajuanDAO();
        LocalDateTime mulai = LocalDateTime.now().plusDays(1).withHour(9).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime selesai = mulai.plusHours(4);

        // Tolak tanggal selesai <= mulai
        PengajuanPeminjaman invalidDate = new PengajuanPeminjaman();
        invalidDate.setIdUser(loggedTestUser.getIdUser());
        invalidDate.setNamaKegiatan("Acara Salah Tanggal");
        invalidDate.setTanggalMulai(selesai);
        invalidDate.setTanggalSelesai(mulai);
        assertThrows(() -> {
            try {
                pengajuanDAO.createPengajuan(
                        invalidDate,
                        List.of(new DetailPeminjamanInventaris(invUji.getIdInventaris(), invUji.getNamaInventaris(), 1)),
                        Collections.emptyList()
                );
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }, "Tanggal selesai lebih awal dari mulai harus ditolak");

        // Tolak inventaris kondisi Rusak
        PengajuanPeminjaman rusakReq = new PengajuanPeminjaman();
        rusakReq.setIdUser(loggedTestUser.getIdUser());
        rusakReq.setNamaKegiatan("Acara Barang Rusak");
        rusakReq.setTanggalMulai(mulai);
        rusakReq.setTanggalSelesai(selesai);
        assertThrows(() -> {
            try {
                pengajuanDAO.createPengajuan(
                        rusakReq,
                        List.of(new DetailPeminjamanInventaris(invRusak.getIdInventaris(), invRusak.getNamaInventaris(), 1)),
                        Collections.emptyList()
                );
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }, "Inventaris Rusak tidak boleh dipinjam");

        // Buat Pengajuan 1 (3 unit invUji + roomUji)
        PengajuanPeminjaman req1 = new PengajuanPeminjaman();
        req1.setIdUser(loggedTestUser.getIdUser());
        req1.setNamaKegiatan("Seminar Uji 1");
        req1.setNamaOrganisasi("BEM Uji");
        req1.setTujuan("Uji coba sistem");
        req1.setTanggalMulai(mulai);
        req1.setTanggalSelesai(selesai);
        int idP1 = pengajuanDAO.createPengajuan(
                req1,
                List.of(new DetailPeminjamanInventaris(invUji.getIdInventaris(), invUji.getNamaInventaris(), 3)),
                List.of(new DetailPeminjamanRuangan(roomUji.getIdRuangan(), roomUji.getNamaRuangan(), roomUji.getLokasi(), roomUji.getKapasitas()))
        );

        // Saat masih Diajukan, stok tersedia masih 5 dan ruangan masih tersedia!
        assertTrue(inventarisDAO.getStokTersedia(invUji.getIdInventaris(), mulai, selesai, null) == 5,
                "Status Diajukan belum boleh mengurangi stok tersedia");
        assertTrue(ruanganDAO.isRuanganTersedia(roomUji.getIdRuangan(), mulai, selesai, null),
                "Status Diajukan belum boleh memblokir ruangan");

        // Buat Pengajuan 2 pada jadwal bertabrakan (3 unit invUji + roomUji) - masih bisa Diajukan sebelum P1 disetujui
        PengajuanPeminjaman req2 = new PengajuanPeminjaman();
        req2.setIdUser(loggedTestUser.getIdUser());
        req2.setNamaKegiatan("Seminar Uji 2 Bentrok");
        req2.setNamaOrganisasi("HIMA Uji");
        req2.setTujuan("Uji bentrok");
        req2.setTanggalMulai(mulai.plusHours(1));
        req2.setTanggalSelesai(selesai.plusHours(1));
        int idP2 = pengajuanDAO.createPengajuan(
                req2,
                List.of(new DetailPeminjamanInventaris(invUji.getIdInventaris(), invUji.getNamaInventaris(), 3)),
                List.of(new DetailPeminjamanRuangan(roomUji.getIdRuangan(), roomUji.getNamaRuangan(), roomUji.getLokasi(), roomUji.getKapasitas()))
        );

        // 6. Persetujuan (Diajukan -> Diproses -> Disetujui) dan Penolakan Bentrok
        pengajuanDAO.tandaiDiproses(idP1, petugas.getIdUser(), "Sedang diperiksa");
        pengajuanDAO.setujuiPengajuan(idP1, petugas.getIdUser(), "Disetujui untuk seminar");

        // Setelah P1 Disetujui, stok tersedia tinggal 2 dan ruangan tidak tersedia
        assertTrue(inventarisDAO.getStokTersedia(invUji.getIdInventaris(), mulai, selesai, null) == 2,
                "Setelah P1 Disetujui, stok tersedia harus berkurang menjadi 2");
        assertTrue(!ruanganDAO.isRuanganTersedia(roomUji.getIdRuangan(), mulai, selesai, null),
                "Setelah P1 Disetujui, ruangan harus terblokir di jadwal bertabrakan");

        // P2 (butuh 3 unit & roomUji) HARUS gagal disetujui!
        assertThrows(() -> {
            try {
                pengajuanDAO.setujuiPengajuan(idP2, petugas.getIdUser(), "Coba setujui bentrok");
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }, "Persetujuan pengajuan yang stoknya kurang / ruangannya bentrok harus ditolak transaksi");

        pengajuanDAO.tolakPengajuan(idP2, petugas.getIdUser(), "Jadwal ruangan bentrok dan stok tidak mencukupi");
        assertTrue("Ditolak".equals(pengajuanDAO.getPengajuanById(idP2).getStatus()), "Status P2 harus Ditolak");

        // 7. Penyerahan & Pengembalian (Disetujui -> Dipinjam -> Dikembalikan -> Selesai)
        pengajuanDAO.serahkanSarana(idP1, petugas.getIdUser(), "Barang diserahkan ke panitia");
        assertTrue("Dipinjam".equals(pengajuanDAO.getPengajuanById(idP1).getStatus()), "Status P1 harus Dipinjam");

        List<DetailPeminjamanInventaris> detailsP1 = pengajuanDAO.getDetailInventaris(idP1);
        detailsP1.get(0).setJumlahKembali(3);
        detailsP1.get(0).setKondisiKembali("Baik");

        PengembalianDAO pengembalianDAO = new PengembalianDAO();
        Pengembalian pg = new Pengembalian();
        pg.setIdPengajuan(idP1);
        pg.setIdPetugas(petugas.getIdUser());
        pg.setTanggalKembali(selesai);
        pg.setStatusKondisi("Baik");
        pg.setCatatan("Semua sarana kembali lengkap dan baik");
        pengembalianDAO.prosesPengembalian(pg, detailsP1, false);
        assertTrue("Dikembalikan".equals(pengajuanDAO.getPengajuanById(idP1).getStatus()), "Status P1 harus Dikembalikan");

        // Maksimal 1 pengembalian per pengajuan
        assertThrows(() -> {
            try {
                pengembalianDAO.prosesPengembalian(pg, detailsP1, false);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }, "Pengajuan tidak boleh memiliki lebih dari 1 catatan pengembalian");

        pengembalianDAO.selesaikanPengajuan(idP1);
        assertTrue("Selesai".equals(pengajuanDAO.getPengajuanById(idP1).getStatus()), "Status P1 harus Selesai");

        // Setelah selesai, stok & ruangan kembali tersedia penuh
        assertTrue(inventarisDAO.getStokTersedia(invUji.getIdInventaris(), mulai, selesai, null) == 5,
                "Setelah selesai, stok harus kembali 5");
        assertTrue(ruanganDAO.isRuanganTersedia(roomUji.getIdRuangan(), mulai, selesai, null),
                "Setelah selesai, ruangan harus kembali tersedia");

        // Dashboard stats check
        Map<String, Integer> stats = pengajuanDAO.getDashboardStats(null);
        assertTrue(stats.get("inventaris") >= 2 && stats.get("ruangan") >= 1, "Statistik dashboard harus valid");
        System.out.println("[OK] 5. Alur Peminjaman, Transaksi Persetujuan, Bentrok Jadwal, dan Pengembalian berhasil.");

        // 8. Verifikasi Inisialisasi Swing GUI (tanpa menampilkan ke layar permanen)
        SwingUtilities.invokeAndWait(() -> {
            LoginFrame lf = new LoginFrame();
            DashboardFrame dfAdmin = new DashboardFrame(admin);
            DashboardFrame dfPetugas = new DashboardFrame(petugas);
            DashboardFrame dfPeminjam = new DashboardFrame(peminjam);
            PenggunaFrame f1 = new PenggunaFrame(admin);
            KategoriFrame f2 = new KategoriFrame(admin);
            InventarisFrame f3 = new InventarisFrame(admin);
            RuanganFrame f4 = new RuanganFrame(admin);
            PengajuanFrame f5 = new PengajuanFrame(peminjam);
            PersetujuanFrame f6 = new PersetujuanFrame(petugas);
            PengembalianFrame f7 = new PengembalianFrame(petugas);
            RiwayatFrame f8 = new RiwayatFrame(admin);

            lf.dispose();
            dfAdmin.dispose();
            dfPetugas.dispose();
            dfPeminjam.dispose();
            f1.dispose();
            f2.dispose();
            f3.dispose();
            f4.dispose();
            f5.dispose();
            f6.dispose();
            f7.dispose();
            f8.dispose();
        });
        System.out.println("[OK] 6. Seluruh Frame & Dashboard GUI berhasil diinisialisasi.");

        // 9. Bersihkan data uji dari database agar tetap bersih dengan data awal
        try (Connection conn = KoneksiDB.getConnection()) {
            execDelete(conn, "DELETE FROM pengembalian WHERE id_pengajuan IN (?, ?)", idP1, idP2);
            execDelete(conn, "DELETE FROM pengajuan_peminjaman WHERE id_pengajuan IN (?, ?)", idP1, idP2);
            execDelete(conn, "DELETE FROM inventaris WHERE id_inventaris IN (?, ?)", invUji.getIdInventaris(), invRusak.getIdInventaris());
            execDelete(conn, "DELETE FROM kategori_sarana WHERE id_kategori = ?", katUji.getIdKategori());
            execDelete(conn, "DELETE FROM ruangan WHERE id_ruangan = ?", roomUji.getIdRuangan());
            execDelete(conn, "DELETE FROM users WHERE id_user = ?", loggedTestUser.getIdUser());
        }
        System.out.println("[OK] 7. Pembersihan data uji selesai.");
        System.out.println("=== SEMUA PENGUJIAN SIPRAKA BERHASIL 100% ===");
        System.exit(0);
    }

    private static void execDelete(Connection conn, String sql, int... ids) throws Exception {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < ids.length; i++) {
                ps.setInt(i + 1, ids[i]);
            }
            ps.executeUpdate();
        }
    }
}

