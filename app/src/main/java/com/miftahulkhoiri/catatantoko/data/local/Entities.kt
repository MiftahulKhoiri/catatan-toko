package com.miftahulkhoiri.catatantoko.data.local

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Produk/barang toko. Bisa barang yang dijual (pentol, es teh, barang dagangan)
 * atau pelengkap yang tidak dijual terpisah (bumbu kacang, saos lombok).
 *
 * Stok TIDAK disimpan, tetapi dihitung:
 * stok = stokAwal + hasil produksi + belanja barang dagangan - terjual.
 */
@Entity(tableName = "barang")
data class BarangEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nama: String,
    val satuan: String = "pcs",
    /** Harga jual per satuan (rupiah). */
    val hargaJual: Long = 0,
    /** Modal per satuan: diisi otomatis dari produksi/belanja terakhir, bisa juga manual. */
    val hargaModal: Long = 0,
    val stokAwal: Double = 0.0,
    /** Ditandai menipis jika stok <= nilai ini. */
    val stokMinimum: Double = 0.0,
    /** false = pelengkap (tidak muncul di kasir). */
    val dijual: Boolean = true,
    /** false = stok tidak dihitung (mis. es teh yang dibuat saat dipesan). */
    val lacakStok: Boolean = true,
    val dibuatPada: Long = System.currentTimeMillis(),
)

data class BarangDenganStok(
    @Embedded val barang: BarangEntity,
    val stok: Double,
) {
    val menipis: Boolean get() = barang.lacakStok && stok <= barang.stokMinimum
}

/**
 * Satu kali produksi (batch), mis. bikin 300 pentol biasa.
 * Hasilnya salah satu dari:
 * - barang siap jual ([barangId] terisi), atau
 * - bahan setengah jadi ([hasilBahanId] terisi), mis. adonan; masuk ke stok bahan
 *   dan bisa dipakai lagi di produksi lain.
 */
@Entity(
    tableName = "produksi",
    foreignKeys = [
        ForeignKey(BarangEntity::class, ["id"], ["barangId"], onDelete = ForeignKey.RESTRICT),
        ForeignKey(BahanEntity::class, ["id"], ["hasilBahanId"], onDelete = ForeignKey.RESTRICT),
    ],
    indices = [Index("barangId"), Index("tanggal"), Index("hasilBahanId")],
)
data class ProduksiEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tanggal: Long,
    /** Barang siap jual yang dibuat; null jika hasilnya bahan setengah jadi. */
    val barangId: Long?,
    /** Jumlah hasil (dalam satuan barang/bahan yang dibuat). */
    val hasil: Double,
    val catatan: String = "",
    /** true = belum selesai dicatat; tidak dihitung ke stok, pemakaian bahan, maupun modal. */
    val draft: Boolean = false,
    /** Bahan setengah jadi yang dibuat; null jika hasilnya barang siap jual. */
    val hasilBahanId: Long? = null,
    /**
     * Berapa komposisi (resep) yang dibuat. [hasil] dan jumlah bahan yang tersimpan sudah total
     * (sudah dikali); angka ini hanya untuk menampilkan lagi takaran 1 komposisi.
     */
    @ColumnInfo(defaultValue = "1") val kali: Double = 1.0,
)

