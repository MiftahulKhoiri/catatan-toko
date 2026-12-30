package com.miftahulkhoiri.catatantoko.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material3.FilterChip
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
import com.miftahulkhoiri.catatantoko.data.local.Kategori
import com.miftahulkhoiri.catatantoko.ui.ISI_IKAT
import com.miftahulkhoiri.catatantoko.ui.PabrikVM
import com.miftahulkhoiri.catatantoko.ui.PengeluaranFormViewModel
import com.miftahulkhoiri.catatantoko.ui.PengeluaranListViewModel
import com.miftahulkhoiri.catatantoko.ui.formatJumlah
import com.miftahulkhoiri.catatantoko.ui.formatRupiah
import com.miftahulkhoiri.catatantoko.ui.formatWaktu
import androidx.compose.material3.Surface
import com.miftahulkhoiri.catatantoko.ui.formatJam
import com.miftahulkhoiri.catatantoko.ui.formatTanggal

@Composable
fun DaftarPengeluaranScreen(onBuka: (Long) -> Unit, vm: PengeluaranListViewModel = viewModel(factory = PabrikVM.semua)) {
    val daftar by vm.daftar.collectAsState()
    Scaffold(
        topBar = { BilahAtas("Belanja & Biaya") },
        floatingActionButton = { TombolCatat("Catat belanja") { onBuka(0) } },
    ) { padding ->
        val list = daftar ?: return@Scaffold
        if (list.isEmpty()) {
            LayarKosong(
                "Belum ada belanja.\nCatat setiap belanja bahan di sini, mis. tepung 5 kg. Nama bahan tersimpan, jadi lain kali tinggal pilih. Biaya seperti gas, plastik, listrik juga dicatat di sini.",
                Modifier.padding(padding),
            )
            return@Scaffold
        }
        val zona = java.time.ZoneId.systemDefault()
        val perHari = list.groupBy { java.time.Instant.ofEpochMilli(it.tanggal).atZone(zona).toLocalDate() }
        LazyColumn(Modifier.padding(padding), contentPadding = PaddingValues(bottom = 88.dp)) {
            perHari.forEach { (hari, isi) ->
                item(key = "h$hari") {
                    Surface(color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(formatTanggal(isi.first().tanggal), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("${isi.size} catatan", style = MaterialTheme.typography.bodySmall)
                            }
                            Text(
                                "−" + formatRupiah(isi.sumOf { it.total }),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
                items(isi, key = { it.id }) { p ->
                    ListItem(
                        headlineContent = { Text(p.nama) },
                        supportingContent = {
                            Text(
                                buildString {
                                    append(formatJam(p.tanggal)).append(" · ").append(Kategori.label(p.kategori))
                                    if (p.jumlah != 1.0) append(" · ${formatJumlah(p.jumlah)} × ${formatRupiah(p.hargaSatuan)}")
                                    if (p.catatan.isNotBlank()) append("\n${p.catatan}")
                                },
                            )
                        },
                        trailingContent = {
                            Text("−" + formatRupiah(p.total), fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.error)
                        },
                        modifier = Modifier.clickable { onBuka(p.id) },
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
fun FormPengeluaranScreen(
    onSelesai: () -> Unit,
    onBarangBaru: () -> Unit,
    vm: PengeluaranFormViewModel = viewModel(factory = PabrikVM.semua),
) {
    val semuaBarang by vm.semuaBarang.collectAsState()
    val semuaBahan by vm.semuaBahan.collectAsState()
    var pilih by remember { mutableStateOf(false) }
    var pilihBahan by remember { mutableStateOf(false) }
    var tanyaHapus by remember { mutableStateOf(false) }
    val dagangan = vm.kategori == Kategori.DAGANGAN

    Scaffold(
        topBar = {
            BilahAtas(
                if (vm.baru) "Catat belanja/biaya" else "Ubah belanja/biaya",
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
            Text("Jenis", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(Kategori.BAHAN, Kategori.OPERASIONAL, Kategori.DAGANGAN).forEach { k ->
                    FilterChip(
                        selected = vm.kategori == k,
                        onClick = { vm.kategori = k },
                        label = { Text(Kategori.label(k)) },
                    )
                }
            }
            Text(
                when (vm.kategori) {
                    Kategori.BAHAN -> "Bahan untuk dimasak/dijual, mis. tepung, daging, telur, teh. Masuk ke stok bahan dan bisa dipilih di Produksi."
                    Kategori.OPERASIONAL -> "Biaya usaha, mis. gas, plastik/kemasan, listrik, gaji, sewa."
                    else -> "Barang yang dibeli untuk dijual lagi. Stok barang bertambah otomatis."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (dagangan) {
                KolomPilih("Barang", if (vm.barangId != null) vm.nama else "", onKetuk = { pilih = true }) {
                    Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
                }
            } else if (vm.kategori == Kategori.BAHAN) {
                KolomPilih("Nama bahan", vm.nama, onKetuk = { pilihBahan = true }) {
                    Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
                }
                if (vm.nama.isNotBlank() && !vm.bahanLama) {
                    KolomSatuan(vm.satuan, { vm.satuan = it }, keterangan = "Bahan baru: pilih satuannya")
                }
            } else {
                KolomTeks("Nama belanja/biaya", vm.nama, { vm.nama = it })
            }
            val satuanBahan = if (vm.kategori == Kategori.BAHAN && vm.nama.isNotBlank()) vm.satuan.ifBlank { "satuan" } else "satuan"
            if (vm.kategori == Kategori.BAHAN) {
                Text("Cara beli", style = MaterialTheme.typography.labelLarge)
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FilterChip(selected = !vm.kemasanAktif, onClick = { vm.pilihCaraBeli(null) }, label = { Text("Biasa") })
                    listOf("ikat", "dus", "karton", "pak", "karung", "renteng", "partai").forEach { k ->
                        FilterChip(
                            selected = vm.kemasanAktif && vm.namaKemasan == k,
                            onClick = { vm.pilihCaraBeli(k) },
                            label = { Text("Per $k") },
                        )
                    }
                }
            }
            val satuanIsi = vm.satuan.ifBlank { "satuan" }
            val satuanTeks = if (vm.kemasanAktif) vm.namaKemasan.ifBlank { "pak" } else satuanBahan
            if (vm.kemasanAktif && vm.namaKemasan == "ikat" && !vm.bahanLama) {
                Text("1 ikat berisi", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ISI_IKAT.forEach { s ->
                        FilterChip(selected = vm.satuan == s, onClick = { vm.satuan = s }, label = { Text(s) })
                    }
                }
            }
            if (vm.satuanSamaKemasan) {
                Text(
                    "Stok ${vm.nama} dicatat per ${vm.namaKemasan}, jadi isinya tidak bisa dihitung. " +
                        "Pilih \"Biasa\", atau tulis nama bahan baru supaya stoknya dihitung per piring atau bungkus.",
                    color = MaterialTheme.colorScheme.error,
                )
            }
            if (vm.kemasanAktif) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    KolomTeks("Jumlah ${vm.namaKemasan}", vm.jumlah, { vm.jumlah = it }, Modifier.weight(1f), desimal = true)
                    KolomTeks(
                        "Isi per ${vm.namaKemasan}", vm.isiKemasan, { vm.isiKemasan = it }, Modifier.weight(1f), desimal = true,
                        keterangan = if (vm.namaKemasan == "karung") "Berapa $satuanIsi, mis. 50" else "Berapa $satuanIsi, mis. 40",
                    )
                }
            } else {
                KolomTeks(
                    "Jumlah dibeli", vm.jumlah, { vm.jumlah = it }, desimal = true,
                    keterangan = if (vm.kategori == Kategori.BAHAN && vm.nama.isNotBlank()) "Dalam $satuanBahan" else null,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = vm.pakaiTotal, onClick = { vm.pakaiTotal = true }, label = { Text("Harga total") })
                FilterChip(selected = !vm.pakaiTotal, onClick = { vm.pakaiTotal = false }, label = { Text("Harga per $satuanTeks") })
            }
            if (vm.pakaiTotal) {
                KolomTeks(
                    "Harga total yang dibayar", vm.hargaTotal, { vm.hargaTotal = it }, angka = true, awalan = "Rp ",
                    keterangan = vm.hargaSebelumnya?.let { "Belanja sebelumnya ${formatRupiah(it)}/$satuanBahan" },
                )
            } else {
                KolomTeks("Harga per $satuanTeks", vm.harga, { vm.harga = it }, angka = true, awalan = "Rp ")
            }
            if (vm.kategori == Kategori.BAHAN && vm.total() > 0) {
                Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Dihitung otomatis", style = MaterialTheme.typography.labelMedium)
                        vm.hargaPerSatuan()?.let { h ->
                            Text("Harga per $satuanBahan: ${formatRupiah(h)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        vm.jumlahSatuan()?.let {
                            Text("Stok bertambah ${formatJumlah(it)} $satuanBahan")
                        }
                    }
                }
            }
            KolomTeks("Catatan (opsional)", vm.catatan, { vm.catatan = it })
            Text("Total: ${formatRupiah(vm.total())}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            if (vm.kategori != Kategori.BAHAN) vm.hargaPerSatuan()?.let { h ->
                Text("Harga per $satuanBahan: ${formatRupiah(h)}", style = MaterialTheme.typography.titleMedium)
            }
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
    if (pilihBahan) {
        DialogPilihBahan(
            semua = semuaBahan,
            onPilih = { vm.pilihBahan(it); pilihBahan = false },
            onTutup = { pilihBahan = false },
            onBaru = { vm.bahanBaru(it); pilihBahan = false },
            pesanKosong = "Belum ada bahan. Ketik nama bahan di atas untuk menambah.",
        )
    }
    if (tanyaHapus) {
        DialogKonfirmasiHapus("Catatan ini akan dihapus.", onYa = { vm.hapus(onSelesai) }, onTutup = { tanyaHapus = false })
    }
}
