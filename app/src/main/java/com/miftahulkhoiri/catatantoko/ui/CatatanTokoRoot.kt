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
import com.miftahulkhoiri.catatantoko.ui.screens.BahanFormScreen
import com.miftahulkhoiri.catatantoko.ui.screens.BarangFormScreen
import com.miftahulkhoiri.catatantoko.ui.screens.DaftarPengeluaranScreen
import com.miftahulkhoiri.catatantoko.ui.screens.DaftarPenjualanScreen
import com.miftahulkhoiri.catatantoko.ui.screens.DaftarProduksiScreen
import com.miftahulkhoiri.catatantoko.ui.screens.FormPemakaianScreen
import com.miftahulkhoiri.catatantoko.ui.screens.FormPengeluaranScreen
import com.miftahulkhoiri.catatantoko.ui.screens.HariIniScreen
import com.miftahulkhoiri.catatantoko.ui.screens.TabelHarianScreen
import com.miftahulkhoiri.catatantoko.ui.screens.FormProduksiScreen
import com.miftahulkhoiri.catatantoko.ui.screens.KasirScreen
import com.miftahulkhoiri.catatantoko.ui.screens.LaporanScreen
import com.miftahulkhoiri.catatantoko.ui.screens.PendapatanTotalScreen
import com.miftahulkhoiri.catatantoko.ui.screens.RombongFormScreen
import com.miftahulkhoiri.catatantoko.ui.screens.PengaturanScreen
import com.miftahulkhoiri.catatantoko.ui.screens.ProdukScreen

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
            startDestination = Tujuan.HariIni.rute,
            modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding),
        ) {
            val bukaBarang: (Long) -> Unit = { navController.navigate(RuteForm.barang(it)) }
            val barangBaru: () -> Unit = { navController.navigate(RuteForm.barang()) }

            composable(Tujuan.HariIni.rute) {
                HariIniScreen(
                    onBelanja = { navController.navigate(RuteForm.belanja()) },
                    onPakai = { navController.navigate(RuteForm.pakai()) },
                    onPendapatan = { navController.navigate(RuteForm.pendapatan()) },
                    onBukaCatatan = { c ->
                        navController.navigate(
                            when (c.jenis) {
                                JenisCatatan.BELANJA -> RuteForm.belanja(c.id)
                                JenisCatatan.PAKAI -> RuteForm.pakai(c.id)
                                JenisCatatan.PENDAPATAN -> RuteForm.pendapatan(c.id)
                                JenisCatatan.JUAL -> RuteForm.jual(c.id)
                                JenisCatatan.ROMBONG -> RuteForm.rombong(c.id)
                            },
                        )
                    },
                    onTabel = { navController.navigate(RuteForm.TABEL) },
                    onLaporan = { navController.navigate(RuteForm.LAPORAN) },
                    onStok = {
                        navController.navigate(Tujuan.Produk.rute) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onPengaturan = { navController.navigate(RuteForm.PENGATURAN) },
                )
            }
            composable(RuteForm.LAPORAN) {
                LaporanScreen(
                    onBukaBarang = bukaBarang,
                    onPengaturan = { navController.navigate(RuteForm.PENGATURAN) },
                    onKembali = kembali,
                )
            }
            composable(RuteForm.TABEL) { TabelHarianScreen(onKembali = kembali) }
            composable(RuteForm.PAKAI, arguments = idArg) { FormPemakaianScreen(onSelesai = kembali) }
            composable(Tujuan.Jual.rute) {
                DaftarPenjualanScreen(
                    onBuka = { navController.navigate(RuteForm.jual(it)) },
                    onBukaTotal = { navController.navigate(RuteForm.pendapatan(it)) },
                    onBukaRombong = { navController.navigate(RuteForm.rombong(it)) },
                )
            }
            composable(Tujuan.Produksi.rute) { DaftarProduksiScreen(onBuka = { navController.navigate(RuteForm.produksi(it)) }) }
            composable(Tujuan.Belanja.rute) { DaftarPengeluaranScreen(onBuka = { navController.navigate(RuteForm.belanja(it)) }) }
            composable(Tujuan.Produk.rute) {
                ProdukScreen(onBukaBarang = bukaBarang, onBukaBahan = { navController.navigate(RuteForm.bahan(it)) })
            }

            composable(RuteForm.BARANG, arguments = idArg) { BarangFormScreen(onSelesai = kembali) }
            composable(RuteForm.BAHAN, arguments = idArg) { BahanFormScreen(onSelesai = kembali) }
            composable(RuteForm.PRODUKSI, arguments = idArg) { FormProduksiScreen(
                    onSelesai = kembali,
                    onBarangBaru = barangBaru,
                    onBahanBaru = { navController.navigate(RuteForm.bahan()) },
                ) }
            composable(RuteForm.BELANJA, arguments = idArg) { FormPengeluaranScreen(onSelesai = kembali, onBarangBaru = barangBaru) }
            composable(RuteForm.ROMBONG, arguments = idArg) { RombongFormScreen(onSelesai = kembali) }
            composable(RuteForm.PENDAPATAN, arguments = idArg) { PendapatanTotalScreen(onSelesai = kembali) }
            composable(RuteForm.JUAL, arguments = idArg) { KasirScreen(onSelesai = kembali, onProdukBaru = barangBaru) }
            composable(RuteForm.PENGATURAN) { PengaturanScreen(onKembali = kembali) }
        }
    }
}
