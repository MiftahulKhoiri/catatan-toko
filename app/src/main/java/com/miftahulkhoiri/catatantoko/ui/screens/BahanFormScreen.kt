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
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.miftahulkhoiri.catatantoko.ui.BahanFormViewModel
import com.miftahulkhoiri.catatantoko.ui.PabrikVM
import com.miftahulkhoiri.catatantoko.ui.formatJumlah
import com.miftahulkhoiri.catatantoko.ui.perluIsiGram

@Composable
fun BahanFormScreen(onSelesai: () -> Unit, vm: BahanFormViewModel = viewModel(factory = PabrikVM.semua)) {
    var tanyaHapus by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            BilahAtas(
                if (vm.baru) "Tambah bahan" else "Ubah bahan",
                onKembali = onSelesai,
                onHapus = if (vm.baru) null else ({ tanyaHapus = true }),
            )
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Card(Modifier.fillMaxWidth()) {
                Text(
                    "Halaman ini hanya untuk daftar nama bahan. Untuk mencatat pembelian (mis. 1 karung 50 kg), " +
                        "pakai tab Belanja: stok dan harga bahan terisi otomatis dari sana.",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(16.dp),
                )
            }
            KolomTeks("Nama bahan", vm.nama, { vm.nama = it }, keterangan = "Contoh: Tepung tapioka, Daging ayam, Telur")
            KolomSatuan(vm.satuan, { vm.satuan = it })
            if (perluIsiGram(vm.satuan)) {
                KolomTeks(
                    "Isi 1 ${vm.satuan.ifBlank { "satuan" }} dalam gram (opsional)", vm.isiGram, { vm.isiGram = it }, desimal = true,
                    keterangan = "Contoh: 250. Isi supaya bahan ini bisa ditakar per gram di Produksi.",
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                KolomTeks(
                    "Harga per ${vm.satuan.ifBlank { "satuan" }}", vm.harga, { vm.harga = it }, Modifier.weight(1.3f), angka = true, awalan = "Rp ",
                    keterangan = if (vm.info?.bahan?.setengahJadi == true) "Ikut produksi terbaru" else "Ikut belanja terbaru",
                )
            }
            KolomTeks(
                "Sisa lama (opsional)", vm.stokAwal, { vm.stokAwal = it }, desimal = true,
                keterangan = "Hanya untuk bahan yang sudah ada di dapur sebelum mulai memakai aplikasi. Kosongkan jika tidak ada.",
            )
            vm.info?.let { d ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Sisa stok: ${formatJumlah(d.stok)} ${d.bahan.satuan}", fontWeight = FontWeight.Bold)
                        Text(
                            "Sisa lama ${formatJumlah(d.bahan.stokAwal)} + dibeli ${formatJumlah(d.dibeli)} + dibuat ${formatJumlah(d.dibuat)} − dipakai ${formatJumlah(d.dipakai)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            vm.galat?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button(onClick = { vm.simpan(onSelesai) }, modifier = Modifier.fillMaxWidth()) { Text("Simpan") }
        }
    }

    if (tanyaHapus) {
        DialogKonfirmasiHapus(
            "\"${vm.nama}\" dihapus dari daftar bahan. Catatan belanja dan produksi yang lama tetap ada.",
            onYa = { vm.hapus(onSelesai) },
            onTutup = { tanyaHapus = false },
        )
    }
}
