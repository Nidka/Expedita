package pe.expedita.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import pe.expedita.App
import pe.expedita.infrastructure.inicializarAlmacenAndroid

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        inicializarAlmacenAndroid(applicationContext)
        setContent { App() }
    }
}
