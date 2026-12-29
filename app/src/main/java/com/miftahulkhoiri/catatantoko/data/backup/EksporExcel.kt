package com.miftahulkhoiri.catatantoko.data.backup

import android.content.Context
import android.net.Uri
import com.miftahulkhoiri.catatantoko.data.local.AppDatabase
import com.miftahulkhoiri.catatantoko.data.local.Kategori
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.OutputStream
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Ekspor semua catatan ke file Excel (.xlsx) yang bisa dibuka di Excel,
 * Google Sheets, atau WPS. Ditulis manual (tanpa library tambahan) supaya
 * APK tetap kecil.
 */
class EksporExcel(context: Context) {
    private val app = context.applicationContext
    private val db get() = AppDatabase.getInstance(app)

    private val zona = ZoneId.systemDefault()
    private val fTgl = DateTimeFormatter.ofPattern("yyyy-MM-dd")
    private val fJam = DateTimeFormatter.ofPattern("HH:mm")
    private val fBulan = DateTimeFormatter.ofPattern("yyyy-MM")
    private fun tgl(ms: Long) = Instant.ofEpochMilli(ms).atZone(zona).format(fTgl)
    private fun jam(ms: Long) = Instant.ofEpochMilli(ms).atZone(zona).format(fJam)
    private fun bulan(ms: Long) = Instant.ofEpochMilli(ms).atZone(zona).format(fBulan)

    private class Lembar(val nama: String, val judul: List<String>, val baris: List<List<Any?>>)

