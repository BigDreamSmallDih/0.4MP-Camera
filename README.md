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

## Rencana berikutnya

- Mode rekam video kamera bergaya ponsel lama

## Build

Wrapper Gradle belum di-commit. Dari folder proyek:

```
gradle wrapper --gradle-version 8.9
./gradlew assembleDebug
```

Butuh JDK 17 dan Android SDK 35. Android minimum 10 (API 29).
