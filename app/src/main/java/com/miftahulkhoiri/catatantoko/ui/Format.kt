package com.miftahulkhoiri.catatantoko.ui

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private val lokal: Locale = Locale.forLanguageTag("id-ID")
private val formatTgl = DateTimeFormatter.ofPattern("EEE, d MMM yyyy", lokal)
private val formatBulan = DateTimeFormatter.ofPattern("MMMM yyyy", lokal)
private val formatTglJam = DateTimeFormatter.ofPattern("EEE, d MMM yyyy · HH:mm", lokal)
private val formatJamSaja = DateTimeFormatter.ofPattern("HH:mm", lokal)

fun formatRupiah(n: Long): String {
    val angka = NumberFormat.getIntegerInstance(lokal).format(kotlin.math.abs(n))
    return if (n < 0) "-Rp $angka" else "Rp $angka"
}

fun formatJumlah(d: Double): String =
    DecimalFormat("#,##0.###", DecimalFormatSymbols(lokal)).format(d)

/** Angka ribuan untuk kolom isian harga, mis. 12000 -> "12.000". */
fun formatAngka(n: Long): String = NumberFormat.getIntegerInstance(lokal).format(n)

fun formatTanggal(epochMillis: Long): String =
    Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).format(formatTgl)

/** Tanggal lengkap dengan jam, mis. "Kam, 17 Des 2026 · 10:30". */
fun formatWaktu(epochMillis: Long): String =
    Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).format(formatTglJam)

fun formatJam(epochMillis: Long): String =
    Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).format(formatJamSaja)

fun jamMenit(epochMillis: Long): Pair<Int, Int> =
    Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).let { it.hour to it.minute }

/** Ganti jam & menit, tanggal tetap. */
fun gantiJam(asal: Long, jam: Int, menit: Int): Long {
    val zona = ZoneId.systemDefault()
    val t = Instant.ofEpochMilli(asal).atZone(zona)
    return t.withHour(jam).withMinute(menit).withSecond(0).withNano(0).toInstant().toEpochMilli()
}

fun namaBulanIni(): String = LocalDate.now().format(formatBulan)

/** "1,5" atau "1.5" -> 1.5 */
fun parseJumlah(teks: String): Double? = teks.trim().replace(',', '.').toDoubleOrNull()

fun parseHarga(teks: String): Long? = teks.filter { it.isDigit() }.toLongOrNull()

/** Teks isian untuk jumlah (tanpa ".0" di belakang). */
fun teksJumlah(d: Double): String =
    if (d % 1.0 == 0.0) d.toLong().toString() else d.toString().replace('.', ',')

// --- Konversi tanggal untuk DatePicker (DatePicker memakai UTC tengah malam) ---

fun keUtcTengahMalam(epochMillis: Long): Long =
    Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).toLocalDate()
        .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

/** Ganti tanggal, tetap pakai jam dari [asal]. */
fun gantiTanggal(asal: Long, utcTengahMalam: Long): Long {
    val zona = ZoneId.systemDefault()
    val tanggalBaru = Instant.ofEpochMilli(utcTengahMalam).atZone(ZoneOffset.UTC).toLocalDate()
    val jam: LocalTime = Instant.ofEpochMilli(asal).atZone(zona).toLocalTime()
    return LocalDateTime.of(tanggalBaru, jam).atZone(zona).toInstant().toEpochMilli()
}

/** Rentang [awal, akhir) dalam epoch millis. */
data class Rentang(val dari: Long, val sampai: Long)

enum class JenisPeriode { HARIAN, BULANAN, TAHUNAN }

/** Rentang periode; [geser] 0 = sekarang, -1 = sebelumnya, dst. */
fun rentang(jenis: JenisPeriode, geser: Int): Rentang {
    val zona = ZoneId.systemDefault()
    val hariIni = LocalDate.now(zona)
    val (awal, akhir) = when (jenis) {
        JenisPeriode.HARIAN -> hariIni.plusDays(geser.toLong()).let { it to it.plusDays(1) }
        JenisPeriode.BULANAN -> hariIni.withDayOfMonth(1).plusMonths(geser.toLong()).let { it to it.plusMonths(1) }
        JenisPeriode.TAHUNAN -> hariIni.withDayOfYear(1).plusYears(geser.toLong()).let { it to it.plusYears(1) }
    }
    return Rentang(awal.atStartOfDay(zona).toInstant().toEpochMilli(), akhir.atStartOfDay(zona).toInstant().toEpochMilli())
}

fun labelPeriode(jenis: JenisPeriode, geser: Int): String {
    val hariIni = LocalDate.now()
    return when (jenis) {
        JenisPeriode.HARIAN -> when (geser) {
            0 -> "Hari ini"
            -1 -> "Kemarin"
            else -> hariIni.plusDays(geser.toLong()).format(formatTgl)
        }
        JenisPeriode.BULANAN -> hariIni.plusMonths(geser.toLong()).format(formatBulan)
        JenisPeriode.TAHUNAN -> "Tahun ${hariIni.year + geser}"
    }
}

fun rentangHariIni(): Rentang {
    val zona = ZoneId.systemDefault()
    val hari = LocalDate.now(zona)
    return Rentang(
        hari.atStartOfDay(zona).toInstant().toEpochMilli(),
        hari.plusDays(1).atStartOfDay(zona).toInstant().toEpochMilli(),
    )
}

fun rentangBulanIni(): Rentang {
    val zona = ZoneId.systemDefault()
    val awal = LocalDate.now(zona).withDayOfMonth(1)
    return Rentang(
        awal.atStartOfDay(zona).toInstant().toEpochMilli(),
        awal.plusMonths(1).atStartOfDay(zona).toInstant().toEpochMilli(),
    )
}
