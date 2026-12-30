package com.miftahulkhoiri.catatantoko

import android.content.Context
import android.os.Looper
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.miftahulkhoiri.catatantoko.data.local.AppDatabase
import com.miftahulkhoiri.catatantoko.data.local.BahanDenganStok
import com.miftahulkhoiri.catatantoko.data.local.BahanEntity
import com.miftahulkhoiri.catatantoko.data.repository.TokoRepository
import com.miftahulkhoiri.catatantoko.ui.ProduksiFormViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Takaran diisi untuk 1 bungkus bumbu, lalu dibuat 12 bungkus. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class KaliKomposisiTest {
    private val db = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext<Context>(), AppDatabase::class.java,
    ).build()
    private val toko = TokoRepository(db)

    @After
    fun tutup() = db.close()

    private fun tunggu(pesan: String, syarat: () -> Boolean) {
        val batas = System.currentTimeMillis() + 10_000
        while (!syarat() && System.currentTimeMillis() < batas) {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(10)
        }
        assertTrue(pesan, syarat())
    }

    private fun simpan(vm: ProduksiFormViewModel) {
        var selesai = false
        vm.simpan({ selesai = true })
        tunggu("produksi tersimpan (galat: ${vm.galat})") { selesai }
    }

    private suspend fun bahan(nama: String): BahanDenganStok = toko.semuaBahan().first().first { it.bahan.nama == nama }

    private fun ProduksiFormViewModel.pakai(b: BahanDenganStok, jumlah: String, gram: Boolean) {
        tambahBahan(b)
        bahan.last().apply {
            this.jumlah = jumlah
            if (gram) { satuanIsi = "gram"; faktor = 0.001 }
        }
    }

    @Test
    fun `12 bungkus bumbu mengurangi semua bahan 12 kali`() = runBlocking<Unit> {
        toko.simpanBahan(BahanEntity(nama = "Garam", satuan = "kg", hargaTerakhir = 10000, stokAwal = 5.0))
        toko.simpanBahan(BahanEntity(nama = "Lada", satuan = "bungkus", hargaTerakhir = 1000, stokAwal = 30.0))
        toko.simpanBahan(BahanEntity(nama = "Micin", satuan = "kg", hargaTerakhir = 40000, stokAwal = 1.0))
        toko.simpanBahan(BahanEntity(nama = "Bawang putih", satuan = "kg", hargaTerakhir = 30000, stokAwal = 1.0))

        val vm = ProduksiFormViewModel(SavedStateHandle(), toko)
        vm.setengahJadi = true
        vm.hasilBahanBaru("Bumbu")
        vm.satuanHasilBahan = "bungkus"
        vm.pakai(bahan("Garam"), "250", gram = true)
        vm.pakai(bahan("Lada"), "2", gram = false)
        vm.pakai(bahan("Micin"), "50", gram = true)
        vm.pakai(bahan("Bawang putih"), "10", gram = true)
        vm.hasil = "1"

        // Kosong atau 0 kali ditolak.
        vm.kali = ""
        vm.simpan({})
        assertNotNull(vm.galat)

        vm.kali = "12"
        assertEquals(12.0, vm.hasilTotal()!!, 1e-9)
        // 30.000 + 24.000 + 24.000 + 3.600
        assertEquals(81600L, vm.totalBahan())
        assertEquals(6800L, vm.modalPerSatuan())
        simpan(vm)

        assertEquals(2.0, bahan("Garam").stok, 1e-9)
        assertEquals(6.0, bahan("Lada").stok, 1e-9)
        assertEquals(0.4, bahan("Micin").stok, 1e-9)
        assertEquals(0.88, bahan("Bawang putih").stok, 1e-9)
        assertEquals(12.0, bahan("Bumbu").stok, 1e-9)
        assertEquals("bungkus", bahan("Bumbu").bahan.satuan)
        assertEquals(6800L, bahan("Bumbu").bahan.hargaTerakhir)

        // Membuat lagi: takaran 1 bungkus sudah terisi, tinggal ganti jumlahnya.
        val lagi = ProduksiFormViewModel(SavedStateHandle(), toko)
        lagi.setengahJadi = true
        lagi.pilihHasilBahan(bahan("Bumbu"))
        tunggu("takaran lama terisi") { lagi.bahan.size == 4 }
        assertEquals(listOf("250", "2", "50", "10"), lagi.bahan.map { it.jumlah })
        assertEquals("1", lagi.hasil)
        assertEquals("12", lagi.kali)
        lagi.kali = "3"
        simpan(lagi)
        assertEquals(1.25, bahan("Garam").stok, 1e-9)
        assertEquals(0.0, bahan("Lada").stok, 1e-9)
        assertEquals(15.0, bahan("Bumbu").stok, 1e-9)

        // Mengubah catatan 12 menjadi 10 mengembalikan bahan untuk 2 bungkus.
        val pertama = toko.semuaProduksi().first().first { it.kali == 12.0 }
        val ubah = ProduksiFormViewModel(SavedStateHandle(mapOf("id" to pertama.id)), toko)
        tunggu("catatan terbuka") { ubah.bahan.size == 4 }
        assertEquals("250", ubah.bahan.first().jumlah)
        ubah.kali = "10"
        simpan(ubah)
        assertEquals(1.75, bahan("Garam").stok, 1e-9)
        assertEquals(4.0, bahan("Lada").stok, 1e-9)
        assertEquals(13.0, bahan("Bumbu").stok, 1e-9)
    }
}
