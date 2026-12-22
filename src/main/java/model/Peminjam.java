package model;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Subclass User untuk role Peminjam (mahasiswa, organisasi, atau panitia kegiatan).
 */
public class Peminjam extends User {

    public static final List<String> MENU_PEMINJAM = Collections.unmodifiableList(Arrays.asList(
            "Dashboard",
            "Daftar Sarana",
            "Ajukan Peminjaman",
            "Riwayat & Status"
    ));

    public Peminjam() {
        setRole("peminjam");
    }

    public Peminjam(int idUser, String nama, String username, String password, String noHp) {
        super(idUser, nama, username, password, "peminjam", noHp);
    }

    @Override
    public void tampilkanMenu() {
        System.out.println("=== Menu Peminjam (" + getNama() + ") ===");
        for (String menu : MENU_PEMINJAM) {
            System.out.println("- " + menu);
        }
    }

    @Override
    public List<String> getMenuList() {
        return MENU_PEMINJAM;
    }

    @Override
    public String getDeskripsiRole() {
        return "Peminjam: melihat daftar dan ketersediaan sarana, mengajukan peminjaman, serta memantau status dan riwayat peminjaman.";
    }
}

