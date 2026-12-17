package com.miftahulkhoiri.catatantoko.data

import android.content.Context
import com.miftahulkhoiri.catatantoko.data.local.AppDatabase
import com.miftahulkhoiri.catatantoko.data.repository.BarangRepository
import com.miftahulkhoiri.catatantoko.data.repository.LocalBarangRepository
import com.miftahulkhoiri.catatantoko.data.repository.LocalTransaksiRepository
import com.miftahulkhoiri.catatantoko.data.repository.TransaksiRepository

/**
 * Tempat membuat semua dependensi data.
 * Nanti saat ada server, cukup ganti implementasi repository di sini
 * tanpa mengubah layar (UI).
 */
class AppContainer(context: Context) {
    private val database: AppDatabase by lazy { AppDatabase.getInstance(context) }

    val barangRepository: BarangRepository by lazy {
        LocalBarangRepository(database.barangDao())
    }

    val transaksiRepository: TransaksiRepository by lazy {
        LocalTransaksiRepository(database)
    }
}