    suspend fun ekspor(tujuan: Uri) = withContext(Dispatchers.IO) {
        val barang = db.barangDao().semuaDenganStok().first()
        val namaBarang = barang.associate { it.barang.id to it.barang }
        val produksi = db.produksiDao().semuaList().filter { !it.draft }.sortedBy { it.tanggal }
        val biaya = db.produksiDao().semuaBiayaList().groupBy { it.produksiId }
        val pakaiBahan = db.produksiDao().semuaBahanList().groupBy { it.produksiId }
        val bahan = db.bahanDao().semuaDenganStok().first()
        val namaBahan = bahan.associate { it.bahan.id to it.bahan }
        val rombong = db.rombongDao().semuaList().sortedBy { it.tanggal }
        val rombongItem = db.rombongDao().semuaItemList().groupBy { it.jualanId }
        val pengeluaran = db.pengeluaranDao().semuaList().sortedBy { it.tanggal }
        val pemakaian = db.pemakaianDao().semuaList().sortedBy { it.tanggal }
        val nota = db.penjualanDao().semuaList().associateBy { it.id }
        val item = db.penjualanDao().semuaItemList().sortedBy { nota[it.penjualanId]?.tanggal ?: 0 }

        val lembarJual = Lembar(
            "Penjualan",
            listOf("Tanggal", "Jam", "No nota", "Produk", "Jumlah", "Satuan", "Harga", "Total", "Catatan"),
            (item.map {
                val n = nota[it.penjualanId]
                val b = namaBarang[it.barangId]
                (n?.tanggal ?: 0L) to listOf(
                    n?.let { x -> tgl(x.tanggal) }, n?.let { x -> jam(x.tanggal) }, it.penjualanId,
                    b?.nama, it.jumlah, b?.satuan, it.hargaSatuan, Math.round(it.jumlah * it.hargaSatuan), n?.catatan,
                )
            } + nota.values.filter { it.totalManual > 0 }.map { n ->
                n.tanggal to listOf<Any?>(tgl(n.tanggal), jam(n.tanggal), n.id, "Total pendapatan", null, null, null, n.totalManual, n.catatan)
            }).sortedBy { it.first }.map { it.second },
        )
        val lembarProduksi = Lembar(
            "Produksi",
            listOf(
                "Tanggal", "Jam", "Jenis hasil", "Produk", "Hasil", "Satuan", "Biaya bahan", "Biaya lain", "Total modal",
                "Modal per satuan", "Bahan dipakai", "Rincian biaya lain", "Catatan",
            ),
            produksi.map { p ->
                val rinci = biaya[p.id].orEmpty()
                val bhn = pakaiBahan[p.id].orEmpty()
                val lain = rinci.sumOf { it.biaya }
                val biayaBahan = bhn.sumOf { it.biaya }
                val total = lain + biayaBahan
                val b = p.barangId?.let { namaBarang[it] }
                val h = p.hasilBahanId?.let { namaBahan[it] }
                listOf(
                    tgl(p.tanggal), jam(p.tanggal), if (p.hasilBahanId != null) "Setengah jadi" else "Siap jual",
                    b?.nama ?: h?.nama, p.hasil, b?.satuan ?: h?.satuan, biayaBahan, lain, total,
                    if (p.hasil > 0) Math.round(total / p.hasil) else 0,
                    bhn.joinToString(", ") { "${it.nama} ${it.jumlah}" },
                    rinci.joinToString(", ") { "${it.nama} ${it.biaya}" }, p.catatan,
                )
            },
        )
        val lembarBelanja = Lembar(
            "Belanja & Biaya",
            listOf("Tanggal", "Jam", "Jenis", "Nama", "Jumlah", "Harga", "Total", "Catatan"),
            pengeluaran.map {
                listOf(tgl(it.tanggal), jam(it.tanggal), Kategori.label(it.kategori), it.nama, it.jumlah, it.hargaSatuan, it.total, it.catatan)
            },
        )
        val satuanBahan = bahan.associate { it.bahan.id to it.bahan.satuan }
        val lembarPakai = Lembar(
            "Pemakaian Bahan",
            listOf("Tanggal", "Jam", "Bahan", "Jumlah", "Satuan", "Harga per satuan", "Nilai", "Catatan"),
            pemakaian.map {
                listOf(
                    tgl(it.tanggal), jam(it.tanggal), it.nama, it.jumlah, it.bahanId?.let { b -> satuanBahan[b] },
                    it.hargaSatuan, it.nilai, it.catatan,
                )
            },
        )
        val lembarProduk = Lembar(
            "Produk & Stok",
            listOf("Nama", "Satuan", "Dijual", "Harga jual", "Modal per satuan", "Stok sekarang"),
            barang.map {
                listOf(
                    it.barang.nama, it.barang.satuan, if (it.barang.dijual) "Ya" else "Tidak",
                    it.barang.hargaJual, it.barang.hargaModal, if (it.barang.lacakStok) it.stok else "-",
                )
            },
        )

        val lembarRombong = Lembar(
            "Jualan Rombong",
            listOf("Tanggal", "Jam", "Rombong", "Produk", "Dibawa", "Sisa", "Terjual", "Satuan", "Harga jual", "Modal", "Status", "Setoran"),
            rombong.flatMap { r ->
                val isi = rombongItem[r.id].orEmpty()
                isi.mapIndexed { idx, it ->
                    val b = namaBarang[it.barangId]
                    listOf<Any?>(
                        tgl(r.tanggal), jam(r.tanggal), r.rombong, b?.nama, it.dibawa, it.sisa, it.terjual, b?.satuan,
                        it.hargaJual, it.hargaModal, if (r.selesai) "Selesai" else "Masih jualan",
                        if (idx == 0 && r.selesai) r.setoran else null,
                    )
                }
            },
        )
        val lembarBahan = Lembar(
            "Stok Bahan",
            listOf("Nama", "Satuan", "Harga terbaru", "Stok awal", "Dibeli", "Dibuat", "Dipakai", "Sisa"),
            bahan.map {
                listOf(it.bahan.nama, it.bahan.satuan, it.bahan.hargaTerakhir, it.bahan.stokAwal, it.dibeli, it.dibuat, it.dipakai, it.stok)
            },
        )

        // Ringkasan laba per bulan.
        val pendapatan = item.groupBy { bulan(nota[it.penjualanId]?.tanggal ?: 0) }
            .mapValues { (_, v) -> v.sumOf { Math.round(it.jumlah * it.hargaSatuan) } }
            .toMutableMap()
        rombong.filter { it.selesai }.forEach { r ->
            val m = bulan(r.tanggal)
            pendapatan[m] = (pendapatan[m] ?: 0L) + r.setoran
        }
        nota.values.filter { it.totalManual > 0 }.forEach { n ->
            val m = bulan(n.tanggal)
            pendapatan[m] = (pendapatan[m] ?: 0L) + n.totalManual
        }
        val modalProduksi = produksi.groupBy { bulan(it.tanggal) }
            .mapValues { (_, v) -> v.sumOf { p -> biaya[p.id].orEmpty().sumOf { it.biaya } } }
        val belanja = pengeluaran.groupBy { bulan(it.tanggal) }.mapValues { (_, v) -> v.sumOf { it.total } }
        val semuaBulan = (pendapatan.keys + modalProduksi.keys + belanja.keys).sorted()
        val lembarRingkas = Lembar(
            "Ringkasan bulanan",
            listOf("Bulan", "Pendapatan", "Biaya lain produksi", "Belanja & biaya", "Laba bersih"),
            semuaBulan.map { m ->
                val p = pendapatan[m] ?: 0
                val mp = modalProduksi[m] ?: 0
                val bl = belanja[m] ?: 0
                listOf(m, p, mp, bl, p - mp - bl)
            },
        )

        val keluar = app.contentResolver.openOutputStream(tujuan, "wt") ?: error("Tidak bisa menulis ke lokasi yang dipilih")
        keluar.use { tulisXlsx(it, listOf(lembarRingkas, lembarRombong, lembarJual, lembarProduksi, lembarBelanja, lembarPakai, lembarBahan, lembarProduk)) }
    }

