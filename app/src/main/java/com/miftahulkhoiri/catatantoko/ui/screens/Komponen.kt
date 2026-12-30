package com.miftahulkhoiri.catatantoko.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.material3.TimePicker
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.miftahulkhoiri.catatantoko.data.local.BahanDenganStok
import com.miftahulkhoiri.catatantoko.data.local.BarangDenganStok
import com.miftahulkhoiri.catatantoko.ui.formatRupiah
import com.miftahulkhoiri.catatantoko.ui.formatJumlah
import com.miftahulkhoiri.catatantoko.ui.formatTanggal
import com.miftahulkhoiri.catatantoko.ui.formatJam
import com.miftahulkhoiri.catatantoko.ui.gantiJam
import com.miftahulkhoiri.catatantoko.ui.jamMenit
import com.miftahulkhoiri.catatantoko.ui.gantiTanggal
import com.miftahulkhoiri.catatantoko.ui.keUtcTengahMalam
import com.miftahulkhoiri.catatantoko.ui.parseJumlah
import com.miftahulkhoiri.catatantoko.ui.pilihanKonversi
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Switch
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BilahAtas(judul: String, onKembali: (() -> Unit)? = null, onHapus: (() -> Unit)? = null) {
    TopAppBar(
        title = { Text(judul) },
        navigationIcon = {
            if (onKembali != null) {
                IconButton(onClick = onKembali) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                }
            }
        },
        actions = {
            if (onHapus != null) {
                IconButton(onClick = onHapus) {
                    Icon(Icons.Outlined.Delete, contentDescription = "Hapus")
                }
            }
        },
    )
}

@Composable
fun TombolCatat(teks: String, onClick: () -> Unit) {
    ExtendedFloatingActionButton(
        onClick = onClick,
        icon = { Icon(Icons.Filled.Add, contentDescription = null) },
        text = { Text(teks) },
    )
}

