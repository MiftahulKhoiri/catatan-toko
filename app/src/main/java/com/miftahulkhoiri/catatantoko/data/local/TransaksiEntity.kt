package com.miftahulkhoiri.catatantoko.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Catatan pembelian barang (belanja). Menambah stok. */
@Entity(
    tableName = "belanja",
    foreignKeys = [
        ForeignKey(
            entity = BarangEntity::class,
            parentColumns = ["id"],
            childColumns = ["barangId"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [Index("barangId"), Index("tanggal")],
)
data class BelanjaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Waktu transaksi (epoch millis). */
    val tanggal: Long,
    val barangId: Long,
    val jumlah: Double,
    /** Harga beli per satuan, rupiah. */
    val hargaSatuan: Long,
    val pemasok: String = "",
    val catatan: String = "",
) {
    val total: Long get() = Math.round(jumlah * hargaSatuan)
}

/** Catatan penjualan (pendapatan). Mengurangi stok. */
@Entity(
    tableName = "penjualan",
    foreignKeys = [
        ForeignKey(
            entity = BarangEntity::class,
            parentColumns = ["id"],
            childColumns = ["barangId"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [Index("barangId"), Index("tanggal")],
)
data class PenjualanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tanggal: Long,
    val barangId: Long,
    val jumlah: Double,
    /** Harga jual per satuan, rupiah. */
    val hargaSatuan: Long,
    val catatan: String = "",
) {
    val total: Long get() = Math.round(jumlah * hargaSatuan)
}

/** Baris daftar belanja/penjualan beserta nama barangnya. */
data class TransaksiDenganBarang(
    val id: Long,
    val tanggal: Long,
    val barangId: Long,
    @ColumnInfo(name = "namaBarang") val namaBarang: String,
    val satuan: String,
    val jumlah: Double,
    val hargaSatuan: Long,
    /** Pemasok (belanja) — kosong untuk penjualan. */
    val pemasok: String,
    val catatan: String,
) {
    val total: Long get() = Math.round(jumlah * hargaSatuan)
}
