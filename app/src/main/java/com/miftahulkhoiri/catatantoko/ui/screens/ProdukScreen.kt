package com.miftahulkhoiri.catatantoko.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.WarningAmber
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

@Composable
fun ProdukScreen(onBukaBarang: (Long) -> Unit, vm: ProdukViewModel = viewModel(factory = PabrikVM.semua)) {
    val daftar by vm.barang.collectAsState()
    val cari by vm.kataCari.collectAsState()

    Scaffold(
        topBar = { BilahAtas("Produk & Stok") },
        floatingActionButton = { TombolCatat("Tambah produk") { onBukaBarang(0) } },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            OutlinedTextField(
                value = cari,
                onValueChange = { vm.kataCari.value = it },
                placeholder = { Text("Cari produk") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            )
            val list = daftar ?: return@Column
            if (list.isEmpty()) {
                LayarKosong(
                    if (cari.isBlank()) "Belum ada produk.\nContoh: Pentol biasa (biji, Rp500), Es teh (porsi, Rp2.000), atau pelengkap seperti Bumbu kacang."
                    else "Produk \"$cari\" tidak ditemukan.",
                )
                return@Column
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
                        modifier = Modifier.clickable { onBukaBarang(b.barang.id) },
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}