@Composable
fun LayarKosong(teks: String, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Text(
            teks,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun KolomTeks(
    label: String,
    nilai: String,
    onUbah: (String) -> Unit,
    modifier: Modifier = Modifier,
    angka: Boolean = false,
    desimal: Boolean = false,
    awalan: String? = null,
    keterangan: String? = null,
) {
    OutlinedTextField(
        value = nilai,
        onValueChange = { baru ->
            onUbah(
                when {
                    desimal -> baru.filter { it.isDigit() || it == ',' || it == '.' }
                    angka -> baru.filter { it.isDigit() }
                    else -> baru
                },
            )
        },
        label = { Text(label) },
        prefix = awalan?.let { { Text(it) } },
        supportingText = keterangan?.let { { Text(it) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = when {
                desimal -> KeyboardType.Decimal
                angka -> KeyboardType.Number
                else -> KeyboardType.Text
            },
        ),
        modifier = modifier.fillMaxWidth(),
    )
}

/** Kolom yang tidak bisa diketik, tapi bisa diketuk untuk memilih. */
@Composable
fun KolomPilih(label: String, nilai: String, onKetuk: () -> Unit, ikon: @Composable (() -> Unit)? = null) {
    Box {
        OutlinedTextField(
            value = nilai,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = ikon,
            modifier = Modifier.fillMaxWidth(),
        )
        // Lapisan transparan supaya seluruh kolom bisa diketuk.
        Box(Modifier.matchParentSize().clickable(onClick = onKetuk))
    }
}

/** Tanggal & jam catatan. Otomatis terisi waktu sekarang, bisa diubah untuk catatan susulan. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KolomTanggal(tanggal: Long, onUbah: (Long) -> Unit) {
    var bukaTgl by remember { mutableStateOf(false) }
    var bukaJam by remember { mutableStateOf(false) }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.weight(1.6f)) {
            KolomPilih("Tanggal", formatTanggal(tanggal), onKetuk = { bukaTgl = true }) {
                Icon(Icons.Outlined.CalendarMonth, contentDescription = null)
            }
        }
        Box(Modifier.weight(1f)) {
            KolomPilih("Jam", formatJam(tanggal), onKetuk = { bukaJam = true }) {
                Icon(Icons.Outlined.Schedule, contentDescription = null)
            }
        }
    }
    if (bukaTgl) {
        val state = rememberDatePickerState(initialSelectedDateMillis = keUtcTengahMalam(tanggal))
        DatePickerDialog(
            onDismissRequest = { bukaTgl = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { onUbah(gantiTanggal(tanggal, it)) }
                    bukaTgl = false
                }) { Text("Pilih") }
            },
            dismissButton = { TextButton(onClick = { bukaTgl = false }) { Text("Batal") } },
        ) {
            DatePicker(state = state)
        }
    }
    if (bukaJam) {
        val (j, m) = jamMenit(tanggal)
        val state = rememberTimePickerState(initialHour = j, initialMinute = m, is24Hour = true)
        AlertDialog(
            onDismissRequest = { bukaJam = false },
            title = { Text("Pilih jam") },
            text = { TimePicker(state = state) },
            confirmButton = {
                TextButton(onClick = {
                    onUbah(gantiJam(tanggal, state.hour, state.minute))
                    bukaJam = false
                }) { Text("Pilih") }
            },
            dismissButton = { TextButton(onClick = { bukaJam = false }) { Text("Batal") } },
        )
    }
}

/** Dialog cari & pilih barang. */
@Composable
fun DialogPilihBarang(
    semua: List<BarangDenganStok>,
    onPilih: (BarangDenganStok) -> Unit,
    onBarangBaru: () -> Unit,
    onTutup: () -> Unit,
) {
    var cari by remember { mutableStateOf("") }
    val hasil = semua.filter { it.barang.nama.contains(cari.trim(), ignoreCase = true) }
    AlertDialog(
        onDismissRequest = onTutup,
        title = { Text("Pilih barang") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = cari,
                    onValueChange = { cari = it },
                    placeholder = { Text("Cari nama barang") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (hasil.isEmpty()) {
                    Text(
                        if (semua.isEmpty()) "Belum ada barang. Tambahkan barang baru dulu." else "Barang tidak ditemukan.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                }
                LazyColumn(Modifier.heightIn(max = 320.dp)) {
                    items(hasil, key = { it.barang.id }) { b ->
                        ListItem(
                            headlineContent = { Text(b.barang.nama) },
                            supportingContent = {
                                Text(if (b.barang.lacakStok) "Stok ${formatJumlah(b.stok)} ${b.barang.satuan}" else b.barang.satuan)
                            },
                            modifier = Modifier.clickable { onPilih(b) },
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onBarangBaru) { Text("+ Barang baru") } },
        dismissButton = { TextButton(onClick = onTutup) { Text("Tutup") } },
    )
}

/**
 * Dialog cari & pilih bahan dari daftar belanja.
 * [onBaru] diisi jika boleh menambah bahan baru dengan nama yang diketik.
 */
@Composable
fun DialogPilihBahan(
    semua: List<BahanDenganStok>,
    onPilih: (BahanDenganStok) -> Unit,
    onTutup: () -> Unit,
    onBaru: ((String) -> Unit)? = null,
    pesanKosong: String = "Belum ada bahan.",
    judul: String = "Pilih bahan",
    keteranganBaru: String = "Bahan baru, disimpan ke daftar",
) {
    var cari by remember { mutableStateOf("") }
    val q = cari.trim()
    val hasil = semua.filter { it.bahan.nama.contains(q, ignoreCase = true) }
    val samaPersis = semua.any { it.bahan.nama.equals(q, ignoreCase = true) }
    AlertDialog(
        onDismissRequest = onTutup,
        title = { Text(judul) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = cari,
                    onValueChange = { cari = it },
                    placeholder = { Text(if (onBaru != null) "Cari atau ketik nama baru" else "Cari nama bahan") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (onBaru != null && q.isNotEmpty() && !samaPersis) {
                    ListItem(
                        headlineContent = { Text("+ Tambah \"$q\"") },
                        supportingContent = { Text(keteranganBaru) },
                        modifier = Modifier.clickable { onBaru(q) },
                    )
                }
                if (hasil.isEmpty() && (onBaru == null || q.isEmpty())) {
                    Text(
                        if (semua.isEmpty()) pesanKosong else "Bahan tidak ditemukan.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                }
                LazyColumn(Modifier.heightIn(max = 320.dp)) {
                    items(hasil, key = { it.bahan.id }) { b ->
                        ListItem(
                            headlineContent = { Text(b.bahan.nama) },
                            supportingContent = {
                                Text(
                                    "Sisa ${formatJumlah(b.stok)} ${b.bahan.satuan}" +
                                        if (b.bahan.hargaTerakhir > 0) " · ${formatRupiah(b.bahan.hargaTerakhir)}/${b.bahan.satuan}" else "",
                                )
                            },
                            modifier = Modifier.clickable { onPilih(b) },
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onTutup) { Text("Tutup") } },
    )
}

@Composable
fun DialogKonfirmasiHapus(pesan: String, onYa: () -> Unit, onTutup: () -> Unit) {
    AlertDialog(
        onDismissRequest = onTutup,
        title = { Text("Hapus?") },
        text = { Text(pesan) },
        confirmButton = {
            TextButton(onClick = { onTutup(); onYa() }) {
                Text("Hapus", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = onTutup) { Text("Batal") } },
    )
}

@Composable
fun BarisSakelar(judul: String, keterangan: String, nilai: Boolean, onUbah: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onUbah(!nilai) }.padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(judul, style = MaterialTheme.typography.bodyLarge)
            Text(keterangan, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = nilai, onCheckedChange = onUbah)
    }
}

/** Satuan yang sering dipakai, untuk dipilih cepat. */
val SATUAN_UMUM = listOf("kg", "gram", "ons", "liter", "ml", "biji", "butir", "bungkus", "piring", "ikat", "karung", "botol", "porsi", "pcs")

/**
 * Pilihan takaran (kg / gram / ons / ...) untuk mengisi jumlah bahan.
 * Untuk bahan per bungkus/karung/biji, pilihan gram menanyakan dulu berat 1 satuannya.
 */
@Composable
fun PilihTakaran(
    satuan: String,
    isiGram: Double,
    terpilih: String?,
    onPilih: (nama: String, faktor: Double) -> Unit,
    onIsiGram: (Double) -> Unit,
) {
    var tanya by remember { mutableStateOf(false) }
    val pilihan = pilihanKonversi(satuan, isiGram)
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Takaran:", style = MaterialTheme.typography.bodyMedium)
        pilihan.forEach { (nama, f) ->
            FilterChip(
                selected = (terpilih ?: satuan) == nama,
                onClick = { onPilih(nama, f) },
                label = { Text(nama) },
            )
        }
        if (pilihan.size == 1) {
            FilterChip(selected = false, onClick = { tanya = true }, label = { Text("gram") })
        }
    }
    if (tanya) {
        var isi by remember { mutableStateOf("") }
        val g = parseJumlah(isi)
        AlertDialog(
            onDismissRequest = { tanya = false },
            title = { Text("Berapa gram isi 1 $satuan?") },
            text = {
                KolomTeks(
                    "Isi 1 $satuan (gram)", isi, { isi = it }, desimal = true,
                    keterangan = "Contoh: 250. Untuk 1 kg isi 1000. Cukup diisi sekali.",
                )
            },
            confirmButton = {
                TextButton(
                    enabled = g != null && g > 0,
                    onClick = {
                        if (g != null && g > 0) {
                            onIsiGram(g)
                            onPilih("gram", 1 / g)
                        }
                        tanya = false
                    },
                ) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { tanya = false }) { Text("Batal") } },
        )
    }
}

/** Kolom satuan: ketuk pilihan cepat, atau ketik sendiri. */
@Composable
fun KolomSatuan(nilai: String, onUbah: (String) -> Unit, modifier: Modifier = Modifier, keterangan: String? = null) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        KolomTeks("Satuan", nilai, onUbah, keterangan = keterangan ?: "Pilih di bawah atau ketik sendiri")
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            SATUAN_UMUM.forEach { s ->
                FilterChip(
                    selected = nilai.trim().equals(s, ignoreCase = true),
                    onClick = { onUbah(s) },
                    label = { Text(s) },
                )
            }
        }
    }
}
