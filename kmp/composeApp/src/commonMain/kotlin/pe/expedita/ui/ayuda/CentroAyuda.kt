package pe.expedita.ui.ayuda

import pe.expedita.ui.componentes.BotonContorno
import pe.expedita.ui.componentes.BotonPrimario
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pe.expedita.domain.shared.quitarTildes
import pe.expedita.ui.LocalAnchoAmplio
import pe.expedita.ui.componentes.EncabezadoPagina
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import pe.expedita.ui.componentes.BotonTexto
import pe.expedita.ui.tema.tweenCorto
import pe.expedita.ui.componentes.Pagina
import pe.expedita.ui.componentes.Separador
import pe.expedita.ui.fase2b.CampoTexto
import pe.expedita.ui.primerospasos.BarraProgreso
import pe.expedita.ui.primerospasos.abrirRecorrido
import pe.expedita.ui.primerospasos.rememberGuia

private val PREGUNTAS = listOf(
    "¿Dónde están guardados los datos?" to
        "En una base de datos privada del estudio (Supabase), con acceso solo para las personas del equipo. Cada noche se guarda una copia de seguridad cifrada. Nadie de otro estudio puede ver nada.",
    "¿Expedita entra al SINOE o al CEJ con mi usuario?" to
        "No. No guarda contraseñas del Poder Judicial ni resuelve captchas. Lee los avisos que ya llegan a tu Gmail y compara la ficha del CEJ que tú consultas y pegas en Ronda CEJ para avisarte de lo nuevo.",
    "¿Qué pasa si me equivoco al registrar algo?" to
        "Toda acción se puede editar. Si la eliminas, la notificación que atendía vuelve a quedar pendiente. Los administradores ven el historial de cambios en Ajustes → Actividad.",
    "¿Funciona en el celular?" to
        "Sí, desde el navegador, sin instalar nada. En el celular las secciones principales están en la barra de abajo y el resto en «Más».",
    "¿Puedo trabajar al mismo tiempo que mis compañeros?" to
        "Sí. Lo que guarda cada persona aparece en las pantallas de los demás en segundos, sin recargar.",
    "¿Cómo busco algo rápido?" to
        "Pulsa Ctrl + K (o la lupa de arriba) y escribe código, número, cliente o el nombre de una sección.",
)

private fun normalizar(s: String) = quitarTildes(s).lowercase()

private fun textoDe(t: Tema): String =
    normalizar((listOf(t.titulo, t.resumen) + t.secciones.flatMap { s -> listOfNotNull(s.titulo, s.texto) + s.pasos + s.lista }).joinToString(" "))

@Composable
private fun TarjetaAyuda(modifier: Modifier, contenido: @Composable () -> Unit) {
    val x = pe.expedita.ui.tema.ExpeditaTema.colores
    Column(
        modifier.clip(MaterialTheme.shapes.large).background(x.hoja).border(1.dp, x.linea, MaterialTheme.shapes.large).animateContentSize(tweenCorto()),
    ) { contenido() }
}

/**
 * Centro de ayuda: guía de primeros pasos, recorrido, búsqueda y temas (CentroAyuda.tsx).
 *
 * @param temaInicial tema que se abre de entrada (el `#plazos` de `/ayuda#plazos`)
 * @param alNavegar recibe rutas de la web («/primeros-pasos», «/ajustes?pestana=sinoe»…)
 */
