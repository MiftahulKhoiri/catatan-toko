package com.miftahulkhoiri.catatantoko.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.miftahulkhoiri.catatantoko.ui.PabrikVM
import com.miftahulkhoiri.catatantoko.ui.ProdukViewModel
import com.miftahulkhoiri.catatantoko.ui.formatJumlah
import com.miftahulkhoiri.catatantoko.ui.formatRupiah

/** Tab Stok: sisa bahan belanja dan stok barang jadi yang siap dijual. */
@Composable
fun ProdukScreen(
    onBukaBarang: (Long) -> Unit,
    onBukaBahan: (Long) -> Unit,
    vm: ProdukViewModel = viewModel(factory = PabrikVM.semua),
) {
    val cari by vm.kataCari.collectAsState()
    val lihatBahan = vm.lihatBahan

    Scaffold(
        topBar = { BilahAtas("Stok") },
        floatingActionButton = {
            if (lihatBahan) TombolCatat("Nama bahan baru") { onBukaBahan(0) }
            else TombolCatat("Tambah produk") { onBukaBarang(0) }
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = lihatBahan, onClick = { vm.lihatBahan = true }, label = { Text("Bahan") })
                FilterChip(selected = !lihatBahan, onClick = { vm.lihatBahan = false }, label = { Text("Barang siap jual") })
            }
            OutlinedTextField(
                value = cari,
                onValueChange = { vm.kataCari.value = it },
                placeholder = { Text(if (lihatBahan) "Cari bahan" else "Cari produk") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            )
            if (lihatBahan) DaftarBahan(vm, cari, onBukaBahan) else DaftarBarang(vm, cari, onBukaBarang)
        }
    }
}

@Composable
private fun DaftarBahan(vm: ProdukViewModel, cari: String, onBuka: (Long) -> Unit) {
    val daftar by vm.bahan.collectAsState()
    val list = daftar ?: return
    if (list.isEmpty()) {
        LayarKosong(
            if (cari.isBlank()) "Belum ada bahan.\nBahan otomatis masuk ke sini saat Anda mencatat Belanja bahan, mis. tepung 5 kg. " +
                "Stok berkurang saat bahan dipakai di Produksi."
            else "Bahan \"$cari\" tidak ditemukan.",
        )
        return
    }
    LazyColumn(contentPadding = PaddingValues(bottom = 88.dp)) {
        items(list, key = { it.bahan.id }) { b ->
            val habis = b.stok <= 0
            ListItem(
                headlineContent = { Text(b.bahan.nama) },
                supportingContent = {
                    Text(
                        buildString {
                            if (b.bahan.setengahJadi) append("Setengah jadi · ")
                            if (b.bahan.hargaTerakhir > 0) {
                                append(if (b.bahan.setengahJadi) "modal " else "Harga terbaru ")
                                append("${formatRupiah(b.bahan.hargaTerakhir)}/${b.bahan.satuan}")
                            } else append("Belum ada harga")
                            append("\n")
                            if (b.dibeli > 0 || b.dibuat <= 0) append("Dibeli ${formatJumlah(b.dibeli)} · ")
                            if (b.dibuat > 0) append("dibuat ${formatJumlah(b.dibuat)} · ")
                            append("dipakai ${formatJumlah(b.dipakai)}")
                        },
                    )
                },
                trailingContent = {
                    Column(horizontalAlignment = androidx.compose.ui.Alignment.End) {
                        Text("Sisa", style = MaterialTheme.typography.labelSmall)
                        Text(
                            "${formatJumlah(b.stok)} ${b.bahan.satuan}",
                            color = if (habis) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                },
                leadingContent = if (habis) {
                    { Icon(Icons.Outlined.WarningAmber, contentDescription = "Stok habis", tint = MaterialTheme.colorScheme.error) }
                } else null,
                modifier = Modifier.clickable { onBuka(b.bahan.id) },
            )
            HorizontalDivider()
        }
    }
}

@Composable
private fun DaftarBarang(vm: ProdukViewModel, cari: String, onBuka: (Long) -> Unit) {
    val daftar by vm.barang.collectAsState()
    val list = daftar ?: return
    if (list.isEmpty()) {
        LayarKosong(
            if (cari.isBlank()) "Belum ada produk.\nContoh: Pentol biasa (biji, Rp500), Es teh (porsi, Rp2.000). " +
                "Stok bertambah dari hasil Produksi dan berkurang saat dijual."
            else "Produk \"$cari\" tidak ditemukan.",
        )
        return
    }
    LazyColumn(contentPadding = PaddingValues(bottom = 88.dp)) {
        items(list, key = { it.barang.id }) { b ->
            val keterangan = buildString {
                if (b.barang.dijual) append("Jual ${formatRupiah(b.barang.hargaJual)}") else append("Pelengkap (tidak dijual)")
                if (b.barang.hargaModal > 0) append(" · Modal ${formatRupiah(b.barang.hargaModal)}")
            }
            ListItem(
                headlineContent = { Text(b.barang.nama) },
                supportingContent = { Text(keterangan) },
                trailingContent = {
                    if (b.barang.lacakStok) {
                        Text(
                            "${formatJumlah(b.stok)} ${b.barang.satuan}",
                            color = if (b.menipis) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                },
                leadingContent = if (b.menipis) {
                    { Icon(Icons.Outlined.WarningAmber, contentDescription = "Stok menipis", tint = MaterialTheme.colorScheme.error) }
                } else null,
                modifier = Modifier.clickable { onBuka(b.barang.id) },
            )
            HorizontalDivider()
        }
    }
}
