package model;

/**
 * Model data untuk tabel detail_peminjaman_inventaris.
 */
public class DetailPeminjamanInventaris {
    private int idDetailInventaris;
    private int idPengajuan;
    private int idInventaris;
    private String namaInventaris;
    private String lokasiPenyimpanan;
    private int jumlah;
    private int jumlahKembali;
    private String kondisiKembali;

    public DetailPeminjamanInventaris() {
    }

    public DetailPeminjamanInventaris(int idInventaris, String namaInventaris, int jumlah) {
        this.idInventaris = idInventaris;
        this.namaInventaris = namaInventaris;
        this.jumlah = jumlah;
    }

    public int getIdDetailInventaris() {
        return idDetailInventaris;
    }

    public void setIdDetailInventaris(int idDetailInventaris) {
        this.idDetailInventaris = idDetailInventaris;
    }

    public int getIdPengajuan() {
        return idPengajuan;
    }

    public void setIdPengajuan(int idPengajuan) {
        this.idPengajuan = idPengajuan;
    }

    public int getIdInventaris() {
        return idInventaris;
    }

    public void setIdInventaris(int idInventaris) {
        this.idInventaris = idInventaris;
    }

    public String getNamaInventaris() {
        return namaInventaris;
    }

    public void setNamaInventaris(String namaInventaris) {
        this.namaInventaris = namaInventaris;
    }

    public String getLokasiPenyimpanan() {
        return lokasiPenyimpanan;
    }

    public void setLokasiPenyimpanan(String lokasiPenyimpanan) {
        this.lokasiPenyimpanan = lokasiPenyimpanan;
    }

    public int getJumlah() {
        return jumlah;
    }

    public void setJumlah(int jumlah) {
        this.jumlah = jumlah;
    }

    public int getJumlahKembali() {
        return jumlahKembali;
    }

    public void setJumlahKembali(int jumlahKembali) {
        this.jumlahKembali = jumlahKembali;
    }

    public String getKondisiKembali() {
        return kondisiKembali;
    }

    public void setKondisiKembali(String kondisiKembali) {
        this.kondisiKembali = kondisiKembali;
    }
}

