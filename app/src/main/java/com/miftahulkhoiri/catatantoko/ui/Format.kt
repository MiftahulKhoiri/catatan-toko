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

fun formatRupiah(n: Long): String {
    val angka = NumberFormat.getIntegerInstance(lokal).format(kotlin.math.abs(n))
    return if (n < 0) "-Rp $angka" else "Rp $angka"
}

fun formatJumlah(d: Double): String =
    DecimalFormat("#,##0.##", DecimalFormatSymbols(lokal)).format(d)

/** Angka ribuan untuk kolom isian harga, mis. 12000 -> "12.000". */
fun formatAngka(n: Long): String = NumberFormat.getIntegerInstance(lokal).format(n)

fun formatTanggal(epochMillis: Long): String =
    Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).format(formatTgl)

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
