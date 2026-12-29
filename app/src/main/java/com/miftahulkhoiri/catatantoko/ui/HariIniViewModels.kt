package com.miftahulkhoiri.catatantoko.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.miftahulkhoiri.catatantoko.data.local.BahanDenganStok
import com.miftahulkhoiri.catatantoko.data.local.BahanDibuat
import com.miftahulkhoiri.catatantoko.data.local.BahanEntity
import com.miftahulkhoiri.catatantoko.data.local.BahanTerpakai
import com.miftahulkhoiri.catatantoko.data.local.BarangDenganStok
import com.miftahulkhoiri.catatantoko.data.local.BiayaBertanggal
import com.miftahulkhoiri.catatantoko.data.local.Kategori
import com.miftahulkhoiri.catatantoko.data.local.NotaRingkas
import com.miftahulkhoiri.catatantoko.data.local.PemakaianEntity
import com.miftahulkhoiri.catatantoko.data.local.PengeluaranEntity
import com.miftahulkhoiri.catatantoko.data.local.RombongRingkas
import com.miftahulkhoiri.catatantoko.data.repository.Pengaturan
import com.miftahulkhoiri.catatantoko.data.repository.TokoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

// ================= Pakai bahan =================

/** Catat pemakaian bahan harian: pilih bahan + jumlah, stok bahan langsung berkurang. */
class PemakaianFormViewModel(savedState: SavedStateHandle, private val toko: TokoRepository) : ViewModel() {
    val id = savedState.get<Long>("id") ?: 0L
    val baru get() = id == 0L
    val semuaBahan = toko.semuaBahan().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    var tanggal by mutableStateOf(System.currentTimeMillis())
    var bahanId by mutableStateOf<Long?>(null)
        private set
    var nama by mutableStateOf("")
        private set
    var satuan by mutableStateOf("")
        private set
    var hargaSatuan by mutableStateOf(0L)
        private set
    var jumlah by mutableStateOf("")
    /** Satuan saat mengisi (mis. gram) dan pengalinya ke satuan bahan. */
    var satuanIsi by mutableStateOf<String?>(null)
    var faktor by mutableStateOf(1.0)
    var catatan by mutableStateOf("")
    var galat by mutableStateOf<String?>(null)
    /** Jumlah lama saat mengubah catatan (supaya sisa stok tidak terhitung dua kali). */
    private var jumlahLama = 0.0
    private var sibuk = false

    init {
        if (!baru) viewModelScope.launch {
            toko.cariPemakaian(id)?.let { p ->
                tanggal = p.tanggal; bahanId = p.bahanId; nama = p.nama
                hargaSatuan = p.hargaSatuan; catatan = p.catatan
                jumlahLama = p.jumlah
                val b = p.bahanId?.let { toko.cariBahan(it) }?.bahan
                satuan = b?.satuan ?: ""
                val isian = isianDari(p.jumlah, satuan, b?.isiGram ?: 0.0)
                jumlah = isian.teks; satuanIsi = isian.satuan; faktor = isian.faktor
            }
        }
    }

    fun pilihBahan(b: BahanDenganStok) {
        if (b.bahan.id != bahanId) jumlahLama = 0.0
        bahanId = b.bahan.id; nama = b.bahan.nama; satuan = b.bahan.satuan
        hargaSatuan = b.bahan.hargaTerakhir
        satuanIsi = null; faktor = 1.0
    }

    /** Simpan berat 1 satuan bahan (gram), supaya bahan per bungkus bisa ditakar gram. */
    fun aturIsiGram(gram: Double) {
        val b = bahanId ?: return
        viewModelScope.launch { toko.aturIsiGram(b, gram) }
    }

    /** Jumlah dalam satuan bahan. */
    fun jumlahBahan(): Double? = parseJumlah(jumlah)?.let { it * faktor }
    fun nilai(): Long = Math.round((jumlahBahan() ?: 0.0) * hargaSatuan)

    /** Sisa stok sebelum pemakaian ini. */
    fun sisaSebelum(semua: List<BahanDenganStok>): Double? =
        semua.firstOrNull { it.bahan.id == bahanId }?.let { it.stok + jumlahLama }

    fun simpan(selesai: () -> Unit) {
        val j = jumlahBahan()
        galat = when {
            nama.isBlank() -> "Pilih bahan dulu"
            j == null || j <= 0 -> "Isi jumlah yang dipakai"
            else -> null
        }
        if (galat != null || sibuk) return
        sibuk = true
        viewModelScope.launch {
            toko.simpanPemakaian(
                PemakaianEntity(
                    id = id, tanggal = tanggal, bahanId = bahanId, nama = nama,
                    jumlah = j!!, hargaSatuan = hargaSatuan, catatan = catatan.trim(),
                ),
            )
            selesai()
        }
    }

    fun hapus(selesai: () -> Unit) {
        viewModelScope.launch { toko.hapusPemakaian(id); selesai() }
    }
}

// ================= Hari Ini (dashboard) =================

