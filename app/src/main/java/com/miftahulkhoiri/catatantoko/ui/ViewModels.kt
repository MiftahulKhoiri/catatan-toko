package com.miftahulkhoiri.catatantoko.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import android.net.Uri
import com.miftahulkhoiri.catatantoko.CatatanTokoApp
import com.miftahulkhoiri.catatantoko.data.backup.Cadangan
import com.miftahulkhoiri.catatantoko.data.backup.EksporExcel
import com.miftahulkhoiri.catatantoko.data.update.HasilCek
import com.miftahulkhoiri.catatantoko.data.update.InfoRilis
import com.miftahulkhoiri.catatantoko.data.update.Pembaru
import com.miftahulkhoiri.catatantoko.data.local.BarangDenganStok
import com.miftahulkhoiri.catatantoko.data.local.BarangEntity
import com.miftahulkhoiri.catatantoko.data.local.Kategori
import com.miftahulkhoiri.catatantoko.data.local.NotaRingkas
import com.miftahulkhoiri.catatantoko.data.local.PengeluaranEntity
import com.miftahulkhoiri.catatantoko.data.local.PenjualanEntity
import com.miftahulkhoiri.catatantoko.data.local.PenjualanItemEntity
import com.miftahulkhoiri.catatantoko.data.local.PenjualanPerProduk
import com.miftahulkhoiri.catatantoko.data.local.ProduksiEntity
import com.miftahulkhoiri.catatantoko.data.local.ProduksiRingkas
import com.miftahulkhoiri.catatantoko.data.repository.Pengaturan
import com.miftahulkhoiri.catatantoko.data.repository.TokoRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private fun <T> Flow<T>.keState(vm: ViewModel, awal: T): StateFlow<T> =
    stateIn(vm.viewModelScope, SharingStarted.WhileSubscribed(5_000), awal)

/** Pabrik semua ViewModel aplikasi. */
object PabrikVM {
    private val CreationExtras.app: CatatanTokoApp get() = this[APPLICATION_KEY] as CatatanTokoApp
    private val CreationExtras.toko: TokoRepository get() = app.container.toko
    private val CreationExtras.pengaturan: Pengaturan get() = app.container.pengaturan

    val semua: ViewModelProvider.Factory = viewModelFactory {
        initializer { ProdukViewModel(toko) }
        initializer { BarangFormViewModel(createSavedStateHandle(), toko) }
        initializer { ProduksiListViewModel(toko) }
        initializer { ProduksiFormViewModel(createSavedStateHandle(), toko) }
        initializer { PengeluaranListViewModel(toko) }
        initializer { PengeluaranFormViewModel(createSavedStateHandle(), toko) }
        initializer { NotaListViewModel(toko) }
        initializer { KasirViewModel(createSavedStateHandle(), toko, pengaturan) }
        initializer { LaporanViewModel(toko, pengaturan) }
        initializer { PengaturanViewModel(pengaturan, app.container.pembaru, app.container.cadangan, app.container.eksporExcel) }
    }
}

private fun SavedStateHandle.idArg(): Long = get<Long>("id") ?: 0L

// ================= Produk / stok =================

class ProdukViewModel(toko: TokoRepository) : ViewModel() {
    val kataCari = MutableStateFlow("")
    val barang: StateFlow<List<BarangDenganStok>?> =
        combine(toko.semuaBarang(), kataCari) { semua, cari ->
            val q = cari.trim()
            if (q.isEmpty()) semua else semua.filter { it.barang.nama.contains(q, ignoreCase = true) }
        }.keState(this, null)
}

class BarangFormViewModel(savedState: SavedStateHandle, private val toko: TokoRepository) : ViewModel() {
    val id = savedState.idArg()
    val baru get() = id == 0L

    var nama by mutableStateOf("")
    var satuan by mutableStateOf("biji")
    var hargaJual by mutableStateOf("")
    var hargaModal by mutableStateOf("")
    var stokAwal by mutableStateOf("")
    var stokMinimum by mutableStateOf("")
    var dijual by mutableStateOf(true)
    var lacakStok by mutableStateOf(true)
    var stokSekarang by mutableStateOf<Double?>(null)
        private set
    var galat by mutableStateOf<String?>(null)
    private var asli: BarangEntity? = null
    private var sibuk = false

