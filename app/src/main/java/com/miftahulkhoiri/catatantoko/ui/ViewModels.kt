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
import com.miftahulkhoiri.catatantoko.data.local.BahanDenganStok
import com.miftahulkhoiri.catatantoko.data.local.BahanEntity
import com.miftahulkhoiri.catatantoko.data.local.BarangDenganStok
import com.miftahulkhoiri.catatantoko.data.local.JualanRombongEntity
import com.miftahulkhoiri.catatantoko.data.local.JualanRombongItemEntity
import com.miftahulkhoiri.catatantoko.data.local.RombongRingkas
import com.miftahulkhoiri.catatantoko.data.local.ProduksiBahanEntity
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
        initializer { BahanFormViewModel(createSavedStateHandle(), toko) }
        initializer { ProduksiListViewModel(toko) }
        initializer { ProduksiFormViewModel(createSavedStateHandle(), toko) }
        initializer { PengeluaranListViewModel(toko) }
        initializer { PengeluaranFormViewModel(createSavedStateHandle(), toko) }
        initializer { NotaListViewModel(toko) }
        initializer { PendapatanTotalViewModel(createSavedStateHandle(), toko) }
        initializer { RombongFormViewModel(createSavedStateHandle(), toko) }
        initializer { KasirViewModel(createSavedStateHandle(), toko, pengaturan) }
        initializer { LaporanViewModel(toko, pengaturan) }
        initializer { HariIniViewModel(toko, pengaturan) }
        initializer { PemakaianFormViewModel(createSavedStateHandle(), toko) }
        initializer { PengaturanViewModel(pengaturan, app.container.pembaru, app.container.cadangan, app.container.eksporExcel, toko) }
    }
}

private fun SavedStateHandle.idArg(): Long = get<Long>("id") ?: 0L

// ================= Produk / stok =================

class ProdukViewModel(toko: TokoRepository) : ViewModel() {
    val kataCari = MutableStateFlow("")
    /** true = tampilkan stok bahan, false = barang jadi/produk. */
    var lihatBahan by mutableStateOf(true)
    val barang: StateFlow<List<BarangDenganStok>?> =
        combine(toko.semuaBarang(), kataCari) { semua, cari ->
            val q = cari.trim()
            if (q.isEmpty()) semua else semua.filter { it.barang.nama.contains(q, ignoreCase = true) }
        }.keState(this, null)
    val bahan: StateFlow<List<BahanDenganStok>?> =
        combine(toko.semuaBahan(), kataCari) { semua, cari ->
            val q = cari.trim()
            if (q.isEmpty()) semua else semua.filter { it.bahan.nama.contains(q, ignoreCase = true) }
        }.keState(this, null)
}

class BahanFormViewModel(savedState: SavedStateHandle, private val toko: TokoRepository) : ViewModel() {
    val id = savedState.idArg()
    val baru get() = id == 0L

    var nama by mutableStateOf("")
    var satuan by mutableStateOf("kg")
    var harga by mutableStateOf("")
    var stokAwal by mutableStateOf("")
    /** Berat 1 satuan dalam gram, untuk bahan per bungkus/karung/biji. */
    var isiGram by mutableStateOf("")
    var info by mutableStateOf<BahanDenganStok?>(null)
        private set
    var galat by mutableStateOf<String?>(null)
    private var asli: BahanEntity? = null
    private var sibuk = false

    init {
        if (!baru) viewModelScope.launch {
            toko.cariBahan(id)?.let { d ->
                asli = d.bahan; info = d
                nama = d.bahan.nama; satuan = d.bahan.satuan
                harga = d.bahan.hargaTerakhir.takeIf { it > 0 }?.toString() ?: ""
                isiGram = d.bahan.isiGram.takeIf { it > 0 }?.let { teksJumlah(it) } ?: ""
                stokAwal = d.bahan.stokAwal.takeIf { it != 0.0 }?.let { teksJumlah(it) } ?: ""
            }
        }
    }

