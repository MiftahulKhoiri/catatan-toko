package com.miftahulkhoiri.catatantoko

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.miftahulkhoiri.catatantoko.ui.CatatanTokoRoot
import com.miftahulkhoiri.catatantoko.ui.theme.CatatanTokoTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CatatanTokoTheme {
                CatatanTokoRoot()
            }
        }
    }
}
