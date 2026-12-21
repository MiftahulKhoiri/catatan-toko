package com.miftahulkhoiri.catatantoko.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.SoupKitchen
import androidx.compose.ui.graphics.vector.ImageVector

/** Daftar layar utama di bilah navigasi bawah. */
sealed class Tujuan(val rute: String, val judul: String, val ikon: ImageVector) {
    data object HariIni : Tujuan("hari_ini", "Hari Ini", Icons.Outlined.Home)
    data object Jual : Tujuan("jual", "Jual", Icons.Outlined.Payments)
    data object Produksi : Tujuan("produksi", "Produksi", Icons.Outlined.SoupKitchen)
    data object Belanja : Tujuan("belanja", "Belanja", Icons.Outlined.ShoppingCart)
    data object Produk : Tujuan("produk", "Stok", Icons.Outlined.Inventory2)

    companion object {
        val semua: List<Tujuan> by lazy { listOf(HariIni, Jual, Produksi, Belanja, Produk) }
    }
}

/** Layar isian (form). id = 0 berarti data baru. */
object RuteForm {
    const val BARANG = "barang_form?id={id}"
    const val BAHAN = "bahan_form?id={id}"
    const val PRODUKSI = "produksi_form?id={id}"
    const val BELANJA = "belanja_form?id={id}"
    const val JUAL = "jual_form?id={id}"
    const val PENDAPATAN = "pendapatan_form?id={id}"
    const val ROMBONG = "rombong_form?id={id}"
    const val PENGATURAN = "pengaturan"
    const val PAKAI = "pakai_form?id={id}"
    const val TABEL = "tabel_harian"
    const val LAPORAN = "laporan"

    fun barang(id: Long = 0) = "barang_form?id=$id"
    fun bahan(id: Long = 0) = "bahan_form?id=$id"
    fun produksi(id: Long = 0) = "produksi_form?id=$id"
    fun belanja(id: Long = 0) = "belanja_form?id=$id"
    fun jual(id: Long = 0) = "jual_form?id=$id"
    fun pendapatan(id: Long = 0) = "pendapatan_form?id=$id"
    fun rombong(id: Long = 0) = "rombong_form?id=$id"
    fun pakai(id: Long = 0) = "pakai_form?id=$id"
}