    fun simpan(selesai: () -> Unit) {
        if (nama.isBlank()) { galat = "Nama bahan wajib diisi"; return }
        val awal = if (stokAwal.isBlank()) 0.0 else parseJumlah(stokAwal)
        if (awal == null) { galat = "Angka stok tidak valid"; return }
        if (sibuk) return
        sibuk = true
        val b = (asli ?: BahanEntity(nama = "")).copy(
            nama = nama.trim(),
            satuan = satuan.trim().ifEmpty { "pcs" },
            hargaTerakhir = parseHarga(harga) ?: 0,
            stokAwal = awal,
            isiGram = if (perluIsiGram(satuan)) parseJumlah(isiGram) ?: 0.0 else 0.0,
        )
        viewModelScope.launch {
            if (toko.simpanBahan(b) == null) {
                galat = "Bahan \"${b.nama}\" sudah ada di daftar."
                sibuk = false
            } else selesai()
        }
    }

    fun hapus(selesai: () -> Unit) {
        viewModelScope.launch {
            if (toko.hapusBahan(id)) selesai()
            else galat = "Bahan ini dibuat lewat Produksi, jadi tidak bisa dihapus. Hapus dulu catatan produksinya."
        }
    }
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

/** Satu baris bahan yang dipakai di form produksi. */
class BarisBahan(
    val bahanId: Long?,
    val nama: String,
    val satuan: String,
    val hargaSatuan: Long,
    jumlah: String = "",
    satuanIsi: String? = null,
    faktor: Double = 1.0,
) {
    var jumlah by mutableStateOf(jumlah)
    /** Satuan yang dipakai saat mengisi (mis. gram) dan pengalinya ke satuan bahan (mis. 0,001 untuk kg). */
    var satuanIsi by mutableStateOf(satuanIsi)
    var faktor by mutableStateOf(faktor)
    /** Jumlah dipakai dalam satuan bahan. */
    fun jumlahBahan(): Double? = parseJumlah(jumlah)?.let { it * faktor }
    /** Jumlah untuk [kali] komposisi, dalam satuan bahan. Ini yang dikurangi dari stok. */
    fun jumlahTotal(kali: Double): Double? = jumlahBahan()?.let { rapikan(it * kali) }
    fun biaya(kali: Double): Long = Math.round((jumlahTotal(kali) ?: 0.0) * hargaSatuan)
}

class ProduksiFormViewModel(savedState: SavedStateHandle, private val toko: TokoRepository) : ViewModel() {
    val id = savedState.idArg()
    val baru get() = id == 0L
    val semuaBarang = toko.semuaBarang().keState(this, emptyList())
    val semuaBahan = toko.semuaBahan().keState(this, emptyList())
    val bahan = mutableStateListOf<BarisBahan>()
    /** true jika catatan ini disimpan sebagai "belum selesai". */
    var draft by mutableStateOf(false)
        private set

    /** Jumlah bahan di produksi ini sebelum diubah, supaya sisa stok yang ditampilkan benar. */
    private val pakaiAsli = mutableMapOf<Long, Double>()

    var tanggal by mutableStateOf(System.currentTimeMillis())
    var barangId by mutableStateOf(0L)
        private set
    /** true = yang dibuat bahan setengah jadi (adonan, bumbu, ...), hasilnya masuk ke stok bahan. */
    var setengahJadi by mutableStateOf(false)
    /** null jika belum dipilih atau namanya baru. */
    var hasilBahanId by mutableStateOf<Long?>(null)
        private set
    var namaHasilBahan by mutableStateOf("")
        private set
    var satuanHasilBahan by mutableStateOf("kg")
    /** Hasil untuk 1 komposisi. */
    var hasil by mutableStateOf("")
    /** Berapa komposisi yang dibuat; bahan dan hasil dikali angka ini. */
    var kali by mutableStateOf("1")
    var catatan by mutableStateOf("")
    val biaya = mutableStateListOf(BarisBiaya())
    var galat by mutableStateOf<String?>(null)
    private var sibuk = false

    init {
        if (!baru) viewModelScope.launch {
            toko.cariProduksi(id)?.let { p ->
                tanggal = p.tanggal; barangId = p.barangId ?: 0L; catatan = p.catatan; draft = p.draft
                isiKaliDanHasil(p)
                p.hasilBahanId?.let { b ->
                    setengahJadi = true
                    hasilBahanId = b
                    toko.cariBahan(b)?.let { d -> namaHasilBahan = d.bahan.nama; satuanHasilBahan = d.bahan.satuan }
                }
                val dipakai = toko.bahanProduksi(p.id)
                dipakai.forEach { b -> b.bahanId?.let { pakaiAsli[it] = (pakaiAsli[it] ?: 0.0) + b.jumlah } }
                isiBahan(dipakai, p.kali, pakaiHargaLama = true)
                isiBiaya(toko.biayaProduksi(p.id).map { it.nama to it.biaya }, kosongkan = true)
            }
        }
    }

