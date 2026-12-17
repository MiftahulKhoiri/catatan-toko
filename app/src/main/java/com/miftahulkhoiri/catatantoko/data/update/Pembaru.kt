package com.miftahulkhoiri.catatantoko.data.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Info rilis terbaru di GitHub. */
data class InfoRilis(val versi: String, val urlApk: String, val catatan: String, val ukuran: Long)

sealed interface HasilCek {
    data class AdaBaru(val rilis: InfoRilis) : HasilCek
    data object SudahTerbaru : HasilCek
    data class Gagal(val pesan: String) : HasilCek
}

/**
 * Cek & pasang versi baru dari halaman Releases GitHub.
 * Repo harus publik, dan semua APK rilis ditandatangani kunci yang sama
 * supaya bisa dipasang menimpa (data tidak hilang).
 */
class Pembaru(private val context: Context) {

    fun versiTerpasang(): String =
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "0"

    suspend fun cek(): HasilCek = withContext(Dispatchers.IO) {
        try {
            val koneksi = (URL(API_RILIS).openConnection() as HttpURLConnection).apply {
                setRequestProperty("Accept", "application/vnd.github+json")
                connectTimeout = 15_000
                readTimeout = 15_000
            }
            val kode = koneksi.responseCode
            if (kode == 404) return@withContext HasilCek.Gagal("Halaman rilis tidak ditemukan. Pastikan repo GitHub bersifat publik.")
            if (kode == 403) return@withContext HasilCek.Gagal("GitHub sedang membatasi permintaan. Coba lagi beberapa menit lagi.")
            if (kode != 200) return@withContext HasilCek.Gagal("Gagal menghubungi GitHub (kode $kode).")
            val teks = koneksi.inputStream.bufferedReader().use { it.readText() }
            val daftar = JSONArray(teks)
            for (i in 0 until daftar.length()) {
                val r = daftar.getJSONObject(i)
                if (r.optBoolean("draft")) continue
                val aset = r.getJSONArray("assets")
                for (j in 0 until aset.length()) {
                    val a = aset.getJSONObject(j)
                    if (a.getString("name").endsWith(".apk")) {
                        val versi = r.getString("tag_name").removePrefix("v")
                        val rilis = InfoRilis(versi, a.getString("browser_download_url"), r.optString("body"), a.optLong("size"))
                        return@withContext if (lebihBaru(versi, versiTerpasang())) HasilCek.AdaBaru(rilis) else HasilCek.SudahTerbaru
                    }
                }
            }
            HasilCek.Gagal("Belum ada rilis APK di GitHub.")
        } catch (e: IOException) {
            HasilCek.Gagal("Tidak ada koneksi internet atau GitHub tidak bisa dijangkau.")
        } catch (e: Exception) {
            HasilCek.Gagal("Gagal membaca data rilis: ${e.message}")
        }
    }

    /** Unduh APK ke cache. [progres] menerima 0..1 (atau -1 jika ukuran tidak diketahui). */
    suspend fun unduh(rilis: InfoRilis, progres: (Float) -> Unit): File = withContext(Dispatchers.IO) {
        val folder = File(context.cacheDir, "update").apply { mkdirs() }
        folder.listFiles()?.forEach { it.delete() }
        val berkas = File(folder, "catatan-toko-${rilis.versi}.apk")
        val koneksi = URL(rilis.urlApk).openConnection() as HttpURLConnection
        koneksi.instanceFollowRedirects = true
        koneksi.connectTimeout = 15_000
        koneksi.readTimeout = 30_000
        val total = koneksi.contentLengthLong.takeIf { it > 0 } ?: rilis.ukuran
        koneksi.inputStream.use { masuk ->
            berkas.outputStream().use { keluar ->
                val buf = ByteArray(16 * 1024)
                var dibaca = 0L
                while (true) {
                    val n = masuk.read(buf)
                    if (n < 0) break
                    keluar.write(buf, 0, n)
                    dibaca += n
                    progres(if (total > 0) dibaca.toFloat() / total else -1f)
                }
            }
        }
        berkas
    }

    /** Android 8+ butuh izin "pasang aplikasi tak dikenal" untuk aplikasi ini. */
    fun bolehPasang(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.O || context.packageManager.canRequestPackageInstalls()

    fun bukaIzinPasang() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }

    fun pasang(berkas: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.berkas", berkas)
        context.startActivity(
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    companion object {
        private const val API_RILIS = "https://api.github.com/repos/MiftahulKhoiri/catatan-toko/releases?per_page=10"

        /** Bandingkan versi seperti "0.1.2" dengan "0.1.0-dev". */
        fun lebihBaru(baru: String, lama: String): Boolean {
            fun angka(v: String) = v.substringBefore('-').split('.').map { it.toIntOrNull() ?: 0 }
            val a = angka(baru)
            val b = angka(lama)
            for (i in 0 until maxOf(a.size, b.size)) {
                val x = a.getOrElse(i) { 0 }
                val y = b.getOrElse(i) { 0 }
                if (x != y) return x > y
            }
            // Angka sama: versi uji coba ("-dev") dianggap lebih lama dari versi rilis.
            return lama.contains('-') && !baru.contains('-')
        }
    }
}
