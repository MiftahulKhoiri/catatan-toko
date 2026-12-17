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

    private companion object {
        const val KUNCI_NAMA = "nama_toko"
        const val KUNCI_MINIMAL = "minimal_beli"
    }
}
