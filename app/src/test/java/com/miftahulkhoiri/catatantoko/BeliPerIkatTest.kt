package com.miftahulkhoiri.catatantoko

import android.content.Context
import android.os.Looper
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.miftahulkhoiri.catatantoko.data.local.AppDatabase
import com.miftahulkhoiri.catatantoko.data.repository.TokoRepository
import com.miftahulkhoiri.catatantoko.ui.PengeluaranFormViewModel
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class BeliPerIkatTest {
    private val db = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext<Context>(), AppDatabase::class.java,
    ).build()
    private val toko = TokoRepository(db)

    @After
    fun tutup() = db.close()

    private fun form() = PengeluaranFormViewModel(SavedStateHandle(), toko)

    private fun simpan(vm: PengeluaranFormViewModel) {
        var selesai = false
        vm.simpan { selesai = true }
        val batas = System.currentTimeMillis() + 10_000
        while (!selesai && System.currentTimeMillis() < batas) {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(10)
        }
        assertTrue("belanja tersimpan (galat: ${vm.galat})", selesai)
    }

    @Test
    fun `beli per ikat menambah stok dalam piring lalu bungkus`() = runBlocking<Unit> {
        val vm = form()
        vm.bahanBaru("Piring kertas")
        vm.pilihCaraBeli("ikat")
        assertEquals("piring", vm.satuan)
        vm.jumlah = "3"
        vm.isiKemasan = "50"
        vm.hargaTotal = "45000"
        assertEquals(300L, vm.hargaPerSatuan())
        simpan(vm)

        val piring = toko.semuaBahan().first().single()
        assertEquals("piring", piring.bahan.satuan)
        assertEquals(150.0, piring.stok, 1e-9)
        assertEquals(300L, piring.bahan.hargaTerakhir)

        val vm2 = form()
        vm2.bahanBaru("Kerupuk")
        vm2.satuan = "bungkus"
        vm2.pilihCaraBeli("ikat")
        assertEquals("bungkus", vm2.satuan)
        vm2.jumlah = "2"
        vm2.isiKemasan = "10"
        vm2.pakaiTotal = false
        vm2.harga = "20000"
        assertEquals(40000L, vm2.total())
        simpan(vm2)
        val kerupuk = toko.semuaBahan().first().first { it.bahan.nama == "Kerupuk" }
        assertEquals("bungkus", kerupuk.bahan.satuan)
        assertEquals(20.0, kerupuk.stok, 1e-9)
        assertEquals(2000L, kerupuk.bahan.hargaTerakhir)

        // Beli lagi: satuan bahan lama tidak berubah.
        val vm3 = form()
        vm3.pilihBahan(kerupuk)
        vm3.pilihCaraBeli("ikat")
        assertEquals("bungkus", vm3.satuan)
    }

    @Test
    fun `bahan yang dicatat per ikat tidak bisa diisi per ikat lagi`() = runBlocking<Unit> {
        val vm = form()
        vm.bahanBaru("Daun")
        vm.satuan = "ikat"
        vm.hargaTotal = "5000"
        simpan(vm)

        val vm2 = form()
        vm2.pilihBahan(toko.semuaBahan().first().single())
        vm2.pilihCaraBeli("ikat")
        vm2.isiKemasan = "40"
        vm2.hargaTotal = "5000"
        vm2.simpan { }
        assertNotNull(vm2.galat)
        assertEquals(1.0, toko.semuaBahan().first().single().stok, 1e-9)
    }
}
