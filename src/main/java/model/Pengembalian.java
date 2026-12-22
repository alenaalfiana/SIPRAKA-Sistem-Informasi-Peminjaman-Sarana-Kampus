package model;

import java.time.LocalDateTime;

/**
 * Model data untuk tabel pengembalian.
 */
public class Pengembalian {
    private int idPengembalian;
    private int idPengajuan;
    private int idPetugas;
    private String namaPetugas;
    private String namaKegiatan;
    private LocalDateTime tanggalKembali;
    private String catatan;
    private String statusKondisi;

    public Pengembalian() {
    }

    public int getIdPengembalian() {
        return idPengembalian;
    }

    public void setIdPengembalian(int idPengembalian) {
        this.idPengembalian = idPengembalian;
    }

    public int getIdPengajuan() {
        return idPengajuan;
    }

    public void setIdPengajuan(int idPengajuan) {
        this.idPengajuan = idPengajuan;
    }

    public int getIdPetugas() {
        return idPetugas;
    }

    public void setIdPetugas(int idPetugas) {
        this.idPetugas = idPetugas;
    }

    public String getNamaPetugas() {
        return namaPetugas;
    }

    public void setNamaPetugas(String namaPetugas) {
        this.namaPetugas = namaPetugas;
    }

    public String getNamaKegiatan() {
        return namaKegiatan;
    }

    public void setNamaKegiatan(String namaKegiatan) {
        this.namaKegiatan = namaKegiatan;
    }

    public LocalDateTime getTanggalKembali() {
        return tanggalKembali;
    }

    public void setTanggalKembali(LocalDateTime tanggalKembali) {
        this.tanggalKembali = tanggalKembali;
    }

    public String getCatatan() {
        return catatan;
    }

    public void setCatatan(String catatan) {
        this.catatan = catatan;
    }

    public String getStatusKondisi() {
        return statusKondisi;
    }

    public void setStatusKondisi(String statusKondisi) {
        this.statusKondisi = statusKondisi;
    }
}

