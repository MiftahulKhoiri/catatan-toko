package com.miftahulkhoiri.catatantoko.data.repository

import com.miftahulkhoiri.catatantoko.data.local.BarangDao
import com.miftahulkhoiri.catatantoko.data.local.BarangDenganStok
import com.miftahulkhoiri.catatantoko.data.local.BarangEntity
import kotlinx.coroutines.flow.Flow

/** Kontrak akses data barang. UI hanya mengenal interface ini. */
interface BarangRepository {
    fun semuaBarang(): Flow<List<BarangDenganStok>>
    suspend fun cariBarang(id: Long): BarangDenganStok?
    suspend fun simpan(barang: BarangEntity): Long

    /** Menghapus barang. Gagal (false) jika barang sudah punya catatan belanja/penjualan. */
    suspend fun hapus(id: Long): Boolean
}

/** Implementasi offline: data disimpan di HP memakai Room. */
class LocalBarangRepository(private val dao: BarangDao) : BarangRepository {
    override fun semuaBarang(): Flow<List<BarangDenganStok>> = dao.semuaDenganStok()

    override suspend fun cariBarang(id: Long): BarangDenganStok? = dao.cariDenganStok(id)

    override suspend fun simpan(barang: BarangEntity): Long =
        if (barang.id == 0L) {
            dao.tambah(barang)
        } else {
            dao.ubah(barang)
            barang.id
        }

    override suspend fun hapus(id: Long): Boolean {
        if (dao.jumlahTransaksi(id) > 0) return false
        val barang = dao.cari(id) ?: return true
        dao.hapus(barang)
        return true
    }
}
