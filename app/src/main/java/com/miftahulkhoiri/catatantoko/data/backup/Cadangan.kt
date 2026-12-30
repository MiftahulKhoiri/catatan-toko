package com.miftahulkhoiri.catatantoko.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.miftahulkhoiri.catatantoko.data.local.AppDatabase
import com.miftahulkhoiri.catatantoko.data.local.BahanEntity
import com.miftahulkhoiri.catatantoko.data.local.JualanRombongEntity
import com.miftahulkhoiri.catatantoko.data.local.JualanRombongItemEntity
import com.miftahulkhoiri.catatantoko.data.local.ProduksiBahanEntity
import com.miftahulkhoiri.catatantoko.data.local.BarangEntity
import com.miftahulkhoiri.catatantoko.data.local.PemakaianEntity
import com.miftahulkhoiri.catatantoko.data.local.PengeluaranEntity
import com.miftahulkhoiri.catatantoko.data.local.PenjualanEntity
import com.miftahulkhoiri.catatantoko.data.local.PenjualanItemEntity
import com.miftahulkhoiri.catatantoko.data.local.ProduksiBiayaEntity
import com.miftahulkhoiri.catatantoko.data.local.ProduksiEntity
import com.miftahulkhoiri.catatantoko.data.repository.Pengaturan
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Backup & pulihkan seluruh data sebagai satu file JSON
 * (mis. catatan-toko-backup-2026-12-17-1030.json) di folder pilihan
 * pengguna, termasuk memory card. Database utama tetap di memori internal.
 * Format JSON ini juga disiapkan untuk sinkronisasi server nanti.
 */
class Cadangan(context: Context, private val pengaturan: Pengaturan) {
    private val app = context.applicationContext
    private val db get() = AppDatabase.getInstance(app)

    data class Ringkasan(val barang: Int, val produksi: Int, val pengeluaran: Int, val penjualan: Int)

    suspend fun buat(tujuan: Uri): Ringkasan = withContext(Dispatchers.IO) {
        val barang = db.barangDao().semuaList()
        val bahan = db.bahanDao().semuaList()
        val rombong = db.rombongDao().semuaList()
        val rombongItem = db.rombongDao().semuaItemList()
        val produksiBahan = db.produksiDao().semuaBahanList()
        val produksi = db.produksiDao().semuaList()
        val biaya = db.produksiDao().semuaBiayaList()
        val pengeluaran = db.pengeluaranDao().semuaList()
        val pemakaian = db.pemakaianDao().semuaList()
        val nota = db.penjualanDao().semuaList()
        val item = db.penjualanDao().semuaItemList()

        val json = JSONObject()
            .put("aplikasi", "catatan-toko")
            .put("formatVersi", FORMAT_VERSI)
            .put("dibuatPada", System.currentTimeMillis())
            .put(
                "pengaturan",
                JSONObject().put("namaToko", pengaturan.namaToko.value).put("minimalBeli", pengaturan.minimalBeli.value),
            )
            .put("barang", JSONArray(barang.map {
                JSONObject().put("id", it.id).put("nama", it.nama).put("satuan", it.satuan)
                    .put("hargaJual", it.hargaJual).put("hargaModal", it.hargaModal)
                    .put("stokAwal", it.stokAwal).put("stokMinimum", it.stokMinimum)
                    .put("dijual", it.dijual).put("lacakStok", it.lacakStok).put("dibuatPada", it.dibuatPada)
            }))
            .put("bahan", JSONArray(bahan.map {
                JSONObject().put("id", it.id).put("nama", it.nama).put("satuan", it.satuan)
                    .put("hargaTerakhir", it.hargaTerakhir).put("stokAwal", it.stokAwal).put("dibuatPada", it.dibuatPada)
                    .put("isiGram", it.isiGram).put("setengahJadi", it.setengahJadi)
            }))
            .put("rombong", JSONArray(rombong.map {
                JSONObject().put("id", it.id).put("tanggal", it.tanggal).put("rombong", it.rombong)
                    .put("selesai", it.selesai).put("setoran", it.setoran).put("catatan", it.catatan)
            }))
            .put("rombongItem", JSONArray(rombongItem.map {
                JSONObject().put("id", it.id).put("jualanId", it.jualanId).put("barangId", it.barangId)
                    .put("dibawa", it.dibawa).put("sisa", it.sisa).put("hargaJual", it.hargaJual).put("hargaModal", it.hargaModal)
            }))
            .put("produksiBahan", JSONArray(produksiBahan.map {
                JSONObject().put("id", it.id).put("produksiId", it.produksiId).put("bahanId", it.bahanId ?: JSONObject.NULL)
                    .put("nama", it.nama).put("jumlah", it.jumlah).put("hargaSatuan", it.hargaSatuan)
            }))
            .put("produksi", JSONArray(produksi.map {
                JSONObject().put("id", it.id).put("tanggal", it.tanggal).put("barangId", it.barangId ?: JSONObject.NULL)
                    .put("hasilBahanId", it.hasilBahanId ?: JSONObject.NULL)
                    .put("hasil", it.hasil).put("catatan", it.catatan).put("draft", it.draft).put("kali", it.kali)
            }))
            .put("produksiBiaya", JSONArray(biaya.map {
                JSONObject().put("id", it.id).put("produksiId", it.produksiId).put("nama", it.nama).put("biaya", it.biaya)
            }))
            .put("pengeluaran", JSONArray(pengeluaran.map {
                JSONObject().put("id", it.id).put("tanggal", it.tanggal).put("kategori", it.kategori)
                    .put("nama", it.nama).put("jumlah", it.jumlah).put("hargaSatuan", it.hargaSatuan)
                    .put("barangId", it.barangId ?: JSONObject.NULL).put("catatan", it.catatan)
                    .put("bahanId", it.bahanId ?: JSONObject.NULL).put("totalBayar", it.totalBayar)
            }))
            .put("pemakaian", JSONArray(pemakaian.map {
                JSONObject().put("id", it.id).put("tanggal", it.tanggal).put("bahanId", it.bahanId ?: JSONObject.NULL)
                    .put("nama", it.nama).put("jumlah", it.jumlah).put("hargaSatuan", it.hargaSatuan).put("catatan", it.catatan)
            }))
            .put("penjualan", JSONArray(nota.map {
                JSONObject().put("id", it.id).put("tanggal", it.tanggal).put("catatan", it.catatan)
                    .put("totalManual", it.totalManual)
            }))
            .put("penjualanItem", JSONArray(item.map {
                JSONObject().put("id", it.id).put("penjualanId", it.penjualanId).put("barangId", it.barangId)
                    .put("jumlah", it.jumlah).put("hargaSatuan", it.hargaSatuan)
            }))

        val keluar = app.contentResolver.openOutputStream(tujuan, "wt") ?: error("Tidak bisa menulis ke lokasi yang dipilih")
        keluar.bufferedWriter().use { it.write(json.toString(2)) }
        Ringkasan(barang.size, produksi.size, pengeluaran.size, nota.size)
    }

