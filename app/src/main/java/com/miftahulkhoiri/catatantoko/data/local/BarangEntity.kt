package com.miftahulkhoiri.catatantoko.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Satu jenis barang di toko.
 *
 * Stok TIDAK disimpan langsung, melainkan dihitung:
 * stok = stokAwal + total belanja - total penjualan.
 * Dengan begitu mengubah atau menghapus catatan belanja/penjualan
 * otomatis membuat stok tetap benar.
 */
@Entity(tableName = "barang")
data class BarangEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nama: String,
    val satuan: String = "pcs",
    /** Jumlah stok saat barang pertama kali dicatat. */
    val stokAwal: Double = 0.0,
    /** Batas stok menipis. Jika stok <= nilai ini, barang ditandai. */
    val stokMinimum: Double = 0.0,
    /** Harga dalam rupiah (tanpa desimal). */
    val hargaBeli: Long = 0,
    val hargaJual: Long = 0,
    val dibuatPada: Long = System.currentTimeMillis(),
)

/** Barang beserta stok yang sudah dihitung. */
data class BarangDenganStok(
    @Embedded val barang: BarangEntity,
    val stok: Double,
) {
    val menipis: Boolean get() = stok <= barang.stokMinimum
}
