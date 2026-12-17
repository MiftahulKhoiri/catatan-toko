package com.miftahulkhoiri.catatantoko.data.repository

import androidx.room.withTransaction
import com.miftahulkhoiri.catatantoko.data.local.AppDatabase
import com.miftahulkhoiri.catatantoko.data.local.BelanjaEntity
import com.miftahulkhoiri.catatantoko.data.local.PenjualanEntity
import com.miftahulkhoiri.catatantoko.data.local.TransaksiDenganBarang
import kotlinx.coroutines.flow.Flow

/** Belanja dan penjualan. Stok barang dihitung otomatis dari catatan ini. */
interface TransaksiRepository {
    fun semuaBelanja(): Flow<List<TransaksiDenganBarang>>
    fun semuaPenjualan(): Flow<List<TransaksiDenganBarang>>
    suspend fun cariBelanja(id: Long): BelanjaEntity?
    suspend fun cariPenjualan(id: Long): PenjualanEntity?
    suspend fun simpanBelanja(item: BelanjaEntity)
    suspend fun simpanPenjualan(item: PenjualanEntity)
    suspend fun hapusBelanja(id: Long)
    suspend fun hapusPenjualan(id: Long)
    fun totalBelanja(dari: Long, sampai: Long): Flow<Long>
    fun totalPenjualan(dari: Long, sampai: Long): Flow<Long>
}

class LocalTransaksiRepository(private val db: AppDatabase) : TransaksiRepository {
    private val belanjaDao = db.belanjaDao()
    private val penjualanDao = db.penjualanDao()
    private val barangDao = db.barangDao()

    override fun semuaBelanja() = belanjaDao.semua()
    override fun semuaPenjualan() = penjualanDao.semua()
    override suspend fun cariBelanja(id: Long) = belanjaDao.cari(id)
    override suspend fun cariPenjualan(id: Long) = penjualanDao.cari(id)

    override suspend fun simpanBelanja(item: BelanjaEntity) {
        db.withTransaction {
            if (item.id == 0L) belanjaDao.tambah(item) else belanjaDao.ubah(item)
            // Harga beli terakhir disimpan ke data barang supaya form berikutnya terisi otomatis.
            barangDao.cari(item.barangId)?.let { barang ->
                if (barang.hargaBeli != item.hargaSatuan) {
                    barangDao.ubah(barang.copy(hargaBeli = item.hargaSatuan))
                }
            }
        }
    }

    override suspend fun simpanPenjualan(item: PenjualanEntity) {
        if (item.id == 0L) penjualanDao.tambah(item) else penjualanDao.ubah(item)
    }

    override suspend fun hapusBelanja(id: Long) {
        belanjaDao.cari(id)?.let { belanjaDao.hapus(it) }
    }

    override suspend fun hapusPenjualan(id: Long) {
        penjualanDao.cari(id)?.let { penjualanDao.hapus(it) }
    }

    override fun totalBelanja(dari: Long, sampai: Long) = belanjaDao.total(dari, sampai)
    override fun totalPenjualan(dari: Long, sampai: Long) = penjualanDao.total(dari, sampai)
}
