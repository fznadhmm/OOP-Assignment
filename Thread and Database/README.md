# Reading Tracker

Aplikasi desktop untuk mencatat progres membaca buku, dibuat dengan **Java Swing**, **JDBC (MariaDB)**, dan **Java Thread** untuk tugas *Thread and Database* mata kuliah Pemrograman Berorientasi Objek.

**Nama:** FAUZAN ADHIM MUBARAK  
**NIM:** F1D02510113

Setiap buku disimpan di **Rak Buku** beserta progresnya, sehingga bisa berpindah buku lalu melanjutkan bacaan sebelumnya kapan saja.

## Tampilan

### 1. Tampilan awal

Saat program dibuka, data diambil dari database. Semua buku muncul di Rak Buku beserta progresnya.

![1. Tampilan awal](<screenshot/1-Tampilan Awal.png>)

### 2. Menyimpan buku baru

Setelah **Simpan Buku** diklik, tombol dinonaktifkan dan status "Saving..." muncul selama database bekerja di thread lain.

![2. Menyimpan buku baru](<screenshot/2 - Tampilan Saving (tambah buku baru).png>)

### 3. Catatan tersimpan

Bacaan yang dicatat masuk ke Riwayat Bacaan, dan progress bar ikut bertambah.

![3. Catatan tersimpan](<screenshot/3 - Tampilan Catatan tersimpan.png>)

### 4.1 Mengubah data buku

Judul atau total halaman diganti lalu **Ubah Buku** diklik. Perubahan diproses di thread lain.

![4.1 Mengubah data buku](<screenshot/4.1 - Tampilan saat tombol mengubah ditekan.png>)

### 4.2 Berhasil diubah

Data terbaru langsung tampil di Rak Buku dan form.

![4.2 Berhasil diubah](<screenshot/4.2 - Tampilan setelah berhasil Mengubah.png>)

### 5.1 Konfirmasi hapus

Sebelum buku dihapus, muncul konfirmasi supaya tidak terhapus karena salah klik.

![5.1 Konfirmasi hapus](<screenshot/5.1 - Tampilan saat Tombol delete dipencet.png>)

### 5.2 Menghapus buku

Status "Deleting..." muncul saat buku dan riwayatnya dihapus dalam satu transaction.

![5.2 Menghapus buku](<screenshot/5.2 - Tampilan saat Deleting.png>)

### 6. Isi database

Hasil `SELECT` di MariaDB sebagai bukti data benar-benar tersimpan.

![6. Isi database](<screenshot/6. Tampilan CMD Select dari database.png>)

## Cara Pakai

1. Klik **+ Buku Baru**, isi judul dan total halaman, lalu **Simpan Buku**.
2. Isi halaman awal dan akhir, lalu **Catat Bacaan** (atau tekan Enter).
3. Klik judul lain di rak untuk berganti buku.
4. **Ubah Buku** memperbarui judul atau total halaman.
5. **Hapus Catatan Terakhir** membatalkan catatan paling baru.
6. **Hapus Buku** menghapus buku terpilih beserta riwayatnya.

Input yang tidak valid ditolak, misalnya halaman akhir lebih kecil dari halaman awal atau melebihi total halaman.

## Struktur Proyek

```text
Thread and Database/
├── lib/         mysql-connector-j-26.10.0.jar
├── screenshot/  gambar untuk README
├── sql/         reading_tracker.sql
└── src/
    ├── model/   Buku.java, Catatan.java
    ├── dao/     DBUtil.java, BukuDAO.java
    └── gui/     ReadingTracker.java
```

## Database

Database `reading_tracker` memiliki dua tabel:

| Tabel | Isi |
|---|---|
| `buku` | judul, total halaman, halaman terakhir dibaca |
| `catatan` | halaman awal dan akhir tiap sesi baca, terhubung ke `buku` lewat `buku_id` |

## Penerapan Materi

| Materi | Penerapan |
|---|---|
| Connection | `DBUtil.getConnection()` |
| DAO | semua query ada di `BukuDAO`, GUI tidak menulis SQL |
| PreparedStatement | dipakai di setiap query |
| ResultSet | membaca daftar buku dan riwayat |
| CRUD | tambah, tampil, ubah, hapus |
| Transaction | method `transaksi()` dengan `commit` dan `rollback` |
| Thread dan `invokeLater` | method `prosesDB()` |

Transaction dipakai saat satu aksi mengubah lebih dari satu data: mencatat bacaan dan menghapus catatan (tabel `catatan` dan progres di `buku`), serta menghapus buku (riwayat dan bukunya).

## Alur Thread

```text
klik tombol
  → tombol dinonaktifkan, status "Saving..." / "Deleting..."
  → query dijalankan di thread baru
  → SwingUtilities.invokeLater
  → GUI diperbarui di Event Dispatch Thread
```

Proses simpan dan hapus diberi jeda 3 detik (`Thread.sleep`) sebagai simulasi, supaya statusnya terlihat.

## Cara Menjalankan

1. Nyalakan MariaDB, lalu jalankan isi `sql/reading_tracker.sql`.
2. Sesuaikan port, user, dan password di `src/dao/DBUtil.java`.
3. Di VS Code, pastikan jar di `lib` masuk ke **Referenced Libraries**.
4. Run `src/gui/ReadingTracker.java`.

Atau lewat terminal dari folder proyek (Windows):

```bat
javac -d bin -cp "lib\*" src\model\*.java src\dao\*.java src\gui\*.java
java -cp "bin;lib\*" gui.ReadingTracker
```