    init {
        if (!baru) viewModelScope.launch {
            toko.cariBarang(id)?.let { d ->
                val b = d.barang
                asli = b
                nama = b.nama; satuan = b.satuan
                hargaJual = b.hargaJual.takeIf { it > 0 }?.toString() ?: ""
                hargaModal = b.hargaModal.takeIf { it > 0 }?.toString() ?: ""
                stokAwal = teksJumlah(b.stokAwal); stokMinimum = teksJumlah(b.stokMinimum)
                dijual = b.dijual; lacakStok = b.lacakStok
                stokSekarang = d.stok
            }
        }
    }

    fun simpan(selesai: () -> Unit) {
        if (nama.isBlank()) { galat = "Nama wajib diisi"; return }
        val awal = if (stokAwal.isBlank()) 0.0 else parseJumlah(stokAwal)
        val min = if (stokMinimum.isBlank()) 0.0 else parseJumlah(stokMinimum)
        if (awal == null || min == null) { galat = "Angka stok tidak valid"; return }
        if (sibuk) return
        sibuk = true
        val b = (asli ?: BarangEntity(nama = "")).copy(
            nama = nama.trim(),
            satuan = satuan.trim().ifEmpty { "pcs" },
            hargaJual = parseHarga(hargaJual) ?: 0,
            hargaModal = parseHarga(hargaModal) ?: 0,
            stokAwal = awal, stokMinimum = min,
            dijual = dijual, lacakStok = lacakStok,
        )
        viewModelScope.launch { toko.simpanBarang(b); selesai() }
    }

    fun hapus(selesai: () -> Unit) {
        viewModelScope.launch {
            if (toko.hapusBarang(id)) selesai()
            else galat = "Barang ini sudah dipakai di catatan produksi/belanja/penjualan, jadi tidak bisa dihapus."
        }
    }
}

// ================= Produksi =================

class ProduksiListViewModel(toko: TokoRepository) : ViewModel() {
    val daftar: StateFlow<List<ProduksiRingkas>?> = toko.semuaProduksi().keState(this, null)
}

class BarisBiaya(nama: String = "", biaya: String = "") {
    var nama by mutableStateOf(nama)
    var biaya by mutableStateOf(biaya)
}

class ProduksiFormViewModel(savedState: SavedStateHandle, private val toko: TokoRepository) : ViewModel() {
    val id = savedState.idArg()
    val baru get() = id == 0L
    val semuaBarang = toko.semuaBarang().keState(this, emptyList())

    var tanggal by mutableStateOf(System.currentTimeMillis())
    var barangId by mutableStateOf(0L)
        private set
    var hasil by mutableStateOf("")
    var catatan by mutableStateOf("")
    val biaya = mutableStateListOf(BarisBiaya())
    var galat by mutableStateOf<String?>(null)
    private var sibuk = false

    init {
        if (!baru) viewModelScope.launch {
            toko.cariProduksi(id)?.let { p ->
                tanggal = p.tanggal; barangId = p.barangId; hasil = teksJumlah(p.hasil); catatan = p.catatan
                isiBiaya(toko.biayaProduksi(p.id).map { it.nama to it.biaya })
            }
        }
    }

    private fun isiBiaya(list: List<Pair<String, Long>>) {
        biaya.clear()
        list.forEach { biaya.add(BarisBiaya(it.first, it.second.toString())) }
        if (biaya.isEmpty()) biaya.add(BarisBiaya())
    }

    /** Pilih barang; untuk produksi baru, rincian biaya disalin dari produksi terakhir barang ini. */
    fun pilihBarang(b: BarangDenganStok) {
        barangId = b.barang.id
        if (!baru) return
        viewModelScope.launch {
            val terakhir = toko.produksiTerakhir(b.barang.id) ?: return@launch
            hasil = teksJumlah(terakhir.hasil)
            isiBiaya(toko.biayaProduksi(terakhir.id).map { it.nama to it.biaya })
        }
    }

    fun tambahBaris() { biaya.add(BarisBiaya()) }
    fun hapusBaris(baris: BarisBiaya) { biaya.remove(baris); if (biaya.isEmpty()) biaya.add(BarisBiaya()) }

    fun totalBiaya(): Long = biaya.sumOf { parseHarga(it.biaya) ?: 0L }

    fun modalPerSatuan(): Long? {
        val h = parseJumlah(hasil) ?: return null
        return if (h > 0) Math.round(totalBiaya() / h) else null
    }

