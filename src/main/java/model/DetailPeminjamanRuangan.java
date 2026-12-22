package model;

/**
 * Model data untuk tabel detail_peminjaman_ruangan.
 */
public class DetailPeminjamanRuangan {
    private int idDetailRuangan;
    private int idPengajuan;
    private int idRuangan;
    private String namaRuangan;
    private String lokasiRuangan;
    private int kapasitas;

    public DetailPeminjamanRuangan() {
    }

    public DetailPeminjamanRuangan(int idRuangan, String namaRuangan, String lokasiRuangan, int kapasitas) {
        this.idRuangan = idRuangan;
        this.namaRuangan = namaRuangan;
        this.lokasiRuangan = lokasiRuangan;
        this.kapasitas = kapasitas;
    }

    public int getIdDetailRuangan() {
        return idDetailRuangan;
    }

    public void setIdDetailRuangan(int idDetailRuangan) {
        this.idDetailRuangan = idDetailRuangan;
    }

    public int getIdPengajuan() {
        return idPengajuan;
    }

    public void setIdPengajuan(int idPengajuan) {
        this.idPengajuan = idPengajuan;
    }

    public int getIdRuangan() {
        return idRuangan;
    }

    public void setIdRuangan(int idRuangan) {
        this.idRuangan = idRuangan;
    }

    public String getNamaRuangan() {
        return namaRuangan;
    }

    public void setNamaRuangan(String namaRuangan) {
        this.namaRuangan = namaRuangan;
    }

    public String getLokasiRuangan() {
        return lokasiRuangan;
    }

    public void setLokasiRuangan(String lokasiRuangan) {
        this.lokasiRuangan = lokasiRuangan;
    }

    public int getKapasitas() {
        return kapasitas;
    }

    public void setKapasitas(int kapasitas) {
        this.kapasitas = kapasitas;
    }
}

