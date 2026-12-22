# SIPRAKA – Sistem Informasi Peminjaman Sarana Kampus

Aplikasi desktop berbasis **Java Swing**, **JDBC (PreparedStatement)**, dan **PostgreSQL** untuk mengelola inventaris, ruangan, pengajuan peminjaman, persetujuan, pengembalian, serta riwayat peminjaman sarana internal kampus.

## Teknologi
- **Bahasa**: Java (target Java 17)
- **GUI**: Java Swing
- **Database**: PostgreSQL (`sipraka_db`)
- **Koneksi**: JDBC (`org.postgresql:postgresql`)
- **Keamanan Password**: BCrypt (`org.mindrot:jbcrypt`)
- **Build Tool**: Maven (`pom.xml`)

## Struktur Package
- `src/main/java/config/KoneksiDB.java` – Pusat koneksi JDBC ke PostgreSQL.
- `src/main/java/model/` – Class OOP (`User` abstract, `Admin`, `Petugas`, `Peminjam`, `KategoriSarana`, `Inventaris`, `Ruangan`, `PengajuanPeminjaman`, `DetailPeminjamanInventaris`, `DetailPeminjamanRuangan`, `Pengembalian`).
- `src/main/java/dao/` – Operasi CRUD & transaksi database menggunakan `PreparedStatement` dan `try-with-resources`.
- `src/main/java/view/` – Seluruh halaman Java Swing (`LoginFrame`, `DashboardFrame`, `PenggunaFrame`, `KategoriFrame`, `InventarisFrame`, `RuanganFrame`, `CekKetersediaanPanel`, `PengajuanFrame`, `PersetujuanFrame`, `PengembalianFrame`, `RiwayatFrame`).
- `src/main/java/util/` – Helper `PasswordUtil`, `UIStyle`, `DateTimeUtil`, dan `Refreshable`.
- `database/sipraka.sql` – Script SQL pembuatan 8 tabel, relasi foreign key, indeks, dan data awal.

## Penerapan Empat Pilar OOP
1. **Encapsulation**: Atribut pada seluruh class model bersifat `private` dan diakses melalui getter/setter.
2. **Abstraction**: `User` adalah `abstract class` dengan method abstrak `tampilkanMenu()`, `getMenuList()`, dan `getDeskripsiRole()`.
3. **Inheritance**: `Admin`, `Petugas`, dan `Peminjam` mewarisi (`extends`) class `User`.
4. **Polymorphism**: Setiap subclass meng-override `tampilkanMenu()`, `getMenuList()`, dan `getDeskripsiRole()` untuk membentuk navigasi menu sesuai hak akses role pada `DashboardFrame`.

## Instalasi & Menjalankan Aplikasi

### 1. Siapkan Database PostgreSQL
Pastikan PostgreSQL berjalan di `localhost:5432` dengan kredensial di `src/main/java/config/KoneksiDB.java`:
- **Database**: `sipraka_db`
- **User**: `postgres`
- **Password**: `123`

Jalankan perintah di `psql` atau pgAdmin:
```sql
CREATE DATABASE sipraka_db WITH ENCODING 'UTF8';
```
Lalu jalankan seluruh isi file `database/sipraka.sql` pada database `sipraka_db`.

### 2. Jalankan Aplikasi
**Via IntelliJ IDEA:**
1. Buka folder proyek `sipraka` di IntelliJ IDEA.
2. Klik kanan `pom.xml` → **Add as Maven Project** (jika belum otomatis terdeteksi).
3. Jalankan `src/main/java/Main.java`.

**Via Terminal (Maven):**
```powershell
mvn compile
java -cp "target\classes;$env:USERPROFILE\.m2\repository\org\postgresql\postgresql\42.7.4\postgresql-42.7.4.jar;$env:USERPROFILE\.m2\repository\org\mindrot\jbcrypt\0.4\jbcrypt-0.4.jar" Main
```

## Akun Default (Data Awal)
| Role | Username | Password |
| :--- | :--- | :--- |
| Admin | `admin` | `admin123` |
| Petugas | `petugas` | `petugas123` |
| Peminjam | `peminjam` | `peminjam123` |

*(Peminjam baru juga dapat mendaftar melalui tombol **Registrasi Peminjam** pada halaman Login.)*

# SIPRAKA-Sistem-Informasi-Peminjaman-Sarana-Kampus
SIPRAKA (Sistem Informasi Peminjaman Sarana Kampus) adalah aplikasi desktop berbasis Java Swing dan PostgreSQL untuk mengelola inventaris, pengajuan peminjaman, persetujuan, serta pengembalian sarana kampus.
