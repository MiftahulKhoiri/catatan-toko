package com.miftahulkhoiri.catatantoko

import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.fragment.app.FragmentActivity
import com.miftahulkhoiri.catatantoko.ui.CatatanTokoRoot
import com.miftahulkhoiri.catatantoko.ui.screens.LayarKunci
import com.miftahulkhoiri.catatantoko.ui.theme.CatatanTokoTheme

// FragmentActivity dibutuhkan untuk dialog sidik jari (BiometricPrompt).
class MainActivity : FragmentActivity() {
    private val container get() = (application as CatatanTokoApp).container

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val kunci = container.kunci
        val pengaturan = container.pengaturan
        setContent {
            CatatanTokoTheme {
                val terkunci by kunci.terkunci.collectAsState()
                val bio by pengaturan.biometrik.collectAsState()
                Box {
                    CatatanTokoRoot()
                    if (terkunci) {
                        // Tombol kembali saat terkunci: keluar ke layar utama HP.
                        BackHandler { moveTaskToBack(true) }
                        LayarKunci(
                            pakaiBiometrik = bio,
                            onCobaPin = kunci::coba,
                            onBiometrikBerhasil = kunci::bukaBiometrik,
                        )
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        container.kunci.masuk()
    }

    override fun onStop() {
        super.onStop()
        container.kunci.keluar()
    }
}
