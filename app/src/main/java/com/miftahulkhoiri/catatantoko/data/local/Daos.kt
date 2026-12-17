package com.miftahulkhoiri.catatantoko.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

private const val STOK_SQL = """
    (b.stokAwal
     + COALESCE((SELECT SUM(hasil) FROM produksi WHERE barangId = b.id), 0)
     + COALESCE((SELECT SUM(jumlah) FROM pengeluaran WHERE barangId = b.id), 0)
     - COALESCE((SELECT SUM(jumlah) FROM penjualan_item WHERE barangId = b.id), 0))
"""

@Dao
interface BarangDao {
    @Query("SELECT b.*, $STOK_SQL AS stok FROM barang b ORDER BY b.dijual DESC, b.nama COLLATE NOCASE")
    fun semuaDenganStok(): Flow<List<BarangDenganStok>>

    @Query("SELECT b.*, $STOK_SQL AS stok FROM barang b WHERE b.id = :id")
    suspend fun cariDenganStok(id: Long): BarangDenganStok?

    @Query("SELECT * FROM barang WHERE id = :id")
    suspend fun cari(id: Long): BarangEntity?

    @Query(
        "SELECT (SELECT COUNT(*) FROM produksi WHERE barangId = :id) + " +
            "(SELECT COUNT(*) FROM pengeluaran WHERE barangId = :id) + " +
            "(SELECT COUNT(*) FROM penjualan_item WHERE barangId = :id)",
    )
    suspend fun jumlahTransaksi(id: Long): Int

    @Query("UPDATE barang SET hargaModal = :modal WHERE id = :id")
    suspend fun ubahModal(id: Long, modal: Long)

    @Query("SELECT * FROM barang") suspend fun semuaList(): List<BarangEntity>
    @Insert suspend fun tambahSemua(list: List<BarangEntity>)
    @Insert suspend fun tambah(barang: BarangEntity): Long
    @Update suspend fun ubah(barang: BarangEntity)
    @Delete suspend fun hapus(barang: BarangEntity)
}

@Dao
interface ProduksiDao {
    @Query(
        """
        SELECT p.id, p.tanggal, p.barangId, b.nama AS namaBarang, b.satuan, p.hasil, p.catatan,
               COALESCE((SELECT SUM(biaya) FROM produksi_biaya WHERE produksiId = p.id), 0) AS totalBiaya
        FROM produksi p JOIN barang b ON b.id = p.barangId
        ORDER BY p.tanggal DESC, p.id DESC
        """,
    )
    fun semua(): Flow<List<ProduksiRingkas>>

    @Query("SELECT * FROM produksi WHERE id = :id")
    suspend fun cari(id: Long): ProduksiEntity?

    @Query("SELECT * FROM produksi WHERE barangId = :barangId ORDER BY tanggal DESC, id DESC LIMIT 1")
    suspend fun terakhirUntuk(barangId: Long): ProduksiEntity?

    @Query("SELECT * FROM produksi_biaya WHERE produksiId = :produksiId ORDER BY id")
    suspend fun biaya(produksiId: Long): List<ProduksiBiayaEntity>

    @Query(
        """
        SELECT COALESCE(SUM(pb.biaya), 0) FROM produksi_biaya pb
        JOIN produksi p ON p.id = pb.produksiId
        WHERE p.tanggal >= :dari AND p.tanggal < :sampai
        """,
    )
    fun totalBiaya(dari: Long, sampai: Long): Flow<Long>

    @Query("SELECT * FROM produksi") suspend fun semuaList(): List<ProduksiEntity>
    @Query("SELECT * FROM produksi_biaya") suspend fun semuaBiayaList(): List<ProduksiBiayaEntity>
    @Insert suspend fun tambahSemua(list: List<ProduksiEntity>)
    @Insert suspend fun tambah(p: ProduksiEntity): Long
    @Update suspend fun ubah(p: ProduksiEntity)
    @Delete suspend fun hapus(p: ProduksiEntity)
    @Insert suspend fun tambahBiaya(list: List<ProduksiBiayaEntity>)

