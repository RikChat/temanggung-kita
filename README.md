# Temanggung Kita

Forum komunitas hiper-lokal Kabupaten Temanggung + direktori ruang tenang & fasilitas publik.
Android native: Kotlin + Jetpack Compose + Material 3, Clean Architecture + MVVM, `StateFlow`, Hilt,
Room offline-first. Pengembang: **Thoriq Ichsani — Temanggung, Jawa Tengah, Indonesia**.

## Status v1.1.0 (21 Des 2026)

- Desain baru mengikuti referensi: latar krem `#F4F1E8`, hijau tua `#1E5B4A`, sage,
  mustard; header logo pin gunung + cari + lonceng badge; chip Kecamatan (20) &
  Category; kartu putih radius 20dp dengan pil label/status berwarna dan tombol pil
  outline; bottom nav krem dengan tombol **+** hijau tua terangkat (Posting).
  Tema gelap menyesuaikan. Ikon aplikasi pin gunung hijau latar krem.
- **Backend online nyata**: POST JSON ke
  `https://chat-app-sigma-pearl.vercel.app/api/temanggung` (`{"action": ...}` +
  `?action=...`). Register/login/sesi tersimpan, mode tamu baca-saja, feed nyata
  (data `[Contoh]` dihapus), posting + foto terkompresi (JPEG maks lebar 1080,
  kualitas ~70, base64 maks 400KB), komentar berjenjang maks 3 + upvote,
  konfirmasi Masih Terjadi/Sudah Beres, bookmark, report 5 alasan, hapus postingan
  sendiri, fasilitas + tambah titik + verifikasi warga + deep link `geo:`,
  notifikasi + tandai dibaca, profil badge/poin/favorit/bookmark/postingan saya/
  ubah profil/ganti kata sandi/export JSON/hapus akun/keluar, panel moderasi admin
  (approve/reject/pin/unpin/verifyPost/suspend/unsuspend/verifyFacilityAdmin).
- Offline: cache Room untuk feed & fasilitas, antrean posting offline terkirim
  otomatis saat online, mode hemat data (foto tidak dimuat otomatis).
- Peta masih **skematik** (pin perkiraan tingkat kecamatan) + deep link peta
  eksternal; belum MapLibre/OSM dan belum GPS presisi. Push notification FCM belum
  ada — notifikasi diambil dari backend saat aplikasi dibuka/disegarkan.
- `versionName 1.1.0`, `versionCode 2`, package & label sama, signing debug sama
  sehingga terpasang menimpa v1.0.0.

## 1. Struktur folder

```
temanggung-kita/
├── app/src/main/java/com/rikchat/temanggungkita/
│   ├── MainActivity.kt                  # edge-to-edge, setContent
│   ├── TemanggungKitaApp.kt             # @HiltAndroidApp
│   ├── di/AppModule.kt                  # Hilt: Room
│   ├── domain/model/Models.kt           # kecamatan, kategori, model backend
│   ├── data/
│   │   ├── local/                       # Room: cache JSON + antrean offline
│   │   └── remote/Api.kt                # klien POST JSON /api/temanggung
│   └── presentation/
│       ├── MainViewModel.kt             # MVVM, UiState StateFlow (unidirectional)
│       └── TemanggungKitaApp.kt         # Compose: Beranda, Peta & Fasilitas,
│                                        # Buat Postingan, Notifikasi, Profil, Detail
├── supabase/schema.sql                  # PostgreSQL + RLS + trigger auto-hide
├── docs/CHECKLIST.md                    # pengujian offline/lokasi/closed testing
├── web/index.html                       # halaman unduh sederhana
└── local-maven/                         # dependensi hasil unduh curl (build VM ini)
```

## 2. SQL Supabase + RLS

Lihat `supabase/schema.sql`: tabel `profiles`, `posts`, `post_confirmations`, `comments`,
`reports`, `facilities`, `facility_verifications`, `notifications`, indeks feed + full-text,
trigger auto-hide ≥3 laporan, fungsi `is_moderator()`, dan kebijakan RLS per tabel.

## 3. Kode inti

- `MainActivity`/navigasi bawah 5 tab: `MainActivity.kt`, `presentation/TemanggungKitaApp.kt`
  (`TemanggungKitaRoot`).
- Feed + filter kecamatan/kategori/sort/search, skeleton, pull-to-refresh: `FeedScreen`.
- Create Post (wajib judul/kategori/kecamatan/disclaimer, maks 3 foto, peringatan blur
  wajah/plat, modal etika): `CreatePostScreen`.
- Map & Facilities (layer pin, jam buka, tag aksesibilitas, *Masih sesuai?*, deep link
  navigasi, izin lokasi kasar): `MapFacilitiesScreen`.
- Repository + Room cache + antrean offline: `domain/repository/Repositories.kt`,
  `data/repository/RoomCommunityRepository.kt`, `data/local/*`.
- State UI & error handling: `UiState` + `AppResult` di `presentation/MainViewModel.kt`
  dan `domain/model/Models.kt`; kegagalan simpan tampil sebagai snackbar, data tetap
  tersimpan lokal dengan `syncState=pending` untuk di-push saat backend tersambung.

## 4. Checklist pengujian

Lihat `docs/CHECKLIST.md`.

## Build

```bash
./gradlew :app:assembleDebug   # APK debug arm64, label "Temanggung Kita",
                               # package com.rikchat.temanggungkita
```
