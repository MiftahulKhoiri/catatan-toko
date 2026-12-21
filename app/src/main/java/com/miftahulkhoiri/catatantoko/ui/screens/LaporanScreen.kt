package com.miftahulkhoiri.catatantoko.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.miftahulkhoiri.catatantoko.data.local.Kategori
import com.miftahulkhoiri.catatantoko.ui.LaporanViewModel
import com.miftahulkhoiri.catatantoko.ui.PabrikVM
import com.miftahulkhoiri.catatantoko.ui.JenisPeriode
import com.miftahulkhoiri.catatantoko.ui.labelPeriode
import com.miftahulkhoiri.catatantoko.ui.formatJumlah
import com.miftahulkhoiri.catatantoko.ui.formatRupiah

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LaporanScreen(
    onBukaBarang: (Long) -> Unit,
    onPengaturan: () -> Unit,
    onKembali: (() -> Unit)? = null,
    vm: LaporanViewModel = viewModel(factory = PabrikVM.semua),
) {
    val state by vm.state.collectAsState()
    val jenis by vm.jenis.collectAsState()
    val geser by vm.geser.collectAsState()
    val namaToko by vm.namaToko.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (onKembali != null) "Laporan" else namaToko.ifBlank { "Laporan" }, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    if (onKembali != null) {
                        IconButton(onClick = onKembali) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                        }
                    }
                },
                actions = {
                    IconButton(onClick = onPengaturan) { Icon(Icons.Outlined.Settings, contentDescription = "Pengaturan") }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(JenisPeriode.HARIAN to "Harian", JenisPeriode.BULANAN to "Bulanan", JenisPeriode.TAHUNAN to "Tahunan")
                    .forEach { (j, label) ->
                        FilterChip(selected = jenis == j, onClick = { vm.pilihJenis(j) }, label = { Text(label) })
                    }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { vm.geser.value = geser - 1 }) {
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = "Sebelumnya")
                }
                Text(
                    labelPeriode(jenis, geser),
                    Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleMedium,
                )
                IconButton(onClick = { vm.geser.value = geser + 1 }, enabled = geser < 0) {
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = "Berikutnya")
                }
            }

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Baris("Pendapatan (penjualan)", formatRupiah(state.pendapatan), tebal = true)
                    HorizontalDivider()
                    if (state.biayaProduksi > 0) Baris("Biaya lain produksi", formatRupiah(state.biayaProduksi))
                    listOf(Kategori.BAHAN, Kategori.OPERASIONAL, Kategori.DAGANGAN).forEach { k ->
                        val nilai = state.pengeluaran[k] ?: 0
                        if (nilai > 0) Baris("Belanja ${Kategori.label(k).lowercase()}", formatRupiah(nilai))
                    }
                    Baris("Total modal & biaya", formatRupiah(state.totalModal), tebal = true)
                    HorizontalDivider()
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Laba bersih", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        Text(
                            formatRupiah(state.labaBersih),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleLarge,
                            color = if (state.labaBersih < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            if (state.perProduk.isNotEmpty()) {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Penjualan per produk", style = MaterialTheme.typography.titleMedium)
                        state.perProduk.forEach { p ->
                            Column {
                                Baris("${p.nama} · ${formatJumlah(p.jumlah)} ${p.satuan}", formatRupiah(p.pendapatan))
                                if (p.hargaModal > 0) {
                                    Text(
                                        "Perkiraan untung ${formatRupiah(p.perkiraanLaba)} (modal ${formatRupiah(p.hargaModal)}/${p.satuan})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (state.stokMenipis.isNotEmpty()) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                    Column(Modifier.padding(16.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "⚠ Stok menipis (${state.stokMenipis.size})",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                        state.stokMenipis.forEach { b ->
                            Text(
                                "${b.barang.nama}: ${formatJumlah(b.stok)} ${b.barang.satuan}",
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.fillMaxWidth().clickable { onBukaBarang(b.barang.id) },
                            )
                        }
                    }
                }
            }
            Text(
                "Laba bersih = pendapatan − (belanja bahan + operasional + dagangan + biaya lain produksi). Bahan yang dipakai produksi sudah terhitung saat belanja.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Baris(label: String, nilai: String, tebal: Boolean = false) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, Modifier.weight(1f), fontWeight = if (tebal) FontWeight.SemiBold else FontWeight.Normal)
        Text(nilai, fontWeight = if (tebal) FontWeight.SemiBold else FontWeight.Normal)
    }
}
