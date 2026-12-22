package model;

/**
 * Model data untuk tabel ruangan.
 */
public class Ruangan {
    private int idRuangan;
    private String namaRuangan;
    private int kapasitas;
    private String fasilitas;
    private String kondisi;
    private String lokasi;

    public Ruangan() {
    }

    public Ruangan(int idRuangan, String namaRuangan, int kapasitas, String fasilitas, String kondisi, String lokasi) {
        this.idRuangan = idRuangan;
        this.namaRuangan = namaRuangan;
        this.kapasitas = kapasitas;
        this.fasilitas = fasilitas;
        this.kondisi = kondisi;
        this.lokasi = lokasi;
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

    public int getKapasitas() {
        return kapasitas;
    }

    public void setKapasitas(int kapasitas) {
        this.kapasitas = kapasitas;
    }

    public String getFasilitas() {
        return fasilitas;
    }

    public void setFasilitas(String fasilitas) {
        this.fasilitas = fasilitas;
    }

    public String getKondisi() {
        return kondisi;
    }

    public void setKondisi(String kondisi) {
        this.kondisi = kondisi;
    }

    public String getLokasi() {
        return lokasi;
    }

    public void setLokasi(String lokasi) {
        this.lokasi = lokasi;
    }

    @Override
    public String toString() {
        return namaRuangan + " (Kapasitas: " + kapasitas + ")";
    }
}

