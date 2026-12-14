# StatusHDOptimizer

Aplikasi Android ringkas untuk menukar video kepada spesifikasi mesra Status WhatsApp (720p, 30fps, H.264, bitrate terkawal + sedikit ketajaman) supaya tidak kabur apabila dimuat naik.

## Cara Bina APK Secara Automatik Menggunakan GitHub Actions

1. Cipta repositori baharu di GitHub (contohnya `StatusHDOptimizer`).
2. Muat naik semua fail dan folder dalam projek ini (termasuk folder tersembunyi `.github/workflows/build_apk.yml`) ke repositori tersebut.
3. Buka tab **Actions** pada repositori GitHub anda.
4. Klik aliran kerja **Build Debug APK** dan tunggu sehingga selesai (tanda semak hijau).
5. Skrol ke bahagian **Artifacts** di halaman ringkasan *run* tersebut dan muat turun **StatusHDOptimizer-debug** untuk mendapatkan fail `app-debug.apk`.
