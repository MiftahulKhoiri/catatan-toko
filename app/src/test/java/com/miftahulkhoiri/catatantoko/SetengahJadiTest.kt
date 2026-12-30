package com.miftahulkhoiri.catatantoko

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import com.miftahulkhoiri.catatantoko.data.local.AppDatabase
import com.miftahulkhoiri.catatantoko.data.local.BahanEntity
import com.miftahulkhoiri.catatantoko.data.local.BarangEntity
import com.miftahulkhoiri.catatantoko.data.local.ProduksiBahanEntity
import com.miftahulkhoiri.catatantoko.data.local.ProduksiEntity
import com.miftahulkhoiri.catatantoko.data.repository.TokoRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Memakai database v0.7 (versi 9) berisi data, lalu dibuka dengan versi sekarang. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class SetengahJadiTest {

    private fun buatDatabaseV9(context: Context) {
        val file = context.getDatabasePath("catatan_toko.db")
        file.parentFile!!.mkdirs()
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            SKEMA_V9.forEach(db::execSQL)
            db.execSQL("INSERT INTO barang VALUES (1,'Pentol biasa','kg',60000,50000,0,0,1,1,1)")
            db.execSQL("INSERT INTO bahan VALUES (1,'Tepung','kg',10000,0,1)")
            db.execSQL("INSERT INTO pengeluaran VALUES (1,1000,'bahan','Tepung',20,10000,NULL,'',1,200000)")
            db.execSQL("INSERT INTO produksi VALUES (7,2000,1,2,'lama',0)")
            db.execSQL("INSERT INTO produksi_bahan VALUES (1,7,1,'Tepung',5,10000)")
            db.execSQL("INSERT INTO produksi_biaya VALUES (1,7,'Gas',5000)")
            db.version = 9
        }
    }

    @Test
    fun `data lama aman, setengah jadi masuk stok bahan dan modalnya terbawa`() = runBlocking<Unit> {
        val context = ApplicationProvider.getApplicationContext<Context>()
        buatDatabaseV9(context)
        val db = AppDatabase.getInstance(context)
        val toko = TokoRepository(db)

        // Data lama utuh setelah migrasi.
        assertEquals(1L, toko.cariProduksi(7)!!.barangId)
        assertEquals(1.0, toko.cariProduksi(7)!!.kali, 0.0)
        assertEquals(1, toko.bahanProduksi(7).size)
        assertEquals(1, toko.biayaProduksi(7).size)
        assertEquals(15.0, toko.cariBahan(1)!!.stok, 1e-9)
        assertEquals(2.0, toko.cariBarang(1)!!.stok, 1e-9)

        // Buat adonan 10 kg dari tepung 10 kg (Rp100.000) + giling Rp20.000 = Rp12.000/kg.
        toko.simpanProduksi(
            ProduksiEntity(tanggal = 3000, barangId = null, hasil = 10.0),
            listOf(ProduksiBahanEntity(produksiId = 0, bahanId = 1, nama = "Tepung", jumlah = 10.0, hargaSatuan = 10000)),
            listOf("Giling" to 20000L),
            setengahJadi = "Adonan" to "kg",
        )
        val adonan = toko.semuaBahan().first().first { it.bahan.nama == "Adonan" }
        assertTrue(adonan.bahan.setengahJadi)
        assertEquals(10.0, adonan.stok, 1e-9)
        assertEquals(12000L, adonan.bahan.hargaTerakhir)
        assertEquals(5.0, toko.cariBahan(1)!!.stok, 1e-9)

        // Pakai 500 gram adonan untuk 0,5 kg pentol.
        toko.simpanProduksi(
            ProduksiEntity(tanggal = 4000, barangId = 1, hasil = 0.5),
            listOf(ProduksiBahanEntity(produksiId = 0, bahanId = adonan.bahan.id, nama = "Adonan", jumlah = 0.5, hargaSatuan = 12000)),
            emptyList(),
        )
        assertEquals(9.5, toko.cariBahan(adonan.bahan.id)!!.stok, 1e-9)
        assertEquals(12000L, toko.cariBarang(1)!!.barang.hargaModal)

        // Modal adonan hanya dihitung terpakai saat adonannya dipakai (tidak dua kali).
        val terpakai = toko.bahanTerpakaiProduksi().first().filter { !it.untukSetengahJadi }.sumOf { it.nilai }
        assertEquals(50000L + 6000L, terpakai)

        val daftar = toko.semuaProduksi().first()
        assertEquals(3, daftar.size)
        assertEquals("Adonan", daftar.first { it.setengahJadi }.namaBarang)
        assertFalse(toko.hapusBahan(adonan.bahan.id))

        // Tambahan lewat SQL tanpa kolom baru (dipakai saat memulihkan backup lama) tetap bisa.
        db.openHelper.writableDatabase.execSQL(
            "INSERT INTO bahan (nama, satuan, hargaTerakhir, stokAwal, dibuatPada) VALUES ('Garam','kg',1,0,1)",
        )
        // Simpan biasa lewat daftar.
        toko.simpanBarang(BarangEntity(nama = "Es teh"))
        toko.simpanBahan(BahanEntity(nama = "Gula"))
        toko.hapusSemuaData()
        assertTrue(toko.semuaBahan().first().isEmpty())
        db.close()
    }

    private companion object {
        val ID = "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL"
        fun fk(kolom: String, tabel: String, hapus: String) =
            "FOREIGN KEY(`$kolom`) REFERENCES `$tabel`(`id`) ON UPDATE NO ACTION ON DELETE $hapus "
        fun indeks(tabel: String, vararg kolom: String) =
            kolom.map { "CREATE INDEX `index_${tabel}_$it` ON `$tabel` (`$it`)" }

        val SKEMA_V9 = listOf(
            "CREATE TABLE `barang` ($ID, `nama` TEXT NOT NULL, `satuan` TEXT NOT NULL, `hargaJual` INTEGER NOT NULL, " +
                "`hargaModal` INTEGER NOT NULL, `stokAwal` REAL NOT NULL, `stokMinimum` REAL NOT NULL, " +
                "`dijual` INTEGER NOT NULL, `lacakStok` INTEGER NOT NULL, `dibuatPada` INTEGER NOT NULL)",
            "CREATE TABLE `bahan` ($ID, `nama` TEXT NOT NULL, `satuan` TEXT NOT NULL, `hargaTerakhir` INTEGER NOT NULL, " +
                "`stokAwal` REAL NOT NULL, `dibuatPada` INTEGER NOT NULL)",
            "CREATE TABLE `produksi` ($ID, `tanggal` INTEGER NOT NULL, `barangId` INTEGER NOT NULL, `hasil` REAL NOT NULL, " +
                "`catatan` TEXT NOT NULL, `draft` INTEGER NOT NULL, " + fk("barangId", "barang", "RESTRICT") + ")",
            "CREATE TABLE `produksi_biaya` ($ID, `produksiId` INTEGER NOT NULL, `nama` TEXT NOT NULL, `biaya` INTEGER NOT NULL, " +
                fk("produksiId", "produksi", "CASCADE") + ")",
            "CREATE TABLE `produksi_bahan` ($ID, `produksiId` INTEGER NOT NULL, `bahanId` INTEGER, `nama` TEXT NOT NULL, " +
                "`jumlah` REAL NOT NULL, `hargaSatuan` INTEGER NOT NULL, " + fk("produksiId", "produksi", "CASCADE") + ")",
            "CREATE TABLE `pemakaian` ($ID, `tanggal` INTEGER NOT NULL, `bahanId` INTEGER, `nama` TEXT NOT NULL, " +
                "`jumlah` REAL NOT NULL, `hargaSatuan` INTEGER NOT NULL, `catatan` TEXT NOT NULL)",
            "CREATE TABLE `pengeluaran` ($ID, `tanggal` INTEGER NOT NULL, `kategori` TEXT NOT NULL, `nama` TEXT NOT NULL, " +
                "`jumlah` REAL NOT NULL, `hargaSatuan` INTEGER NOT NULL, `barangId` INTEGER, `catatan` TEXT NOT NULL, " +
                "`bahanId` INTEGER, `totalBayar` INTEGER NOT NULL, " + fk("barangId", "barang", "RESTRICT") + ")",
            "CREATE TABLE `penjualan` ($ID, `tanggal` INTEGER NOT NULL, `catatan` TEXT NOT NULL, `totalManual` INTEGER NOT NULL)",
            "CREATE TABLE `penjualan_item` ($ID, `penjualanId` INTEGER NOT NULL, `barangId` INTEGER NOT NULL, " +
                "`jumlah` REAL NOT NULL, `hargaSatuan` INTEGER NOT NULL, " +
                fk("penjualanId", "penjualan", "CASCADE") + ", " + fk("barangId", "barang", "RESTRICT") + ")",
            "CREATE TABLE `jualan_rombong` ($ID, `tanggal` INTEGER NOT NULL, `rombong` TEXT NOT NULL, `selesai` INTEGER NOT NULL, " +
                "`setoran` INTEGER NOT NULL, `catatan` TEXT NOT NULL)",
            "CREATE TABLE `jualan_rombong_item` ($ID, `jualanId` INTEGER NOT NULL, `barangId` INTEGER NOT NULL, " +
                "`dibawa` REAL NOT NULL, `sisa` REAL NOT NULL, `hargaJual` INTEGER NOT NULL, `hargaModal` INTEGER NOT NULL, " +
                fk("jualanId", "jualan_rombong", "CASCADE") + ", " + fk("barangId", "barang", "RESTRICT") + ")",
        ) + indeks("produksi", "barangId", "tanggal") + indeks("produksi_biaya", "produksiId") +
            indeks("produksi_bahan", "produksiId", "bahanId") + indeks("pemakaian", "tanggal", "bahanId") +
            indeks("pengeluaran", "barangId", "tanggal", "bahanId") + indeks("penjualan", "tanggal") +
            indeks("penjualan_item", "penjualanId", "barangId") + indeks("jualan_rombong", "tanggal") +
            indeks("jualan_rombong_item", "jualanId", "barangId")
    }
}
