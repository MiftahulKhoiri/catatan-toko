package com.miftahulkhoiri.catatantoko.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BelanjaDao {
    @Query(
        """
        SELECT t.id, t.tanggal, t.barangId, b.nama AS namaBarang, b.satuan,
               t.jumlah, t.hargaSatuan, t.pemasok, t.catatan
        FROM belanja t JOIN barang b ON b.id = t.barangId
        ORDER BY t.tanggal DESC, t.id DESC
        """,
    )
    fun semua(): Flow<List<TransaksiDenganBarang>>

    @Query("SELECT * FROM belanja WHERE id = :id")
    suspend fun cari(id: Long): BelanjaEntity?

    @Query("SELECT COALESCE(SUM(CAST(ROUND(jumlah * hargaSatuan) AS INTEGER)), 0) FROM belanja WHERE tanggal >= :dari AND tanggal < :sampai")
    fun total(dari: Long, sampai: Long): Flow<Long>

    @Insert
    suspend fun tambah(item: BelanjaEntity): Long

    @Update
    suspend fun ubah(item: BelanjaEntity)

    @Delete
    suspend fun hapus(item: BelanjaEntity)
}

@Dao
interface PenjualanDao {
    @Query(
        """
        SELECT t.id, t.tanggal, t.barangId, b.nama AS namaBarang, b.satuan,
               t.jumlah, t.hargaSatuan, '' AS pemasok, t.catatan
        FROM penjualan t JOIN barang b ON b.id = t.barangId
        ORDER BY t.tanggal DESC, t.id DESC
        """,
    )
    fun semua(): Flow<List<TransaksiDenganBarang>>

    @Query("SELECT * FROM penjualan WHERE id = :id")
    suspend fun cari(id: Long): PenjualanEntity?

    @Query("SELECT COALESCE(SUM(CAST(ROUND(jumlah * hargaSatuan) AS INTEGER)), 0) FROM penjualan WHERE tanggal >= :dari AND tanggal < :sampai")
    fun total(dari: Long, sampai: Long): Flow<Long>

    @Insert
    suspend fun tambah(item: PenjualanEntity): Long

    @Update
    suspend fun ubah(item: PenjualanEntity)

    @Delete
    suspend fun hapus(item: PenjualanEntity)
}
