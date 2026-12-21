# Temanggung Kita

Forum komunitas hiper-lokal Kabupaten Temanggung + direktori ruang tenang & fasilitas publik.
Android native: Kotlin + Jetpack Compose + Material 3, Clean Architecture + MVVM, `StateFlow`, Hilt,
Room offline-first. Pengembang: **Thoriq Ichsani — Temanggung, Jawa Tengah, Indonesia**.

## Status jujur v1.0.0

- Berfungsi nyata **offline-first** di perangkat: feed, filter kecamatan/kategori, sort
  (Terbaru / Paling Dikonfirmasi / Darurat), pencarian, bookmark, konfirmasi komunitas
  (*Masih terjadi* / *Sudah beres*, unik per pengguna lokal), komentar berjenjang maks 3 level
  + upvote, report 5 alasan + auto-hide pada 3 laporan, rate limiting akun baru lokal,
  panel moderasi lokal (pending/approved/rejected, pin, suspend), mode hemat data,
  modal etika sebelum posting pertama, profil + badge reputasi + kecamatan favorit +
  export/delete account, antrean offline (`syncState=pending`).
- Data awal adalah **data contoh** bertanda `[Contoh]`.
- Auth saat ini lokal (nama/email). **Supabase Auth OTP, Realtime, Storage, dan FCM push
  belum live** — skema + RLS siap di `supabase/schema.sql`, kontrak repository siap
  diimplementasikan sebagai `SupabaseCommunityRepository` saat project Supabase tersedia.
  Tidak ada kredensial di repo.
- Peta saat ini **peta skematik Compose** (pin perkiraan tingkat kecamatan, layer
  Kejadian Aktif & Fasilitas) + deep link navigasi eksternal (geo:). MapLibre/OSM
  direncanakan sebagai pengganti kanvas skematik; izin lokasi hanya coarse/foreground.

## 1. Struktur folder

```
temanggung-kita/
├── app/src/main/java/com/rikchat/temanggungkita/
│   ├── MainActivity.kt                  # edge-to-edge, setContent
│   ├── TemanggungKitaApp.kt             # @HiltAndroidApp
│   ├── di/AppModule.kt                  # Hilt: Room + binding repository
│   ├── domain/
│   │   ├── model/Models.kt              # kecamatan, kategori, status, AppResult
│   │   └── repository/Repositories.kt   # kontrak CommunityRepository
│   ├── data/
│   │   ├── local/Entities.kt            # Room entities
│   │   ├── local/AppDatabase.kt         # DAO + database
│   │   └── repository/RoomCommunityRepository.kt  # offline-first + seed contoh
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
