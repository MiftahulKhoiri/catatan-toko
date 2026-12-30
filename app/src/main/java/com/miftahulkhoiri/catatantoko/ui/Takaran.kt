package com.miftahulkhoiri.catatantoko.ui

private val KG = setOf("kg", "kilo", "kilogram")
private val GRAM = setOf("gram", "gr", "g")
private val LITER = setOf("liter", "l", "ltr")

/**
 * Satuan yang bisa dipakai untuk mengisi jumlah, beserta pengalinya ke [satuan] asli.
 * Contoh: bahan dalam kg bisa diisi gram (× 0,001).
 * Bahan per bungkus/karung/biji bisa ditakar gram jika [isiGram] (berat 1 satuan) sudah diisi.
 */
fun pilihanKonversi(satuan: String, isiGram: Double = 0.0): List<Pair<String, Double>> {
    val s = satuan.trim().lowercase()
    return when {
        s in KG -> listOf(satuan to 1.0, "gram" to 0.001, "ons" to 0.1)
        s in GRAM -> listOf(satuan to 1.0, "kg" to 1000.0, "ons" to 100.0)
        s == "ons" -> listOf(satuan to 1.0, "gram" to 0.01, "kg" to 10.0)
        s in LITER -> listOf(satuan to 1.0, "ml" to 0.001)
        s == "ml" -> listOf(satuan to 1.0, "liter" to 1000.0)
        isiGram > 0 -> listOf(satuan to 1.0, "gram" to 1 / isiGram, "kg" to 1000 / isiGram)
        else -> listOf(satuan to 1.0)
    }
}

/** true untuk satuan seperti bungkus/karung/biji: perlu tahu berat 1 satuan sebelum bisa ditakar gram. */
fun perluIsiGram(satuan: String): Boolean = pilihanKonversi(satuan).size == 1

/** Buang sisa hitungan pecahan komputer, mis. 0,30000000000000004 -> 0,3. */
fun rapikan(d: Double): Double = Math.round(d * 1e9) / 1e9

/** Isian jumlah yang enak dibaca. */
data class IsianJumlah(val teks: String, val satuan: String?, val faktor: Double)

/** Jumlah tersimpan -> isian. Jumlah kecil/pecahan ditampilkan dalam gram atau ml, mis. 0,25 kg -> 250 gram. */
fun isianDari(jumlah: Double, satuan: String, isiGram: Double = 0.0): IsianJumlah {
    val asli = IsianJumlah(teksJumlah(jumlah), null, 1.0)
    if (jumlah <= 0 || jumlah % 1.0 == 0.0) return asli
    if (!perluIsiGram(satuan) && jumlah >= 1) return asli
    val kecil = pilihanKonversi(satuan, isiGram).firstOrNull { (n, f) -> (n == "gram" || n == "ml") && f < 1 } ?: return asli
    val nilai = Math.round(jumlah / kecil.second * 1000) / 1000.0
    return IsianJumlah(teksJumlah(nilai), kecil.first, kecil.second)
}