/** Rincian biaya satu produksi: bahan, gas, dll. */
@Entity(
    tableName = "produksi_biaya",
    foreignKeys = [
        ForeignKey(ProduksiEntity::class, ["id"], ["produksiId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("produksiId")],
)
data class ProduksiBiayaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val produksiId: Long,
    val nama: String,
    val biaya: Long,
)

data class ProduksiRingkas(
    val id: Long,
    val tanggal: Long,
    /** true = hasilnya bahan setengah jadi (masuk ke stok bahan). */
    val setengahJadi: Boolean,
    val namaBarang: String,
    val satuan: String,
    val hasil: Double,
    val totalBiaya: Long,
    val catatan: String,
    val biayaBahan: Long = 0,
    val rincianBahan: String = "",
    val draft: Boolean = false,
    val kali: Double = 1.0,
) {
    /** Modal = bahan yang dipakai + biaya lain. */
    val totalModal: Long get() = totalBiaya + biayaBahan
    val modalPerSatuan: Long get() = if (hasil > 0) Math.round(totalModal / hasil) else 0
}

object Kategori {
    const val BAHAN = "bahan"
    const val OPERASIONAL = "operasional"
    const val DAGANGAN = "dagangan"

    fun label(k: String) = when (k) {
        BAHAN -> "Bahan"
        OPERASIONAL -> "Operasional"
        DAGANGAN -> "Dagangan"
        else -> k
    }
}

/**
 * Bahan baku (daftar belanja): tepung, daging, telur, gas, dll.
 * Nama disimpan permanen supaya tinggal dipilih saat belanja dan produksi.
 *
 * Stok TIDAK disimpan, tetapi dihitung:
 * stok = stokAwal + total dibeli (Belanja) + total dibuat (Produksi setengah jadi)
 *        - total dipakai (Produksi + Pakai).
 */
@Entity(tableName = "bahan")
data class BahanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nama: String,
    val satuan: String = "pcs",
    /** Harga per satuan dari belanja terbaru, atau modal per satuan dari produksi setengah jadi terbaru. */
    val hargaTerakhir: Long = 0,
    val stokAwal: Double = 0.0,
    val dibuatPada: Long = System.currentTimeMillis(),
    /** Berat 1 satuan dalam gram (mis. 1 bungkus = 250), supaya bisa ditakar per gram. 0 = belum diisi. */
    @ColumnInfo(defaultValue = "0") val isiGram: Double = 0.0,
    /** true = dibuat sendiri lewat Produksi (adonan, bumbu, dll.). */
    @ColumnInfo(defaultValue = "0") val setengahJadi: Boolean = false,
)

data class BahanDenganStok(
    @Embedded val bahan: BahanEntity,
    val stok: Double,
    val dibeli: Double,
    /** Hasil produksi setengah jadi. */
    val dibuat: Double,
    val dipakai: Double,
)

/** Harga per satuan pada suatu tanggal. */
data class HargaBertanggal(val tanggal: Long, val harga: Long)

/** Hasil produksi bahan setengah jadi, beserta tanggalnya. */
data class BahanDibuat(val bahanId: Long, val jumlah: Double, val tanggal: Long)

/** Bahan yang dipakai dalam satu produksi. */
@Entity(
    tableName = "produksi_bahan",
    foreignKeys = [
        ForeignKey(ProduksiEntity::class, ["id"], ["produksiId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("produksiId"), Index("bahanId")],
)
data class ProduksiBahanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val produksiId: Long,
    /** null jika bahannya sudah dihapus dari daftar (nama tetap tersimpan). */
    val bahanId: Long?,
    val nama: String,
    val jumlah: Double,
    /** Harga per satuan saat produksi dicatat (harga belanja terbaru). */
    val hargaSatuan: Long,
) {
    val biaya: Long get() = Math.round(jumlah * hargaSatuan)
}

/**
 * Pemakaian bahan harian tanpa catatan produksi, mis. "kacang tanah 5 kg".
 * Mengurangi stok bahan; nilainya (jumlah × harga saat itu) dihitung sebagai bahan terpakai.
 */
@Entity(tableName = "pemakaian", indices = [Index("tanggal"), Index("bahanId")])
data class PemakaianEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tanggal: Long,
    /** null jika bahannya sudah dihapus dari daftar (nama tetap tersimpan). */
    val bahanId: Long?,
    val nama: String,
    val jumlah: Double,
    /** Harga per satuan saat dipakai (harga belanja terbaru). */
    val hargaSatuan: Long,
    val catatan: String = "",
) {
    val nilai: Long get() = Math.round(jumlah * hargaSatuan)
}

/** Bahan terpakai di produksi (yang sudah selesai), beserta tanggal produksinya. */
data class BahanTerpakai(
    val bahanId: Long?,
    val nama: String,
    val jumlah: Double,
    val hargaSatuan: Long,
    val tanggal: Long,
    /** true = dipakai membuat bahan setengah jadi; nilainya baru dihitung terpakai saat hasilnya dipakai. */
    val untukSetengahJadi: Boolean,
) {
    val nilai: Long get() = Math.round(jumlah * hargaSatuan)
}

/** Biaya lain produksi (gas, dll.) beserta tanggal produksinya. */
data class BiayaBertanggal(val tanggal: Long, val biaya: Long, val untukSetengahJadi: Boolean)

/**
 * Belanja & biaya di luar produksi: bahan (es teh, saos, kecap), operasional
 * (gas, plastik, listrik, gaji) atau barang dagangan (menambah stok barang).
 */
@Entity(
    tableName = "pengeluaran",
    foreignKeys = [
        ForeignKey(BarangEntity::class, ["id"], ["barangId"], onDelete = ForeignKey.RESTRICT),
    ],
    indices = [Index("barangId"), Index("tanggal"), Index("bahanId")],
)
data class PengeluaranEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tanggal: Long,
    val kategori: String,
    val nama: String,
    val jumlah: Double = 1.0,
    val hargaSatuan: Long,
    /** Hanya untuk kategori barang dagangan. */
    val barangId: Long? = null,
    val catatan: String = "",
    /** Hanya untuk kategori bahan: masuk ke stok bahan. */
    val bahanId: Long? = null,
    /** Total yang benar-benar dibayar (> 0). Mencegah selisih pembulatan harga per satuan. */
    val totalBayar: Long = 0,
) {
    val total: Long get() = if (totalBayar > 0) totalBayar else Math.round(jumlah * hargaSatuan)
}

/** Satu nota penjualan (bisa berisi beberapa barang). */
@Entity(tableName = "penjualan", indices = [Index("tanggal")])
data class PenjualanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tanggal: Long,
    val catatan: String = "",
    /** > 0 untuk catatan "total pendapatan" tanpa rincian barang (stok tidak berubah). */
    val totalManual: Long = 0,
)

