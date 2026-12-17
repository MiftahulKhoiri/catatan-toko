package com.miftahulkhoiri.catatantoko.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BarangDao {
    @Query("SELECT * FROM barang ORDER BY nama COLLATE NOCASE")
    fun semua(): Flow<List<BarangEntity>>

    @Query("SELECT * FROM barang WHERE id = :id")
    suspend fun cari(id: Long): BarangEntity?

    @Insert
    suspend fun tambah(barang: BarangEntity): Long

    @Update
    suspend fun ubah(barang: BarangEntity)

    @Delete
    suspend fun hapus(barang: BarangEntity)
}
