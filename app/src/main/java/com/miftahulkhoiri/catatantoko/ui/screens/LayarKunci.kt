package com.miftahulkhoiri.catatantoko.ui.screens

import android.content.Context
import android.content.ContextWrapper
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

fun Context.cariActivity(): FragmentActivity? = when (this) {
    is FragmentActivity -> this
    is ContextWrapper -> baseContext.cariActivity()
    else -> null
}

fun biometrikTersedia(context: Context): Boolean =
    BiometricManager.from(context).canAuthenticate(BIOMETRIC_WEAK) == BiometricManager.BIOMETRIC_SUCCESS

fun mintaBiometrik(context: Context, judul: String, onBerhasil: () -> Unit) {
    val activity = context.cariActivity() ?: return
    val prompt = BiometricPrompt(
        activity,
        ContextCompat.getMainExecutor(activity),
        object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = onBerhasil()
        },
    )
    prompt.authenticate(
        BiometricPrompt.PromptInfo.Builder()
            .setTitle(judul)
            .setNegativeButtonText("Pakai PIN")
            .setAllowedAuthenticators(BIOMETRIC_WEAK)
            .build(),
    )
}

/** Papan angka untuk memasukkan PIN. */
@Composable
fun PapanPin(
    judul: String,
    pesan: String?,
    onSelesai: (String) -> Unit,
    panjangMaks: Int = 6,
    tambahan: @Composable () -> Unit = {},
) {
    var pin by remember { mutableStateOf("") }
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(Icons.Outlined.Lock, contentDescription = null, Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(16.dp))
        Text(judul, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(16.dp))
        Text(
            if (pin.isEmpty()) "○ ○ ○ ○" else "● ".repeat(pin.length).trim(),
            fontSize = 28.sp,
            letterSpacing = 4.sp,
        )
        Spacer(Modifier.height(8.dp))
        Text(pesan ?: " ", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(16.dp))
        val baris = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("hapus", "0", "ok"))
        baris.forEach { r ->
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(vertical = 6.dp)) {
                r.forEach { k ->
                    when (k) {
                        "hapus" -> IconButton(onClick = { pin = pin.dropLast(1) }, modifier = Modifier.size(72.dp)) {
                            Icon(Icons.AutoMirrored.Outlined.Backspace, contentDescription = "Hapus")
                        }
                        "ok" -> TextButton(
                            onClick = { if (pin.length >= 4) { onSelesai(pin); pin = "" } },
                            enabled = pin.length >= 4,
                            modifier = Modifier.size(72.dp),
                        ) { Text("OK", fontSize = 18.sp) }
                        else -> FilledTonalButton(
                            onClick = { if (pin.length < panjangMaks) pin += k },
                            modifier = Modifier.size(72.dp),
                        ) { Text(k, fontSize = 24.sp) }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        tambahan()
    }
}

/** Layar kunci yang menutupi seluruh aplikasi. */
@Composable
fun LayarKunci(pakaiBiometrik: Boolean, onCobaPin: (String) -> Boolean, onBiometrikBerhasil: () -> Unit) {
    val context = LocalContext.current
    var pesan by remember { mutableStateOf<String?>(null) }
    val bisaBio = pakaiBiometrik && remember { biometrikTersedia(context) }

    LaunchedEffect(bisaBio) {
        if (bisaBio) mintaBiometrik(context, "Buka Catatan Toko", onBiometrikBerhasil)
    }

    Surface(Modifier.fillMaxSize()) {
        PapanPin(
            judul = "Masukkan PIN",
            pesan = pesan,
            onSelesai = { if (!onCobaPin(it)) pesan = "PIN salah" },
        ) {
            if (bisaBio) {
                TextButton(onClick = { mintaBiometrik(context, "Buka Catatan Toko", onBiometrikBerhasil) }) {
                    Icon(Icons.Outlined.Fingerprint, contentDescription = null)
                    Text("  Pakai sidik jari")
                }
            }
        }
    }
}
