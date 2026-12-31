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
import androidx.compose.material3.FilterChip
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
import com.miftahulkhoiri.catatantoko.ui.isianDari

@Composable
fun Judul(teks: String) {
    Text(teks, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
}

@Composable
fun Petunjuk(teks: String) {
    Text(teks, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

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
                "Belum ada produksi.\nCatat setiap kali memasak satu adonan, mis. 300 pentol biasa: pilih bahan yang dipakai dari daftar belanja, lalu isi jumlah hasilnya. Hasilnya masuk ke stok siap jual.\n\nMembuat adonan atau bumbu dulu? Pilih \"Bahan setengah jadi\", nanti bisa dipakai sebagai bahan di produksi lain.",
                Modifier.padding(padding),
            )
            return@Scaffold
        }
        LazyColumn(Modifier.padding(padding), contentPadding = PaddingValues(bottom = 88.dp)) {
            items(list, key = { it.id }) { p ->
                ListItem(
                    headlineContent = {
                        Text(
                            if (p.draft) "${p.namaBarang} · BELUM SELESAI" else "${p.namaBarang} · ${formatJumlah(p.hasil)} ${p.satuan}",
                            fontWeight = if (p.draft) FontWeight.Bold else null,
                            color = if (p.draft) MaterialTheme.colorScheme.tertiary else androidx.compose.ui.graphics.Color.Unspecified,
                        )
                    },
                    supportingContent = {
                        Text(
                            buildString {
                                if (p.setengahJadi) append("Bahan setengah jadi\n")
                                append(formatWaktu(p.tanggal))
                                if (p.kali != 1.0) append(" · ${formatJumlah(p.kali)} komposisi")
                                append(" · modal ${formatRupiah(p.modalPerSatuan)}/${p.satuan}")
                                if (p.rincianBahan.isNotBlank()) append("\nBahan: ${p.rincianBahan}")
                                if (p.catatan.isNotBlank()) append("\n${p.catatan}")
                            },
                        )
                    },
                    trailingContent = {
                        Text(formatRupiah(p.totalModal), fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.error)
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
    onBahanBaru: () -> Unit,
    vm: ProduksiFormViewModel = viewModel(factory = PabrikVM.semua),
) {
    val semuaBarang by vm.semuaBarang.collectAsState()
    val semuaBahan by vm.semuaBahan.collectAsState()
    val terpilih = semuaBarang.firstOrNull { it.barang.id == vm.barangId }?.takeIf { !vm.setengahJadi }
    val satuanHasil = if (vm.setengahJadi) vm.satuanHasilBahan.ifBlank { "satuan" } else terpilih?.barang?.satuan
    var pilih by remember { mutableStateOf(false) }
    var pilihBahan by remember { mutableStateOf(false) }
    var pilihHasil by remember { mutableStateOf(false) }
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
            Judul("1. Yang dibuat")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = !vm.setengahJadi, onClick = { vm.setengahJadi = false }, label = { Text("Barang siap jual") })
                FilterChip(selected = vm.setengahJadi, onClick = { vm.setengahJadi = true }, label = { Text("Bahan setengah jadi") })
            }
            if (vm.setengahJadi) {
                Petunjuk("Mis. adonan atau bumbu. Hasilnya masuk ke stok bahan, lalu bisa dipilih sebagai bahan di produksi lain.")
                KolomPilih("Nama bahan setengah jadi", vm.namaHasilBahan, onKetuk = { pilihHasil = true }) {
                    Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
                }
                if (vm.namaHasilBahan.isNotBlank() && vm.hasilBahanId == null) {
                    KolomSatuan(
                        vm.satuanHasilBahan, { vm.satuanHasilBahan = it },
                        keterangan = "Mis. bungkus jika dikemas per bungkus, atau kg jika ditimbang.",
                    )
                }
            } else {
                KolomPilih("Pilih produk", terpilih?.barang?.nama ?: "", onKetuk = { pilih = true }) {
                    Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
                }
            }

            Judul("2. Bahan untuk 1 komposisi")
            Petunjuk("Pilih bahan belanja atau bahan setengah jadi, lalu isi takaran untuk 1 komposisi (1 resep) saja. Jumlah pembuatannya diisi di bawah. Ketuk \"gram\" untuk takaran di bawah 1 kg.")
            vm.bahan.forEach { baris ->
                val satuan = semuaBahan.firstOrNull { it.bahan.id == baris.bahanId }?.bahan?.satuan ?: baris.satuan
                val sisa = vm.sisaStok(baris)
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(baris.nama, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            IconButton(onClick = { vm.hapusBahan(baris) }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Hapus bahan")
                            }
                        }
                        if (baris.bahanId != null) {
                            PilihTakaran(
                                satuan = satuan,
                                isiGram = semuaBahan.firstOrNull { it.bahan.id == baris.bahanId }?.bahan?.isiGram ?: 0.0,
                                terpilih = baris.satuanIsi,
                                onPilih = { nama, f -> baris.satuanIsi = nama; baris.faktor = f },
                                onIsiGram = { vm.aturIsiGram(baris, it) },
                            )
                        }
                        Row(
                            Modifier.padding(end = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            KolomTeks(
                                "Dipakai (${baris.satuanIsi ?: satuan})", baris.jumlah, { baris.jumlah = it }, Modifier.weight(1f), desimal = true,
                                awalan = null,
                                keterangan = sisa?.let { "Sisa ${formatJumlah(it)} $satuan" },
                            )
                            Column(Modifier.weight(1f)) {
                                Text(formatRupiah(baris.biaya(1.0)), fontWeight = FontWeight.SemiBold)
                                Text(
                                    "${formatRupiah(baris.hargaSatuan)}/$satuan",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        if (baris.faktor != 1.0) {
                            baris.jumlahBahan()?.let { Petunjuk("= ${formatJumlah(it)} $satuan") }
                        }
                        val j = vm.jumlahTotal(baris)
                        if (sisa != null && j != null && j > sisa) {
                            Text(
                                "Perlu ${formatJumlah(j)} $satuan, melebihi sisa stok. Catat belanjanya dulu jika ada yang belum dicatat.",
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }
            OutlinedButton(onClick = { pilihBahan = true }, modifier = Modifier.fillMaxWidth()) { Text("+ Tambah bahan") }

            Judul("3. Hasil 1 komposisi")
            KolomTeks(
                "Jumlah hasil" + (satuanHasil?.let { " ($it)" } ?: ""), vm.hasil, { vm.hasil = it }, desimal = true,
                keterangan = "Jumlah yang jadi dari 1 komposisi, mis. 1 bungkus.",
            )

            Judul("4. Dibuat berapa kali?")
            KolomTeks(
                "Jumlah komposisi", vm.kali, { vm.kali = it }, desimal = true,
                keterangan = "Mis. 12. Semua bahan dan hasil di atas otomatis dikali. Isi 1 jika hanya sekali.",
            )
            val kali = vm.jumlahKali()
            if (kali != null && (vm.bahan.isNotEmpty() || vm.hasilTotal() != null)) {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Berkurang dari stok", style = MaterialTheme.typography.titleMedium)
                        if (vm.bahan.isEmpty()) Petunjuk("Belum ada bahan yang dipilih.")
                        vm.bahan.forEach { baris ->
                            val b = semuaBahan.firstOrNull { it.bahan.id == baris.bahanId }?.bahan
                            val satuan = b?.satuan ?: baris.satuan
                            val total = baris.jumlahTotal(kali)
                            // 0,6 kg ditampilkan 600 gram supaya mudah dicocokkan.
                            val isian = total?.let { isianDari(it, satuan, b?.isiGram ?: 0.0) }
                            Row {
                                Text(baris.nama, Modifier.weight(1f))
                                Text(
                                    if (isian == null) "belum diisi" else "${isian.teks} ${isian.satuan ?: satuan}",
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                        vm.hasilTotal()?.let {
                            HorizontalDivider(Modifier.padding(vertical = 4.dp))
                            Text(if (vm.setengahJadi) "Masuk ke stok bahan" else "Masuk ke stok siap jual", style = MaterialTheme.typography.titleMedium)
                            Text("${formatJumlah(it)} ${satuanHasil ?: ""}".trim(), fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            Judul("Biaya lain (opsional)")
            Petunjuk("Total untuk semua yang dibuat, tidak ikut dikali. Biaya yang tidak dicatat di Belanja, mis. upah masak. Kosongkan jika tidak ada.")
            vm.biaya.forEach { baris ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KolomTeks("Nama biaya", baris.nama, { baris.nama = it }, Modifier.weight(1.3f))
                    KolomTeks("Rp", baris.biaya, { baris.biaya = it }, Modifier.weight(1f), angka = true)
                    IconButton(onClick = { vm.hapusBaris(baris) }) {
                        Icon(Icons.Outlined.Close, contentDescription = "Hapus baris")
                    }
                }
            }
            OutlinedButton(onClick = vm::tambahBaris) { Text("+ Biaya lain") }

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Bahan: ${formatRupiah(vm.totalBahan())}")
                    if (vm.totalBiaya() > 0) Text("Biaya lain: ${formatRupiah(vm.totalBiaya())}")
                    Text("Total modal: ${formatRupiah(vm.totalModal())}", style = MaterialTheme.typography.titleMedium)
                    val modal = vm.modalPerSatuan()
                    if (modal != null) {
                        val satuan = satuanHasil ?: "satuan"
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
            if (vm.draft) {
                Petunjuk("Catatan ini belum selesai, jadi belum dihitung ke stok dan modal. Lengkapi lalu ketuk \"Simpan, sudah selesai\".")
            }
            Button(onClick = { vm.simpan(onSelesai) }, modifier = Modifier.fillMaxWidth()) { Text("Simpan, sudah selesai") }
            OutlinedButton(onClick = { vm.simpan(onSelesai, simpanDulu = true) }, modifier = Modifier.fillMaxWidth()) {
                Text("Simpan dulu, lanjut nanti")
            }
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
            semua = semuaBahan.filter { b ->
                vm.bahan.none { it.bahanId == b.bahan.id } && !(vm.setengahJadi && vm.hasilBahanId == b.bahan.id)
            },
            onPilih = { vm.tambahBahan(it); pilihBahan = false },
            onTutup = { pilihBahan = false },
            onBaru = { pilihBahan = false; onBahanBaru() },
            pesanKosong = "Belum ada bahan. Catat belanja bahan dulu di tab Belanja.",
        )
    }
    if (pilihHasil) {
        DialogPilihBahan(
            semua = semuaBahan.filter { it.bahan.setengahJadi },
            onPilih = { vm.pilihHasilBahan(it); pilihHasil = false },
            onTutup = { pilihHasil = false },
            onBaru = { vm.hasilBahanBaru(it); pilihHasil = false },
            pesanKosong = "Ketik namanya di atas, mis. Adonan pentol, lalu ketuk \"+ Tambah\".",
            judul = "Bahan setengah jadi",
            keteranganBaru = "Bahan setengah jadi baru",
        )
    }
    if (tanyaHapus) {
        DialogKonfirmasiHapus(
            "Catatan produksi ini akan dihapus. Stok hasilnya dikurangi dan bahan yang dipakai dikembalikan ke stok.",
            onYa = { vm.hapus(onSelesai) },
            onTutup = { tanyaHapus = false },
        )
    }
}
