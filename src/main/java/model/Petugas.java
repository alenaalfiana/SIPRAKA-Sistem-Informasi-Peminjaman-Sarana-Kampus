package model;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Subclass User untuk role Petugas sarana kampus.
 */
public class Petugas extends User {

    public static final List<String> MENU_PETUGAS = Collections.unmodifiableList(Arrays.asList(
            "Dashboard",
            "Persetujuan Peminjaman",
            "Pengembalian Sarana",
            "Cek Ketersediaan",
            "Riwayat & Laporan"
    ));

    public Petugas() {
        setRole("petugas");
    }

    public Petugas(int idUser, String nama, String username, String password, String noHp) {
        super(idUser, nama, username, password, "petugas", noHp);
    }

    @Override
    public void tampilkanMenu() {
        System.out.println("=== Menu Petugas (" + getNama() + ") ===");
        for (String menu : MENU_PETUGAS) {
            System.out.println("- " + menu);
        }
    }

    @Override
    public List<String> getMenuList() {
        return MENU_PETUGAS;
    }

    @Override
    public String getDeskripsiRole() {
        return "Petugas: memeriksa ketersediaan sarana, menyetujui/menolak pengajuan, memproses penyerahan, dan mencatat pengembalian.";
    }
}

