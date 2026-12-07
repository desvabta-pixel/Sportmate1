# Sportmate — Tahap 1: Firebase Authentication

Tahap ini menghubungkan register/login ke Firebase Authentication dan menyimpan profil pengguna di Cloud Firestore. UI utama selain halaman login belum dipindahkan dari DataStore lokal; itu dikerjakan pada Tahap 2.

## A. Buat project Firebase
1. Buka https://console.firebase.google.com/ lalu buat project baru.
2. Tambahkan aplikasi Android dengan package name persis: `com.example.sportmate`.
3. Unduh `google-services.json`.
4. Letakkan file tersebut di `Sportmate/app/google-services.json` (sejajar dengan `app/build.gradle.kts`). Jangan mengubah nama file.
5. Di Firebase Console > Authentication > Sign-in method, aktifkan **Email/Password**.
6. Di Firebase Console > Firestore Database, buat database. Untuk awal pilih lokasi yang dekat dengan pengguna.

## B. Firestore Rules untuk tahap pengembangan
Buka Firestore Database > Rules, lalu gunakan rules berikut. Rules ini mengizinkan pengguna terautentikasi membaca dan menulis dokumen profil miliknya sendiri. Jangan gunakan rules terbuka untuk produksi.

```
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /users/{userId} {
      allow read, create, update: if request.auth != null && request.auth.uid == userId;
      allow delete: if false;
    }
  }
}
```

Klik **Publish**.

## C. Buka project
1. Ekstrak ZIP hasil tahap 1.
2. Buka folder `Sportmate` melalui Android Studio.
3. Pastikan `google-services.json` sudah berada di `Sportmate/app/`.
4. Klik **Sync Project with Gradle Files**.
5. Tunggu semua dependency selesai diunduh.
6. Jalankan aplikasi pada emulator atau HP Android yang memiliki Google Play services.

## D. Uji register dan login
1. Masukkan email yang belum pernah digunakan dan password minimal 6 karakter.
2. Centang persetujuan lalu tekan Register.
3. Periksa Firebase Console > Authentication > Users: akun harus muncul.
4. Periksa Firestore > Data > users: dokumen dengan ID UID pengguna harus muncul.
5. Logout belum ditambahkan pada tahap ini. Untuk menguji login ulang, gunakan tombol Logout sementara melalui Firebase Console tidak tersedia; cara termudah adalah menambahkan tombol logout pada tahap integrasi navigasi berikutnya atau menghapus data aplikasi dari pengaturan Android.
6. Hapus data aplikasi untuk mengakhiri sesi, lalu login menggunakan email/password yang sama.

## E. Catatan penting
- Jangan membagikan file `google-services.json` ke ruang publik bersama kredensial lain. File ini berisi konfigurasi identitas project, bukan password server.
- Register berhasil membuat akun Firebase dan dokumen profil. Jika akun berhasil dibuat tetapi penulisan profil gagal, cek koneksi dan Firestore Rules.
- Tahap ini belum membuat room bersama atau group chat. `DataStore.java` masih dipakai oleh layar Home dan fitur room lama. Tahap 2 akan mengganti penyimpanan room lokal dengan Firestore; setelah itu semua perangkat akan melihat data room yang sama.
- Versi plugin dan Firebase BoM sudah ditambahkan pada Gradle. Referensi resmi: https://firebase.google.com/docs/android/setup