    private fun tulisXlsx(out: OutputStream, lembar: List<Lembar>) {
        ZipOutputStream(out).use { zip ->
            fun file(nama: String, isi: String) {
                zip.putNextEntry(ZipEntry(nama))
                zip.write(isi.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            val xml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>"""
            file(
                "[Content_Types].xml",
                xml + """<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""" +
                    """<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""" +
                    """<Default Extension="xml" ContentType="application/xml"/>""" +
                    """<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>""" +
                    """<Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>""" +
                    lembar.indices.joinToString("") {
                        """<Override PartName="/xl/worksheets/sheet${it + 1}.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>"""
                    } + "</Types>",
            )
            file(
                "_rels/.rels",
                xml + """<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""" +
                    """<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>""" +
                    "</Relationships>",
            )
            file(
                "xl/workbook.xml",
                xml + """<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets>""" +
                    lembar.withIndex().joinToString("") { (i, l) ->
                        """<sheet name="${esc(l.nama)}" sheetId="${i + 1}" r:id="rId${i + 1}"/>"""
                    } + "</sheets></workbook>",
            )
            file(
                "xl/_rels/workbook.xml.rels",
                xml + """<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""" +
                    lembar.indices.joinToString("") {
                        """<Relationship Id="rId${it + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet${it + 1}.xml"/>"""
                    } +
                    """<Relationship Id="rId${lembar.size + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>""" +
                    "</Relationships>",
            )
            // Gaya: 0 = biasa, 1 = judul tebal, 2 = angka ribuan (#,##0), 3 = angka desimal
            file(
                "xl/styles.xml",
                xml + """<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""" +
                    """<fonts count="2"><font><sz val="11"/><name val="Calibri"/></font><font><b/><sz val="11"/><name val="Calibri"/></font></fonts>""" +
                    """<fills count="2"><fill><patternFill patternType="none"/></fill><fill><patternFill patternType="gray125"/></fill></fills>""" +
                    """<borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders>""" +
                    """<cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>""" +
                    """<cellXfs count="4"><xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>""" +
                    """<xf numFmtId="0" fontId="1" fillId="0" borderId="0" xfId="0" applyFont="1"/>""" +
                    """<xf numFmtId="3" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1"/>""" +
                    """<xf numFmtId="4" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1"/></cellXfs>""" +
                    "</styleSheet>",
            )
            lembar.forEachIndexed { i, l -> file("xl/worksheets/sheet${i + 1}.xml", lembarXml(l)) }
        }
    }

    private fun lembarXml(l: Lembar): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        append("""<sheetViews><sheetView workbookViewId="0"><pane ySplit="1" topLeftCell="A2" activePane="bottomLeft" state="frozen"/></sheetView></sheetViews>""")
        append("<cols>")
        l.judul.forEachIndexed { i, j ->
            val lebar = maxOf(10, j.length + 2, minOf(40, l.baris.maxOfOrNull { (it.getOrNull(i)?.toString()?.length ?: 0) + 2 } ?: 0))
            append("""<col min="${i + 1}" max="${i + 1}" width="$lebar" customWidth="1"/>""")
        }
        append("</cols><sheetData>")
        append("""<row r="1">""")
        l.judul.forEachIndexed { i, j -> append(sel(i, 1, j, gaya = 1)) }
        append("</row>")
        l.baris.forEachIndexed { r, baris ->
            append("""<row r="${r + 2}">""")
            baris.forEachIndexed { c, v -> append(sel(c, r + 2, v)) }
            append("</row>")
        }
        append("</sheetData></worksheet>")
    }

    private fun kolom(i: Int): String {
        var n = i + 1
        val sb = StringBuilder()
        while (n > 0) { val m = (n - 1) % 26; sb.insert(0, 'A' + m); n = (n - 1) / 26 }
        return sb.toString()
    }

    private fun sel(c: Int, r: Int, v: Any?, gaya: Int = 0): String {
        val ref = kolom(c) + r
        return when (v) {
            null -> ""
            is Long, is Int -> """<c r="$ref" s="2"><v>$v</v></c>"""
            is Double -> if (v % 1.0 == 0.0) """<c r="$ref" s="2"><v>${v.toLong()}</v></c>""" else """<c r="$ref" s="3"><v>$v</v></c>"""
            else -> """<c r="$ref" t="inlineStr"${if (gaya > 0) " s=\"$gaya\"" else ""}><is><t xml:space="preserve">${esc(v.toString())}</t></is></c>"""
        }
    }

    private fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
        .filter { it == '\t' || it == '\n' || it >= ' ' }
}
