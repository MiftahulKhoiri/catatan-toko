package com.miftahulkhoiri.catatantoko.data.repository

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Pengaturan sederhana toko, disimpan di SharedPreferences. */
class Pengaturan(context: Context) {
    private val prefs = context.getSharedPreferences("pengaturan", Context.MODE_PRIVATE)

    private val _namaToko = MutableStateFlow(prefs.getString(KUNCI_NAMA, "") ?: "")
    val namaToko: StateFlow<String> = _namaToko.asStateFlow()

    private val _minimalBeli = MutableStateFlow(prefs.getLong(KUNCI_MINIMAL, 0L))
    /** Minimal total pembelian per nota. 0 = tidak ada. */
    val minimalBeli: StateFlow<Long> = _minimalBeli.asStateFlow()

    fun simpan(nama: String, minimal: Long) {
        prefs.edit().putString(KUNCI_NAMA, nama).putLong(KUNCI_MINIMAL, minimal).apply()
        _namaToko.value = nama
        _minimalBeli.value = minimal
    }

    // ---- Kunci aplikasi (PIN disimpan sebagai hash, bukan teks asli) ----
    private val _pinAktif = MutableStateFlow(prefs.getString(KUNCI_PIN, null) != null)
    val pinAktif: StateFlow<Boolean> = _pinAktif.asStateFlow()

    private val _biometrik = MutableStateFlow(prefs.getBoolean(KUNCI_BIO, false))
    val biometrik: StateFlow<Boolean> = _biometrik.asStateFlow()

    /** null = matikan kunci. */
    fun aturPin(pin: String?) {
        if (pin == null) {
            prefs.edit().remove(KUNCI_PIN).remove(KUNCI_GARAM).putBoolean(KUNCI_BIO, false).apply()
            _pinAktif.value = false
            _biometrik.value = false
        } else {
            val garam = java.util.UUID.randomUUID().toString()
            prefs.edit().putString(KUNCI_GARAM, garam).putString(KUNCI_PIN, hash(garam, pin)).apply()
            _pinAktif.value = true
        }
    }

    fun cocokPin(pin: String): Boolean {
        val simpan = prefs.getString(KUNCI_PIN, null) ?: return true
        val garam = prefs.getString(KUNCI_GARAM, "") ?: ""
        return hash(garam, pin) == simpan
    }

    fun aturBiometrik(aktif: Boolean) {
        prefs.edit().putBoolean(KUNCI_BIO, aktif).apply()
        _biometrik.value = aktif
    }

    private fun hash(garam: String, pin: String): String =
        java.security.MessageDigest.getInstance("SHA-256")
            .digest("$garam:$pin".toByteArray())
            .joinToString("") { "%02x".format(it) }

    private companion object {
        const val KUNCI_NAMA = "nama_toko"
        const val KUNCI_MINIMAL = "minimal_beli"
        const val KUNCI_PIN = "pin_hash"
        const val KUNCI_GARAM = "pin_garam"
        const val KUNCI_BIO = "biometrik"
    }
}
