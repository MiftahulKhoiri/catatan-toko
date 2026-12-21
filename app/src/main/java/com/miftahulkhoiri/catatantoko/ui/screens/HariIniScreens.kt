package com.miftahulkhoiri.catatantoko.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.RemoveShoppingCart
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.miftahulkhoiri.catatantoko.ui.CatatanHari
import com.miftahulkhoiri.catatantoko.ui.HariIniViewModel
import com.miftahulkhoiri.catatantoko.ui.JenisCatatan
import com.miftahulkhoiri.catatantoko.ui.PabrikVM
import com.miftahulkhoiri.catatantoko.ui.PemakaianFormViewModel
import com.miftahulkhoiri.catatantoko.ui.RingkasHari
import com.miftahulkhoiri.catatantoko.ui.formatJam
import com.miftahulkhoiri.catatantoko.ui.formatJumlah
import com.miftahulkhoiri.catatantoko.ui.formatRupiah
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val hijau = Color(0xFF2E7D32)
private val fHari = DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.forLanguageTag("id-ID"))
private val fHariPendek = DateTimeFormatter.ofPattern("EEE d/M", Locale.forLanguageTag("id-ID"))

@Composable
private fun Uang(n: Long, tebal: Boolean = false, besar: Boolean = false, tanda: Boolean = false) {
    Text(
        (if (tanda && n > 0) "+" else "") + formatRupiah(n),
        fontWeight = if (tebal) FontWeight.Bold else FontWeight.Normal,
        style = if (besar) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.bodyLarge,
        color = if (n < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onPrimaryContainer,
    )
}

@Composable
private fun BarisNilai(label: String, n: Long, tebal: Boolean = false) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), fontWeight = if (tebal) FontWeight.Bold else FontWeight.Normal)
        Text(
            formatRupiah(n),
            fontWeight = if (tebal) FontWeight.Bold else FontWeight.SemiBold,
            color = if (n < 0) MaterialTheme.colorScheme.error else if (tebal && n > 0) hijau else MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun TombolBesar(teks: String, ikon: ImageVector, modifier: Modifier, warna: Color? = null, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = modifier.height(72.dp),
        contentPadding = PaddingValues(4.dp),
        colors = if (warna != null) ButtonDefaults.buttonColors(containerColor = warna) else ButtonDefaults.buttonColors(),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(ikon, contentDescription = null)
            Text(teks, textAlign = TextAlign.Center, maxLines = 1)
        }
    }
}

