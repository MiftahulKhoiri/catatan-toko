package com.miftahulkhoiri.catatantoko.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

private const val STOK_SQL = """
    (b.stokAwal
     + COALESCE((SELECT SUM(hasil) FROM produksi WHERE barangId = b.id AND draft = 0), 0)
     + COALESCE((SELECT SUM(jumlah) FROM pengeluaran WHERE barangId = b.id), 0)
     - COALESCE((SELECT SUM(jumlah) FROM penjualan_item WHERE barangId = b.id), 0)
     - COALESCE((SELECT SUM(MAX(dibawa - sisa, 0)) FROM jualan_rombong_item WHERE barangId = b.id), 0))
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
            "(SELECT COUNT(*) FROM penjualan_item WHERE barangId = :id) + " +
            "(SELECT COUNT(*) FROM jualan_rombong_item WHERE barangId = :id)",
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

private const val DIBELI_SQL = "COALESCE((SELECT SUM(jumlah) FROM pengeluaran WHERE bahanId = h.id), 0)"
private const val DIBUAT_SQL = "COALESCE((SELECT SUM(hasil) FROM produksi WHERE hasilBahanId = h.id AND draft = 0), 0)"
private const val DIPAKAI_SQL = "(COALESCE((SELECT SUM(pb.jumlah) FROM produksi_bahan pb " +
    "JOIN produksi p ON p.id = pb.produksiId WHERE pb.bahanId = h.id AND p.draft = 0), 0) " +
    "+ COALESCE((SELECT SUM(jumlah) FROM pemakaian WHERE bahanId = h.id), 0))"

@Dao
interface BahanDao {
    @Query(
        "SELECT h.*, (h.stokAwal + $DIBELI_SQL + $DIBUAT_SQL - $DIPAKAI_SQL) AS stok, " +
            "$DIBELI_SQL AS dibeli, $DIBUAT_SQL AS dibuat, $DIPAKAI_SQL AS dipakai " +
            "FROM bahan h ORDER BY h.nama COLLATE NOCASE",
    )
    fun semuaDenganStok(): Flow<List<BahanDenganStok>>

    @Query(
        "SELECT h.*, (h.stokAwal + $DIBELI_SQL + $DIBUAT_SQL - $DIPAKAI_SQL) AS stok, " +
            "$DIBELI_SQL AS dibeli, $DIBUAT_SQL AS dibuat, $DIPAKAI_SQL AS dipakai " +
            "FROM bahan h WHERE h.id = :id",
    )
    suspend fun cariDenganStok(id: Long): BahanDenganStok?

    @Query("SELECT * FROM bahan WHERE id = :id")
    suspend fun cari(id: Long): BahanEntity?

    @Query("SELECT * FROM bahan WHERE LOWER(TRIM(nama)) = LOWER(TRIM(:nama)) LIMIT 1")
    suspend fun cariNama(nama: String): BahanEntity?

    @Query("SELECT tanggal, hargaSatuan AS harga FROM pengeluaran WHERE bahanId = :id ORDER BY tanggal DESC, id DESC LIMIT 1")
    suspend fun hargaBelanjaTerbaru(id: Long): HargaBertanggal?

    @Query("UPDATE bahan SET isiGram = :gram WHERE id = :id")
    suspend fun ubahIsiGram(id: Long, gram: Double)

    @Query("UPDATE bahan SET setengahJadi = 1 WHERE id = :id")
    suspend fun tandaiSetengahJadi(id: Long)

    /** Berapa kali bahan ini dibuat lewat Produksi (termasuk yang belum selesai). */
    @Query("SELECT COUNT(*) FROM produksi WHERE hasilBahanId = :id")
    suspend fun jumlahDibuat(id: Long): Int

    @Query("UPDATE bahan SET hargaTerakhir = :harga WHERE id = :id")
    suspend fun ubahHarga(id: Long, harga: Long)

    /** Nama di catatan lama tetap ada, hanya hubungannya ke daftar bahan yang dilepas. */
    @Query("UPDATE pengeluaran SET bahanId = NULL WHERE bahanId = :id")
    suspend fun lepasDariBelanja(id: Long)

    @Query("UPDATE produksi_bahan SET bahanId = NULL WHERE bahanId = :id")
    suspend fun lepasDariProduksi(id: Long)

    @Query("UPDATE pemakaian SET bahanId = NULL WHERE bahanId = :id")
    suspend fun lepasDariPemakaian(id: Long)

    @Query("SELECT * FROM bahan") suspend fun semuaList(): List<BahanEntity>
    @Insert suspend fun tambahSemua(list: List<BahanEntity>)
    @Insert suspend fun tambah(b: BahanEntity): Long
    @Update suspend fun ubah(b: BahanEntity)
    @Delete suspend fun hapus(b: BahanEntity)
}

@Dao
interface ProduksiDao {
    @Query(
        """
        SELECT p.id, p.tanggal, p.hasilBahanId IS NOT NULL AS setengahJadi,
               COALESCE(b.nama, h.nama, '') AS namaBarang, COALESCE(b.satuan, h.satuan, '') AS satuan, p.hasil, p.catatan, p.draft, p.kali,
               COALESCE((SELECT SUM(biaya) FROM produksi_biaya WHERE produksiId = p.id), 0) AS totalBiaya,
               COALESCE((SELECT SUM(CAST(ROUND(jumlah * hargaSatuan) AS INTEGER)) FROM produksi_bahan WHERE produksiId = p.id), 0) AS biayaBahan,
               COALESCE((SELECT GROUP_CONCAT(nama, ', ') FROM produksi_bahan WHERE produksiId = p.id), '') AS rincianBahan
        FROM produksi p
        LEFT JOIN barang b ON b.id = p.barangId
        LEFT JOIN bahan h ON h.id = p.hasilBahanId
        ORDER BY p.draft DESC, p.tanggal DESC, p.id DESC
        """,
    )
    fun semua(): Flow<List<ProduksiRingkas>>

    @Query("SELECT * FROM produksi WHERE id = :id")
    suspend fun cari(id: Long): ProduksiEntity?

    @Query("SELECT * FROM produksi WHERE barangId = :barangId AND draft = 0 ORDER BY tanggal DESC, id DESC LIMIT 1")
    suspend fun terakhirUntuk(barangId: Long): ProduksiEntity?

    @Query("SELECT * FROM produksi WHERE hasilBahanId = :bahanId AND draft = 0 ORDER BY tanggal DESC, id DESC LIMIT 1")
    suspend fun terakhirUntukBahan(bahanId: Long): ProduksiEntity?

    @Query("SELECT hasilBahanId AS bahanId, hasil AS jumlah, tanggal FROM produksi WHERE hasilBahanId IS NOT NULL AND draft = 0")
    fun bahanDibuat(): Flow<List<BahanDibuat>>

    @Query("SELECT * FROM produksi_biaya WHERE produksiId = :produksiId ORDER BY id")
    suspend fun biaya(produksiId: Long): List<ProduksiBiayaEntity>

    @Query(
        """
        SELECT COALESCE(SUM(pb.biaya), 0) FROM produksi_biaya pb
        JOIN produksi p ON p.id = pb.produksiId
        WHERE p.draft = 0 AND p.tanggal >= :dari AND p.tanggal < :sampai
        """,
    )
    fun totalBiaya(dari: Long, sampai: Long): Flow<Long>

    @Query("SELECT * FROM produksi_bahan WHERE produksiId = :produksiId ORDER BY id")
    suspend fun bahan(produksiId: Long): List<ProduksiBahanEntity>

    @Query(
        "SELECT pb.bahanId, pb.nama, pb.jumlah, pb.hargaSatuan, p.tanggal, p.hasilBahanId IS NOT NULL AS untukSetengahJadi FROM produksi_bahan pb " +
            "JOIN produksi p ON p.id = pb.produksiId WHERE p.draft = 0",
    )
    fun bahanTerpakai(): Flow<List<BahanTerpakai>>

    @Query("SELECT p.tanggal, pb.biaya, p.hasilBahanId IS NOT NULL AS untukSetengahJadi FROM produksi_biaya pb JOIN produksi p ON p.id = pb.produksiId WHERE p.draft = 0")
    fun biayaBertanggal(): Flow<List<BiayaBertanggal>>

    @Query("SELECT * FROM produksi_bahan") suspend fun semuaBahanList(): List<ProduksiBahanEntity>
    @Insert suspend fun tambahBahan(list: List<ProduksiBahanEntity>)

    @Query("DELETE FROM produksi_bahan WHERE produksiId = :produksiId")
    suspend fun hapusBahan(produksiId: Long)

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
interface PemakaianDao {
    @Query("SELECT * FROM pemakaian ORDER BY tanggal DESC, id DESC")
    fun semua(): Flow<List<PemakaianEntity>>

    @Query("SELECT * FROM pemakaian WHERE id = :id")
    suspend fun cari(id: Long): PemakaianEntity?

    @Query("SELECT * FROM pemakaian") suspend fun semuaList(): List<PemakaianEntity>
    @Insert suspend fun tambahSemua(list: List<PemakaianEntity>)
    @Insert suspend fun tambah(p: PemakaianEntity): Long
    @Update suspend fun ubah(p: PemakaianEntity)
    @Delete suspend fun hapus(p: PemakaianEntity)
}

@Dao
interface PengeluaranDao {
    @Query("SELECT * FROM pengeluaran ORDER BY tanggal DESC, id DESC")
    fun semua(): Flow<List<PengeluaranEntity>>

    @Query("SELECT * FROM pengeluaran WHERE id = :id")
    suspend fun cari(id: Long): PengeluaranEntity?

    @Query(
        """
        SELECT kategori,
               SUM(CASE WHEN totalBayar > 0 THEN totalBayar ELSE CAST(ROUND(jumlah * hargaSatuan) AS INTEGER) END) AS total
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
        SELECT n.id, n.tanggal, n.catatan, n.totalManual,
               COALESCE(SUM(CAST(ROUND(i.jumlah * i.hargaSatuan) AS INTEGER)), 0) + n.totalManual AS total,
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
        SELECT (SELECT COALESCE(SUM(CAST(ROUND(i.jumlah * i.hargaSatuan) AS INTEGER)), 0)
                FROM penjualan_item i JOIN penjualan n ON n.id = i.penjualanId
                WHERE n.tanggal >= :dari AND n.tanggal < :sampai)
             + (SELECT COALESCE(SUM(totalManual), 0) FROM penjualan
                WHERE tanggal >= :dari AND tanggal < :sampai)
             + (SELECT COALESCE(SUM(setoran), 0) FROM jualan_rombong
                WHERE selesai = 1 AND tanggal >= :dari AND tanggal < :sampai)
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

