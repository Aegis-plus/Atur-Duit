# Atur Duit

Aplikasi Android untuk mengatur uang bulanan: mencatat pemasukan dan pengeluaran,
membagi pemasukan ke tiga kelompok (**Kebutuhan**, **Keinginan**, **Tabungan**), dan
menganalisis ke mana uang pergi. UI memakai Material 3 (Jetpack Compose), berbahasa
Indonesia, dengan mata uang Rupiah. Semua data disimpan di perangkat, tanpa akun dan tanpa internet.

| Beranda | Transaksi | Analisis | Anggaran |
|---|---|---|---|
| ![Beranda](docs/screenshots/home.png) | ![Transaksi](docs/screenshots/transactions.png) | ![Analisis](docs/screenshots/analysis.png) | ![Anggaran](docs/screenshots/budget.png) |

Tangkapan lain: [form transaksi](docs/screenshots/editor.png),
[Beranda mode gelap](docs/screenshots/home_dark.png),
[Analisis satu halaman penuh](docs/screenshots/analysis_full.png).

## Fitur

- **Beranda** — sisa uang bulan ini, pemasukan, pengeluaran, yang ditabung, dan sisa jatah
  tiap kelompok beserta statusnya (aman, hampir habis, melebihi jatah).
- **Transaksi** — daftar per tanggal dengan total harian, filter pemasukan/pengeluaran,
  tambah, ubah, dan hapus transaksi.
- **Analisis** — ringkasan otomatis (kelompok yang melebihi jatah, perbandingan dengan bulan
  lalu, rata-rata harian dan proyeksi akhir bulan, kategori terbesar, capaian tabungan, hari
  paling boros), pembagian pemasukan, peringkat kategori, dan tren 6 bulan yang bisa dilihat
  sebagai grafik atau tabel.
- **Anggaran** — atur persentase tiap kelompok (bawaan 50/30/20, total harus 100%) dan kelola
  kategori: nama, kelompok, dan ikon. Kategori yang masih dipakai transaksi tidak bisa dihapus.
- Tema mengikuti warna wallpaper di Android 12 ke atas, dengan mode terang dan gelap.

### Cara hitungnya

- Jatah kelompok = pemasukan bulan itu × persentasenya.
- Kebutuhan dan Keinginan: **hampir habis** mulai 80% jatah, **melebihi** di atas 100%.
- Tabungan dibaca terbalik: makin penuh makin baik (terkumpul dibanding target).
- Sisa uang = pemasukan − semua uang keluar (termasuk yang ditabung).

## Build dan tes

Butuh JDK 17 atau lebih baru dan Android SDK dengan platform API 37.1 ke atas
(`platforms/android-37.2`). Arahkan `sdk.dir` di `local.properties` ke lokasi SDK,
atau buka proyek ini di Android Studio.

```bash
./gradlew assembleDebug          # APK: app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest      # semua tes (berjalan di JVM, tanpa emulator)
./gradlew lintDebug
./gradlew recordRoborazziDebug   # render tiap layar ke app/build/outputs/roborazzi/
```

Tesnya terdiri dari:

- tes perhitungan (`BudgetCalculatorTest`, `AnalysisCalculatorTest`, `FormatTest`);
- `AppFlowTest` — menjalankan aplikasi sungguhan (Activity, navigasi, Room, DataStore) lewat
  Robolectric: mencatat pemasukan dan pengeluaran, memeriksa Beranda, Analisis, dan Transaksi,
  mengubah pembagian, menambah kategori, lalu menghapus transaksi;
- `ScreenshotTest` dan `DialogScreenshotTest` — merender layar dengan data contoh.

## Teknologi

Kotlin, Jetpack Compose, Material 3, Navigation Compose, Room, DataStore, ViewModel dengan
StateFlow. Grafik digambar sendiri dengan Compose Canvas, tanpa library grafik. Versi semua
dependensi ada di `gradle/libs.versions.toml`. minSdk 26 (Android 8.0).

```
app/src/main/kotlin/com/aegisplus/aturduit/
  data/     entitas Room, DAO, database dan kategori bawaan, repository, pengaturan
  domain/   BudgetCalculator dan AnalysisCalculator (Kotlin murni, tanpa Android)
  ui/       tema, navigasi, komponen, grafik, dan layar: home, transactions, analysis, budget
  util/     format Rupiah, persen, dan tanggal
```