    @Query("DELETE FROM produksi_biaya WHERE produksiId = :produksiId")
    suspend fun hapusBiaya(produksiId: Long)
}

@Dao
interface PengeluaranDao {
    @Query("SELECT * FROM pengeluaran ORDER BY tanggal DESC, id DESC")
    fun semua(): Flow<List<PengeluaranEntity>>

    @Query("SELECT * FROM pengeluaran WHERE id = :id")
    suspend fun cari(id: Long): PengeluaranEntity?

    @Query(
        """
        SELECT kategori, SUM(CAST(ROUND(jumlah * hargaSatuan) AS INTEGER)) AS total
        FROM pengeluaran WHERE tanggal >= :dari AND tanggal < :sampai GROUP BY kategori
        """,
    )
    fun totalPerKategori(dari: Long, sampai: Long): Flow<List<TotalKategori>>

    @Query("SELECT * FROM pengeluaran") suspend fun semuaList(): List<PengeluaranEntity>
    @Insert suspend fun tambahSemua(list: List<PengeluaranEntity>)
    @Insert suspend fun tambah(p: PengeluaranEntity): Long
    @Update suspend fun ubah(p: PengeluaranEntity)
    @Delete suspend fun hapus(p: PengeluaranEntity)
}

@Dao
interface PenjualanDao {
    @Query(
        """
        SELECT n.id, n.tanggal, n.catatan,
               COALESCE(SUM(CAST(ROUND(i.jumlah * i.hargaSatuan) AS INTEGER)), 0) AS total,
               COALESCE(GROUP_CONCAT(printf('%g', i.jumlah) || ' ' || b.nama, ', '), '') AS rincian
        FROM penjualan n
        LEFT JOIN penjualan_item i ON i.penjualanId = n.id
        LEFT JOIN barang b ON b.id = i.barangId
        GROUP BY n.id
        ORDER BY n.tanggal DESC, n.id DESC
        """,
    )
    fun semuaNota(): Flow<List<NotaRingkas>>

    @Query("SELECT * FROM penjualan WHERE id = :id")
    suspend fun cari(id: Long): PenjualanEntity?

    @Query("SELECT * FROM penjualan_item WHERE penjualanId = :id")
    suspend fun item(id: Long): List<PenjualanItemEntity>

    @Query(
        """
        SELECT COALESCE(SUM(CAST(ROUND(i.jumlah * i.hargaSatuan) AS INTEGER)), 0)
        FROM penjualan_item i JOIN penjualan n ON n.id = i.penjualanId
        WHERE n.tanggal >= :dari AND n.tanggal < :sampai
        """,
    )
    fun totalPendapatan(dari: Long, sampai: Long): Flow<Long>

    @Query(
        """
        SELECT b.id AS barangId, b.nama, b.satuan, b.hargaModal,
               SUM(i.jumlah) AS jumlah,
               SUM(CAST(ROUND(i.jumlah * i.hargaSatuan) AS INTEGER)) AS pendapatan
        FROM penjualan_item i
        JOIN penjualan n ON n.id = i.penjualanId
        JOIN barang b ON b.id = i.barangId
        WHERE n.tanggal >= :dari AND n.tanggal < :sampai
        GROUP BY b.id ORDER BY pendapatan DESC
        """,
    )
    fun perProduk(dari: Long, sampai: Long): Flow<List<PenjualanPerProduk>>

    @Query("SELECT * FROM penjualan") suspend fun semuaList(): List<PenjualanEntity>
    @Query("SELECT * FROM penjualan_item") suspend fun semuaItemList(): List<PenjualanItemEntity>
    @Insert suspend fun tambahSemua(list: List<PenjualanEntity>)
    @Insert suspend fun tambah(n: PenjualanEntity): Long
    @Update suspend fun ubah(n: PenjualanEntity)
    @Delete suspend fun hapus(n: PenjualanEntity)
    @Insert suspend fun tambahItem(list: List<PenjualanItemEntity>)

    @Query("DELETE FROM penjualan_item WHERE penjualanId = :id")
    suspend fun hapusItem(id: Long)
}