@Dao
interface RombongDao {
    @Query(
        """
        SELECT r.id, r.tanggal, r.rombong, r.selesai, r.setoran, r.catatan,
               COALESCE(GROUP_CONCAT(printf('%g', i.dibawa) || ' ' || b.nama, ', '), '') AS rincian,
               COALESCE(SUM(CAST(ROUND(MAX(i.dibawa - i.sisa, 0) * i.hargaJual) AS INTEGER)), 0) AS nilaiJual,
               COALESCE(SUM(CAST(ROUND(MAX(i.dibawa - i.sisa, 0) * i.hargaModal) AS INTEGER)), 0) AS modalTerjual
        FROM jualan_rombong r
        LEFT JOIN jualan_rombong_item i ON i.jualanId = r.id
        LEFT JOIN barang b ON b.id = i.barangId
        GROUP BY r.id
        ORDER BY r.selesai ASC, r.tanggal DESC, r.id DESC
        """,
    )
    fun semua(): Flow<List<RombongRingkas>>

    @Query("SELECT * FROM jualan_rombong WHERE id = :id")
    suspend fun cari(id: Long): JualanRombongEntity?

    @Query("SELECT * FROM jualan_rombong_item WHERE jualanId = :id ORDER BY id")
    suspend fun item(id: Long): List<JualanRombongItemEntity>

    @Query("SELECT DISTINCT rombong FROM jualan_rombong ORDER BY rombong COLLATE NOCASE")
    suspend fun namaRombong(): List<String>

    @Query("SELECT * FROM jualan_rombong") suspend fun semuaList(): List<JualanRombongEntity>
    @Query("SELECT * FROM jualan_rombong_item") suspend fun semuaItemList(): List<JualanRombongItemEntity>
    @Insert suspend fun tambahSemua(list: List<JualanRombongEntity>)
    @Insert suspend fun tambah(r: JualanRombongEntity): Long
    @Update suspend fun ubah(r: JualanRombongEntity)
    @Delete suspend fun hapus(r: JualanRombongEntity)
    @Insert suspend fun tambahItem(list: List<JualanRombongItemEntity>)

    @Query("DELETE FROM jualan_rombong_item WHERE jualanId = :id")
    suspend fun hapusItem(id: Long)
}
