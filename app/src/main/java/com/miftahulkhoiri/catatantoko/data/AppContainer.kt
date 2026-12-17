package com.miftahulkhoiri.catatantoko.data

import android.content.Context
import com.miftahulkhoiri.catatantoko.data.backup.Cadangan
import com.miftahulkhoiri.catatantoko.data.backup.EksporExcel
import com.miftahulkhoiri.catatantoko.data.local.AppDatabase
import com.miftahulkhoiri.catatantoko.data.update.Pembaru
import com.miftahulkhoiri.catatantoko.data.repository.Kunci
import com.miftahulkhoiri.catatantoko.data.repository.Pengaturan
import com.miftahulkhoiri.catatantoko.data.repository.TokoRepository

/** Tempat membuat semua dependensi data. */
class AppContainer(context: Context) {
    private val database: AppDatabase by lazy { AppDatabase.getInstance(context) }

    val toko: TokoRepository by lazy { TokoRepository(database) }
    val pengaturan: Pengaturan by lazy { Pengaturan(context) }
    val kunci: Kunci by lazy { Kunci(pengaturan) }
    val pembaru: Pembaru by lazy { Pembaru(context) }
    val cadangan: Cadangan by lazy { Cadangan(context, pengaturan) }
    val eksporExcel: EksporExcel by lazy { EksporExcel(context) }
}
