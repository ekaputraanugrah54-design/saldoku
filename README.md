# SaldoKu

Aplikasi Android native sederhana untuk mencatat pemasukan dan pengeluaran, menghitung saldo, menyimpan tanggal transaksi, dan menghapus catatan. Data disimpan lokal di SharedPreferences; aplikasi tidak membutuhkan izin internet.

## Build APK
1. Ekstrak ZIP.
2. Buka folder `SaldoKu` di Android Studio.
3. Gunakan JDK 17 dan Android SDK 35, lalu tunggu Gradle Sync.
4. Pilih **Build > Build APK(s)**.
5. APK debug tersedia di `app/build/outputs/apk/debug/app-debug.apk`.

## Catatan
Sumber proyek disiapkan untuk Android 8.0 ke atas (minSdk 26). Proyek belum dibuild atau diuji pada perangkat fisik dalam sesi ini. Hapus transaksi dengan menekan lama item pada riwayat.