    fun simpan(selesai: () -> Unit) {
        val h = parseJumlah(hasil)
        val rincian = biaya.filter { it.nama.isNotBlank() || (parseHarga(it.biaya) ?: 0) > 0 }
            .map { it.nama.trim().ifEmpty { "Biaya" } to (parseHarga(it.biaya) ?: 0L) }
        galat = when {
            barangId == 0L -> "Pilih produk dulu"
            h == null || h <= 0 -> "Hasil produksi harus lebih dari 0"
            else -> null
        }
        if (galat != null || sibuk) return
        sibuk = true
        viewModelScope.launch {
            toko.simpanProduksi(ProduksiEntity(id, tanggal, barangId, h!!, catatan.trim()), rincian)
            selesai()
        }
    }

    fun hapus(selesai: () -> Unit) {
        viewModelScope.launch { toko.hapusProduksi(id); selesai() }
    }
}

// ================= Belanja & biaya =================

class PengeluaranListViewModel(toko: TokoRepository) : ViewModel() {
    val daftar: StateFlow<List<PengeluaranEntity>?> = toko.semuaPengeluaran().keState(this, null)
}

class PengeluaranFormViewModel(savedState: SavedStateHandle, private val toko: TokoRepository) : ViewModel() {
    val id = savedState.idArg()
    val baru get() = id == 0L
    val semuaBarang = toko.semuaBarang().keState(this, emptyList())

    var tanggal by mutableStateOf(System.currentTimeMillis())
    var kategori by mutableStateOf(Kategori.BAHAN)
    var nama by mutableStateOf("")
    var barangId by mutableStateOf<Long?>(null)
        private set
    var jumlah by mutableStateOf("1")
    var harga by mutableStateOf("")
    var catatan by mutableStateOf("")
    var galat by mutableStateOf<String?>(null)
    private var sibuk = false

    init {
        if (!baru) viewModelScope.launch {
            toko.cariPengeluaran(id)?.let {
                tanggal = it.tanggal; kategori = it.kategori; nama = it.nama; barangId = it.barangId
                jumlah = teksJumlah(it.jumlah); harga = it.hargaSatuan.toString(); catatan = it.catatan
            }
        }
    }

    fun pilihBarang(b: BarangDenganStok) {
        barangId = b.barang.id
        nama = b.barang.nama
        if (b.barang.hargaModal > 0) harga = b.barang.hargaModal.toString()
    }

    fun total(): Long {
        val j = parseJumlah(jumlah) ?: return 0
        return Math.round(j * (parseHarga(harga) ?: 0))
    }

    fun simpan(selesai: () -> Unit) {
        val j = parseJumlah(jumlah)
        val h = parseHarga(harga)
        val dagangan = kategori == Kategori.DAGANGAN
        galat = when {
            dagangan && barangId == null -> "Pilih barang dagangan dulu"
            nama.isBlank() -> "Nama belanja/biaya wajib diisi"
            j == null || j <= 0 -> "Jumlah harus lebih dari 0"
            h == null -> "Harga wajib diisi"
            else -> null
        }
        if (galat != null || sibuk) return
        sibuk = true
        viewModelScope.launch {
            toko.simpanPengeluaran(
                PengeluaranEntity(
                    id = id, tanggal = tanggal, kategori = kategori, nama = nama.trim(),
                    jumlah = j!!, hargaSatuan = h!!, barangId = if (dagangan) barangId else null,
                    catatan = catatan.trim(),
                ),
            )
            selesai()
        }
    }

    fun hapus(selesai: () -> Unit) {
        viewModelScope.launch { toko.hapusPengeluaran(id); selesai() }
    }
}

// ================= Penjualan (kasir) =================

class NotaListViewModel(toko: TokoRepository) : ViewModel() {
    val daftar: StateFlow<List<NotaRingkas>?> = toko.semuaNota().keState(this, null)
}

