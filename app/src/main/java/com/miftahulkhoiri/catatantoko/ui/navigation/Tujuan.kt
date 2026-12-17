package com.miftahulkhoiri.catatantoko.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.ui.graphics.vector.ImageVector

/** Daftar layar utama di bilah navigasi bawah. */
sealed class Tujuan(val rute: String, val judul: String, val ikon: ImageVector) {
    data object Belanja : Tujuan("belanja", "Belanja", Icons.Outlined.ShoppingCart)
    data object Pendapatan : Tujuan("pendapatan", "Pendapatan", Icons.Outlined.Payments)
    data object Stok : Tujuan("stok", "Stok", Icons.Outlined.Inventory2)
    data object Laporan : Tujuan("laporan", "Laporan", Icons.Outlined.Assessment)

    companion object {
        val semua: List<Tujuan> by lazy { listOf(Belanja, Pendapatan, Stok, Laporan) }
    }
}
