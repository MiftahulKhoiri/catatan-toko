package com.miftahulkhoiri.catatantoko

import com.miftahulkhoiri.catatantoko.ui.isianDari
import com.miftahulkhoiri.catatantoko.ui.parseJumlah
import com.miftahulkhoiri.catatantoko.ui.pilihanKonversi
import org.junit.Assert.assertEquals
import org.junit.Test

class TakaranTest {
    private fun faktor(satuan: String, nama: String, isiGram: Double = 0.0) =
        pilihanKonversi(satuan, isiGram).first { it.first == nama }.second

    @Test
    fun `250 gram dari bahan per kg dan per bungkus`() {
        assertEquals(0.25, 250 * faktor("Kg", "gram"), 1e-9)
        assertEquals(0.5, 125 * faktor("bungkus", "gram", isiGram = 250.0), 1e-9)
        assertEquals(1, pilihanKonversi("bungkus").size)
    }

    @Test
    fun `jumlah kecil dibuka lagi dalam gram tanpa berubah nilainya`() {
        listOf(0.25, 0.007, 0.0005, 0.333).forEach { kg ->
            val i = isianDari(kg, "kg")
            assertEquals("gram", i.satuan)
            assertEquals(kg, parseJumlah(i.teks)!! * i.faktor, 1e-9)
        }
        assertEquals("250", isianDari(0.25, "kg").teks)
        assertEquals("125", isianDari(0.5, "bungkus", 250.0).teks)
        assertEquals("2,5", isianDari(2.5, "kg").teks)
        assertEquals("0,5", isianDari(0.5, "bungkus").teks)
        assertEquals("300", isianDari(300.0, "gram").teks)
    }
}
