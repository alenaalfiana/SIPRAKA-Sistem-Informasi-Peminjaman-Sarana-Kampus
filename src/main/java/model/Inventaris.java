package model;

/**
 * Model data untuk tabel inventaris.
 */
public class Inventaris {
    private int idInventaris;
    private int idKategori;
    private String namaKategori;
    private String namaInventaris;
    private int stok;
    private String kondisi;
    private String lokasiPenyimpanan;

    public Inventaris() {
    }

    public Inventaris(int idInventaris, int idKategori, String namaInventaris, int stok, String kondisi, String lokasiPenyimpanan) {
        this.idInventaris = idInventaris;
        this.idKategori = idKategori;
        this.namaInventaris = namaInventaris;
        this.stok = stok;
        this.kondisi = kondisi;
        this.lokasiPenyimpanan = lokasiPenyimpanan;
    }

    public int getIdInventaris() {
        return idInventaris;
    }

    public void setIdInventaris(int idInventaris) {
        this.idInventaris = idInventaris;
    }

    public int getIdKategori() {
        return idKategori;
    }

    public void setIdKategori(int idKategori) {
        this.idKategori = idKategori;
    }

    public String getNamaKategori() {
        return namaKategori;
    }

    public void setNamaKategori(String namaKategori) {
        this.namaKategori = namaKategori;
    }

    public String getNamaInventaris() {
        return namaInventaris;
    }

    public void setNamaInventaris(String namaInventaris) {
        this.namaInventaris = namaInventaris;
    }

    public int getStok() {
        return stok;
    }

    public void setStok(int stok) {
        this.stok = stok;
    }

    public String getKondisi() {
        return kondisi;
    }

    public void setKondisi(String kondisi) {
        this.kondisi = kondisi;
    }

    public String getLokasiPenyimpanan() {
        return lokasiPenyimpanan;
    }

    public void setLokasiPenyimpanan(String lokasiPenyimpanan) {
        this.lokasiPenyimpanan = lokasiPenyimpanan;
    }

    @Override
    public String toString() {
        return namaInventaris + " (Stok: " + stok + ", " + kondisi + ")";
    }
}