/** Ringkasan uang satu hari. */
data class RingkasHari(
    val tanggal: LocalDate,
    val pendapatan: Long = 0,
    /** Semua belanja & biaya yang dibayar hari itu. */
    val belanja: Long = 0,
    /** Nilai bahan yang dipakai (Pakai + Produksi). */
    val terpakai: Long = 0,
    /** Biaya selain bahan: operasional, dagangan, biaya lain produksi. */
    val biayaLain: Long = 0,
) {
    val untung: Long get() = pendapatan - terpakai - biayaLain
    /** Uang masuk - uang keluar hari itu. */
    val kas: Long get() = pendapatan - belanja
    val kosong: Boolean get() = pendapatan == 0L && belanja == 0L && terpakai == 0L && biayaLain == 0L
}

enum class JenisCatatan { BELANJA, PAKAI, PENDAPATAN, JUAL, ROMBONG }

/** Satu baris catatan di layar Hari Ini. */
data class CatatanHari(
    val jenis: JenisCatatan,
    val id: Long,
    val waktu: Long,
    val judul: String,
    val keterangan: String,
    /** Positif = uang masuk, negatif = uang keluar, 0 = tidak ada uang (pakai bahan). */
    val nilai: Long,
)

/** Sisa satu bahan pada akhir suatu hari. */
data class StokBahanHari(
    val bahan: BahanEntity,
    val sisa: Double,
    /** Masuk stok hari itu: dibeli + dibuat sendiri (setengah jadi). */
    val masuk: Double,
    val dipakai: Double,
)

data class HariIniState(
    val siap: Boolean = false,
    /** Uang kas = semua pendapatan - semua belanja & biaya. */
    val kas: Long = 0,
    val hariIni: RingkasHari = RingkasHari(LocalDate.now()),
    val catatan: List<CatatanHari> = emptyList(),
    val bahan: List<BahanDenganStok> = emptyList(),
    val barang: List<BarangDenganStok> = emptyList(),
    /** Ringkasan per hari, terbaru di atas (hanya hari yang ada catatannya). */
    val perHari: List<RingkasHari> = emptyList(),
)

private data class DataMentah(
    val nota: List<NotaRingkas>,
    val rombong: List<RombongRingkas>,
    val belanja: List<PengeluaranEntity>,
    val pakai: List<PemakaianEntity>,
    val produksiBahan: List<BahanTerpakai>,
    val produksiBiaya: List<BiayaBertanggal>,
    val bahan: List<BahanDenganStok>,
    val barang: List<BarangDenganStok>,
    val bahanDibuat: List<BahanDibuat>,
)

class HariIniViewModel(toko: TokoRepository, pengaturan: Pengaturan) : ViewModel() {
    val namaToko: StateFlow<String> = pengaturan.namaToko
    private val zona = ZoneId.systemDefault()
    private fun hari(ms: Long): LocalDate = Instant.ofEpochMilli(ms).atZone(zona).toLocalDate()
    private fun akhirHari(d: LocalDate): Long = d.plusDays(1).atStartOfDay(zona).toInstant().toEpochMilli()

