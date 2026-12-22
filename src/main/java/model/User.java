package model;

import java.util.List;

/**
 * Abstract base class untuk seluruh pengguna SIPRAKA.
 * Menerapkan pilar Abstraction dan Encapsulation.
 */
public abstract class User {
    private int idUser;
    private String nama;
    private String username;
    private String password;
    private String role;
    private String noHp;

    protected User() {
    }

    protected User(int idUser, String nama, String username, String password, String role, String noHp) {
        this.idUser = idUser;
        this.nama = nama;
        this.username = username;
        this.password = password;
        this.role = role;
        this.noHp = noHp;
    }

    /**
     * Menampilkan atau menyiapkan menu sesuai role pengguna (Polymorphism).
     */
    public abstract void tampilkanMenu();

    /**
     * Mengembalikan daftar nama menu yang dapat diakses oleh role ini.
     */
    public abstract List<String> getMenuList();

    /**
     * Mengembalikan ringkasan hak akses role untuk ditampilkan di dashboard.
     */
    public abstract String getDeskripsiRole();

    public int getIdUser() {
        return idUser;
    }

    public void setIdUser(int idUser) {
        this.idUser = idUser;
    }

    public String getNama() {
        return nama;
    }

    public void setNama(String nama) {
        this.nama = nama;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getNoHp() {
        return noHp;
    }

    public void setNoHp(String noHp) {
        this.noHp = noHp;
    }

    @Override
    public String toString() {
        return nama + " (" + username + " - " + role + ")";
    }
}