    /** Yang tersimpan adalah total; form menampilkan takaran 1 komposisi. */
    private fun isiKaliDanHasil(p: ProduksiEntity) {
        kali = teksJumlah(p.kali)
        hasil = if (p.draft && p.hasil == 0.0) "" else teksJumlah(rapikan(p.hasil / p.kali))
    }

    private suspend fun isiBahan(list: List<ProduksiBahanEntity>, kali: Double, pakaiHargaLama: Boolean) {
        val baris = list.map { b ->
            val kini = b.bahanId?.let { toko.cariBahan(it) }
            val isian = isianDari(rapikan(b.jumlah / kali), kini?.bahan?.satuan ?: "", kini?.bahan?.isiGram ?: 0.0)
            BarisBahan(
                bahanId = b.bahanId,
                nama = kini?.bahan?.nama ?: b.nama,
                satuan = kini?.bahan?.satuan ?: "",
                hargaSatuan = if (pakaiHargaLama || kini == null) b.hargaSatuan else kini.bahan.hargaTerakhir,
                jumlah = if (b.jumlah == 0.0) "" else isian.teks,
                satuanIsi = isian.satuan,
                faktor = isian.faktor,
            )
        }
        bahan.clear()
        bahan.addAll(baris)
    }

    /** Simpan berat 1 satuan bahan (gram), supaya bahan per bungkus bisa ditakar gram. */
    fun aturIsiGram(baris: BarisBahan, gram: Double) {
        val id = baris.bahanId ?: return
        viewModelScope.launch { toko.aturIsiGram(id, gram) }
    }

    /** Sisa stok bahan yang bisa dipakai untuk produksi ini. */
    fun sisaStok(baris: BarisBahan): Double? {
        val id = baris.bahanId ?: return null
        val b = semuaBahan.value.firstOrNull { it.bahan.id == id } ?: return null
        return b.stok + (pakaiAsli[id] ?: 0.0)
    }

    fun tambahBahan(b: BahanDenganStok) {
        if (bahan.any { it.bahanId == b.bahan.id }) return
        bahan.add(BarisBahan(b.bahan.id, b.bahan.nama, b.bahan.satuan, b.bahan.hargaTerakhir))
    }

    fun hapusBahan(baris: BarisBahan) { bahan.remove(baris) }

    /** null jika isian "dibuat berapa kali" kosong atau 0. */
    fun jumlahKali(): Double? = parseJumlah(kali)?.takeIf { it > 0 }

    /** Total bahan [baris] yang keluar dari stok, dalam satuan bahan. */
    fun jumlahTotal(baris: BarisBahan): Double? = jumlahKali()?.let { baris.jumlahTotal(it) }

    /** Total hasil yang masuk ke stok. */
    fun hasilTotal(): Double? {
        val k = jumlahKali() ?: return null
        return parseJumlah(hasil)?.let { rapikan(it * k) }
    }

    fun totalBahan(): Long = (jumlahKali() ?: 0.0).let { k -> bahan.sumOf { it.biaya(k) } }

    private fun isiBiaya(list: List<Pair<String, Long>>, kosongkan: Boolean = false) {
        biaya.clear()
        list.forEach { biaya.add(BarisBiaya(it.first, it.second.toString())) }
        if (biaya.isEmpty() && !kosongkan) biaya.add(BarisBiaya())
    }

    /**
     * Pilih produk. Untuk produksi baru, bahan & jumlahnya disalin dari produksi terakhir
     * produk ini (seperti resep), dengan harga bahan terbaru.
     */
    fun pilihBarang(b: BarangDenganStok) {
        barangId = b.barang.id
        if (!baru) return
        viewModelScope.launch {
            val terakhir = toko.produksiTerakhir(b.barang.id) ?: return@launch
            isiKaliDanHasil(terakhir)
            isiBahan(toko.bahanProduksi(terakhir.id), terakhir.kali, pakaiHargaLama = false)
            isiBiaya(toko.biayaProduksi(terakhir.id).map { it.nama to it.biaya }, kosongkan = true)
        }
    }

