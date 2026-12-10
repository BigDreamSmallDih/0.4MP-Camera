# 0.4MP Camera

Kamera Android yang meniru foto dan video ponsel era 2000-an, terinspirasi 0.3MP Camera di Play Store. UI bergaya Symbian dan Frutiger Aero.

## Fitur

- Resolusi gambar: 480x640, 240x320, 120x160
- Kualitas gambar: High, Basic, Normal
- Emulasi sensor lawas: artefak debayering (chroma setengah resolusi), noise pita gelap, purple fringing, hitam yang terangkat
- Preview dan hasil simpan berasal dari frame terfilter yang sama
- Foto disimpan di `Pictures/0.4MP Camera`
- Loading screen beranimasi dengan logo 0.4MP
- Gallery di dalam app untuk foto dan video, dengan viewer dan hapus
- Perekam layar 480 px lebar, 24 fps, disimpan di `Movies/0.4MP Camera`
- Audio perekam layar: tanpa suara, mikrofon, atau Mic Proklamasi (band-limited, clipping keras, bitcrush, desis)

- Mode Photo dan Video di kamera. Video memakai frame terfilter yang sama dan bisa memakai audio Mic Proklamasi
- Zoom dengan cubit, ketuk dua kali untuk ganti kamera depan dan belakang, tombol senter
- Grafik Kartel: mode yang sengaja dibuat super jelek (mozaik balok, warna 5 tingkat dengan dither, grain tebal, bayangan sisa gerakan, noda blok, titik mati, sekitar 7 fps). Nyalakan dari tombol piksel di pojok kanan atas atau dari Options
- Video 120x160 diperbesar 2x tanpa penghalusan sebelum di-encode, karena banyak encoder H.264 menolak ukuran sekecil itu
- Tombol Share di viewer gallery untuk foto dan video
- Cek update otomatis dari GitHub Releases saat app dibuka, dan manual lewat Options. APK diunduh lewat pengunduh sistem
- Transisi layar yang halus, gelembung Aero, tombol kaca, dan ikon aplikasi baru

## Build

Wrapper Gradle belum di-commit. Dari folder proyek:

```
gradle wrapper --gradle-version 8.9
./gradlew assembleDebug
```

Butuh JDK 17 dan Android SDK 35. Android minimum 10 (API 29).

## Rilis dan update

App mengecek rilis terbaru di GitHub setiap dibuka dan menawarkan unduhan kalau versinya lebih tinggi.

Untuk menerbitkan versi baru, buka tab Actions di GitHub, pilih "Build APK", klik **Run workflow**, lalu isi kolom `release_version` (misalnya `0.3.0`). Workflow membuat tag `v0.3.0` dan GitHub Release berisi APK-nya. Cara lain: push tag berawalan `v` (`git tag v0.3.0 && git push origin v0.3.0`) dengan hasil yang sama.

Semua build memakai satu keystore bersama (`app/shared-debug.keystore`, sandi `android`) supaya update bisa dipasang menimpa versi lama. Kunci ini ada di repo publik, jadi anggap ini setara kunci debug, bukan tanda tangan rilis yang aman. Kalau kelak app dipublikasikan serius, pindahkan kunci ke GitHub Secrets.
