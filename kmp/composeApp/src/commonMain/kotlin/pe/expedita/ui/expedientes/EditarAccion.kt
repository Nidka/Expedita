package pe.expedita.ui.expedientes

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import pe.expedita.application.casosuso.CambiosAccion
import pe.expedita.application.casosuso.Campo
import pe.expedita.application.casosuso.editarAccion
import pe.expedita.domain.Accion
import pe.expedita.domain.TIPOS_ACCION
import pe.expedita.ui.LocalAvisar
import pe.expedita.ui.LocalEstudio
import pe.expedita.ui.componentes.CampoFecha
import pe.expedita.ui.componentes.CasillaTexto
import pe.expedita.ui.componentes.DialogoForm
import pe.expedita.ui.componentes.Selector

/** Corrige una acción ya registrada (EditarAccion.tsx, RF-13). */
@Composable
fun EditarAccion(accion: Accion, alCerrar: () -> Unit) {
    val c = LocalEstudio.current.c
    val avisar = LocalAvisar.current
    val scope = rememberCoroutineScope()
    var fecha by remember { mutableStateOf<LocalDate?>(accion.fecha) }
    var tipo by remember { mutableStateOf(accion.tipo) }
    var descripcion by remember { mutableStateOf(accion.descripcion) }
    var responsable by remember { mutableStateOf(accion.responsable) }
    var cargo by remember { mutableStateOf(accion.cargo ?: "") }
    var proxima by remember { mutableStateOf(accion.proxima ?: "") }
    var proximaFecha by remember { mutableStateOf(accion.proximaFecha) }
    var cumplida by remember { mutableStateOf(accion.proximaCumplida) }
    var error by remember { mutableStateOf<String?>(null) }
    var guardando by remember { mutableStateOf(false) }

    fun guardar() {
        val f = fecha
        if (f == null) { error = "Elige la fecha de la acción."; return }
        guardando = true
        error = null
        scope.launch {
            try {
                editarAccion(
                    c,
                    accion.id,
                    CambiosAccion(
                        fecha = f,
                        tipo = tipo,
                        descripcion = descripcion,
                        responsable = responsable,
                        cargo = Campo(cargo),
                        proxima = Campo(proxima),
                        proximaFecha = Campo(proximaFecha),
                        proximaCumplida = cumplida,
                    ),
                )
                avisar("Acción corregida")
                alCerrar()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.message ?: "No se pudo guardar."
            } finally {
                guardando = false
            }
        }
    }

    DialogoForm(
        "Editar acción",
        alCerrar,
        "Los cambios quedan registrados en el historial de auditoría.",
        pie = {
            TextButton(alCerrar) { Text("Cancelar") }
            Button(::guardar, enabled = !guardando) { Text(if (guardando) "Guardando…" else "Guardar cambios") }
        },
    ) {
        CampoFecha(fecha, { fecha = it }, "Fecha", Modifier.fillMaxWidth())
        Selector("Tipo", tipo, TIPOS_ACCION, { it.texto }, Modifier.fillMaxWidth()) { tipo = it }
        OutlinedTextField(descripcion, { descripcion = it }, Modifier.fillMaxWidth(), label = { Text("Detalle") }, minLines = 3)
        OutlinedTextField(responsable, { responsable = it }, Modifier.fillMaxWidth(), label = { Text("Responsable") }, singleLine = true)
        OutlinedTextField(cargo, { cargo = it }, Modifier.fillMaxWidth(), label = { Text("N.° de cargo (opcional)") }, singleLine = true)
        OutlinedTextField(proxima, { proxima = it }, Modifier.fillMaxWidth(), label = { Text("Próxima acción (opcional)") }, singleLine = true)
        CampoFecha(proximaFecha, { proximaFecha = it }, "Fecha límite", Modifier.fillMaxWidth(), opcional = true)
        if (proxima.isNotBlank()) CasillaTexto(cumplida, { cumplida = it }, "La próxima acción ya se cumplió")
        error?.let { Text(it, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = MaterialTheme.colorScheme.error) }
    }
}