    /** Pilih bahan setengah jadi yang pernah dibuat; bahan & jumlahnya disalin dari pembuatan terakhir. */
    fun pilihHasilBahan(b: BahanDenganStok) {
        hasilBahanId = b.bahan.id
        namaHasilBahan = b.bahan.nama
        satuanHasilBahan = b.bahan.satuan
        // Bahan tidak bisa dibuat dari dirinya sendiri.
        bahan.removeAll { it.bahanId == b.bahan.id }
        if (!baru) return
        viewModelScope.launch {
            val terakhir = toko.produksiTerakhirBahan(b.bahan.id) ?: return@launch
            isiKaliDanHasil(terakhir)
            isiBahan(toko.bahanProduksi(terakhir.id), terakhir.kali, pakaiHargaLama = false)
            isiBiaya(toko.biayaProduksi(terakhir.id).map { it.nama to it.biaya }, kosongkan = true)
        }
    }

    /** Nama bahan setengah jadi baru; disimpan ke daftar bahan saat produksi disimpan. */
    fun hasilBahanBaru(nama: String) {
        val ada = semuaBahan.value.firstOrNull { it.bahan.nama.trim().equals(nama.trim(), ignoreCase = true) }
        if (ada != null) { pilihHasilBahan(ada); return }
        hasilBahanId = null
        namaHasilBahan = nama.trim()
    }

    fun tambahBaris() { biaya.add(BarisBiaya()) }
    fun hapusBaris(baris: BarisBiaya) { biaya.remove(baris) }

    /** Biaya lain di luar bahan (tidak tercatat di Belanja). */
    fun totalBiaya(): Long = biaya.sumOf { parseHarga(it.biaya) ?: 0L }

    fun totalModal(): Long = totalBahan() + totalBiaya()

    fun modalPerSatuan(): Long? {
        val h = hasilTotal() ?: return null
        return if (h > 0) Math.round(totalModal() / h) else null
    }

