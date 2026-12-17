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
import com.miftahulkhoiri.catatantoko.data.local.BarangDenganStok
import com.miftahulkhoiri.catatantoko.ui.formatJumlah
import com.miftahulkhoiri.catatantoko.ui.formatRupiah
import com.miftahulkhoiri.catatantoko.ui.formatTanggal
import com.miftahulkhoiri.catatantoko.ui.gantiTanggal
import com.miftahulkhoiri.catatantoko.ui.keUtcTengahMalam
import androidx.compose.material3.ExtendedFloatingActionButton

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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KolomTanggal(tanggal: Long, onUbah: (Long) -> Unit) {
    var buka by remember { mutableStateOf(false) }
    KolomPilih("Tanggal", formatTanggal(tanggal), onKetuk = { buka = true }) {
        Icon(Icons.Outlined.CalendarMonth, contentDescription = null)
    }
    if (buka) {
        val state = rememberDatePickerState(initialSelectedDateMillis = keUtcTengahMalam(tanggal))
        DatePickerDialog(
            onDismissRequest = { buka = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { onUbah(gantiTanggal(tanggal, it)) }
                    buka = false
                }) { Text("Pilih") }
            },
            dismissButton = { TextButton(onClick = { buka = false }) { Text("Batal") } },
        ) {
            DatePicker(state = state)
        }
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
                                Text("Stok ${formatJumlah(b.stok)} ${b.barang.satuan} · jual ${formatRupiah(b.barang.hargaJual)}")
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
