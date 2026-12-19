package com.miftahulkhoiri.catatantoko.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.miftahulkhoiri.catatantoko.ui.PabrikVM
import com.miftahulkhoiri.catatantoko.ui.PengaturanViewModel

@Composable
fun PengaturanScreen(onKembali: () -> Unit, vm: PengaturanViewModel = viewModel(factory = PabrikVM.semua)) {
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(vm.pesan) {
        vm.pesan?.let { snackbar.showSnackbar(it); vm.pesan = null }
    }
    var tanyaPulihkan by remember { mutableStateOf<android.net.Uri?>(null) }
    var aturPin by remember { mutableStateOf(false) }
    /** 0 = tidak tampil, 1 = peringatan + tawaran backup, 2 = konfirmasi akhir. */
    var tanyaReset by remember { mutableStateOf(0) }
    val pinAktif by vm.pinAktif.collectAsState()
    val bio by vm.biometrik.collectAsState()
    val context = LocalContext.current
    val bisaBio = remember { biometrikTersedia(context) }

    val pilihSimpanBackup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) {
        it?.let(vm::buatBackup)
    }
    val pilihSimpanExcel = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
    ) { it?.let(vm::ekspor) }
    val pilihBukaBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        tanyaPulihkan = it
    }

    Scaffold(
        topBar = { BilahAtas("Pengaturan", onKembali = onKembali) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(
            Modifier.padding(padding).imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Bagian("Toko") {
                KolomTeks("Nama toko", vm.namaToko, { vm.namaToko = it }, keterangan = "Tampil di atas layar Laporan")
                KolomTeks(
                    "Minimal pembelian", vm.minimalBeli, { vm.minimalBeli = it }, angka = true, awalan = "Rp ",
                    keterangan = "Kasir memberi peringatan jika total di bawah ini. Kosongkan jika tidak ada.",
                )
                Button(onClick = vm::simpan, modifier = Modifier.fillMaxWidth()) { Text("Simpan") }
            }

            Bagian("Kunci aplikasi") {
                BarisSakelar(
                    "Kunci dengan PIN",
                    "Minta PIN saat aplikasi dibuka atau ditinggal lebih dari 30 detik.",
                    pinAktif,
                ) { aktif -> if (aktif) aturPin = true else vm.matikanPin() }
                if (pinAktif) {
                    if (bisaBio) {
                        BarisSakelar("Buka dengan sidik jari", "Pakai sidik jari/wajah yang terdaftar di HP.", bio) { aktif ->
                            if (aktif) mintaBiometrik(context, "Konfirmasi sidik jari") { vm.aturBiometrik(true) }
                            else vm.aturBiometrik(false)
                        }
                    }
                    OutlinedButton(onClick = { aturPin = true }, modifier = Modifier.fillMaxWidth()) { Text("Ubah PIN") }
                }
                Text(
                    "Penting: jika lupa PIN, aplikasi harus dihapus dan dipasang ulang sehingga data hilang. Rutinlah membuat backup.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Bagian("Data & backup") {
                Text(
                    "Data utama tersimpan di memori HP. Simpan backup ke memory card atau Google Drive secara rutin, " +
                        "supaya data aman kalau HP rusak atau ganti HP.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (vm.sibukBackup) LinearProgressIndicator(Modifier.fillMaxWidth())
                Button(
                    onClick = { pilihSimpanExcel.launch(vm.namaFileExcel()) },
                    enabled = !vm.sibukBackup,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Ekspor ke Excel (.xlsx)") }
                OutlinedButton(
                    onClick = { pilihSimpanBackup.launch(vm.namaFileBackup()) },
                    enabled = !vm.sibukBackup,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Buat backup (.json)") }
                OutlinedButton(
                    onClick = { pilihBukaBackup.launch(arrayOf("application/json", "application/octet-stream", "text/plain", "*/*")) },
                    enabled = !vm.sibukBackup,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Pulihkan dari backup") }
                Text(
                    "File Excel untuk dilihat/dicetak. File backup .json untuk dipulihkan ke aplikasi.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Bagian("Mulai dari awal") {
                Text(
                    "Menghapus SEMUA catatan: belanja, bahan, produksi, produk, penjualan, dan rombong. " +
                        "Nama toko, PIN, dan pengaturan lain tetap. Buat backup dulu supaya data lama bisa dipulihkan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(
                    onClick = { tanyaReset = 1 },
                    enabled = !vm.sibukBackup,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Hapus semua data", color = MaterialTheme.colorScheme.error) }
            }

            Bagian("Update aplikasi") {
                Text("Versi terpasang: ${vm.versiTerpasang}")
                vm.statusUpdate?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
                vm.progresUnduh?.let { p ->
                    if (p < 0) LinearProgressIndicator(Modifier.fillMaxWidth())
                    else LinearProgressIndicator(progress = { p }, modifier = Modifier.fillMaxWidth())
                }
                val rilis = vm.rilisBaru
                if (rilis != null) {
                    Button(
                        onClick = vm::unduhDanPasang,
                        enabled = vm.progresUnduh == null,
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Unduh & pasang versi ${rilis.versi}") }
                    if (rilis.catatan.isNotBlank()) {
                        Text(rilis.catatan.take(600), style = MaterialTheme.typography.bodySmall)
                    }
                } else {
                    OutlinedButton(onClick = vm::cekUpdate, enabled = !vm.mengecek, modifier = Modifier.fillMaxWidth()) {
                        Text("Cek update")
                    }
                }
            }
        }
    }

    if (aturPin) {
        Dialog(onDismissRequest = { aturPin = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            var pertama by remember { mutableStateOf<String?>(null) }
            var pesan by remember { mutableStateOf<String?>(null) }
            Surface(Modifier.fillMaxSize()) {
                PapanPin(
                    judul = if (pertama == null) "Buat PIN baru (4–6 angka)" else "Ulangi PIN",
                    pesan = pesan,
                    onSelesai = { pin ->
                        val p1 = pertama
                        when {
                            p1 == null -> { pertama = pin; pesan = null }
                            p1 == pin -> { vm.aturPin(pin); aturPin = false }
                            else -> { pertama = null; pesan = "PIN tidak sama, ulangi dari awal" }
                        }
                    },
                ) {
                    TextButton(onClick = { aturPin = false }) { Text("Batal") }
                }
            }
        }
    }

    if (tanyaReset == 1) {
        AlertDialog(
            onDismissRequest = { tanyaReset = 0 },
            title = { Text("⚠ Hapus semua data?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Semua catatan akan hilang dan tidak bisa dikembalikan, kecuali Anda punya file backup.")
                    if (vm.sudahBackup) {
                        Text("✓ Backup sudah dibuat.", color = MaterialTheme.colorScheme.primary)
                    } else {
                        Text("Anda belum membuat backup. Sangat disarankan backup dulu.", color = MaterialTheme.colorScheme.error)
                        Button(
                            onClick = { pilihSimpanBackup.launch(vm.namaFileBackup()) },
                            enabled = !vm.sibukBackup,
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Backup dulu") }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { tanyaReset = 2 }) { Text("Lanjut hapus", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { tanyaReset = 0 }) { Text("Batal") } },
        )
    }
    if (tanyaReset == 2) {
        var ketik by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { tanyaReset = 0 },
            title = { Text("Yakin hapus semua?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Ketik HAPUS untuk memastikan.")
                    OutlinedTextField(value = ketik, onValueChange = { ketik = it }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { tanyaReset = 0; vm.hapusSemuaData() },
                    enabled = ketik.trim().equals("HAPUS", ignoreCase = true),
                ) { Text("Hapus semua", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { tanyaReset = 0 }) { Text("Batal") } },
        )
    }

    tanyaPulihkan?.let { uri ->
        AlertDialog(
            onDismissRequest = { tanyaPulihkan = null },
            title = { Text("Pulihkan data?") },
            text = { Text("Semua data di HP ini akan DIGANTI dengan isi file backup. Data yang belum di-backup akan hilang.") },
            confirmButton = {
                TextButton(onClick = { tanyaPulihkan = null; vm.pulihkan(uri) }) {
                    Text("Ganti data", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { tanyaPulihkan = null }) { Text("Batal") } },
        )
    }
}

@Composable
private fun Bagian(judul: String, isi: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(judul, style = MaterialTheme.typography.titleMedium)
            HorizontalDivider()
            isi()
        }
    }
}
