package pe.expedita.android

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import pe.expedita.App
import pe.expedita.infrastructure.inicializarAlmacenAndroid
import pe.expedita.ui.plataforma.inicializarPlataformaAndroid
import pe.expedita.ui.plataforma.liberarPlataformaAndroid
import pe.expedita.ui.plataforma.procesarIntentAndroid

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        inicializarAlmacenAndroid(applicationContext)
        inicializarPlataformaAndroid(this)
        setContent { App() }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        procesarIntentAndroid(intent)
    }

    override fun onDestroy() {
        liberarPlataformaAndroid(this)
        super.onDestroy()
    }
}
