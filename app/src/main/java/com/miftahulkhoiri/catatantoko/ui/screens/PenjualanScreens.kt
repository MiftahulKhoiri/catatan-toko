package com.miftahulkhoiri.catatantoko.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddCircle
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.miftahulkhoiri.catatantoko.ui.KasirViewModel
import com.miftahulkhoiri.catatantoko.ui.NotaListViewModel
import com.miftahulkhoiri.catatantoko.ui.PabrikVM
import com.miftahulkhoiri.catatantoko.ui.formatJumlah
import com.miftahulkhoiri.catatantoko.ui.formatRupiah
import com.miftahulkhoiri.catatantoko.ui.formatWaktu
import com.miftahulkhoiri.catatantoko.ui.PendapatanTotalViewModel
import com.miftahulkhoiri.catatantoko.ui.parseHarga
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.outlined.Edit

@Composable
fun DaftarPenjualanScreen(
    onBuka: (Long) -> Unit,
    onBukaTotal: (Long) -> Unit,
    onBukaRombong: (Long) -> Unit,
    vm: NotaListViewModel = viewModel(factory = PabrikVM.semua)) {
    val daftar by vm.daftar.collectAsState()
    val hariIni by vm.hariIni.collectAsState()
    val rombong by vm.rombong.collectAsState()
    Scaffold(
        topBar = { BilahAtas("Penjualan") },
        floatingActionButton = {
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SmallExtendedFab("Catat total") { onBukaTotal(0) }
                SmallExtendedFab("Jual per pembeli") { onBuka(0) }
                TombolCatat("Rombong berangkat") { onBukaRombong(0) }
            }
        },
    ) { padding ->
        val list = daftar ?: return@Scaffold
        Column(Modifier.padding(padding).fillMaxSize()) {
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Column(Modifier.padding(16.dp)) {
                Text("Pendapatan hari ini", style = MaterialTheme.typography.labelLarge)
                Text(
                    formatRupiah(hariIni.first),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text("${hariIni.second} catatan penjualan", style = MaterialTheme.typography.bodySmall)
            }
        }
        if (list.isEmpty() && rombong.isEmpty()) {
            LayarKosong(
                "Belum ada penjualan.\n\"Rombong berangkat\": catat barang yang dibawa, lalu saat pulang isi sisa dan setoran.\n" +
                    "\"Jual per pembeli\": catat tiap pembeli.\n\"Catat total\": ketik total uang sehari.",
            )
            return@Column
        }
        LazyColumn(contentPadding = PaddingValues(bottom = 220.dp)) {
            items(rombong, key = { "r" + it.id }) { r ->
                ListItem(
                    headlineContent = {
                        Text(if (r.selesai) r.rombong else "${r.rombong} · sedang jualan", fontWeight = if (r.selesai) null else FontWeight.Bold)
                    },
                    supportingContent = {
                        Text(
                            formatWaktu(r.tanggal) + "\nDibawa: " + r.rincian +
                                if (r.selesai) "\nUntung ${formatRupiah(r.untung)}" else "\nKetuk saat pulang untuk isi sisa & setoran",
                        )
                    },
                    trailingContent = {
                        if (r.selesai) {
                            Text("+" + formatRupiah(r.setoran), fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                        }
                    },
                    colors = if (r.selesai) androidx.compose.material3.ListItemDefaults.colors()
                    else androidx.compose.material3.ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                    modifier = Modifier.clickable { onBukaRombong(r.id) },
                )
                HorizontalDivider()
            }
            items(list, key = { "n" + it.id }) { n ->
                ListItem(
                    headlineContent = { Text(if (n.hanyaTotal) "Total pendapatan" else n.rincian.ifBlank { "(kosong)" }) },
                    supportingContent = {
                        Text(formatWaktu(n.tanggal) + if (n.catatan.isNotBlank()) "\n${n.catatan}" else "")
                    },
                    trailingContent = {
                        Text("+" + formatRupiah(n.total), fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                    },
                    modifier = Modifier.clickable { if (n.hanyaTotal) onBukaTotal(n.id) else onBuka(n.id) },
                )
                HorizontalDivider()
            }
        }
        }
    }
}

@Composable
private fun SmallExtendedFab(teks: String, onClick: () -> Unit) {
    androidx.compose.material3.ExtendedFloatingActionButton(
        onClick = onClick,
        icon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
        text = { Text(teks) },
        containerColor = MaterialTheme.colorScheme.secondaryContainer,
    )
}

/** Catat total pendapatan tanpa memilih barang. */
@Composable
fun PendapatanTotalScreen(onSelesai: () -> Unit, vm: PendapatanTotalViewModel = viewModel(factory = PabrikVM.semua)) {
    var tanyaHapus by remember { mutableStateOf(false) }
    Scaffold(
        topBar = {
            BilahAtas(
                if (vm.baru) "Catat total pendapatan" else "Ubah total pendapatan",
                onKembali = onSelesai,
                onHapus = if (vm.baru) null else ({ tanyaHapus = true }),
            )
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                "Ketik total uang hasil jualan, mis. hasil sehari. Cara ini tidak mengurangi stok barang. " +
                    "Kalau ingin stok berkurang otomatis, pakai tombol \"Jual\".",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            KolomTanggal(vm.tanggal) { vm.tanggal = it }
            KolomTeks("Total uang didapat", vm.jumlah, { vm.jumlah = it }, angka = true, awalan = "Rp ")
            parseHarga(vm.jumlah)?.let {
                Text(formatRupiah(it), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            }
            KolomTeks("Catatan (opsional)", vm.catatan, { vm.catatan = it })
            vm.galat?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button(onClick = { vm.simpan(onSelesai) }, modifier = Modifier.fillMaxWidth()) { Text("Simpan") }
        }
    }
    if (tanyaHapus) {
        DialogKonfirmasiHapus("Catatan pendapatan ini akan dihapus.", onYa = { vm.hapus(onSelesai) }, onTutup = { tanyaHapus = false })
    }
}

/** Kasir: ketuk produk untuk menambah, atur jumlah dengan tombol − / +. */
@Composable
fun KasirScreen(
    onSelesai: () -> Unit,
    onProdukBaru: () -> Unit,
    vm: KasirViewModel = viewModel(factory = PabrikVM.semua),
) {
    val produk by vm.produk.collectAsState()
    val minimal by vm.minimalBeli.collectAsState()
    var tanyaHapus by remember { mutableStateOf(false) }
    val total = vm.total(produk)

    Scaffold(
        topBar = {
            BilahAtas(
                if (vm.baru) "Jual" else "Ubah penjualan",
                onKembali = onSelesai,
                onHapus = if (vm.baru) null else ({ tanyaHapus = true }),
            )
        },
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total", style = MaterialTheme.typography.titleLarge)
                        Text(formatRupiah(total), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }
                    if (minimal > 0 && total in 1 until minimal) {
                        Text(
                            "Di bawah minimal pembelian ${formatRupiah(minimal)} (kurang ${formatRupiah(minimal - total)})",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    vm.galat?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    Button(onClick = { vm.simpan(produk, onSelesai) }, modifier = Modifier.fillMaxWidth()) { Text("Simpan") }
                }
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                KolomTanggal(vm.tanggal) { vm.tanggal = it }
            }
            if (produk.isEmpty()) {
                LayarKosong("Belum ada produk yang dijual.\nTambahkan dulu di menu Produk.", Modifier.weight(1f))
                Button(onClick = onProdukBaru, modifier = Modifier.align(Alignment.CenterHorizontally).padding(16.dp)) { Text("+ Produk baru") }
                return@Column
            }
            LazyColumn(Modifier.weight(1f)) {
                items(produk, key = { it.barang.id }) { b ->
                    val jumlah = vm.keranjang[b.barang.id] ?: 0.0
                    val tersedia = vm.stokTersedia(b)
                    val kurang = b.barang.lacakStok && jumlah > tersedia
                    ListItem(
                        headlineContent = {
                            Text(b.barang.nama, fontWeight = if (jumlah > 0) FontWeight.Bold else FontWeight.Normal)
                        },
                        supportingContent = {
                            Text(
                                buildString {
                                    append("${formatRupiah(vm.harga(b))}/${b.barang.satuan}")
                                    if (b.barang.lacakStok) append(" · stok ${formatJumlah(tersedia)}")
                                    if (kurang) append(" · stok kurang!")
                                },
                                color = if (kurang) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                        trailingContent = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { vm.tambah(b, -1.0) }, enabled = jumlah > 0) {
                                    Icon(Icons.Outlined.RemoveCircleOutline, contentDescription = "Kurangi")
                                }
                                Text(
                                    formatJumlah(jumlah),
                                    style = MaterialTheme.typography.titleMedium,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.width(36.dp),
                                )
                                IconButton(onClick = { vm.tambah(b) }) {
                                    Icon(Icons.Outlined.AddCircle, contentDescription = "Tambah", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        },
                        modifier = Modifier.clickable { vm.tambah(b) },
                    )
                    HorizontalDivider()
                }
                item {
                    Column(Modifier.padding(16.dp)) {
                        KolomTeks("Catatan (opsional)", vm.catatan, { vm.catatan = it })
                    }
                }
            }
        }
    }

    if (tanyaHapus) {
        DialogKonfirmasiHapus(
            "Penjualan ini akan dihapus dan stoknya dikembalikan.",
            onYa = { vm.hapus(onSelesai) },
            onTutup = { tanyaHapus = false },
        )
    }
}
