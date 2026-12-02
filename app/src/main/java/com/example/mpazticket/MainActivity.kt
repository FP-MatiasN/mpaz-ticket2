package com.example.mpazticket

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.mpazticket.ui.navigation.AppNavigation
import com.example.mpazticket.ui.theme.MpazTicketTheme

// punto de entrada de la app: aqui se carga el tema y la navegacion
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MpazTicketTheme {
                AppNavigation()
            }
        }
    }
}
