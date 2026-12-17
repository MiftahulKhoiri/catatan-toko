package com.miftahulkhoiri.catatantoko.data.repository

import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Status kunci aplikasi. Terkunci saat aplikasi dibuka, dan saat kembali
 * setelah ditinggal lebih dari [JEDA_MS] (mis. pindah ke aplikasi lain).
 */
class Kunci(private val pengaturan: Pengaturan) {
    private val _terkunci = MutableStateFlow(pengaturan.pinAktif.value)
    val terkunci: StateFlow<Boolean> = _terkunci.asStateFlow()

    private var waktuKeluar: Long? = null

    fun keluar() {
        waktuKeluar = SystemClock.elapsedRealtime()
    }

    fun masuk() {
        val keluar = waktuKeluar ?: return
        if (pengaturan.pinAktif.value && SystemClock.elapsedRealtime() - keluar > JEDA_MS) _terkunci.value = true
    }

    fun coba(pin: String): Boolean = pengaturan.cocokPin(pin).also { if (it) _terkunci.value = false }

    fun bukaBiometrik() {
        _terkunci.value = false
    }

    private companion object {
        const val JEDA_MS = 30_000L
    }
}
