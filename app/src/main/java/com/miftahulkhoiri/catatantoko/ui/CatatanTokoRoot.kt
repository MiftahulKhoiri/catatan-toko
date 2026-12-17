package com.miftahulkhoiri.catatantoko.ui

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
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.miftahulkhoiri.catatantoko.ui.navigation.Tujuan
import com.miftahulkhoiri.catatantoko.ui.screens.BelanjaScreen
import com.miftahulkhoiri.catatantoko.ui.screens.LaporanScreen
import com.miftahulkhoiri.catatantoko.ui.screens.PendapatanScreen
import com.miftahulkhoiri.catatantoko.ui.screens.StokScreen

@Composable
fun CatatanTokoRoot() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    Scaffold(
        bottomBar = {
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
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Tujuan.Belanja.rute,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(Tujuan.Belanja.rute) { BelanjaScreen() }
            composable(Tujuan.Pendapatan.rute) { PendapatanScreen() }
            composable(Tujuan.Stok.rute) { StokScreen() }
            composable(Tujuan.Laporan.rute) { LaporanScreen() }
        }
    }
}