    private val mentah = combine(
        toko.bahanDibuatProduksi(),
        combine(toko.semuaNota(), toko.semuaRombong(), toko.semuaPengeluaran(), toko.semuaPemakaian()) { n, r, b, p ->
            listOf(n, r, b, p)
        },
        combine(toko.bahanTerpakaiProduksi(), toko.biayaProduksiBertanggal(), toko.semuaBahan(), toko.semuaBarang()) { pb, bi, bh, br ->
            listOf(pb, bi, bh, br)
        },
    ) { dibuat, a, b ->
        @Suppress("UNCHECKED_CAST")
        DataMentah(
            a[0] as List<NotaRingkas>, a[1] as List<RombongRingkas>, a[2] as List<PengeluaranEntity>, a[3] as List<PemakaianEntity>,
            b[0] as List<BahanTerpakai>, b[1] as List<BiayaBertanggal>, b[2] as List<BahanDenganStok>, b[3] as List<BarangDenganStok>,
            dibuat,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val state: StateFlow<HariIniState> = mentah.map { d -> if (d == null) HariIniState() else hitung(d) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HariIniState())

    /** Tanggal yang dilihat di tabel stok harian. */
    val tanggalStok = MutableStateFlow(LocalDate.now())

    val stokHarian: StateFlow<List<StokBahanHari>> = combine(mentah, tanggalStok) { d, tgl ->
        if (d == null) emptyList() else stokPada(d, tgl)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private fun hitung(d: DataMentah): HariIniState {
        val ringkas = mutableMapOf<LocalDate, RingkasHari>()
        fun ubah(ms: Long, f: (RingkasHari) -> RingkasHari) {
            val t = hari(ms)
            ringkas[t] = f(ringkas[t] ?: RingkasHari(t))
        }
        d.nota.forEach { n -> ubah(n.tanggal) { it.copy(pendapatan = it.pendapatan + n.total) } }
        d.rombong.filter { it.selesai }.forEach { r -> ubah(r.tanggal) { it.copy(pendapatan = it.pendapatan + r.setoran) } }
        d.belanja.forEach { b ->
            ubah(b.tanggal) {
                it.copy(
                    belanja = it.belanja + b.total,
                    biayaLain = it.biayaLain + if (b.kategori == Kategori.BAHAN) 0 else b.total,
                )
            }
        }
        // Produksi bahan setengah jadi belum dihitung terpakai: modalnya (bahan + biaya lain) terbawa di harga
        // bahan setengah jadi itu, lalu dihitung saat bahan tersebut dipakai. Uang keluarnya tetap dicatat.
        d.produksiBiaya.forEach { b ->
            ubah(b.tanggal) {
                it.copy(belanja = it.belanja + b.biaya, biayaLain = it.biayaLain + if (b.untukSetengahJadi) 0 else b.biaya)
            }
        }
        d.pakai.forEach { p -> ubah(p.tanggal) { it.copy(terpakai = it.terpakai + p.nilai) } }
        d.produksiBahan.filter { !it.untukSetengahJadi }.forEach { p -> ubah(p.tanggal) { it.copy(terpakai = it.terpakai + p.nilai) } }

        val perHari = ringkas.values.filter { !it.kosong }.sortedByDescending { it.tanggal }
        val hariIni = LocalDate.now(zona)
        val satuan = d.bahan.associate { it.bahan.id to it.bahan.satuan }

        val catatan = buildList {
            d.belanja.filter { hari(it.tanggal) == hariIni }.forEach { b ->
                val sat = b.bahanId?.let { satuan[it] }
                add(
                    CatatanHari(
                        JenisCatatan.BELANJA, b.id, b.tanggal, "Belanja ${b.nama}",
                        if (sat != null) "${formatJumlah(b.jumlah)} $sat · ${formatRupiah(b.hargaSatuan)}/$sat" else Kategori.label(b.kategori),
                        -b.total,
                    ),
                )
            }
            d.pakai.filter { hari(it.tanggal) == hariIni }.forEach { p ->
                val sat = p.bahanId?.let { satuan[it] } ?: ""
                add(
                    CatatanHari(
                        JenisCatatan.PAKAI, p.id, p.tanggal, "Pakai ${p.nama}",
                        "${formatJumlah(p.jumlah)} $sat · senilai ${formatRupiah(p.nilai)}".trim(), 0,
                    ),
                )
            }
            d.nota.filter { hari(it.tanggal) == hariIni }.forEach { n ->
                add(
                    CatatanHari(
                        if (n.hanyaTotal) JenisCatatan.PENDAPATAN else JenisCatatan.JUAL, n.id, n.tanggal,
                        "Pendapatan", if (n.hanyaTotal) n.catatan.ifBlank { "Total pendapatan" } else n.rincian, n.total,
                    ),
                )
            }
            d.rombong.filter { it.selesai && hari(it.tanggal) == hariIni }.forEach { r ->
                add(CatatanHari(JenisCatatan.ROMBONG, r.id, r.tanggal, "Setoran ${r.rombong}", r.rincian, r.setoran))
            }
        }.sortedByDescending { it.waktu }

        val semuaPendapatan = d.nota.sumOf { it.total } + d.rombong.filter { it.selesai }.sumOf { it.setoran }
        val semuaKeluar = d.belanja.sumOf { it.total } + d.produksiBiaya.sumOf { it.biaya }

        return HariIniState(
            siap = true,
            kas = semuaPendapatan - semuaKeluar,
            hariIni = ringkas[hariIni] ?: RingkasHari(hariIni),
            catatan = catatan,
            bahan = d.bahan,
            barang = d.barang.filter { it.barang.lacakStok && it.barang.dijual },
            perHari = perHari,
        )
    }

    private fun stokPada(d: DataMentah, tgl: LocalDate): List<StokBahanHari> {
        val batas = akhirHari(tgl)
        val awal = tgl.atStartOfDay(zona).toInstant().toEpochMilli()
        return d.bahan.map { b ->
            val id = b.bahan.id
            val masuk = d.belanja.filter { it.bahanId == id && it.tanggal < batas }.map { it.tanggal to it.jumlah } +
                d.bahanDibuat.filter { it.bahanId == id && it.tanggal < batas }.map { it.tanggal to it.jumlah }
            val pakai = d.pakai.filter { it.bahanId == id && it.tanggal < batas }.map { it.tanggal to it.jumlah } +
                d.produksiBahan.filter { it.bahanId == id && it.tanggal < batas }.map { it.tanggal to it.jumlah }
            StokBahanHari(
                bahan = b.bahan,
                sisa = b.bahan.stokAwal + masuk.sumOf { it.second } - pakai.sumOf { it.second },
                masuk = masuk.filter { it.first >= awal }.sumOf { it.second },
                dipakai = pakai.filter { it.first >= awal }.sumOf { it.second },
            )
        }
    }

    fun geserTanggalStok(hari: Long) {
        val baru = tanggalStok.value.plusDays(hari)
        if (!baru.isAfter(LocalDate.now())) tanggalStok.value = baru
    }
}
