package pe.expedita.ui.ajustes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import pe.expedita.ui.componentes.BotonContorno
import pe.expedita.ui.componentes.BotonTexto
import pe.expedita.ui.componentes.ControlSegmentado
import pe.expedita.ui.componentes.EstadoPlazo
import pe.expedita.ui.componentes.FilaAjuste
import pe.expedita.ui.componentes.Mono
import pe.expedita.ui.componentes.Tarjeta
import pe.expedita.ui.componentes.TipoPlazo
import pe.expedita.ui.tema.ESCALAS_TEXTO
import pe.expedita.ui.tema.Espaciado
import pe.expedita.ui.tema.ExpeditaTema
import pe.expedita.ui.tema.LocalCambiarPreferencias
import pe.expedita.ui.tema.LocalPreferenciasAccesibilidad
import pe.expedita.ui.tema.PreferenciasAccesibilidad
import pe.expedita.ui.tema.ReducirMovimiento
import pe.expedita.ui.tema.TemaElegido
import pe.expedita.ui.tema.anilloFoco
import pe.expedita.ui.tema.textoEscalaEn

/**
 * Ajustes → Accesibilidad: tamaño del texto, tema, contraste, movimiento, espaciado, enlaces y objetivos grandes.
 * Cada cambio se aplica al instante y se guarda en el dispositivo; la vista previa de arriba lo refleja en vivo.
 */
@Composable
fun SeccionAccesibilidad() {
    val p = LocalPreferenciasAccesibilidad.current
    val cambiar = LocalCambiarPreferencias.current
    fun poner(n: PreferenciasAccesibilidad) = cambiar(n)
    val x = ExpeditaTema.colores

    Text(
        "Se guarda en este dispositivo y se aplica al instante.",
        style = MaterialTheme.typography.bodyMedium,
        color = x.grafito,
    )

    // Vista previa en vivo: una línea con estado, expediente en Mono y un enlace.
    Tarjeta {
        Text("Vista previa", style = MaterialTheme.typography.labelMedium, color = x.grafito)
        EstadoPlazo(TipoPlazo.HOY, "Vence hoy")
        Text("Contestar la demanda", style = MaterialTheme.typography.bodyLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Mono("00123-2024-0-1801-JR-CI-05", color = x.grafito)
            Text("· 5.º Juzgado Civil", style = MaterialTheme.typography.bodySmall, color = x.grafito, maxLines = 1)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            BotonContorno("Hecho", {})
            BotonTexto("Ver expediente", {})
        }
    }

    Column(Modifier.fillMaxWidth()) {
        FilaAjuste("Tamaño del texto", "Sin cortar textos: todo crece o se acorta con «…».") {
            ControlSegmentado(ESCALAS_TEXTO, p.textoEscala, ::textoEscalaEn, { poner(p.copy(textoEscala = it)) })
        }
        FilaAjuste("Tema", "Sistema sigue la configuración de tu dispositivo.") {
            ControlSegmentado(TemaElegido.entries, p.tema, { it.texto }, { poner(p.copy(tema = it)) })
        }
        FilaAjuste("Contraste alto", "Líneas y textos secundarios más marcados; bordes de control de 1.5 dp.") {
            Interruptor(p.contrasteAlto, "Contraste alto") { poner(p.copy(contrasteAlto = it)) }
        }
        FilaAjuste("Reducir movimiento", "Si es «Sí», solo hay fundidos breves, sin desplazamientos.") {
            ControlSegmentado(ReducirMovimiento.entries, p.reducirMovimiento, { it.texto }, { poner(p.copy(reducirMovimiento = it)) })
        }
        FilaAjuste("Espaciado", "Compacto reduce el alto de las filas un 25 %. Solo en pantallas anchas.") {
            ControlSegmentado(Espaciado.entries, p.espaciado, { it.texto }, { poner(p.copy(espaciado = it)) })
        }
        FilaAjuste("Subrayar enlaces", "Los enlaces y botones de texto siempre van subrayados.") {
            Interruptor(p.subrayarEnlaces, "Subrayar enlaces") { poner(p.copy(subrayarEnlaces = it)) }
        }
        FilaAjuste("Objetivos grandes", "Botones, campos y filas de 48 dp también en escritorio.") {
            Interruptor(p.objetivosGrandes, "Objetivos grandes") { poner(p.copy(objetivosGrandes = it)) }
        }
        FilaAjuste("Foco visible", "Un anillo azul de 2 dp rodea lo que enfocas con el teclado (Tab). Siempre activo.") {
            Text("Siempre activo", style = MaterialTheme.typography.labelMedium, color = x.grafito)
        }
    }

    BotonTexto("Restablecer valores", { poner(PreferenciasAccesibilidad()) }, Modifier.padding(top = 4.dp))
}

@Composable
private fun Interruptor(valor: Boolean, descripcion: String, alCambiar: (Boolean) -> Unit) {
    Switch(
        valor,
        alCambiar,
        Modifier.anilloFoco(androidx.compose.foundation.shape.CircleShape).semantics { contentDescription = descripcion },
    )
}
