# Checklist Pengujian Temanggung Kita

## Offline
- [ ] Aktifkan mode pesawat, buka aplikasi: feed contoh tampil dari Room.
- [ ] Buat postingan offline: tersimpan, bertanda antrean offline, muncul di feed.
- [ ] Komentar & konfirmasi offline tersimpan; hitungan konfirmasi berubah.
- [ ] Matikan mode pesawat (setelah Supabase tersambung): antrean `pending` ter-push,
      tidak ada duplikat (id UUID klien).
- [ ] Mode hemat data ON: foto tidak dimuat otomatis, teks tetap tampil.
- [ ] Bunuh aplikasi lalu buka lagi: data, bookmark, profil tetap ada.

## Izin lokasi & privasi
- [ ] Tab Peta meminta izin lokasi kasar hanya saat tombol ditekan (foreground saja).
- [ ] Tolak izin: aplikasi tetap jalan, peta skematik tampil.
- [ ] Postingan baru hanya menyimpan pin perkiraan kecamatan, bukan alamat eksak.
- [ ] Modal etika muncul sebelum posting pertama; foto korban/doxxing dilarang.
- [ ] Export data menghasilkan ringkasan; Delete account menghapus data lokal.

## Moderasi & keamanan
- [ ] Report 3x dari pengguna berbeda: postingan auto-hide.
- [ ] Panel moderasi: setujui/tolak/pin postingan pending; suspend memblokir posting.
- [ ] Rate limiting: >3 postingan/jam akun baru ditolak dengan pesan jelas.
- [ ] (Setelah Supabase) RLS: pengguna tidak bisa mengubah postingan orang lain;
      moderator bisa; publik hanya melihat `approved`.

## Closed testing Play Store
- [ ] Akun developer Play Console aktif (biaya satu kali US$25, verifikasi identitas).
- [ ] Build AAB release bertanda tangan (keystore aman, bukan debug).
- [ ] Target API sesuai syarat Play saat rilis; izin lokasi coarse saja + deklarasi.
- [ ] Kebijakan privasi publik (lokasi, foto, akun) + formulir Data Safety.
- [ ] Closed test: minimal 12 tester opted-in selama 14 hari berturut-turut
      (akun personal baru) sebelum akses produksi.
- [ ] Ikon, screenshot, deskripsi Bahasa Indonesia; kategori Sosial/Komunitas.
- [ ] Uji di HP kelas bawah: scroll feed, peta, unggah 3 foto, tema gelap/terang.
