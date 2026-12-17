package com.miftahulkhoiri.catatantoko.data.repository

import com.miftahulkhoiri.catatantoko.data.local.BarangDao
import com.miftahulkhoiri.catatantoko.data.local.BarangEntity
import kotlinx.coroutines.flow.Flow

/** Kontrak akses data barang. UI hanya mengenal interface ini. */
interface BarangRepository {
    fun semuaBarang(): Flow<List<BarangEntity>>
    suspend fun cariBarang(id: Long): BarangEntity?
    suspend fun simpan(barang: BarangEntity): Long
    suspend fun hapus(barang: BarangEntity)
}

/** Implementasi offline: data disimpan di HP memakai Room. */
class LocalBarangRepository(private val dao: BarangDao) : BarangRepository {
    override fun semuaBarang(): Flow<List<BarangEntity>> = dao.semua()

    override suspend fun cariBarang(id: Long): BarangEntity? = dao.cari(id)

    override suspend fun simpan(barang: BarangEntity): Long =
        if (barang.id == 0L) {
            dao.tambah(barang)
        } else {
            dao.ubah(barang)
            barang.id
        }

    override suspend fun hapus(barang: BarangEntity) = dao.hapus(barang)
}
