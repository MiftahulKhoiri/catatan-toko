package com.miftahulkhoiri.catatantoko.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.miftahulkhoiri.catatantoko.ui.PabrikVM
import com.miftahulkhoiri.catatantoko.ui.RombongFormViewModel
import com.miftahulkhoiri.catatantoko.ui.formatJumlah
import com.miftahulkhoiri.catatantoko.ui.formatRupiah
import com.miftahulkhoiri.catatantoko.ui.parseHarga

/** Jualan rombong: berangkat (barang dibawa) dan pulang (sisa + uang setoran). */
@Composable
fun RombongFormScreen(onSelesai: () -> Unit, vm: RombongFormViewModel = viewModel(factory = PabrikVM.semua)) {
    val produk by vm.produk.collectAsState()
    var tanyaHapus by remember { mutableStateOf(false) }
    val tahapPulang = !vm.baru

    Scaffold(
        topBar = {
            BilahAtas(
                when {
                    vm.baru -> "Rombong berangkat"
                    vm.selesai -> "Jualan rombong"
                    else -> "Rombong pulang"
                },
                onKembali = onSelesai,
                onHapus = if (vm.baru) null else ({ tanyaHapus = true }),
            )
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Petunjuk(
                if (vm.baru) "Isi barang yang dibawa rombong hari ini. Stok di rumah langsung berkurang. " +
                    "Saat pulang, buka lagi catatan ini untuk mengisi sisa dan uang setoran."
                else "Isi sisa barang yang dibawa pulang (kembali ke stok untuk dijual lagi) dan uang setoran.",
            )
            KolomTanggal(vm.tanggal) { vm.tanggal = it }
            KolomTeks("Rombong / penjual", vm.rombong, { vm.rombong = it })
            if (vm.namaLain.size > 1) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    vm.namaLain.take(4).forEach { n -> AssistChip(onClick = { vm.rombong = n }, label = { Text(n) }) }
                }
            }

            Judul(if (tahapPulang) "Barang dibawa & sisa" else "Barang yang dibawa")
            if (produk.isEmpty()) Petunjuk("Belum ada produk. Tambahkan dulu di tab Stok → Barang siap jual.")
            produk.forEach { b ->
                val id = b.barang.id
                val satuan = b.barang.satuan
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(b.barang.nama, style = MaterialTheme.typography.titleMedium)
                        Text(
                            buildString {
                                if (b.barang.lacakStok) append("Stok di rumah ${formatJumlah(vm.stokTersedia(b))} $satuan · ")
                                append("Jual ${formatRupiah(vm.hargaJual(b))}/$satuan")
                                if (vm.hargaModal(b) > 0) append(" · Modal ${formatRupiah(vm.hargaModal(b))}/$satuan")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            KolomTeks(
                                "Dibawa ($satuan)", vm.dibawa[id] ?: "", { vm.dibawa[id] = it }, Modifier.weight(1f), desimal = true,
                            )
                            if (tahapPulang) {
                                KolomTeks(
                                    "Sisa ($satuan)", vm.sisa[id] ?: "", { vm.sisa[id] = it }, Modifier.weight(1f), desimal = true,
                                )
                            }
                        }
                        if (tahapPulang && (vm.dibawa[id] ?: "").isNotBlank()) {
                            Text(
                                "Terjual ${formatJumlah(vm.terjual(b))} $satuan = ${formatRupiah(Math.round(vm.terjual(b) * vm.hargaJual(b)))}",
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }

            if (tahapPulang) {
                Judul("Uang setoran")
                KolomTeks("Uang yang dibawa pulang", vm.setoran, { vm.setoran = it }, angka = true, awalan = "Rp ")
                val nilai = vm.nilaiJual(produk)
                val modal = vm.modalTerjual(produk)
                val setor = parseHarga(vm.setoran) ?: 0
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        BarisNilai("Seharusnya (terjual × harga jual)", formatRupiah(nilai))
                        BarisNilai("Uang setoran", formatRupiah(setor))
                        if (setor > 0 && nilai > 0) {
                            val selisih = setor - nilai
                            Text(
                                when {
                                    selisih < 0 -> "Kurang ${formatRupiah(-selisih)} dari seharusnya"
                                    selisih > 0 -> "Lebih ${formatRupiah(selisih)} dari seharusnya"
                                    else -> "Pas dengan seharusnya"
                                },
                                color = if (selisih < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        HorizontalDivider()
                        BarisNilai("Modal barang terjual", formatRupiah(modal))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Untung", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                            Text(
                                formatRupiah(setor - modal),
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleLarge,
                                color = if (setor - modal < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            )
                        }
                        Petunjuk("Untung = setoran − modal barang yang terjual. Modal per satuan diambil dari catatan Produksi terakhir.")
                    }
                }
            }
            KolomTeks("Catatan (opsional)", vm.catatan, { vm.catatan = it })
            vm.galat?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            when {
                vm.baru -> Button(onClick = { vm.simpan(produk, pulang = false, onSelesai) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Simpan, rombong berangkat")
                }
                vm.selesai -> Button(onClick = { vm.simpan(produk, pulang = true, onSelesai) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Simpan")
                }
                else -> {
                    Button(onClick = { vm.simpan(produk, pulang = true, onSelesai) }, modifier = Modifier.fillMaxWidth()) {
                        Text("Sudah pulang, simpan setoran")
                    }
                    OutlinedButton(onClick = { vm.simpan(produk, pulang = false, onSelesai) }, modifier = Modifier.fillMaxWidth()) {
                        Text("Simpan, masih jualan")
                    }
                }
            }
        }
    }

    if (tanyaHapus) {
        DialogKonfirmasiHapus(
            "Catatan rombong ini akan dihapus dan barangnya dikembalikan ke stok.",
            onYa = { vm.hapus(onSelesai) },
            onTutup = { tanyaHapus = false },
        )
    }
}

@Composable
private fun BarisNilai(label: String, nilai: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, modifier = Modifier.weight(1f))
        Text(nilai, fontWeight = FontWeight.SemiBold)
    }
}