@Composable
fun PantallaCentroAyuda(alNavegar: (String) -> Unit, temaInicial: TemaId? = null) {
    val g = rememberGuia()
    var q by remember { mutableStateOf("") }
    var abierto by remember { mutableStateOf(temaInicial) }
    var faq by remember { mutableStateOf(false) }

    val buscando = q.isNotBlank()
    val filtrados = remember(q) {
        val b = normalizar(q.trim())
        if (b.isEmpty()) TEMAS else TEMAS.filter { textoDe(it).contains(b) }
    }
    val grupos = filtrados.map { it.grupo }.distinct()

    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        Pagina {
            Column(Modifier.padding(bottom = 32.dp)) {
                EncabezadoPagina("Ayuda", "Cómo funciona cada parte de Expedita, paso a paso.")

                val tarjetaGuia: @Composable (Modifier) -> Unit = { m ->
                    TarjetaAyuda(m) {
                        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column {
                                Text("Primeros pasos", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
                                val sig = g.siguiente
                                Text(
                                    if (g.completo || sig == null) "Completado. Puedes repasar cualquier paso."
                                    else "${g.hechos} de ${g.total} listos. Siguiente: ${TEXTO_PASO[sig.id.id]?.titulo?.lowercase() ?: ""}.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            BarraProgreso(g.hechos, g.total)
                            BotonPrimario(if (g.completo) "Ver la guía" else "Continuar la guía", { alNavegar("/primeros-pasos") })
                        }
                    }
                }
                val tarjetaRecorrido: @Composable (Modifier) -> Unit = { m ->
                    TarjetaAyuda(m) {
                        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Recorrido de 1 minuto", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
                                Text(
                                    "Dónde está cada cosa y qué hace, en cuatro pasos.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                BotonContorno("Ver el recorrido", ::abrirRecorrido)
                            }
                        }
                    }
                }
                if (LocalAnchoAmplio.current) {
                    Row(Modifier.padding(bottom = 32.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        tarjetaGuia(Modifier.weight(1f))
                        tarjetaRecorrido(Modifier.weight(1f))
                    }
                } else {
                    Column(Modifier.padding(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        tarjetaGuia(Modifier.fillMaxWidth())
                        tarjetaRecorrido(Modifier.fillMaxWidth())
                    }
                }

                CampoTexto(
                    q,
                    { q = it },
                    "Buscar en la ayuda",
                    Modifier.widthIn(max = 560.dp).padding(bottom = 24.dp),
                    marcador = "Busca: plazos, casilla, membrete, invitar…",
                )

                if (filtrados.isEmpty()) {
                    Text(
                        "No hay temas con «$q». Prueba con otra palabra.",
                        Modifier.padding(bottom = 32.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(32.dp)) {
                    for (grupo in grupos) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                grupo,
                                Modifier.padding(horizontal = 4.dp),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            for (t in filtrados.filter { it.grupo == grupo }) {
                                val esteAbierto = abierto == t.id || buscando
                                TarjetaAyuda(Modifier.fillMaxWidth()) {
                                    Row(
                                        Modifier.fillMaxWidth().clickable { abierto = if (abierto == t.id) null else t.id }.padding(horizontal = 20.dp, vertical = 16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    ) {
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(t.titulo, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium))
                                            Text(t.resumen, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Text(if (esteAbierto) "−" else "+", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    AnimatedVisibility(esteAbierto, enter = fadeIn(tweenCorto()) + expandVertically(tweenCorto()), exit = fadeOut(tweenCorto()) + shrinkVertically(tweenCorto())) {
                                        Column {
                                        Separador()
                                        Column(Modifier.padding(20.dp)) { ContenidoTema(t, alNavegar) }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (!buscando) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "Preguntas frecuentes",
                                    Modifier.weight(1f).padding(horizontal = 4.dp),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                BotonTexto(if (faq) "Ocultar" else "Ver las ${PREGUNTAS.size}", { faq = !faq })
                            }
                            AnimatedVisibility(faq, enter = fadeIn(tweenCorto()) + expandVertically(tweenCorto()), exit = fadeOut(tweenCorto()) + shrinkVertically(tweenCorto())) {
                            TarjetaAyuda(Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(horizontal = 20.dp)) {
                                    PREGUNTAS.forEachIndexed { i, (p, r) ->
                                        Column(Modifier.padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(p, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium))
                                            Text(r, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        if (i < PREGUNTAS.size - 1) Separador()
                                    }
                                }
                            }
                            }
                        }
                    }
                }
            }
        }
    }
}
