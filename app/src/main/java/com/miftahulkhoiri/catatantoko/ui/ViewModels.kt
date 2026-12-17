package com.miftahulkhoiri.catatantoko.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.miftahulkhoiri.catatantoko.CatatanTokoApp
import com.miftahulkhoiri.catatantoko.data.local.BarangDenganStok
import com.miftahulkhoiri.catatantoko.data.local.BarangEntity
import com.miftahulkhoiri.catatantoko.data.local.BelanjaEntity
import com.miftahulkhoiri.catatantoko.data.local.PenjualanEntity
import com.miftahulkhoiri.catatantoko.data.local.TransaksiDenganBarang
import com.miftahulkhoiri.catatantoko.data.repository.BarangRepository
import com.miftahulkhoiri.catatantoko.data.repository.TransaksiRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class Jenis { BELANJA, JUAL }

private fun <T> kotlinx.coroutines.flow.Flow<T>.keState(vm: ViewModel, awal: T): StateFlow<T> =
    stateIn(vm.viewModelScope, SharingStarted.WhileSubscribed(5_000), awal)

/** Pabrik semua ViewModel aplikasi. */
object PabrikVM {
    private val androidx.lifecycle.viewmodel.CreationExtras.app: CatatanTokoApp
        get() = this[APPLICATION_KEY] as CatatanTokoApp

    val semua: ViewModelProvider.Factory = viewModelFactory {
        initializer { StokViewModel(app.container.barangRepository) }
        initializer { BarangFormViewModel(createSavedStateHandle(), app.container.barangRepository) }
        initializer { LaporanViewModel(app.container.barangRepository, app.container.transaksiRepository) }
    }

    fun daftar(jenis: Jenis): ViewModelProvider.Factory = viewModelFactory {
        initializer { TransaksiListViewModel(jenis, app.container.transaksiRepository) }
    }

    fun form(jenis: Jenis): ViewModelProvider.Factory = viewModelFactory {
        initializer {
            TransaksiFormViewModel(
                jenis,
                createSavedStateHandle(),
                app.container.barangRepository,
                app.container.transaksiRepository,
            )
        }
    }
}

// ---------------- Stok ----------------

class StokViewModel(repo: BarangRepository) : ViewModel() {
    val kataCari = MutableStateFlow("")

    val barang: StateFlow<List<BarangDenganStok>?> =
        combine(repo.semuaBarang(), kataCari) { semua, cari ->
            val q = cari.trim()
            if (q.isEmpty()) semua else semua.filter { it.barang.nama.contains(q, ignoreCase = true) }
        }.keState(this, null)
}

class BarangFormViewModel(
    savedState: SavedStateHandle,
    private val repo: BarangRepository,
) : ViewModel() {
    val id: Long = savedState.get<Long>("id") ?: 0L
    val baru: Boolean get() = id == 0L

    var nama by mutableStateOf("")
    var satuan by mutableStateOf("pcs")
    var hargaBeli by mutableStateOf("")
    var hargaJual by mutableStateOf("")
    var stokAwal by mutableStateOf("")
    var stokMinimum by mutableStateOf("")
    var stokSekarang by mutableStateOf<Double?>(null)
        private set
    var galat by mutableStateOf<String?>(null)
    private var asli: BarangEntity? = null
    /** Cegah tersimpan dua kali kalau tombol diketuk berulang. */
    private var sibuk = false

    init {
        if (!baru) viewModelScope.launch {
            repo.cariBarang(id)?.let { d ->
                asli = d.barang
                nama = d.barang.nama
                satuan = d.barang.satuan
                hargaBeli = d.barang.hargaBeli.takeIf { it > 0 }?.toString() ?: ""
                hargaJual = d.barang.hargaJual.takeIf { it > 0 }?.toString() ?: ""
                stokAwal = teksJumlah(d.barang.stokAwal)
                stokMinimum = teksJumlah(d.barang.stokMinimum)
                stokSekarang = d.stok
            }
        }
    }

    fun simpan(selesai: () -> Unit) {
        if (nama.isBlank()) { galat = "Nama barang wajib diisi"; return }
        val awal = if (stokAwal.isBlank()) 0.0 else parseJumlah(stokAwal)
        val min = if (stokMinimum.isBlank()) 0.0 else parseJumlah(stokMinimum)
        if (awal == null || min == null) { galat = "Angka stok tidak valid"; return }
        val dasar = asli ?: BarangEntity(nama = "")
        if (sibuk) return
        sibuk = true
        val barang = dasar.copy(
            nama = nama.trim(),
            satuan = satuan.trim().ifEmpty { "pcs" },
            hargaBeli = parseHarga(hargaBeli) ?: 0,
            hargaJual = parseHarga(hargaJual) ?: 0,
            stokAwal = awal,
            stokMinimum = min,
        )
        viewModelScope.launch { repo.simpan(barang); selesai() }
    }

    fun hapus(selesai: () -> Unit) {
        viewModelScope.launch {
            if (repo.hapus(id)) selesai()
            else galat = "Barang ini sudah punya catatan belanja/jual, jadi tidak bisa dihapus. Hapus catatannya dulu."
        }
    }
}

// ---------------- Belanja & Jual ----------------

