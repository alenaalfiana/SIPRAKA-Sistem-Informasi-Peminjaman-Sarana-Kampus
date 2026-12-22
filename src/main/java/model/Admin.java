package model;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Subclass User untuk role Administrator kampus.
 */
public class Admin extends User {

    public static final List<String> MENU_ADMIN = Collections.unmodifiableList(Arrays.asList(
            "Dashboard",
            "Manajemen Pengguna",
            "Manajemen Kategori",
            "Manajemen Inventaris",
            "Manajemen Ruangan",
            "Daftar Pengajuan",
            "Riwayat & Laporan"
    ));

    public Admin() {
        setRole("admin");
    }

    public Admin(int idUser, String nama, String username, String password, String noHp) {
        super(idUser, nama, username, password, "admin", noHp);
    }

    @Override
    public void tampilkanMenu() {
        System.out.println("=== Menu Administrator (" + getNama() + ") ===");
        for (String menu : MENU_ADMIN) {
            System.out.println("- " + menu);
        }
    }

    @Override
    public List<String> getMenuList() {
        return MENU_ADMIN;
    }

    @Override
    public String getDeskripsiRole() {
        return "Administrator: mengelola pengguna, kategori sarana, inventaris, ruangan, serta memantau seluruh pengajuan dan laporan.";
    }
}