@Entity(
    tableName = "penjualan_item",
    foreignKeys = [
        ForeignKey(PenjualanEntity::class, ["id"], ["penjualanId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(BarangEntity::class, ["id"], ["barangId"], onDelete = ForeignKey.RESTRICT),
    ],
    indices = [Index("penjualanId"), Index("barangId")],
)
data class PenjualanItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val penjualanId: Long,
    val barangId: Long,
    val jumlah: Double,
    val hargaSatuan: Long,
)

data class NotaRingkas(
    val id: Long,
    val tanggal: Long,
    val total: Long,
    val rincian: String,
    val catatan: String,
    val totalManual: Long = 0,
) {
    val hanyaTotal: Boolean get() = totalManual > 0 && rincian.isBlank()
}

data class PenjualanPerProduk(
    val barangId: Long,
    val nama: String,
    val satuan: String,
    val hargaModal: Long,
    val jumlah: Double,
    val pendapatan: Long,
) {
    val perkiraanLaba: Long get() = pendapatan - Math.round(jumlah * hargaModal)
}

data class TotalKategori(val kategori: String, val total: Long)

/**
 * Satu kali jualan keliling (rombong/gerobak) dalam sehari.
 * Berangkat: barang yang dibawa. Pulang: sisa (kembali ke stok) dan uang setoran.
 */
@Entity(tableName = "jualan_rombong", indices = [Index("tanggal")])
data class JualanRombongEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tanggal: Long,
    /** Nama rombong atau penjual, mis. "Rombong 1" / "Pak Budi". */
    val rombong: String,
    /** true jika sudah pulang dan setor uang. */
    val selesai: Boolean = false,
    val setoran: Long = 0,
    val catatan: String = "",
)

@Entity(
    tableName = "jualan_rombong_item",
    foreignKeys = [
        ForeignKey(JualanRombongEntity::class, ["id"], ["jualanId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(BarangEntity::class, ["id"], ["barangId"], onDelete = ForeignKey.RESTRICT),
    ],
    indices = [Index("jualanId"), Index("barangId")],
)
data class JualanRombongItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val jualanId: Long,
    val barangId: Long,
    val dibawa: Double,
    /** Sisa saat pulang; kembali ke stok. */
    val sisa: Double = 0.0,
    /** Harga jual & modal per satuan saat berangkat. */
    val hargaJual: Long,
    val hargaModal: Long,
) {
    val terjual: Double get() = (dibawa - sisa).coerceAtLeast(0.0)
}

data class RombongRingkas(
    val id: Long,
    val tanggal: Long,
    val rombong: String,
    val selesai: Boolean,
    val setoran: Long,
    val catatan: String,
    val rincian: String,
    /** Nilai barang terjual menurut harga jual. */
    val nilaiJual: Long,
    /** Modal barang terjual. */
    val modalTerjual: Long,
) {
    val untung: Long get() = setoran - modalTerjual
}