    /**
     * [simpanDulu] = true: simpan sebagai belum selesai. Boleh belum lengkap (cukup pilih produk),
     * dan belum dihitung ke stok/bahan/modal sampai disimpan selesai.
     */
    fun simpan(selesai: () -> Unit, simpanDulu: Boolean = false) {
        // "Simpan dulu" boleh belum lengkap: isian kali yang kosong dianggap 1.
        val k = jumlahKali() ?: 1.0
        val h = parseJumlah(hasil)?.let { rapikan(it * k) }
        val rincian = biaya.filter { it.nama.isNotBlank() || (parseHarga(it.biaya) ?: 0) > 0 }
            .map { it.nama.trim().ifEmpty { "Biaya" } to (parseHarga(it.biaya) ?: 0L) }
        val bahanTidakValid = bahan.firstOrNull { (it.jumlahBahan() ?: 0.0) <= 0 }
        galat = when {
            setengahJadi && namaHasilBahan.isBlank() -> "Pilih atau tulis nama bahan setengah jadi dulu"
            !setengahJadi && barangId == 0L -> "Pilih produk yang dibuat dulu"
            simpanDulu -> null
            bahanTidakValid != null -> "Isi jumlah ${bahanTidakValid.nama} yang dipakai, atau ketuk \"Simpan dulu\""
            h == null || h <= 0 -> "Isi jumlah hasil produksi, atau ketuk \"Simpan dulu\""
            jumlahKali() == null -> "Isi dibuat berapa kali, minimal 1"
            else -> null
        }
        if (galat != null || sibuk) return
        sibuk = true
        val dipakai = bahan.map {
            ProduksiBahanEntity(
                produksiId = id, bahanId = it.bahanId, nama = it.nama,
                jumlah = it.jumlahTotal(k) ?: 0.0, hargaSatuan = it.hargaSatuan,
            )
        }
        viewModelScope.launch {
            toko.simpanProduksi(
                ProduksiEntity(
                    id, tanggal, barangId.takeIf { !setengahJadi }, h ?: 0.0, catatan.trim(),
                    draft = simpanDulu, hasilBahanId = hasilBahanId.takeIf { setengahJadi }, kali = k,
                ),
                dipakai, rincian,
                setengahJadi = if (setengahJadi) namaHasilBahan to satuanHasilBahan.trim() else null,
            )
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

/** Pilihan satuan isi untuk pembelian per ikat. */
val ISI_IKAT = listOf("piring", "bungkus", "biji")

class PengeluaranFormViewModel(savedState: SavedStateHandle, private val toko: TokoRepository) : ViewModel() {
    val id = savedState.idArg()
    val baru get() = id == 0L
    val semuaBarang = toko.semuaBarang().keState(this, emptyList())
    val semuaBahan = toko.semuaBahan().keState(this, emptyList())

    var tanggal by mutableStateOf(System.currentTimeMillis())
    var kategori by mutableStateOf(Kategori.BAHAN)
    var nama by mutableStateOf("")
    /** Satuan bahan (hanya diisi untuk bahan yang belum ada di daftar). */
    var satuan by mutableStateOf("kg")
    /** true jika bahan yang dipilih sudah ada di daftar. */
    var bahanLama by mutableStateOf(false)
        private set
    var barangId by mutableStateOf<Long?>(null)
        private set
    var jumlah by mutableStateOf("1")
    /** Harga per satuan (dipakai jika [pakaiTotal] = false). */
    var harga by mutableStateOf("")
    /** true = yang diketik harga total yang dibayar; harga per satuan dihitung otomatis. */
    var pakaiTotal by mutableStateOf(true)
    var hargaTotal by mutableStateOf("")
    /** Beli per kemasan (pak/dus/partai), stok tetap dalam satuan bahan (mis. bungkus). */
    var beliKemasan by mutableStateOf(false)
    var namaKemasan by mutableStateOf("pak")
    var isiKemasan by mutableStateOf("")
    val kemasanAktif: Boolean get() = beliKemasan && kategori == Kategori.BAHAN

    /** Pilih cara beli: null = biasa (per satuan), atau nama kemasan (dus, karung, ...). */
    fun pilihCaraBeli(kemasan: String?) {
        beliKemasan = kemasan != null
        if (kemasan == null) return
        namaKemasan = kemasan
        // Bahan baru: tebak satuan isinya.
        if (!bahanLama) satuan = when {
            kemasan == "karung" -> "kg"
            kemasan == "ikat" -> satuan.takeIf { it in ISI_IKAT } ?: ISI_IKAT.first()
            else -> "bungkus"
        }
    }

    /** true jika stok bahan lama memang dicatat per kemasan itu (mis. per ikat), jadi isinya tidak bisa dihitung. */
    val satuanSamaKemasan: Boolean
        get() = kemasanAktif && bahanLama && satuan.trim().equals(namaKemasan, ignoreCase = true)

    /** Jumlah dalam satuan bahan (mis. 5 pak × 10 = 50 bungkus). */
    fun jumlahSatuan(): Double? {
        val j = parseJumlah(jumlah) ?: return null
        if (!kemasanAktif) return j
        val isi = parseJumlah(isiKemasan) ?: return null
        return j * isi
    }
    /** Harga per satuan terakhir dari daftar, sebagai petunjuk. */
    var hargaSebelumnya by mutableStateOf<Long?>(null)
        private set
    var catatan by mutableStateOf("")
    var galat by mutableStateOf<String?>(null)
    private var sibuk = false

    init {
        if (!baru) viewModelScope.launch {
            toko.cariPengeluaran(id)?.let {
                tanggal = it.tanggal; kategori = it.kategori; nama = it.nama; barangId = it.barangId
                jumlah = teksJumlah(it.jumlah); harga = it.hargaSatuan.toString(); catatan = it.catatan
                hargaTotal = it.total.toString()
                bahanLama = it.bahanId != null
                it.bahanId?.let { b -> toko.cariBahan(b)?.let { d -> satuan = d.bahan.satuan } }
            }
        }
    }

    /** Pilih bahan dari daftar: harga terisi harga terbaru. */
    fun pilihBahan(b: BahanDenganStok) {
        nama = b.bahan.nama
        satuan = b.bahan.satuan
        bahanLama = true
        hargaSebelumnya = b.bahan.hargaTerakhir.takeIf { it > 0 }
        if (b.bahan.hargaTerakhir > 0) harga = b.bahan.hargaTerakhir.toString()
    }

    /** Bahan baru yang belum ada di daftar; disimpan ke daftar saat belanja disimpan. */
    fun bahanBaru(namaBaru: String) {
        nama = namaBaru.trim()
        bahanLama = false
        hargaSebelumnya = null
    }

    fun pilihBarang(b: BarangDenganStok) {
        barangId = b.barang.id
        nama = b.barang.nama
        hargaSebelumnya = b.barang.hargaModal.takeIf { it > 0 }
        if (b.barang.hargaModal > 0) harga = b.barang.hargaModal.toString()
    }

    /** Harga per satuan yang disimpan. */
    fun hargaPerSatuan(): Long? {
        if (!pakaiTotal) {
            val h = parseHarga(harga) ?: return null
            if (!kemasanAktif) return h
            val isi = parseJumlah(isiKemasan) ?: return null
            return if (isi > 0) Math.round(h / isi) else null
        }
        val t = parseHarga(hargaTotal) ?: return null
        val j = jumlahSatuan() ?: return null
        return if (j > 0) Math.round(t / j) else null
    }

    fun total(): Long {
        if (pakaiTotal) return parseHarga(hargaTotal) ?: 0
        // Harga per kemasan × jumlah kemasan, atau harga per satuan × jumlah.
        val j = parseJumlah(jumlah) ?: return 0
        return Math.round(j * (parseHarga(harga) ?: 0))
    }

    fun simpan(selesai: () -> Unit) {
        val j = jumlahSatuan()
        if (kemasanAktif && (parseJumlah(isiKemasan) ?: 0.0) <= 0) { galat = "Isi berapa $satuan per $namaKemasan"; return }
        if (satuanSamaKemasan) { galat = "Stok $nama dicatat per $namaKemasan. Pilih cara beli Biasa, atau pakai nama bahan baru"; return }
        val h = hargaPerSatuan()
        val dagangan = kategori == Kategori.DAGANGAN
        galat = when {
            dagangan && barangId == null -> "Pilih barang dagangan dulu"
            nama.isBlank() && kategori == Kategori.BAHAN -> "Pilih atau tulis nama bahan dulu"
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
                    catatan = catatan.trim(), totalBayar = total(),
                ),
                satuanBahanBaru = satuan.trim(),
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
    val rombong: StateFlow<List<RombongRingkas>> = toko.semuaRombong().keState(this, emptyList())
    private val hari = rentangHariIni()
    /** Total pendapatan & jumlah catatan hari ini (nota + setoran rombong). */
    val hariIni: StateFlow<Pair<Long, Int>> = combine(toko.semuaNota(), toko.semuaRombong()) { nota, rombong ->
        fun ini(t: Long) = t >= hari.dari && t < hari.sampai
        val n = nota.filter { ini(it.tanggal) }
        val r = rombong.filter { it.selesai && ini(it.tanggal) }
        (n.sumOf { it.total } + r.sumOf { it.setoran }) to (n.size + r.size)
    }.keState(this, 0L to 0)
}

/**
 * Jualan rombong: berangkat (barang dibawa) lalu pulang (sisa + setoran).
 * Terjual = dibawa - sisa; stok berkurang sebesar yang terjual (selama belum pulang: sebesar yang dibawa).
 */
class RombongFormViewModel(savedState: SavedStateHandle, private val toko: TokoRepository) : ViewModel() {
    val id = savedState.idArg()
    val baru get() = id == 0L

    /** Produk yang dijual. */
    val produk: StateFlow<List<BarangDenganStok>> =
        toko.semuaBarang().map { semua -> semua.filter { it.barang.dijual } }.keState(this, emptyList())

    var tanggal by mutableStateOf(System.currentTimeMillis())
    var rombong by mutableStateOf("Rombong 1")
    var setoran by mutableStateOf("")
    var catatan by mutableStateOf("")
    var selesai by mutableStateOf(false)
        private set
    var namaLain by mutableStateOf<List<String>>(emptyList())
        private set
    /** barangId -> teks jumlah dibawa / sisa. */
    val dibawa = mutableStateMapOf<Long, String>()
    val sisa = mutableStateMapOf<Long, String>()
    private val hargaLama = mutableMapOf<Long, Pair<Long, Long>>()
    private val terjualAsli = mutableMapOf<Long, Double>()
    var galat by mutableStateOf<String?>(null)
    private var sibuk = false

    init {
        viewModelScope.launch {
            namaLain = toko.namaRombong()
            if (baru) namaLain.firstOrNull()?.let { rombong = it }
            else {
                toko.cariRombong(id)?.let { r ->
                    tanggal = r.tanggal; rombong = r.rombong; catatan = r.catatan; selesai = r.selesai
                    setoran = r.setoran.takeIf { it > 0 }?.toString() ?: ""
                }
                toko.itemRombong(id).forEach {
                    dibawa[it.barangId] = teksJumlah(it.dibawa)
                    if (it.sisa > 0) sisa[it.barangId] = teksJumlah(it.sisa)
                    hargaLama[it.barangId] = it.hargaJual to it.hargaModal
                    terjualAsli[it.barangId] = (terjualAsli[it.barangId] ?: 0.0) + it.terjual
                }
            }
        }
    }

    fun hargaJual(b: BarangDenganStok) = hargaLama[b.barang.id]?.first ?: b.barang.hargaJual
    fun hargaModal(b: BarangDenganStok) = hargaLama[b.barang.id]?.second ?: b.barang.hargaModal

    /** Stok di rumah yang bisa dibawa (stok sekarang + yang sudah dihitung keluar di catatan ini). */
    fun stokTersedia(b: BarangDenganStok): Double = b.stok + (terjualAsli[b.barang.id] ?: 0.0)

    private fun jml(t: String?): Double = t?.let { parseJumlah(it) } ?: 0.0
    fun terjual(b: BarangDenganStok): Double = (jml(dibawa[b.barang.id]) - jml(sisa[b.barang.id])).coerceAtLeast(0.0)

    fun nilaiJual(produk: List<BarangDenganStok>): Long = produk.sumOf { Math.round(terjual(it) * hargaJual(it)) }
    fun modalTerjual(produk: List<BarangDenganStok>): Long = produk.sumOf { Math.round(terjual(it) * hargaModal(it)) }

    fun simpan(produk: List<BarangDenganStok>, pulang: Boolean, selesaiCb: () -> Unit) {
        val item = produk.mapNotNull { b ->
            val bawa = jml(dibawa[b.barang.id])
            if (bawa <= 0) return@mapNotNull null
            JualanRombongItemEntity(
                jualanId = id, barangId = b.barang.id, dibawa = bawa, sisa = jml(sisa[b.barang.id]),
                hargaJual = hargaJual(b), hargaModal = hargaModal(b),
            )
        }
        val setor = parseHarga(setoran) ?: 0
        val lebih = item.firstOrNull { it.sisa > it.dibawa }
        galat = when {
            rombong.isBlank() -> "Isi nama rombong/penjual"
            item.isEmpty() -> "Isi jumlah barang yang dibawa"
            lebih != null -> "Sisa ${produk.first { it.barang.id == lebih.barangId }.barang.nama} lebih banyak dari yang dibawa"
            pulang && setor <= 0 -> "Isi uang setoran dulu"
            else -> null
        }
        if (galat != null || sibuk) return
        sibuk = true
        viewModelScope.launch {
            toko.simpanRombong(
                JualanRombongEntity(id, tanggal, rombong.trim(), selesai = pulang || selesai, setoran = setor, catatan = catatan.trim()),
                item,
            )
            selesaiCb()
        }
    }

    fun hapus(selesaiCb: () -> Unit) {
        viewModelScope.launch { toko.hapusRombong(id); selesaiCb() }
    }
}

/** Catat total pendapatan (mis. sehari) tanpa rincian barang. */
class PendapatanTotalViewModel(savedState: SavedStateHandle, private val toko: TokoRepository) : ViewModel() {
    val id = savedState.idArg()
    val baru get() = id == 0L

    var tanggal by mutableStateOf(System.currentTimeMillis())
    var jumlah by mutableStateOf("")
    var catatan by mutableStateOf("")
    var galat by mutableStateOf<String?>(null)
    private var sibuk = false

    init {
        if (!baru) viewModelScope.launch {
            toko.cariNota(id)?.let { n ->
                tanggal = n.tanggal; catatan = n.catatan
                jumlah = n.totalManual.takeIf { it > 0 }?.toString() ?: ""
            }
        }
    }

    fun simpan(selesai: () -> Unit) {
        val j = parseHarga(jumlah)
        if (j == null || j <= 0) { galat = "Isi jumlah uang yang didapat"; return }
        if (sibuk) return
        sibuk = true
        viewModelScope.launch {
            toko.simpanNota(PenjualanEntity(id, tanggal, catatan.trim(), totalManual = j), emptyList())
            selesai()
        }
    }

    fun hapus(selesai: () -> Unit) {
        viewModelScope.launch { toko.hapusNota(id); selesai() }
    }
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
    private val toko: TokoRepository,
) : ViewModel() {
    /** true setelah backup berhasil dibuat di sesi ini. */
    var sudahBackup by mutableStateOf(false)
        private set

    fun hapusSemuaData() = jalankanBackup {
        toko.hapusSemuaData()
        sudahBackup = false
        "Semua data sudah dihapus. Aplikasi siap dipakai dari awal."
    }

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
        sudahBackup = true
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