class KasirViewModel(
    savedState: SavedStateHandle,
    private val toko: TokoRepository,
    pengaturan: Pengaturan,
) : ViewModel() {
    val id = savedState.idArg()
    val baru get() = id == 0L
    val minimalBeli: StateFlow<Long> = pengaturan.minimalBeli

    /** Produk yang dijual saja. */
    val produk: StateFlow<List<BarangDenganStok>> =
        toko.semuaBarang().map { semua -> semua.filter { it.barang.dijual } }
            .keState(this, emptyList())

    var tanggal by mutableStateOf(System.currentTimeMillis())
    var catatan by mutableStateOf("")
    /** barangId -> jumlah */
    val keranjang = mutableStateMapOf<Long, Double>()
    /** barangId -> harga satuan saat nota dibuat (agar ubah harga produk tidak mengubah nota lama). */
    private val hargaNota = mutableMapOf<Long, Long>()
    /** Jumlah asli di nota ini, untuk menghitung stok tersedia saat mengubah nota. */
    private val jumlahAsli = mutableMapOf<Long, Double>()
    var galat by mutableStateOf<String?>(null)
    private var sibuk = false

    init {
        if (!baru) viewModelScope.launch {
            toko.cariNota(id)?.let { n -> tanggal = n.tanggal; catatan = n.catatan }
            toko.itemNota(id).forEach {
                keranjang[it.barangId] = (keranjang[it.barangId] ?: 0.0) + it.jumlah
                hargaNota[it.barangId] = it.hargaSatuan
                jumlahAsli[it.barangId] = (jumlahAsli[it.barangId] ?: 0.0) + it.jumlah
            }
        }
    }

    fun harga(b: BarangDenganStok): Long = hargaNota[b.barang.id] ?: b.barang.hargaJual

    fun stokTersedia(b: BarangDenganStok): Double = b.stok + (jumlahAsli[b.barang.id] ?: 0.0)

    fun tambah(b: BarangDenganStok, n: Double = 1.0) {
        val baruJml = (keranjang[b.barang.id] ?: 0.0) + n
        if (baruJml <= 0) keranjang.remove(b.barang.id) else keranjang[b.barang.id] = baruJml
    }

    fun aturJumlah(b: BarangDenganStok, j: Double) {
        if (j <= 0) keranjang.remove(b.barang.id) else keranjang[b.barang.id] = j
    }

    fun total(produk: List<BarangDenganStok>): Long =
        produk.sumOf { b -> keranjang[b.barang.id]?.let { Math.round(it * harga(b)) } ?: 0L }

    fun simpan(produk: List<BarangDenganStok>, selesai: () -> Unit) {
        val item = produk.mapNotNull { b ->
            keranjang[b.barang.id]?.takeIf { it > 0 }?.let {
                PenjualanItemEntity(penjualanId = id, barangId = b.barang.id, jumlah = it, hargaSatuan = harga(b))
            }
        }
        if (item.isEmpty()) { galat = "Belum ada barang yang dipilih"; return }
        if (sibuk) return
        sibuk = true
        viewModelScope.launch {
            toko.simpanNota(PenjualanEntity(id, tanggal, catatan.trim()), item)
            selesai()
        }
    }

    fun hapus(selesai: () -> Unit) {
        viewModelScope.launch { toko.hapusNota(id); selesai() }
    }
}

// ================= Laporan =================

data class LaporanState(
    val pendapatan: Long = 0,
    val biayaProduksi: Long = 0,
    val pengeluaran: Map<String, Long> = emptyMap(),
    val perProduk: List<PenjualanPerProduk> = emptyList(),
    val stokMenipis: List<BarangDenganStok> = emptyList(),
) {
    val totalModal: Long get() = biayaProduksi + pengeluaran.values.sum()
    val labaBersih: Long get() = pendapatan - totalModal
}

@OptIn(ExperimentalCoroutinesApi::class)
class LaporanViewModel(toko: TokoRepository, pengaturan: Pengaturan) : ViewModel() {
    val namaToko: StateFlow<String> = pengaturan.namaToko
    val jenis = MutableStateFlow(JenisPeriode.HARIAN)
    /** 0 = periode sekarang, -1 = sebelumnya, dst. */
    val geser = MutableStateFlow(0)

    fun pilihJenis(j: JenisPeriode) { jenis.value = j; geser.value = 0 }

    val state: StateFlow<LaporanState> = combine(jenis, geser) { j, g -> rentang(j, g) }.flatMapLatest { r ->
        combine(
            toko.totalPendapatan(r.dari, r.sampai),
            toko.totalBiayaProduksi(r.dari, r.sampai),
            toko.totalPengeluaran(r.dari, r.sampai),
            toko.penjualanPerProduk(r.dari, r.sampai),
            toko.semuaBarang(),
        ) { pendapatan, produksi, pengeluaran, perProduk, barang ->
            LaporanState(
                pendapatan = pendapatan,
                biayaProduksi = produksi,
                pengeluaran = pengeluaran.associate { it.kategori to it.total },
                perProduk = perProduk,
                stokMenipis = barang.filter { it.menipis },
            )
        }
    }.keState(this, LaporanState())
}

// ================= Pengaturan =================