/** Layar utama: uang kas, ringkasan hari ini, stok, dan tombol catat cepat. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HariIniScreen(
    onBelanja: () -> Unit,
    onPakai: () -> Unit,
    onPendapatan: () -> Unit,
    onBukaCatatan: (CatatanHari) -> Unit,
    onTabel: () -> Unit,
    onLaporan: () -> Unit,
    onStok: () -> Unit,
    onPengaturan: () -> Unit,
    vm: HariIniViewModel = viewModel(factory = PabrikVM.semua),
) {
    val s by vm.state.collectAsState()
    val namaToko by vm.namaToko.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(namaToko.ifBlank { "Hari Ini" }, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                actions = {
                    IconButton(onClick = onLaporan) { Icon(Icons.Outlined.Assessment, contentDescription = "Laporan") }
                    IconButton(onClick = onPengaturan) { Icon(Icons.Outlined.Settings, contentDescription = "Pengaturan") }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier.padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // ---- Uang kas ----
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Uang kas", style = MaterialTheme.typography.labelLarge)
                        Uang(s.kas, tebal = true, besar = true)
                        Text(
                            "Semua pendapatan dikurangi semua belanja & biaya",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }
            // ---- Tombol catat ----
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TombolBesar("Belanja", Icons.Outlined.ShoppingCart, Modifier.weight(1f), onClick = onBelanja)
                    TombolBesar("Pakai", Icons.Outlined.RemoveShoppingCart, Modifier.weight(1f), warna = MaterialTheme.colorScheme.tertiary, onClick = onPakai)
                    TombolBesar("Pendapatan", Icons.Outlined.Payments, Modifier.weight(1f), warna = hijau, onClick = onPendapatan)
                }
            }
            // ---- Ringkasan hari ini ----
            item {
                val h = s.hariIni
                Card {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Hari ini · ${h.tanggal.format(fHari)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        BarisNilai("Pendapatan", h.pendapatan)
                        BarisNilai("Belanja & biaya dibayar", h.belanja)
                        BarisNilai("Bahan terpakai (modal)", h.terpakai)
                        if (h.biayaLain > 0) BarisNilai("Biaya lain", h.biayaLain)
                        HorizontalDivider()
                        BarisNilai("Untung hari ini", h.untung, tebal = true)
                        Text(
                            "Untung = pendapatan − bahan terpakai" + if (h.biayaLain > 0) " − biaya lain" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedButton(onClick = onTabel, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Outlined.TableChart, contentDescription = null)
                            Text("  Tabel harian kas & stok")
                        }
                    }
                }
            }
            // ---- Stok ----
            item {
                Card {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Sisa stok", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            Text(
                                "Lihat semua",
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.clickable(onClick = onStok).padding(4.dp),
                            )
                        }
                        if (s.siap && s.bahan.isEmpty() && s.barang.isEmpty()) {
                            Text(
                                "Belum ada stok. Tekan Belanja untuk mencatat belanja pertama.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (s.bahan.isNotEmpty()) {
                            Text("Bahan", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 4.dp))
                            s.bahan.forEach { b ->
                                BarisStok(b.bahan.nama, b.stok, b.bahan.satuan)
                            }
                        }
                        if (s.barang.isNotEmpty()) {
                            Text("Barang siap jual", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp))
                            s.barang.forEach { b ->
                                BarisStok(b.barang.nama, b.stok, b.barang.satuan)
                            }
                        }
                    }
                }
            }
            // ---- Catatan hari ini ----
            item {
                Text("Catatan hari ini", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            if (s.siap && s.catatan.isEmpty()) {
                item {
                    Text(
                        "Belum ada catatan hari ini.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(s.catatan, key = { "${it.jenis}-${it.id}" }) { c ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth().clickable { onBukaCatatan(c) },
                ) {
                    ListItem(
                        headlineContent = { Text(c.judul) },
                        supportingContent = {
                            Text("${formatJam(c.waktu)} · ${c.keterangan}", maxLines = 2, overflow = TextOverflow.Ellipsis)
                        },
                        trailingContent = {
                            when {
                                c.nilai > 0 -> Text("+" + formatRupiah(c.nilai), color = hijau, fontWeight = FontWeight.SemiBold)
                                c.nilai < 0 -> Text("−" + formatRupiah(-c.nilai), color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold)
                                else -> Text("stok −", color = MaterialTheme.colorScheme.tertiary)
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun BarisStok(nama: String, stok: Double, satuan: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(nama, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            "${formatJumlah(stok)} $satuan",
            fontWeight = FontWeight.SemiBold,
            color = if (stok <= 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
        )
    }
}

// ================= Tabel harian =================

@Composable
fun TabelHarianScreen(onKembali: () -> Unit, vm: HariIniViewModel = viewModel(factory = PabrikVM.semua)) {
    val s by vm.state.collectAsState()
    val stok by vm.stokHarian.collectAsState()
    val tgl by vm.tanggalStok.collectAsState()
    var lihatStok by remember { mutableStateOf(false) }

    Scaffold(topBar = { BilahAtas("Tabel harian", onKembali = onKembali) }) { padding ->
        Column(Modifier.padding(padding)) {
            Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = !lihatStok, onClick = { lihatStok = false }, label = { Text("Kas harian") })
                FilterChip(selected = lihatStok, onClick = { lihatStok = true }, label = { Text("Stok harian") })
            }
            if (!lihatStok) TabelKas(s.perHari) else TabelStok(tgl, stok, vm::geserTanggalStok)
        }
    }
}

@Composable
private fun SelTabel(teks: String, modifier: Modifier, tebal: Boolean = false, warna: Color? = null, kanan: Boolean = true) {
    Text(
        teks,
        modifier.padding(horizontal = 2.dp, vertical = 8.dp),
        style = MaterialTheme.typography.bodySmall,
        fontWeight = if (tebal) FontWeight.Bold else FontWeight.Normal,
        color = warna ?: MaterialTheme.colorScheme.onSurface,
        textAlign = if (kanan) TextAlign.End else TextAlign.Start,
        maxLines = 2,
    )
}

@Composable
private fun TabelKas(perHari: List<RingkasHari>) {
    if (perHari.isEmpty()) {
        LayarKosong("Belum ada catatan.\nSetiap belanja, pakai bahan, dan pendapatan akan muncul di sini per tanggal.")
        return
    }
    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Surface(color = MaterialTheme.colorScheme.secondaryContainer) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                    SelTabel("Tanggal", Modifier.weight(0.9f), tebal = true, kanan = false)
                    SelTabel("Pendapatan", Modifier.weight(1f), tebal = true)
                    SelTabel("Belanja", Modifier.weight(1f), tebal = true)
                    SelTabel("Bahan terpakai", Modifier.weight(1f), tebal = true)
                    SelTabel("Untung", Modifier.weight(1f), tebal = true)
                }
            }
        }
        items(perHari, key = { it.tanggal.toString() }) { h ->
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                SelTabel(h.tanggal.format(fHariPendek), Modifier.weight(0.9f), kanan = false)
                SelTabel(formatRupiah(h.pendapatan), Modifier.weight(1f))
                SelTabel(formatRupiah(h.belanja), Modifier.weight(1f))
                SelTabel(formatRupiah(h.terpakai), Modifier.weight(1f))
                SelTabel(
                    formatRupiah(h.untung), Modifier.weight(1f), tebal = true,
                    warna = if (h.untung < 0) MaterialTheme.colorScheme.error else hijau,
                )
            }
            HorizontalDivider()
        }
        item {
            Text(
                "Untung = pendapatan − bahan terpakai − biaya lain (gas, plastik, dll).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}

@Composable
private fun TabelStok(
    tgl: LocalDate,
    stok: List<com.miftahulkhoiri.catatantoko.ui.StokBahanHari>,
    geserHari: (Long) -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { geserHari(-1) }) {
                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = "Hari sebelumnya")
            }
            Text(
                if (tgl == LocalDate.now()) "Hari ini" else tgl.format(fHari),
                Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleMedium,
            )
            IconButton(onClick = { geserHari(1) }, enabled = tgl.isBefore(LocalDate.now())) {
                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = "Hari berikutnya")
            }
        }
        if (stok.isEmpty()) {
            LayarKosong("Belum ada bahan.\nBahan otomatis tercatat saat Anda belanja.")
            return
        }
        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
            item {
                Surface(color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(horizontal = 12.dp)) {
                        Text("Bahan", Modifier.weight(1.4f).padding(vertical = 8.dp), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                        Text("Beli", Modifier.weight(1f).padding(vertical = 8.dp), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.End)
                        Text("Pakai", Modifier.weight(1f).padding(vertical = 8.dp), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.End)
                        Text("Sisa", Modifier.weight(1.2f).padding(vertical = 8.dp), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.End)
                    }
                }
            }
            items(stok, key = { it.bahan.id }) { b ->
                Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Text(b.bahan.nama, Modifier.weight(1.4f), style = MaterialTheme.typography.bodyMedium)
                    Text(
                        if (b.dibeli > 0) "+${formatJumlah(b.dibeli)}" else "-",
                        Modifier.weight(1f), textAlign = TextAlign.End, color = hijau, style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        if (b.dipakai > 0) "−${formatJumlah(b.dipakai)}" else "-",
                        Modifier.weight(1f), textAlign = TextAlign.End, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        "${formatJumlah(b.sisa)} ${b.bahan.satuan}",
                        Modifier.weight(1.2f), textAlign = TextAlign.End, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium,
                    )
                }
                HorizontalDivider()
            }
            item {
                Text(
                    "Sisa = stok di akhir hari itu. Beli dan Pakai = yang dicatat pada hari itu.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp),
                )
            }
        }
    }
}

// ================= Form pakai bahan =================

@Composable
fun FormPemakaianScreen(onSelesai: () -> Unit, vm: PemakaianFormViewModel = viewModel(factory = PabrikVM.semua)) {
    val semuaBahan by vm.semuaBahan.collectAsState()
    var pilih by remember { mutableStateOf(vm.baru) }
    var tanyaHapus by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            BilahAtas(
                if (vm.baru) "Catat pemakaian bahan" else "Ubah pemakaian bahan",
                onKembali = onSelesai,
                onHapus = if (vm.baru) null else ({ tanyaHapus = true }),
            )
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Petunjuk("Catat bahan yang dipakai hari ini, mis. kacang tanah 5 kg. Stok bahan langsung berkurang.")
            KolomTanggal(vm.tanggal) { vm.tanggal = it }
            KolomPilih("Bahan", vm.nama, onKetuk = { pilih = true }) {
                Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
            }
            if (vm.nama.isNotBlank()) {
                val satuan = vm.satuan.ifBlank { "satuan" }
                val sisa = vm.sisaSebelum(semuaBahan)
                KolomTeks(
                    "Jumlah dipakai (${vm.satuanIsi ?: satuan})", vm.jumlah, { vm.jumlah = it }, desimal = true,
                    keterangan = sisa?.let { "Sisa stok sekarang ${formatJumlah(it)} $satuan" },
                )
                val konversi = pilihanKonversi(satuan)
                if (konversi.size > 1) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Isi dalam:", style = MaterialTheme.typography.bodySmall)
                        konversi.forEach { (nama, f) ->
                            FilterChip(
                                selected = (vm.satuanIsi ?: satuan) == nama,
                                onClick = { vm.satuanIsi = nama; vm.faktor = f },
                                label = { Text(nama) },
                            )
                        }
                    }
                }
                val j = vm.jumlahBahan()
                if (j != null && j > 0) {
                    Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Dihitung otomatis", style = MaterialTheme.typography.labelMedium)
                            if (vm.faktor != 1.0) Text("= ${formatJumlah(j)} $satuan")
                            if (vm.hargaSatuan > 0) {
                                Text(
                                    "Nilai bahan: ${formatRupiah(vm.nilai())} (${formatRupiah(vm.hargaSatuan)}/$satuan)",
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            sisa?.let { Text("Sisa stok setelah dipakai: ${formatJumlah(it - j)} $satuan") }
                        }
                    }
                    if (sisa != null && j > sisa) {
                        Text(
                            "Melebihi sisa stok. Catat belanjanya dulu jika ada yang belum dicatat.",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
            KolomTeks("Catatan (opsional)", vm.catatan, { vm.catatan = it })
            vm.galat?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button(onClick = { vm.simpan(onSelesai) }, modifier = Modifier.fillMaxWidth()) { Text("Simpan") }
        }
    }

    if (pilih) {
        DialogPilihBahan(
            semua = semuaBahan,
            onPilih = { vm.pilihBahan(it); pilih = false },
            onTutup = { pilih = false },
            pesanKosong = "Belum ada bahan. Catat belanja dulu, nama bahan otomatis masuk daftar.",
            judul = "Bahan yang dipakai",
        )
    }
    if (tanyaHapus) {
        DialogKonfirmasiHapus("Catatan pemakaian ini akan dihapus. Stok bahan kembali bertambah.", onYa = { vm.hapus(onSelesai) }, onTutup = { tanyaHapus = false })
    }
}
