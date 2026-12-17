package com.miftahulkhoiri.catatantoko.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.miftahulkhoiri.catatantoko.ui.navigation.RuteForm
import com.miftahulkhoiri.catatantoko.ui.navigation.Tujuan
import com.miftahulkhoiri.catatantoko.ui.screens.BarangFormScreen
import com.miftahulkhoiri.catatantoko.ui.screens.DaftarTransaksiScreen
import com.miftahulkhoiri.catatantoko.ui.screens.FormTransaksiScreen
import com.miftahulkhoiri.catatantoko.ui.screens.LaporanScreen
import com.miftahulkhoiri.catatantoko.ui.screens.StokScreen

@Composable
fun CatatanTokoRoot() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val diTab = Tujuan.semua.any { it.rute == currentDestination?.route }

    val idArg = listOf(navArgument("id") { type = NavType.LongType; defaultValue = 0L })
    val kembali: () -> Unit = { navController.popBackStack() }

    Scaffold(
        // Inset atas & bawah diurus oleh tiap layar dan bilah navigasi.
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            if (diTab) {
                NavigationBar {
                    Tujuan.semua.forEach { tujuan ->
                        val terpilih = currentDestination?.hierarchy?.any { it.route == tujuan.rute } == true
                        NavigationBarItem(
                            selected = terpilih,
                            onClick = {
                                navController.navigate(tujuan.rute) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tujuan.ikon, contentDescription = tujuan.judul) },
                            label = { Text(tujuan.judul) },
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Tujuan.Laporan.rute,
            modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding),
        ) {
            composable(Tujuan.Laporan.rute) {
                LaporanScreen(onBukaBarang = { navController.navigate(RuteForm.barang(it)) })
            }
            composable(Tujuan.Belanja.rute) {
                DaftarTransaksiScreen(Jenis.BELANJA, onBuka = { navController.navigate(RuteForm.belanja(it)) })
            }
            composable(Tujuan.Jual.rute) {
                DaftarTransaksiScreen(Jenis.JUAL, onBuka = { navController.navigate(RuteForm.jual(it)) })
            }
            composable(Tujuan.Stok.rute) {
                StokScreen(onBukaBarang = { navController.navigate(RuteForm.barang(it)) })
            }

            composable(RuteForm.BARANG, arguments = idArg) {
                BarangFormScreen(onSelesai = kembali)
            }
            composable(RuteForm.BELANJA, arguments = idArg) {
                FormTransaksiScreen(
                    Jenis.BELANJA,
                    onSelesai = kembali,
                    onBarangBaru = { navController.navigate(RuteForm.barang()) },
                )
            }
            composable(RuteForm.JUAL, arguments = idArg) {
                FormTransaksiScreen(
                    Jenis.JUAL,
                    onSelesai = kembali,
                    onBarangBaru = { navController.navigate(RuteForm.barang()) },
                )
            }
        }
    }
}