class PengaturanViewModel(
    private val pengaturan: Pengaturan,
    private val pembaru: Pembaru,
    private val cadangan: Cadangan,
    private val eksporExcel: EksporExcel,
) : ViewModel() {
    var namaToko by mutableStateOf(pengaturan.namaToko.value)
    var minimalBeli by mutableStateOf(pengaturan.minimalBeli.value.takeIf { it > 0 }?.toString() ?: "")
    /** Pesan singkat untuk ditampilkan (snackbar). */
    var pesan by mutableStateOf<String?>(null)

    fun simpan() {
        pengaturan.simpan(namaToko.trim(), parseHarga(minimalBeli) ?: 0)
        pesan = "Pengaturan disimpan"
    }

    // ---- Kunci aplikasi ----
    val pinAktif: StateFlow<Boolean> = pengaturan.pinAktif
    val biometrik: StateFlow<Boolean> = pengaturan.biometrik

    fun aturPin(pin: String) { pengaturan.aturPin(pin); pesan = "PIN disimpan. Aplikasi akan terkunci saat dibuka." }
    fun matikanPin() { pengaturan.aturPin(null); pesan = "Kunci aplikasi dimatikan" }
    fun aturBiometrik(aktif: Boolean) = pengaturan.aturBiometrik(aktif)

    // ---- Backup ----
    var sibukBackup by mutableStateOf(false)
        private set

    fun namaFileBackup(): String =
        "catatan-toko-backup-" + java.time.LocalDateTime.now()
            .format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmm")) + ".json"

    fun namaFileExcel(): String = namaFileBackup().replace("-backup-", "-").removeSuffix(".json") + ".xlsx"

    fun ekspor(uri: Uri) = jalankanBackup {
        eksporExcel.ekspor(uri)
        "File Excel tersimpan. Buka dengan Excel, Google Sheets, atau WPS."
    }

    fun buatBackup(uri: Uri) = jalankanBackup {
        val r = cadangan.buat(uri)
        "Backup tersimpan: ${r.barang} produk, ${r.produksi} produksi, ${r.pengeluaran} belanja/biaya, ${r.penjualan} penjualan."
    }

    fun pulihkan(uri: Uri) = jalankanBackup {
        val r = cadangan.pulihkan(uri)
        namaToko = pengaturan.namaToko.value
        minimalBeli = pengaturan.minimalBeli.value.takeIf { it > 0 }?.toString() ?: ""
        "Data dipulihkan: ${r.barang} produk, ${r.produksi} produksi, ${r.pengeluaran} belanja/biaya, ${r.penjualan} penjualan."
    }

    private fun jalankanBackup(aksi: suspend () -> String) {
        if (sibukBackup) return
        sibukBackup = true
        viewModelScope.launch {
            pesan = try { aksi() } catch (e: Exception) { "Gagal: ${e.message}" }
            sibukBackup = false
        }
    }

    // ---- Update ----
    val versiTerpasang: String = pembaru.versiTerpasang()
    var statusUpdate by mutableStateOf<String?>(null)
        private set
    var rilisBaru by mutableStateOf<InfoRilis?>(null)
        private set
    /** null = tidak sedang mengunduh; -1 = ukuran tidak diketahui. */
    var progresUnduh by mutableStateOf<Float?>(null)
        private set
    var mengecek by mutableStateOf(false)
        private set
    private var berkasApk: java.io.File? = null

    fun cekUpdate() {
        if (mengecek) return
        mengecek = true
        statusUpdate = "Mengecek…"
        viewModelScope.launch {
            when (val h = pembaru.cek()) {
                is HasilCek.AdaBaru -> { rilisBaru = h.rilis; statusUpdate = "Versi baru tersedia: ${h.rilis.versi}" }
                HasilCek.SudahTerbaru -> { rilisBaru = null; statusUpdate = "Aplikasi sudah versi terbaru." }
                is HasilCek.Gagal -> statusUpdate = h.pesan
            }
            mengecek = false
        }
    }

    fun unduhDanPasang() {
        val r = rilisBaru ?: return
        if (!pembaru.bolehPasang()) {
            statusUpdate = "Izinkan \"Pasang aplikasi tak dikenal\" untuk Catatan Toko, lalu kembali dan ketuk lagi."
            pembaru.bukaIzinPasang()
            return
        }
        berkasApk?.takeIf { it.exists() }?.let { pembaru.pasang(it); return }
        if (progresUnduh != null) return
        progresUnduh = 0f
        viewModelScope.launch {
            try {
                val f = pembaru.unduh(r) { p -> progresUnduh = p }
                berkasApk = f
                statusUpdate = "Unduhan selesai. Ikuti layar pemasangan."
                pembaru.pasang(f)
            } catch (e: Exception) {
                statusUpdate = "Gagal mengunduh: ${e.message}"
            }
            progresUnduh = null
        }
    }
}
