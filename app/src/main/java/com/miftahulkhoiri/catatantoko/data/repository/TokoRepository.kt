package com.miftahulkhoiri.catatantoko.data.repository

import androidx.room.withTransaction
import com.miftahulkhoiri.catatantoko.data.local.AppDatabase
import com.miftahulkhoiri.catatantoko.data.local.BarangDenganStok
import com.miftahulkhoiri.catatantoko.data.local.BarangEntity
import com.miftahulkhoiri.catatantoko.data.local.Kategori
import com.miftahulkhoiri.catatantoko.data.local.PengeluaranEntity
import com.miftahulkhoiri.catatantoko.data.local.PenjualanEntity
import com.miftahulkhoiri.catatantoko.data.local.PenjualanItemEntity
import com.miftahulkhoiri.catatantoko.data.local.ProduksiBiayaEntity
import com.miftahulkhoiri.catatantoko.data.local.ProduksiEntity
import kotlinx.coroutines.flow.Flow

/**
 * Satu pintu akses data toko (offline, Room).
 * Nanti saat ada server, sinkronisasi cukup ditambahkan di sini.
 */
class TokoRepository(private val db: AppDatabase) {
    private val barangDao = db.barangDao()
    private val produksiDao = db.produksiDao()
    private val pengeluaranDao = db.pengeluaranDao()
    private val penjualanDao = db.penjualanDao()

    // ---- Barang ----
    fun semuaBarang(): Flow<List<BarangDenganStok>> = barangDao.semuaDenganStok()
    suspend fun cariBarang(id: Long) = barangDao.cariDenganStok(id)

    suspend fun simpanBarang(b: BarangEntity): Long =
        if (b.id == 0L) barangDao.tambah(b) else { barangDao.ubah(b); b.id }

    /** false jika barang sudah dipakai di catatan lain. */
    suspend fun hapusBarang(id: Long): Boolean {
        if (barangDao.jumlahTransaksi(id) > 0) return false
        barangDao.cari(id)?.let { barangDao.hapus(it) }
        return true
    }

    // ---- Produksi ----
    fun semuaProduksi() = produksiDao.semua()
    suspend fun cariProduksi(id: Long) = produksiDao.cari(id)
    suspend fun biayaProduksi(id: Long) = produksiDao.biaya(id)
    suspend fun produksiTerakhir(barangId: Long) = produksiDao.terakhirUntuk(barangId)

    suspend fun simpanProduksi(p: ProduksiEntity, biaya: List<Pair<String, Long>>) {
        db.withTransaction {
            val id = if (p.id == 0L) produksiDao.tambah(p) else { produksiDao.ubah(p); p.id }
            produksiDao.hapusBiaya(id)
            produksiDao.tambahBiaya(biaya.map { ProduksiBiayaEntity(produksiId = id, nama = it.first, biaya = it.second) })
            // Modal per satuan barang = biaya produksi terakhir / hasil.
            val terakhir = produksiDao.terakhirUntuk(p.barangId)
            if (terakhir != null && terakhir.hasil > 0) {
                val total = produksiDao.biaya(terakhir.id).sumOf { it.biaya }
                barangDao.ubahModal(p.barangId, Math.round(total / terakhir.hasil))
            }
        }
    }

    suspend fun hapusProduksi(id: Long) {
        produksiDao.cari(id)?.let { produksiDao.hapus(it) }
    }

    fun totalBiayaProduksi(dari: Long, sampai: Long) = produksiDao.totalBiaya(dari, sampai)

    // ---- Belanja & biaya ----
    fun semuaPengeluaran() = pengeluaranDao.semua()
    suspend fun cariPengeluaran(id: Long) = pengeluaranDao.cari(id)

    suspend fun simpanPengeluaran(p: PengeluaranEntity) {
        db.withTransaction {
            if (p.id == 0L) pengeluaranDao.tambah(p) else pengeluaranDao.ubah(p)
            if (p.kategori == Kategori.DAGANGAN && p.barangId != null) {
                barangDao.ubahModal(p.barangId, p.hargaSatuan)
            }
        }
    }

    suspend fun hapusPengeluaran(id: Long) {
        pengeluaranDao.cari(id)?.let { pengeluaranDao.hapus(it) }
    }

    fun totalPengeluaran(dari: Long, sampai: Long) = pengeluaranDao.totalPerKategori(dari, sampai)

    // ---- Penjualan ----
    fun semuaNota() = penjualanDao.semuaNota()
    suspend fun cariNota(id: Long) = penjualanDao.cari(id)
    suspend fun itemNota(id: Long) = penjualanDao.item(id)

    suspend fun simpanNota(nota: PenjualanEntity, item: List<PenjualanItemEntity>) {
        db.withTransaction {
            val id = if (nota.id == 0L) penjualanDao.tambah(nota) else { penjualanDao.ubah(nota); nota.id }
            penjualanDao.hapusItem(id)
            penjualanDao.tambahItem(item.map { it.copy(id = 0, penjualanId = id) })
        }
    }

    suspend fun hapusNota(id: Long) {
        penjualanDao.cari(id)?.let { penjualanDao.hapus(it) }
    }

    fun totalPendapatan(dari: Long, sampai: Long) = penjualanDao.totalPendapatan(dari, sampai)
    fun penjualanPerProduk(dari: Long, sampai: Long) = penjualanDao.perProduk(dari, sampai)
}
