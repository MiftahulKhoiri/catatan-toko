package com.miftahulkhoiri.catatantoko.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun BelanjaScreen() = LayarSementara(
    judul = "Belanja",
    keterangan = "Catat pembelian barang untuk toko. Stok akan bertambah otomatis.",
)

@Composable
fun PendapatanScreen() = LayarSementara(
    judul = "Pendapatan",
    keterangan = "Catat penjualan dan pemasukan toko. Stok akan berkurang otomatis.",
)

@Composable
fun StokScreen() = LayarSementara(
    judul = "Stok Barang",
    keterangan = "Lihat daftar barang dan jumlah stok yang ada.",
)

@Composable
fun LaporanScreen() = LayarSementara(
    judul = "Laporan",
    keterangan = "Lihat pendapatan bersih harian dan bulanan.",
)

@Composable
private fun LayarSementara(judul: String, keterangan: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(judul, style = MaterialTheme.typography.headlineMedium)
        Text(keterangan, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
        Text(
            "Segera hadir",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}