    /** Mengganti SELURUH data di HP dengan isi file backup. */
    suspend fun pulihkan(sumber: Uri): Ringkasan = withContext(Dispatchers.IO) {
        val teks = app.contentResolver.openInputStream(sumber)?.bufferedReader()?.use { it.readText() }
            ?: error("File tidak bisa dibuka")
        val json = try { JSONObject(teks) } catch (e: Exception) { error("File ini bukan backup Catatan Toko") }
        if (json.optString("aplikasi") != "catatan-toko") error("File ini bukan backup Catatan Toko")
        if (json.optInt("formatVersi") > FORMAT_VERSI) error("Backup dibuat oleh versi aplikasi yang lebih baru. Update aplikasi dulu.")

        fun arr(k: String): List<JSONObject> = json.optJSONArray(k)?.let { a -> (0 until a.length()).map { a.getJSONObject(it) } } ?: emptyList()

        val barang = arr("barang").map {
            BarangEntity(
                id = it.getLong("id"), nama = it.getString("nama"), satuan = it.optString("satuan", "pcs"),
                hargaJual = it.optLong("hargaJual"), hargaModal = it.optLong("hargaModal"),
                stokAwal = it.optDouble("stokAwal", 0.0), stokMinimum = it.optDouble("stokMinimum", 0.0),
                dijual = it.optBoolean("dijual", true), lacakStok = it.optBoolean("lacakStok", true),
                dibuatPada = it.optLong("dibuatPada", System.currentTimeMillis()),
            )
        }
        val produksi = arr("produksi").map {
            ProduksiEntity(
                it.getLong("id"), it.getLong("tanggal"), if (it.isNull("barangId")) null else it.getLong("barangId"),
                it.optDouble("hasil", 0.0), it.optString("catatan"), draft = it.optBoolean("draft", false),
                hasilBahanId = if (it.isNull("hasilBahanId")) null else it.getLong("hasilBahanId"),
                kali = it.optDouble("kali", 1.0),
            )
        }
        val biaya = arr("produksiBiaya").map {
            ProduksiBiayaEntity(it.getLong("id"), it.getLong("produksiId"), it.optString("nama"), it.optLong("biaya"))
        }
        val pengeluaran = arr("pengeluaran").map {
            PengeluaranEntity(
                id = it.getLong("id"), tanggal = it.getLong("tanggal"), kategori = it.getString("kategori"),
                nama = it.optString("nama"), jumlah = it.optDouble("jumlah", 1.0), hargaSatuan = it.optLong("hargaSatuan"),
                barangId = if (it.isNull("barangId")) null else it.getLong("barangId"), catatan = it.optString("catatan"),
                bahanId = if (!it.has("bahanId") || it.isNull("bahanId")) null else it.getLong("bahanId"),
                totalBayar = it.optLong("totalBayar", 0),
            )
        }
        val rombong = arr("rombong").map {
            JualanRombongEntity(
                id = it.getLong("id"), tanggal = it.getLong("tanggal"), rombong = it.optString("rombong", "Rombong 1"),
                selesai = it.optBoolean("selesai"), setoran = it.optLong("setoran"), catatan = it.optString("catatan"),
            )
        }
        val rombongItem = arr("rombongItem").map {
            JualanRombongItemEntity(
                id = it.getLong("id"), jualanId = it.getLong("jualanId"), barangId = it.getLong("barangId"),
                dibawa = it.optDouble("dibawa", 0.0), sisa = it.optDouble("sisa", 0.0),
                hargaJual = it.optLong("hargaJual"), hargaModal = it.optLong("hargaModal"),
            )
        }
        val bahan = arr("bahan").map {
            BahanEntity(
                id = it.getLong("id"), nama = it.getString("nama"), satuan = it.optString("satuan", "pcs"),
                hargaTerakhir = it.optLong("hargaTerakhir"), stokAwal = it.optDouble("stokAwal", 0.0),
                dibuatPada = it.optLong("dibuatPada", System.currentTimeMillis()),
                isiGram = it.optDouble("isiGram", 0.0), setengahJadi = it.optBoolean("setengahJadi", false),
            )
        }
        val produksiBahan = arr("produksiBahan").map {
            ProduksiBahanEntity(
                id = it.getLong("id"), produksiId = it.getLong("produksiId"),
                bahanId = if (it.isNull("bahanId")) null else it.getLong("bahanId"),
                nama = it.optString("nama"), jumlah = it.optDouble("jumlah", 0.0), hargaSatuan = it.optLong("hargaSatuan"),
            )
        }
        val pemakaian = arr("pemakaian").map {
            PemakaianEntity(
                id = it.getLong("id"), tanggal = it.getLong("tanggal"),
                bahanId = if (it.isNull("bahanId")) null else it.getLong("bahanId"),
                nama = it.optString("nama"), jumlah = it.optDouble("jumlah", 0.0),
                hargaSatuan = it.optLong("hargaSatuan"), catatan = it.optString("catatan"),
            )
        }
        val nota = arr("penjualan").map { PenjualanEntity(it.getLong("id"), it.getLong("tanggal"), it.optString("catatan"), it.optLong("totalManual", 0)) }
        val item = arr("penjualanItem").map {
            PenjualanItemEntity(it.getLong("id"), it.getLong("penjualanId"), it.getLong("barangId"), it.getDouble("jumlah"), it.optLong("hargaSatuan"))
        }

        db.withTransaction {
            // Hapus dari anak ke induk supaya relasi tetap aman.
            db.openHelper.writableDatabase.apply {
                execSQL("DELETE FROM jualan_rombong_item")
                execSQL("DELETE FROM jualan_rombong")
                execSQL("DELETE FROM penjualan_item")
                execSQL("DELETE FROM penjualan")
                execSQL("DELETE FROM pengeluaran")
                execSQL("DELETE FROM pemakaian")
                execSQL("DELETE FROM produksi_bahan")
                execSQL("DELETE FROM produksi_biaya")
                execSQL("DELETE FROM produksi")
                execSQL("DELETE FROM barang")
                execSQL("DELETE FROM bahan")
            }
            db.barangDao().tambahSemua(barang)
            db.bahanDao().tambahSemua(bahan)
            db.produksiDao().tambahSemua(produksi)
            db.produksiDao().tambahBiaya(biaya)
            db.produksiDao().tambahBahan(produksiBahan)
            db.pengeluaranDao().tambahSemua(pengeluaran)
            db.pemakaianDao().tambahSemua(pemakaian)
            db.penjualanDao().tambahSemua(nota)
            db.penjualanDao().tambahItem(item)
            db.rombongDao().tambahSemua(rombong)
            db.rombongDao().tambahItem(rombongItem)
            // Backup dari versi lama belum punya daftar bahan: buat dari catatan belanja bahan.
            if (!json.has("bahan")) AppDatabase.isiBahanDariBelanja(db.openHelper.writableDatabase)
        }
        json.optJSONObject("pengaturan")?.let {
            pengaturan.simpan(it.optString("namaToko"), it.optLong("minimalBeli"))
        }
        Ringkasan(barang.size, produksi.size, pengeluaran.size, nota.size)
    }

    companion object {
        const val FORMAT_VERSI = 9
    }
}