class TransaksiListViewModel(jenis: Jenis, repo: TransaksiRepository) : ViewModel() {
    val daftar: StateFlow<List<TransaksiDenganBarang>?> =
        (if (jenis == Jenis.BELANJA) repo.semuaBelanja() else repo.semuaPenjualan()).keState(this, null)
}

class TransaksiFormViewModel(
    val jenis: Jenis,
    savedState: SavedStateHandle,
    barangRepo: BarangRepository,
    private val repo: TransaksiRepository,
) : ViewModel() {
    val id: Long = savedState.get<Long>("id") ?: 0L
    val baru: Boolean get() = id == 0L

    val semuaBarang: StateFlow<List<BarangDenganStok>> = barangRepo.semuaBarang().keState(this, emptyList())

    var tanggal by mutableStateOf(System.currentTimeMillis())
    var barangId by mutableStateOf(0L)
        private set
    var jumlah by mutableStateOf("1")
    var harga by mutableStateOf("")
    var pemasok by mutableStateOf("")
    var catatan by mutableStateOf("")
    var galat by mutableStateOf<String?>(null)

    /** Barang & jumlah asli saat mengubah penjualan, untuk menghitung stok tersedia. */
    private var barangAsli = 0L
    private var jumlahAsli = 0.0
    private var sibuk = false

    init {
        if (!baru) viewModelScope.launch {
            if (jenis == Jenis.BELANJA) {
                repo.cariBelanja(id)?.let {
                    tanggal = it.tanggal; barangId = it.barangId; jumlah = teksJumlah(it.jumlah)
                    harga = it.hargaSatuan.toString(); pemasok = it.pemasok; catatan = it.catatan
                    barangAsli = it.barangId; jumlahAsli = it.jumlah
                }
            } else {
                repo.cariPenjualan(id)?.let {
                    tanggal = it.tanggal; barangId = it.barangId; jumlah = teksJumlah(it.jumlah)
                    harga = it.hargaSatuan.toString(); catatan = it.catatan
                    barangAsli = it.barangId; jumlahAsli = it.jumlah
                }
            }
        }
    }

    fun pilihBarang(b: BarangDenganStok) {
        barangId = b.barang.id
        val h = if (jenis == Jenis.BELANJA) b.barang.hargaBeli else b.barang.hargaJual
        if (h > 0) harga = h.toString()
    }

    /** Stok yang boleh dijual untuk barang terpilih (memperhitungkan catatan yang sedang diubah). */
    fun stokTersedia(b: BarangDenganStok?): Double? {
        if (b == null) return null
        val kembali = if (jenis == Jenis.JUAL && b.barang.id == barangAsli) jumlahAsli
        else if (jenis == Jenis.BELANJA && b.barang.id == barangAsli) -jumlahAsli
        else 0.0
        return b.stok + kembali
    }

    fun total(): Long {
        val j = parseJumlah(jumlah) ?: return 0
        val h = parseHarga(harga) ?: return 0
        return Math.round(j * h)
    }

    fun simpan(selesai: () -> Unit) {
        val j = parseJumlah(jumlah)
        val h = parseHarga(harga)
        galat = when {
            barangId == 0L -> "Pilih barang dulu"
            j == null || j <= 0 -> "Jumlah harus lebih dari 0"
            h == null -> "Harga wajib diisi"
            else -> null
        }
        if (galat != null || sibuk) return
        sibuk = true
        viewModelScope.launch {
            if (jenis == Jenis.BELANJA) {
                repo.simpanBelanja(
                    BelanjaEntity(id, tanggal, barangId, j!!, h!!, pemasok.trim(), catatan.trim()),
                )
            } else {
                repo.simpanPenjualan(PenjualanEntity(id, tanggal, barangId, j!!, h!!, catatan.trim()))
            }
            selesai()
        }
    }

    fun hapus(selesai: () -> Unit) {
        viewModelScope.launch {
            if (jenis == Jenis.BELANJA) repo.hapusBelanja(id) else repo.hapusPenjualan(id)
            selesai()
        }
    }
}

// ---------------- Laporan (ringkas) ----------------

data class Ringkasan(val pendapatan: Long, val belanja: Long) {
    val labaBersih: Long get() = pendapatan - belanja
}

data class LaporanState(
    val hariIni: Ringkasan = Ringkasan(0, 0),
    val bulanIni: Ringkasan = Ringkasan(0, 0),
    val stokMenipis: List<BarangDenganStok> = emptyList(),
)

class LaporanViewModel(barangRepo: BarangRepository, repo: TransaksiRepository) : ViewModel() {
    private val hari = rentangHariIni()
    private val bulan = rentangBulanIni()

    val state: StateFlow<LaporanState> = combine(
        repo.totalPenjualan(hari.dari, hari.sampai),
        repo.totalBelanja(hari.dari, hari.sampai),
        repo.totalPenjualan(bulan.dari, bulan.sampai),
        repo.totalBelanja(bulan.dari, bulan.sampai),
        barangRepo.semuaBarang(),
    ) { jualHari, belanjaHari, jualBulan, belanjaBulan, barang ->
        LaporanState(
            hariIni = Ringkasan(jualHari, belanjaHari),
            bulanIni = Ringkasan(jualBulan, belanjaBulan),
            stokMenipis = barang.filter { it.menipis },
        )
    }.keState(this, LaporanState())
}
