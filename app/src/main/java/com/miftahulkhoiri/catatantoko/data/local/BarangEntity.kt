package com.miftahulkhoiri.catatantoko.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Satu jenis barang di toko beserta jumlah stoknya. */
@Entity(tableName = "barang")
data class BarangEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nama: String,
    val satuan: String = "pcs",
    val stok: Double = 0.0,
    /** Harga dalam rupiah (tanpa desimal). */
    val hargaBeli: Long = 0,
    val hargaJual: Long = 0,
    val dibuatPada: Long = System.currentTimeMillis(),
)
