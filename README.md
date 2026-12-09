# 0.4MP Camera

Kamera Android yang meniru foto dan video ponsel era 2000-an, terinspirasi 0.3MP Camera di Play Store. UI bergaya Symbian dan Frutiger Aero.

## Fitur

- Resolusi gambar: 480x640, 240x320, 120x160
- Kualitas gambar: High, Basic, Normal
- Emulasi sensor lawas: artefak debayering (chroma setengah resolusi), noise pita gelap, purple fringing, hitam yang terangkat
- Preview dan hasil simpan berasal dari frame terfilter yang sama
- Foto disimpan di `Pictures/0.4MP Camera`

## Rencana berikutnya

- Perekam layar
- Mode audio "Mic Proklamasi" (distorsi keras, clipping, sember) untuk perekam layar
- Mode rekam video bergaya ponsel lama

## Build

Wrapper Gradle belum di-commit. Dari folder proyek:

```
gradle wrapper --gradle-version 8.9
./gradlew assembleDebug
```

Butuh JDK 17 dan Android SDK 35. Kode belum pernah dikompilasi di mesin ini, jadi build pertama bisa menemukan galat kecil.
