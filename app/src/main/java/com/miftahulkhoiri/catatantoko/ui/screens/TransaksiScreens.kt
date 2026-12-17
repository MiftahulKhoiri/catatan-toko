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
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.miftahulkhoiri.catatantoko.ui.Jenis
import com.miftahulkhoiri.catatantoko.ui.PabrikVM
import com.miftahulkhoiri.catatantoko.ui.TransaksiFormViewModel
import com.miftahulkhoiri.catatantoko.ui.TransaksiListViewModel
import com.miftahulkhoiri.catatantoko.ui.formatJumlah
import com.miftahulkhoiri.catatantoko.ui.formatRupiah
import com.miftahulkhoiri.catatantoko.ui.formatTanggal

/** Daftar belanja atau penjualan. */
@Composable
fun DaftarTransaksiScreen(
    jenis: Jenis,
    onBuka: (Long) -> Unit,
    vm: TransaksiListViewModel = viewModel(key = "daftar_$jenis", factory = PabrikVM.daftar(jenis)),
) {
    val daftar by vm.daftar.collectAsState()
    val belanja = jenis == Jenis.BELANJA

    Scaffold(
        topBar = { BilahAtas(if (belanja) "Belanja" else "Penjualan") },
        floatingActionButton = { TombolCatat(if (belanja) "Catat belanja" else "Catat jual") { onBuka(0) } },
    ) { padding ->
        val list = daftar ?: return@Scaffold
        if (list.isEmpty()) {
            LayarKosong(
                if (belanja) "Belum ada belanja.\nSetiap belanja akan menambah stok barang."
                else "Belum ada penjualan.\nSetiap penjualan akan mengurangi stok barang.",
                Modifier.padding(padding),
            )
            return@Scaffold
        }
        LazyColumn(Modifier.padding(padding), contentPadding = PaddingValues(bottom = 88.dp)) {
            items(list, key = { it.id }) { t ->
                val keterangan = buildString {
                    append(formatTanggal(t.tanggal))
                    append(" · ${formatJumlah(t.jumlah)} ${t.satuan} × ${formatRupiah(t.hargaSatuan)}")
                    if (t.pemasok.isNotBlank()) append("\nDari: ${t.pemasok}")
                    if (t.catatan.isNotBlank()) append("\n${t.catatan}")
                }
                ListItem(
                    headlineContent = { Text(t.namaBarang) },
                    supportingContent = { Text(keterangan) },
                    trailingContent = {
                        Text(
                            (if (belanja) "−" else "+") + formatRupiah(t.total),
                            fontWeight = FontWeight.SemiBold,
                            color = if (belanja) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        )
                    },
                    modifier = Modifier.clickable { onBuka(t.id) },
                )
                HorizontalDivider()
            }
        }
    }
}

/** Form catat/ubah belanja atau penjualan. */
@Composable
fun FormTransaksiScreen(
    jenis: Jenis,
    onSelesai: () -> Unit,
    onBarangBaru: () -> Unit,
    vm: TransaksiFormViewModel = viewModel(factory = PabrikVM.form(jenis)),
) {
    val belanja = jenis == Jenis.BELANJA
    val semuaBarang by vm.semuaBarang.collectAsState()
    val terpilih = semuaBarang.firstOrNull { it.barang.id == vm.barangId }
    var pilihBarang by remember { mutableStateOf(false) }
    var tanyaHapus by remember { mutableStateOf(false) }

    val judul = when {
        belanja && vm.baru -> "Catat belanja"
        belanja -> "Ubah belanja"
        vm.baru -> "Catat penjualan"
        else -> "Ubah penjualan"
    }

    Scaffold(
        topBar = {
            BilahAtas(judul, onKembali = onSelesai, onHapus = if (vm.baru) null else ({ tanyaHapus = true }))
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            KolomTanggal(vm.tanggal) { vm.tanggal = it }
            KolomPilih(
                "Barang",
                terpilih?.barang?.nama ?: "",
                onKetuk = { pilihBarang = true },
            ) { Icon(Icons.Filled.ArrowDropDown, contentDescription = null) }

            val tersedia = vm.stokTersedia(terpilih)
            if (terpilih != null && tersedia != null) {
                val jumlah = com.miftahulkhoiri.catatantoko.ui.parseJumlah(vm.jumlah) ?: 0.0
                val kurang = !belanja && jumlah > tersedia
                Text(
                    if (kurang) "Stok tidak cukup! Tersisa ${formatJumlah(tersedia)} ${terpilih.barang.satuan}"
                    else "Stok saat ini: ${formatJumlah(tersedia)} ${terpilih.barang.satuan}",
                    color = if (kurang) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                KolomTeks(
                    "Jumlah", vm.jumlah, { vm.jumlah = it }, Modifier.weight(1f), desimal = true,
                    keterangan = terpilih?.barang?.satuan,
                )
                KolomTeks(
                    if (belanja) "Harga beli / satuan" else "Harga jual / satuan",
                    vm.harga, { vm.harga = it }, Modifier.weight(1.4f), angka = true, awalan = "Rp ",
                )
            }
            if (belanja) KolomTeks("Pemasok (opsional)", vm.pemasok, { vm.pemasok = it })
            KolomTeks("Catatan (opsional)", vm.catatan, { vm.catatan = it })

            Text(
                "Total: ${formatRupiah(vm.total())}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                if (belanja) "Stok barang akan bertambah otomatis." else "Stok barang akan berkurang otomatis.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            vm.galat?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button(onClick = { vm.simpan(onSelesai) }, modifier = Modifier.fillMaxWidth()) { Text("Simpan") }
        }
    }

    if (pilihBarang) {
        DialogPilihBarang(
            semua = semuaBarang,
            onPilih = { vm.pilihBarang(it); pilihBarang = false },
            onBarangBaru = { pilihBarang = false; onBarangBaru() },
            onTutup = { pilihBarang = false },
        )
    }
    if (tanyaHapus) {
        DialogKonfirmasiHapus(
            if (belanja) "Catatan belanja ini akan dihapus dan stok barang dikurangi kembali."
            else "Catatan penjualan ini akan dihapus dan stok barang dikembalikan.",
            onYa = { vm.hapus(onSelesai) },
            onTutup = { tanyaHapus = false },
        )
    }
}
