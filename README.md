# Catatan Toko

Aplikasi Android sederhana untuk mencatat **belanja**, **pendapatan**, dan **stok barang** toko, lalu menghitung **pendapatan bersih**. Semua data tersimpan offline di HP. Backup ke server akan ditambahkan nanti.

## Status

Tahap 1: kerangka aplikasi. Sudah ada empat menu (Belanja, Pendapatan, Stok, Laporan) dan database lokal, tapi fitur pencatatannya belum diisi.

## Cara memasang APK di HP

1. Buka halaman [Releases](../../releases) repo ini.
2. Unduh file `catatan-toko-vX.Y.Z.apk` versi terbaru.
3. Buka file tersebut di HP. Jika muncul peringatan, izinkan "Instal aplikasi tidak dikenal" untuk browser atau file manager yang dipakai.

APK uji coba dari setiap perubahan juga tersedia di tab **Actions** → workflow **Build** → bagian *Artifacts* (`catatan-toko-debug`).

## Cara membuat rilis baru

Buat tag versi lalu push, contohnya:

```bash
git tag v0.1.0
git push origin v0.1.0
```

GitHub Actions akan membangun APK dan menerbitkannya di halaman Releases secara otomatis. Versi `v0.x` ditandai sebagai pra-rilis.

## Kunci tanda tangan (keystore)

Android hanya mau memperbarui aplikasi jika APK baru ditandatangani dengan kunci yang **sama** dengan versi lama. Jika kuncinya berbeda, aplikasi lama harus dihapus dulu, dan **data di HP ikut terhapus**.

Tanpa pengaturan apa pun, APK rilis ditandatangani dengan kunci debug yang berubah di setiap build. Itu cukup untuk uji coba, tapi **siapkan keystore sendiri sebelum mulai memakai aplikasi dengan data asli**:

1. Buat keystore (sekali saja) di komputer yang ada Java, atau di Termux (`pkg install openjdk-17`):

   ```bash
   keytool -genkeypair -v -keystore catatan-toko.jks -alias catatantoko \
     -keyalg RSA -keysize 2048 -validity 10000
   ```

   Simpan file `catatan-toko.jks` dan kata sandinya baik-baik. Jangan dimasukkan ke repo.

2. Ubah keystore menjadi teks base64:

   ```bash
   base64 -w 0 catatan-toko.jks > keystore.txt
   ```

3. Di GitHub, buka **Settings → Secrets and variables → Actions → New repository secret**, lalu tambahkan:

   | Nama secret        | Isi                                   |
   |--------------------|---------------------------------------|
   | `KEYSTORE_BASE64`  | isi file `keystore.txt`               |
   | `KEYSTORE_PASSWORD`| kata sandi keystore                   |
   | `KEY_ALIAS`        | `catatantoko` (alias yang dipakai)    |
   | `KEY_PASSWORD`     | kata sandi kunci (biasanya sama)      |

Setelah secret diisi, semua rilis berikutnya memakai kunci yang sama sehingga aplikasi bisa diperbarui tanpa kehilangan data.

## Teknologi

- Kotlin + Jetpack Compose (Material 3)
- Room (database SQLite lokal)
- Pola repository: lapisan data terpisah dari tampilan, supaya nanti mudah ditambah sinkronisasi ke server.
- GitHub Actions untuk build dan rilis APK.

## Struktur kode

```
app/src/main/java/com/miftahulkhoiri/catatantoko/
├── data/
│   ├── AppContainer.kt      # tempat membuat database & repository
│   ├── local/               # Room: entity, DAO, database
│   └── repository/          # interface + implementasi offline
└── ui/
    ├── navigation/          # daftar menu bawah
    ├── screens/             # layar Belanja, Pendapatan, Stok, Laporan
    └── theme/               # warna & tema
```

## Build sendiri

Butuh JDK 17 dan Android SDK (misalnya lewat Android Studio):

```bash
./gradlew assembleDebug
```

## Lisensi

GPL-3.0, lihat [LICENSE](LICENSE).
