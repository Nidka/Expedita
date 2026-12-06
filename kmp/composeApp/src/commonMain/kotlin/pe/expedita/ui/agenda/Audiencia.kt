package pe.expedita.ui.agenda

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import pe.expedita.application.Cambios
import pe.expedita.domain.Audiencia
import pe.expedita.domain.EstadoAudiencia
import pe.expedita.domain.ModalidadAudiencia
import pe.expedita.domain.TIPOS_AUDIENCIA
import pe.expedita.domain.TipoAudiencia
import pe.expedita.ui.LocalAvisar
import pe.expedita.ui.LocalEstudio
import pe.expedita.ui.componentes.CampoFecha
import pe.expedita.ui.componentes.CampoHora
import pe.expedita.ui.componentes.DialogoForm
import pe.expedita.ui.componentes.SelectorExpediente
import pe.expedita.ui.componentes.Selector
import pe.expedita.ui.componentes.horaValida

/**
 * Programar o editar una audiencia (DialogoAudiencia de Agenda.tsx).
 * Con [existente] edita; si no, crea una nueva para [expedienteId] (si se conoce).
 */
@Composable
fun DialogoAudiencia(alCerrar: () -> Unit, expedienteId: String? = null, existente: Audiencia? = null) {
    val estudio = LocalEstudio.current
    val d by estudio.datos.collectAsState()
    val avisar = LocalAvisar.current
    val scope = rememberCoroutineScope()
    var exp by remember { mutableStateOf(existente?.expedienteId ?: expedienteId) }
    var tipo by remember { mutableStateOf(existente?.tipo ?: TipoAudiencia.CONCILIACION) }
    var modalidad by remember { mutableStateOf(existente?.modalidad ?: ModalidadAudiencia.VIRTUAL) }
    var fecha by remember { mutableStateOf<LocalDate?>(existente?.fecha ?: d.hoy) }
    var hora by remember { mutableStateOf(existente?.hora ?: "") }
    var lugar by remember { mutableStateOf(existente?.lugar ?: "") }
    var responsable by remember { mutableStateOf(existente?.responsable ?: d.sesion.miembro.nombre) }
    var resolucion by remember { mutableStateOf(existente?.resolucion ?: "") }
    var estado by remember { mutableStateOf(existente?.estado ?: EstadoAudiencia.PROGRAMADA) }
    var notas by remember { mutableStateOf(existente?.notas ?: "") }
    var guardando by remember { mutableStateOf(false) }
    var errorExp by remember { mutableStateOf<String?>(null) }
    val errorHora = if (hora.isNotEmpty() && !horaValida(hora)) "Usa el formato HH:MM, por ejemplo 09:30." else null

    fun guardar() {
        val e = exp
        if (e == null) { errorExp = "Elige un expediente."; return }
        val f = fecha ?: return avisar("Elige la fecha de la audiencia.")
        if (errorHora != null) return
        guardando = true
        scope.launch {
            try {
                fun String.o(): String? = trim().ifEmpty { null }
                if (existente != null) {
                    estudio.c.audiencias.actualizar(
                        existente.id,
                        Cambios<Audiencia>()
                            .fijar("expediente_id", e)
                            .fijar("tipo", tipo.texto)
                            .fijar("fecha", f)
                            .fijar("hora", hora.o())
                            .fijar("modalidad", modalidad.valor)
                            .fijar("estado", estado.valor)
                            .fijar("lugar", lugar.o())
                            .fijar("responsable", responsable.o())
                            .fijar("resolucion", resolucion.o())
                            .fijar("notas", notas.o()),
                    )
                } else {
                    estudio.c.audiencias.crear(
                        Audiencia(
                            expedienteId = e, tipo = tipo, fecha = f, hora = hora.o(), modalidad = modalidad, estado = estado,
                            lugar = lugar.o(), responsable = responsable.o(), resolucion = resolucion.o(), notas = notas.o(),
                        ),
                    )
                }
                avisar(if (existente != null) "Audiencia actualizada" else "Audiencia programada")
                alCerrar()
            } catch (ex: CancellationException) {
                throw ex
            } catch (ex: Exception) {
                avisar(ex.message ?: "No se pudo guardar.")
            } finally {
                guardando = false
            }
        }
    }

    DialogoForm(
        if (existente != null) "Editar audiencia" else "Programar audiencia",
        alCerrar,
        "Aparecerá en el calendario y en «Qué toca hoy» desde 7 días antes.",
        pie = {
            TextButton(alCerrar) { Text("Cancelar") }
            Button(::guardar, enabled = !guardando) { Text(if (guardando) "Guardando…" else "Guardar") }
        },
    ) {
        SelectorExpediente(exp, { exp = it; errorExp = null }, Modifier.fillMaxWidth(), error = errorExp)
        Selector("Tipo", tipo, TIPOS_AUDIENCIA, { it.texto }, Modifier.fillMaxWidth()) { tipo = it }
        Selector(
            "Modalidad", modalidad, ModalidadAudiencia.entries,
            { it.valor.replaceFirstChar { c -> c.uppercase() } }, Modifier.fillMaxWidth(),
        ) { modalidad = it }
        CampoFecha(fecha, { fecha = it }, "Fecha", Modifier.fillMaxWidth())
        CampoHora(hora, { hora = it }, Modifier.fillMaxWidth(), error = errorHora)
        OutlinedTextField(lugar, { lugar = it }, Modifier.fillMaxWidth(), label = { Text("Sala o enlace (opcional)") }, singleLine = true)
        OutlinedTextField(responsable, { responsable = it }, Modifier.fillMaxWidth(), label = { Text("Abogado responsable (opcional)") }, singleLine = true)
        OutlinedTextField(resolucion, { resolucion = it }, Modifier.fillMaxWidth(), label = { Text("Resolución que la programa (opcional)") }, singleLine = true)
        Selector(
            "Estado", estado, EstadoAudiencia.entries,
            { it.valor.replaceFirstChar { c -> c.uppercase() } }, Modifier.fillMaxWidth(),
        ) { estado = it }
        OutlinedTextField(notas, { notas = it }, Modifier.fillMaxWidth(), label = { Text("Notas (opcional)") }, minLines = 2)
    }
}
