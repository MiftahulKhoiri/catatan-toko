package com.miftahulkhoiri.catatantoko.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

private const val STOK_SQL = """
    (b.stokAwal
     + COALESCE((SELECT SUM(jumlah) FROM belanja WHERE barangId = b.id), 0)
     - COALESCE((SELECT SUM(jumlah) FROM penjualan WHERE barangId = b.id), 0))
"""

@Dao
interface BarangDao {
    @Query("SELECT b.*, $STOK_SQL AS stok FROM barang b ORDER BY b.nama COLLATE NOCASE")
    fun semuaDenganStok(): Flow<List<BarangDenganStok>>

    @Query("SELECT b.*, $STOK_SQL AS stok FROM barang b WHERE b.id = :id")
    suspend fun cariDenganStok(id: Long): BarangDenganStok?

    @Query("SELECT * FROM barang WHERE id = :id")
    suspend fun cari(id: Long): BarangEntity?

    @Query(
        "SELECT (SELECT COUNT(*) FROM belanja WHERE barangId = :id) + " +
            "(SELECT COUNT(*) FROM penjualan WHERE barangId = :id)",
    )
    suspend fun jumlahTransaksi(id: Long): Int

    @Insert
    suspend fun tambah(barang: BarangEntity): Long

    @Update
    suspend fun ubah(barang: BarangEntity)

    @Delete
    suspend fun hapus(barang: BarangEntity)
}
