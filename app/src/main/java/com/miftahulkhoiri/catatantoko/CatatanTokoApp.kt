package com.miftahulkhoiri.catatantoko

import android.app.Application
import com.miftahulkhoiri.catatantoko.data.AppContainer

class CatatanTokoApp : Application() {
    /** Wadah dependensi sederhana yang dipakai seluruh aplikasi. */
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
