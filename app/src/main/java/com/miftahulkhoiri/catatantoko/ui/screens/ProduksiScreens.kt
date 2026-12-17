package com.miftahulkhoiri.catatantoko.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.miftahulkhoiri.catatantoko.ui.PabrikVM
import com.miftahulkhoiri.catatantoko.ui.ProduksiFormViewModel
import com.miftahulkhoiri.catatantoko.ui.ProduksiListViewModel
import com.miftahulkhoiri.catatantoko.ui.formatJumlah
import com.miftahulkhoiri.catatantoko.ui.formatRupiah
import com.miftahulkhoiri.catatantoko.ui.formatWaktu

@Composable
fun DaftarProduksiScreen(onBuka: (Long) -> Unit, vm: ProduksiListViewModel = viewModel(factory = PabrikVM.semua)) {
    val daftar by vm.daftar.collectAsState()
    Scaffold(
        topBar = { BilahAtas("Produksi") },
        floatingActionButton = { TombolCatat("Catat produksi") { onBuka(0) } },
    ) { padding ->
        val list = daftar ?: return@Scaffold
        if (list.isEmpty()) {
            LayarKosong(
                "Belum ada produksi.\nCatat setiap kali membuat satu adonan/batch, mis. 300 pentol biasa beserta biaya bahannya. Modal per biji dihitung otomatis.",
                Modifier.padding(padding),
            )
            return@Scaffold
        }
        LazyColumn(Modifier.padding(padding), contentPadding = PaddingValues(bottom = 88.dp)) {
            items(list, key = { it.id }) { p ->
                ListItem(
                    headlineContent = { Text("${p.namaBarang} · ${formatJumlah(p.hasil)} ${p.satuan}") },
                    supportingContent = {
                        Text(
                            buildString {
                                append(formatWaktu(p.tanggal))
                                append(" · modal ${formatRupiah(p.modalPerSatuan)}/${p.satuan}")
                                if (p.catatan.isNotBlank()) append("\n${p.catatan}")
                            },
                        )
                    },
                    trailingContent = {
                        Text("−" + formatRupiah(p.totalBiaya), fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.error)
                    },
                    modifier = Modifier.clickable { onBuka(p.id) },
                )
                HorizontalDivider()
            }
        }
    }
}

@Composable
fun FormProduksiScreen(
    onSelesai: () -> Unit,
    onBarangBaru: () -> Unit,
    vm: ProduksiFormViewModel = viewModel(factory = PabrikVM.semua),
) {
    val semuaBarang by vm.semuaBarang.collectAsState()
    val terpilih = semuaBarang.firstOrNull { it.barang.id == vm.barangId }
    var pilih by remember { mutableStateOf(false) }
    var tanyaHapus by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            BilahAtas(
                if (vm.baru) "Catat produksi" else "Ubah produksi",
                onKembali = onSelesai,
                onHapus = if (vm.baru) null else ({ tanyaHapus = true }),
            )
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            KolomTanggal(vm.tanggal) { vm.tanggal = it }
            KolomPilih("Produk yang dibuat", terpilih?.barang?.nama ?: "", onKetuk = { pilih = true }) {
                Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
            }
            KolomTeks(
                "Hasil", vm.hasil, { vm.hasil = it }, desimal = true,
                keterangan = terpilih?.let { "Jumlah ${it.barang.satuan} yang jadi" } ?: "Jumlah yang jadi",
            )

            Text("Rincian biaya", style = MaterialTheme.typography.titleMedium)
            Text(
                "Bahan, gas, dll. untuk batch ini. Biaya di sini sudah dihitung sebagai modal, jadi tidak perlu dicatat lagi di Belanja.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            vm.biaya.forEach { baris ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KolomTeks("Bahan/biaya", baris.nama, { baris.nama = it }, Modifier.weight(1.3f))
                    KolomTeks("Rp", baris.biaya, { baris.biaya = it }, Modifier.weight(1f), angka = true)
                    IconButton(onClick = { vm.hapusBaris(baris) }) {
                        Icon(Icons.Outlined.Close, contentDescription = "Hapus baris")
                    }
                }
            }
            OutlinedButton(onClick = vm::tambahBaris) { Text("+ Tambah biaya") }

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Total biaya: ${formatRupiah(vm.totalBiaya())}", style = MaterialTheme.typography.titleMedium)
                    val modal = vm.modalPerSatuan()
                    if (modal != null) {
                        val satuan = terpilih?.barang?.satuan ?: "satuan"
                        Text("Modal per $satuan: ${formatRupiah(modal)}", fontWeight = FontWeight.Bold)
                        val jual = terpilih?.barang?.hargaJual ?: 0
                        if (jual > 0) {
                            Text(
                                "Untung per $satuan: ${formatRupiah(jual - modal)} (jual ${formatRupiah(jual)})",
                                color = if (jual >= modal) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }
            KolomTeks("Catatan (opsional)", vm.catatan, { vm.catatan = it })
            vm.galat?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button(onClick = { vm.simpan(onSelesai) }, modifier = Modifier.fillMaxWidth()) { Text("Simpan") }
        }
    }

    if (pilih) {
        DialogPilihBarang(
            semua = semuaBarang,
            onPilih = { vm.pilihBarang(it); pilih = false },
            onBarangBaru = { pilih = false; onBarangBaru() },
            onTutup = { pilih = false },
        )
    }
    if (tanyaHapus) {
        DialogKonfirmasiHapus(
            "Catatan produksi ini akan dihapus dan stok hasilnya dikurangi kembali.",
            onYa = { vm.hapus(onSelesai) },
            onTutup = { tanyaHapus = false },
        )
    }
}
