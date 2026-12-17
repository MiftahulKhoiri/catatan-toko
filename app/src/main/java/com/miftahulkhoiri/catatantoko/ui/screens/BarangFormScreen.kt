package com.miftahulkhoiri.catatantoko.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.miftahulkhoiri.catatantoko.ui.BarangFormViewModel
import com.miftahulkhoiri.catatantoko.ui.PabrikVM
import com.miftahulkhoiri.catatantoko.ui.formatJumlah

@Composable
fun BarangFormScreen(onSelesai: () -> Unit, vm: BarangFormViewModel = viewModel(factory = PabrikVM.semua)) {
    var tanyaHapus by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            BilahAtas(
                if (vm.baru) "Tambah barang" else "Ubah barang",
                onKembali = onSelesai,
                onHapus = if (vm.baru) null else ({ tanyaHapus = true }),
            )
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            KolomTeks("Nama barang", vm.nama, { vm.nama = it })
            KolomTeks("Satuan", vm.satuan, { vm.satuan = it }, keterangan = "Contoh: pcs, kg, dus, bungkus")
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                KolomTeks("Harga beli", vm.hargaBeli, { vm.hargaBeli = it }, Modifier.weight(1f), angka = true, awalan = "Rp ")
                KolomTeks("Harga jual", vm.hargaJual, { vm.hargaJual = it }, Modifier.weight(1f), angka = true, awalan = "Rp ")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                KolomTeks(
                    "Stok awal", vm.stokAwal, { vm.stokAwal = it }, Modifier.weight(1f), desimal = true,
                    keterangan = "Stok sebelum dicatat",
                )
                KolomTeks(
                    "Batas menipis", vm.stokMinimum, { vm.stokMinimum = it }, Modifier.weight(1f), desimal = true,
                    keterangan = "Diberi tanda jika ≤ ini",
                )
            }
            vm.stokSekarang?.let {
                Text(
                    "Stok sekarang: ${formatJumlah(it)} ${vm.satuan} (stok awal + belanja − terjual)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            vm.galat?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button(onClick = { vm.simpan(onSelesai) }, modifier = Modifier.fillMaxWidth()) { Text("Simpan") }
        }
    }

    if (tanyaHapus) {
        DialogKonfirmasiHapus(
            "Barang \"${vm.nama}\" akan dihapus.",
            onYa = { vm.hapus(onSelesai) },
            onTutup = { tanyaHapus = false },
        )
    }
}
