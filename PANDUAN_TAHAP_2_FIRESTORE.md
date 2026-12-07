# Sportmate — Tahap 2: Database Firestore + Group Chat Realtime

Tahap 1 (login/register Firebase Auth) tetap dipakai. Tahap 2 memindahkan **room, anggota, dan chat**
dari `DataStore` (memori HP, hilang saat aplikasi ditutup) ke **Cloud Firestore** sehingga semua
HP melihat data yang sama dan chat masuk secara realtime.

## 1. Langkah wajib setelah membuka project
1. Pastikan `app/google-services.json` sudah ada (dari Tahap 1).
2. Firebase Console > Firestore Database > **Rules** > ganti seluruh isinya dengan isi file
   `firestore.rules` (ada di root project ini) > **Publish**.
3. Buat akun gratis di **Cloudinary** (tanpa kartu kredit), lalu:
   - Salin **Cloud name** dari Dashboard Cloudinary.
   - Buka **Settings > Upload > Upload presets > Add upload preset**.
     Nama preset misalnya `sportmate_unsigned`, lalu pilih **Signing Mode: Unsigned** dan **Save**.
   - Buka `app/src/main/java/com/example/sportmate/CloudinaryConfig.java`, isi `CLOUD_NAME`
     dan samakan `UPLOAD_PRESET` dengan nama preset tadi.
4. Sync Gradle, lalu Run di 2 emulator / 2 HP (atau 1 emulator + 1 HP).

## 2. Cara menguji (untuk demo ke dosen)
1. HP A: Register (isi Nama, Email, Password, centang) -> masuk Home.
2. HP B: Register dengan email lain.
3. HP A: tekan **+**, buat room (judul, tanggal, jumlah pemain) -> otomatis masuk chat sebagai Admin.
4. HP B: di Home room dari HP A muncul sendiri (realtime) -> buka -> **Join** -> chat.
5. Kirim pesan dari A dan B: pesan muncul di kedua HP tanpa refresh.
6. Tekan tombol **kamera** di kolom chat -> pilih **Ambil Foto**, **Ambil Video**, atau pilih dari
   **galeri**. Media muncul di chat kedua HP dan bisa dibuka dengan mengetuknya.
7. Firebase Console > Firestore > Data: lihat koleksi `users`, `rooms`, dan subkoleksi `rooms/{id}/messages`.
8. Logout: Home > klik logo (kiri atas) > Logout.

## 3. Struktur database
```
users/{uid}                 name, email, createdAt
rooms/{roomId}              title, sport, place, host, hostUid, date, time, level, desc,
                            max, createdAt, memberUids[], memberNames[]   (indeks 0 = Admin)
rooms/{roomId}/messages/{id}  senderUid, senderName, text, type, mediaUrl, createdAt (waktu server)
                            type = "text" | "image" | "video"
                            mediaUrl = link foto/video dari Cloudinary
```

## 4. Apa yang berubah di kode
| File | Perubahan |
|---|---|
| `DataStore.java` | **Dihapus** (data lokal) |
| `Session.java` | Baru: UID, nama, email pengguna yang login |
| `Room.java`, `Chat.java` | Jadi model Firestore |
| `RoomRepo.java` | Baru: Join/Keluar room dengan transaksi (anti melebihi kapasitas), plus Hapus room oleh pembuat |
| Home/Mine/Detail/Chat/Members | Memakai `addSnapshotListener` (realtime) |
| `CreateActivity` | Menyimpan room ke Firestore |
| `ProfileActivity` | Tombol Logout (hanya di profil sendiri) |
| `LoginActivity`, `RegisterActivity` | Layar Login dan Daftar dipisah dengan UI baru: toggle lihat password, "Ingat saya", dan pesan error yang jelas. Login tidak lagi menunggu Firestore, jadi tetap bisa masuk saat profil gagal dimuat. |
| `ChatActivity` | Tombol kamera: ambil foto/video lewat kamera atau pilih dari galeri, unggah ke Cloudinary, lalu tampil di bubble chat. Foto bisa dibuka layar penuh, video diputar langsung di aplikasi. |
| `CloudinaryConfig.java` | Tempat mengisi Cloud name dan nama unsigned upload preset. |
| `CloudinaryUploader.java` | Upload multipart ke Cloudinary + progres persen. |

## 5. Batasan yang perlu diketahui
- Tombol "➕ tambah anggota" diganti pesan petunjuk: pemain lain bergabung sendiri lewat **Join**
  (karena sekarang anggota adalah akun asli, bukan nama yang diketik).
- Jika anggota terakhir keluar, room otomatis dihapus. Pembuat room juga bisa menghapus room
  kapan saja lewat tombol **Hapus Room** di Detail atau **Hapus room (Admin)** di daftar anggota
  (pesan lamanya tetap di database). Setelah mengubah `firestore.rules`, klik **Publish** di
  Firebase Console agar pembuat room bisa menghapus walaupun masih ada anggota lain.
- Rules sudah cukup untuk demo/tugas kuliah. Untuk produksi, perketat aturan `update` pada room
  (mis. pastikan pengguna hanya menambah/menghapus dirinya sendiri).
- Data contoh lama (Street Futsal dll.) tidak ada lagi; room dibuat lewat aplikasi.
- Media chat diunggah ke **Cloudinary** (bukan Firebase Storage, karena Storage sekarang wajib
  paket Blaze). Yang disimpan di Firestore hanya link `mediaUrl`. Batas aplikasi: foto 10 MB,
  video 30 MB. Menghapus room tidak menghapus file media di Cloudinary.
- Link media Cloudinary bersifat publik (sesuai pengaturan upload preset). Untuk produksi,
  gunakan preset dengan pembatasan ukuran/format atau layanan penyimpanan berbayar.
- Aplikasi memakai intent kamera bawaan Android, jadi tidak meminta izin kamera/mikrofon sendiri.
  Jika perangkat tidak punya aplikasi kamera, gunakan opsi galeri.
