package com.miftahulkhoiri.catatantoko.data.repository

import androidx.room.withTransaction
import com.miftahulkhoiri.catatantoko.data.local.AppDatabase
import com.miftahulkhoiri.catatantoko.data.local.BahanDenganStok
import com.miftahulkhoiri.catatantoko.data.local.BahanEntity
import com.miftahulkhoiri.catatantoko.data.local.ProduksiBahanEntity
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
    private val bahanDao = db.bahanDao()
    private val produksiDao = db.produksiDao()
    private val pengeluaranDao = db.pengeluaranDao()
    private val penjualanDao = db.penjualanDao()
    private val rombongDao = db.rombongDao()
    private val pemakaianDao = db.pemakaianDao()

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

    // ---- Bahan ----
    fun semuaBahan(): Flow<List<BahanDenganStok>> = bahanDao.semuaDenganStok()
    suspend fun cariBahan(id: Long) = bahanDao.cariDenganStok(id)

    /** null jika nama sudah dipakai bahan lain. */
    suspend fun simpanBahan(b: BahanEntity): Long? {
        val sama = bahanDao.cariNama(b.nama)
        if (sama != null && sama.id != b.id) return null
        return if (b.id == 0L) bahanDao.tambah(b) else { bahanDao.ubah(b); b.id }
    }

    /** Bahan dihapus dari daftar; catatan belanja & produksi lama tetap ada. */
    suspend fun hapusBahan(id: Long) {
        db.withTransaction {
            bahanDao.lepasDariBelanja(id)
            bahanDao.lepasDariProduksi(id)
            bahanDao.lepasDariPemakaian(id)
            bahanDao.cari(id)?.let { bahanDao.hapus(it) }
        }
    }

    private suspend fun perbaruiHargaBahan(id: Long?) {
        if (id == null) return
        bahanDao.hargaBelanjaTerbaru(id)?.let { bahanDao.ubahHarga(id, it) }
    }

    // ---- Produksi ----
    fun semuaProduksi() = produksiDao.semua()
    suspend fun cariProduksi(id: Long) = produksiDao.cari(id)
    suspend fun biayaProduksi(id: Long) = produksiDao.biaya(id)
    suspend fun bahanProduksi(id: Long) = produksiDao.bahan(id)
    suspend fun produksiTerakhir(barangId: Long) = produksiDao.terakhirUntuk(barangId)

    suspend fun simpanProduksi(
        p: ProduksiEntity,
        bahan: List<ProduksiBahanEntity>,
        biaya: List<Pair<String, Long>>,
    ) {
        db.withTransaction {
            val id = if (p.id == 0L) produksiDao.tambah(p) else { produksiDao.ubah(p); p.id }
            produksiDao.hapusBahan(id)
            produksiDao.tambahBahan(bahan.map { it.copy(id = 0, produksiId = id) })
            produksiDao.hapusBiaya(id)
            produksiDao.tambahBiaya(biaya.map { ProduksiBiayaEntity(produksiId = id, nama = it.first, biaya = it.second) })
            // Modal per satuan barang = (bahan + biaya lain) produksi terakhir / hasil.
            val terakhir = produksiDao.terakhirUntuk(p.barangId)
            if (terakhir != null && terakhir.hasil > 0) {
                val total = produksiDao.biaya(terakhir.id).sumOf { it.biaya } +
                    produksiDao.bahan(terakhir.id).sumOf { it.biaya }
                barangDao.ubahModal(p.barangId, Math.round(total / terakhir.hasil))
            }
        }
    }

    suspend fun hapusProduksi(id: Long) {
        db.withTransaction {
            produksiDao.hapusBahan(id)
            produksiDao.hapusBiaya(id)
            produksiDao.cari(id)?.let { produksiDao.hapus(it) }
        }
    }

    fun bahanTerpakaiProduksi() = produksiDao.bahanTerpakai()
    fun biayaProduksiBertanggal() = produksiDao.biayaBertanggal()

    // ---- Pemakaian bahan harian ----
    fun semuaPemakaian() = pemakaianDao.semua()
    suspend fun cariPemakaian(id: Long) = pemakaianDao.cari(id)

    suspend fun simpanPemakaian(p: com.miftahulkhoiri.catatantoko.data.local.PemakaianEntity) {
        if (p.id == 0L) pemakaianDao.tambah(p) else pemakaianDao.ubah(p)
    }

    suspend fun hapusPemakaian(id: Long) {
        pemakaianDao.cari(id)?.let { pemakaianDao.hapus(it) }
    }

    fun totalBiayaProduksi(dari: Long, sampai: Long) = produksiDao.totalBiaya(dari, sampai)

    // ---- Belanja & biaya ----
    fun semuaPengeluaran() = pengeluaranDao.semua()
    suspend fun cariPengeluaran(id: Long) = pengeluaranDao.cari(id)

    /**
     * Untuk belanja bahan: nama bahan dicari di daftar bahan (tidak peduli huruf besar/kecil),
     * kalau belum ada otomatis ditambahkan. Harga bahan ikut belanja terbaru.
     */
    suspend fun simpanPengeluaran(p: PengeluaranEntity, satuanBahanBaru: String = "pcs") {
        db.withTransaction {
            val lama = if (p.id != 0L) pengeluaranDao.cari(p.id) else null
            var data = p
            if (p.kategori == Kategori.BAHAN) {
                val bahanId = bahanDao.cariNama(p.nama)?.id
                    ?: bahanDao.tambah(BahanEntity(nama = p.nama.trim(), satuan = satuanBahanBaru.ifBlank { "pcs" }))
                data = p.copy(bahanId = bahanId)
            } else {
                data = p.copy(bahanId = null)
            }
            if (data.id == 0L) pengeluaranDao.tambah(data) else pengeluaranDao.ubah(data)
            if (data.kategori == Kategori.DAGANGAN && data.barangId != null) {
                barangDao.ubahModal(data.barangId, data.hargaSatuan)
            }
            perbaruiHargaBahan(data.bahanId)
            if (lama?.bahanId != data.bahanId) perbaruiHargaBahan(lama?.bahanId)
        }
    }

    suspend fun hapusPengeluaran(id: Long) {
        db.withTransaction {
            pengeluaranDao.cari(id)?.let { pengeluaranDao.hapus(it); perbaruiHargaBahan(it.bahanId) }
        }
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

    // ---- Jualan rombong ----
    fun semuaRombong() = rombongDao.semua()
    suspend fun cariRombong(id: Long) = rombongDao.cari(id)
    suspend fun itemRombong(id: Long) = rombongDao.item(id)
    suspend fun namaRombong() = rombongDao.namaRombong()

    suspend fun simpanRombong(r: com.miftahulkhoiri.catatantoko.data.local.JualanRombongEntity,
                              item: List<com.miftahulkhoiri.catatantoko.data.local.JualanRombongItemEntity>): Long =
        db.withTransaction {
            val id = if (r.id == 0L) rombongDao.tambah(r) else { rombongDao.ubah(r); r.id }
            rombongDao.hapusItem(id)
            rombongDao.tambahItem(item.map { it.copy(id = 0, jualanId = id) })
            id
        }

    suspend fun hapusRombong(id: Long) {
        db.withTransaction {
            rombongDao.hapusItem(id)
            rombongDao.cari(id)?.let { rombongDao.hapus(it) }
        }
    }

    /** Hapus SEMUA catatan (pengaturan seperti nama toko & PIN tetap). */
    suspend fun hapusSemuaData() {
        db.withTransaction {
            db.openHelper.writableDatabase.apply {
                listOf(
                    "jualan_rombong_item", "jualan_rombong", "penjualan_item", "penjualan",
                    "produksi_bahan", "produksi_biaya", "produksi", "pengeluaran", "pemakaian", "bahan", "barang",
                ).forEach { execSQL("DELETE FROM $it") }
            }
        }
    }

    fun totalPendapatan(dari: Long, sampai: Long) = penjualanDao.totalPendapatan(dari, sampai)
    fun penjualanPerProduk(dari: Long, sampai: Long) = penjualanDao.perProduk(dari, sampai)
}
