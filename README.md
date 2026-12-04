# Atur Duit

Aplikasi Android untuk mengatur uang bulanan: mencatat pemasukan dan pengeluaran,
membagi pemasukan ke tiga kelompok (**Kebutuhan**, **Keinginan**, **Tabungan**), dan
menganalisis ke mana uang pergi. UI memakai Material 3 (Jetpack Compose), berbahasa
Indonesia, dengan mata uang Rupiah. Semua data disimpan di perangkat, tanpa akun dan tanpa internet.

| Beranda | Transaksi | Analisis | Anggaran |
|---|---|---|---|
| ![Beranda](docs/screenshots/home.png) | ![Transaksi](docs/screenshots/transactions.png) | ![Analisis](docs/screenshots/analysis.png) | ![Anggaran](docs/screenshots/budget.png) |

Tangkapan lain: [rincian per kategori di Beranda](docs/screenshots/home_details.png),
[Anggaran satu halaman penuh](docs/screenshots/budget_full.png),
[dialog anggaran kategori](docs/screenshots/category_dialog.png),
[form transaksi](docs/screenshots/editor.png),
[Beranda mode gelap](docs/screenshots/home_dark.png),
[Analisis satu halaman penuh](docs/screenshots/analysis_full.png).

## Fitur

- **Beranda** — sisa uang bulan ini (sudah termasuk sisa dari bulan lalu, dengan keterangannya),
  pemasukan, pengeluaran, yang ditabung, dan sisa jatah tiap kelompok beserta statusnya
  (aman, hampir habis, melebihi jatah). Tiap kelompok bisa dibuka untuk melihat rincian per
  kategori.
- **Transaksi** — daftar per tanggal dengan total harian, filter pemasukan/pengeluaran,
  tambah, ubah, dan hapus transaksi. Sisa dari bulan lalu tampil di awal bulan sebagai baris
  otomatis.
- **Analisis** — ringkasan otomatis (kelompok dan kategori yang melebihi atau hampir
  menghabiskan anggarannya, defisit dan apakah tertutup sisa bulan lalu, perbandingan dengan bulan
  lalu, rata-rata harian dan proyeksi akhir bulan, kategori terbesar, capaian tabungan, hari
  paling boros), pembagian pemasukan, peringkat kategori, dan tren 6 bulan yang bisa dilihat
  sebagai grafik atau tabel.
- **Anggaran** — atur persentase tiap kelompok (bawaan 50/30/20, total harus 100%), lalu rinci
  jatah tiap kelompok ke kategorinya: **persen dari jatah kelompok** (mis. Makan & Minum 40%
  dari Kebutuhan) atau **nominal** (mis. Tempat Tinggal Rp1.500.000), atau dibiarkan tanpa
  batas. Tiap kelompok menampilkan berapa yang sudah terbagi dan yang belum dirinci. Kategori
  juga bisa ditambah, diubah (nama, kelompok, ikon), dan dihapus; kategori yang masih dipakai
  transaksi tidak bisa dihapus.
- Tema mengikuti warna wallpaper di Android 12 ke atas, dengan mode terang dan gelap.

### Cara hitungnya

- Jatah kelompok = pemasukan bulan itu × persentasenya.
- Kebutuhan dan Keinginan: **hampir habis** mulai 80% jatah, **melebihi** di atas 100%.
- Tabungan dibaca terbalik: makin penuh makin baik (terkumpul dibanding target).
- Anggaran kategori persen = jatah kelompok × persennya, jadi ikut berubah kalau persen kelompok
  atau pemasukan berubah. Total persen kategori dalam satu kelompok paling banyak 100%.
  Anggaran nominal tetap tiap bulan. Statusnya sama dengan kelompok.
- Sisa dari bulan lalu = semua pemasukan − semua uang keluar sebelum bulan itu (saldo berjalan,
  bisa minus). Nilainya dihitung, bukan disimpan, jadi ikut benar kalau transaksi lama diubah.
  Sisa ini **tidak** ikut dibagi ke jatah.
- Sisa uang = sisa dari bulan lalu + pemasukan − semua uang keluar (termasuk yang ditabung).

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
  mengubah pembagian, menambah kategori, mengatur anggaran kategori, menghapus transaksi, lalu
  memeriksa sisa dari bulan lalu;
- `MigrationTest` — database versi lama berisi data dibuka oleh versi baru tanpa kehilangan data;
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
