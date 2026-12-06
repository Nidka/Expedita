package pe.expedita.ui.registrar

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pe.expedita.application.casosuso.RegistrarAccionCmd
import pe.expedita.application.casosuso.registrarAccion
import pe.expedita.domain.Id
import pe.expedita.domain.OrigenAccion
import pe.expedita.domain.TIPOS_ACCION
import pe.expedita.domain.TipoAccion
import pe.expedita.domain.agenda.FRASES_POR_TIPO
import pe.expedita.domain.agenda.proponerSeguimiento
import pe.expedita.domain.plazos.VIAS
import pe.expedita.infrastructure.almacenLocalPlataforma
import pe.expedita.ui.EstudioEnVivo
import pe.expedita.ui.LocalEstudio
import pe.expedita.ui.LocalAvisar
import pe.expedita.ui.RutaRegistrar
import pe.expedita.ui.componentes.EncabezadoPagina
import pe.expedita.ui.componentes.CampoFechaTexto
import pe.expedita.ui.bandeja.ImportarWhatsApp
import pe.expedita.ui.componentes.Pagina
import pe.expedita.ui.componentes.Selector
import pe.expedita.ui.componentes.Tarjeta
import pe.expedita.ui.etiquetaExp
import pe.expedita.ui.fecha
import pe.expedita.ui.leerFecha
import pe.expedita.ui.partes

private const val CLAVE_RESPONSABLE = "expedita.responsable"

data class FormAccion(
    val expedienteId: Id? = null,
    val busqueda: String = "",
    val fecha: String = "",
    val tipo: TipoAccion = TipoAccion.ESCRITO_DE_IMPULSO,
    val descripcion: String = "",
    val responsable: String = "",
    val cargo: String = "",
    val etapa: String = "",
    val proxima: String = "",
    val proximaFecha: String = "",
    /** La próxima acción se propone sola según el tipo, hasta que la persona la toca. */
    val proximaManual: Boolean = false,
    val propuestaDias: Int? = null,
    val errores: Map<String, String> = emptyMap(),
    val guardando: Boolean = false,
)

/** Estado del formulario «Registrar acción» (RegistrarAccion.tsx). */
class RegistrarAccionEstado(private val estudio: EstudioEnVivo, private val ruta: RutaRegistrar) {
    private val almacen = runCatching { almacenLocalPlataforma() }.getOrNull()
    private val notificacion = ruta.notificacionId?.let { id -> estudio.datos.value.notificaciones.firstOrNull { it.id == id } }

    private val _form = MutableStateFlow(inicial())
    val form: StateFlow<FormAccion> = _form
    val notificacionAsunto: String? get() = notificacion?.asunto

    private fun inicial(): FormAccion {
        val d = estudio.datos.value
        val tipo = ruta.tipo?.let { TipoAccion.deTexto(it) } ?: TipoAccion.ESCRITO_DE_IMPULSO
        val responsable = runCatching { almacen?.leer(CLAVE_RESPONSABLE) }.getOrNull()?.ifEmpty { null } ?: d.sesion.miembro.nombre
        return proponer(FormAccion(expedienteId = ruta.expedienteId ?: notificacion?.expedienteId, fecha = d.hoy.toString(), tipo = tipo, responsable = responsable))
    }

    private fun proponer(f: FormAccion): FormAccion {
        if (f.proximaManual) return f
        val d = estudio.datos.value
        val p = proponerSeguimiento(f.tipo, leerFecha(f.fecha) ?: d.hoy, d.calendario)
        return f.copy(proxima = p?.proxima ?: "", proximaFecha = p?.proximaFecha?.toString() ?: "", propuestaDias = p?.dias)
    }

    private fun cambiar(f: (FormAccion) -> FormAccion) = _form.update { f(it) }

    fun elegirExpediente(id: Id?) = cambiar { it.copy(expedienteId = id, etapa = "", busqueda = "", errores = it.errores - "exp") }
    fun buscar(q: String) = cambiar { it.copy(busqueda = q) }
    fun fecha(v: String) = cambiar { proponer(it.copy(fecha = v)) }
    fun tipo(v: TipoAccion) = cambiar { proponer(it.copy(tipo = v)) }
    fun descripcion(v: String) = cambiar { it.copy(descripcion = v, errores = it.errores - "descripcion") }
    fun agregarFrase(frase: String) = cambiar { it.copy(descripcion = if (it.descripcion.isNotBlank()) "${it.descripcion.trim()} $frase" else frase) }
    fun responsable(v: String) = cambiar { it.copy(responsable = v, errores = it.errores - "responsable") }
    fun cargo(v: String) = cambiar { it.copy(cargo = v) }
    fun etapa(v: String) = cambiar { it.copy(etapa = v) }
    fun proxima(v: String) = cambiar { it.copy(proxima = v, proximaManual = true, errores = it.errores - "proxima") }
    fun proximaFecha(v: String) = cambiar { it.copy(proximaFecha = v, proximaManual = true) }
    fun quitarPropuesta() = cambiar { it.copy(proxima = "", proximaFecha = "", proximaManual = true, propuestaDias = null) }

    fun sumarHabiles(n: Int) = cambiar {
        val d = estudio.datos.value
        val nueva = d.calendario.sumarHabiles(leerFecha(it.fecha) ?: d.hoy, n)
        it.copy(
            proximaManual = true,
            proximaFecha = nueva.toString(),
            proxima = it.proxima.ifEmpty { if (it.tipo == TipoAccion.REVISION_EN_CEJ) "Volver a revisar el CEJ" else "Revisar si el juzgado proveyó" },
            propuestaDias = null,
        )
    }

    /** Valida y registra la acción con el caso de uso; devuelve el id del expediente si se guardó. */
    suspend fun enviar(): Result<Id> {
        val f = _form.value
        val d = estudio.datos.value
        val errores = HashMap<String, String>()
        val exp = f.expedienteId?.let { d.expPorId[it] }
        val fechaAccion = leerFecha(f.fecha)
        val fechaProxima = if (f.proximaFecha.isBlank()) null else leerFecha(f.proximaFecha)
        if (exp == null) errores["exp"] = "Elige un expediente de la lista."
        if (fechaAccion == null) errores["fecha"] = "Elige la fecha de la acción."
        else if (fechaAccion > d.hoy) errores["fecha"] = "La fecha no puede ser futura."
        if (f.descripcion.isBlank()) errores["descripcion"] = "Describe lo que se hizo."
        if (f.responsable.isBlank()) errores["responsable"] = "Indica quién lo hizo."
        if (f.proximaFecha.isNotBlank() && fechaProxima == null) errores["proximaFecha"] = "Elige una fecha válida."
        if (fechaProxima != null && f.proxima.isBlank()) errores["proxima"] = "Indica la próxima acción."
        _form.update { it.copy(errores = errores) }
        if (errores.isNotEmpty()) return Result.failure(IllegalArgumentException())
        _form.update { it.copy(guardando = true) }
        return try {
            registrarAccion(
                estudio.c,
                RegistrarAccionCmd(
                    expedienteId = exp!!.id,
                    fecha = fechaAccion!!,
                    tipo = f.tipo,
                    descripcion = f.descripcion,
                    responsable = f.responsable,
                    cargo = f.cargo,
                    proxima = f.proxima,
                    proximaFecha = fechaProxima,
                    etapaNueva = f.etapa.ifEmpty { null },
                    notificacionId = ruta.notificacionId,
                    origen = if (ruta.notificacionId != null) OrigenAccion.NOTIFICACION else if (f.tipo == TipoAccion.REVISION_EN_CEJ) OrigenAccion.CEJ else OrigenAccion.MANUAL,
                ),
            )
            runCatching { almacen?.escribir(CLAVE_RESPONSABLE, f.responsable) }
            Result.success(exp.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _form.update { it.copy(guardando = false) }
            Result.failure(e)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PantallaRegistrar(ruta: RutaRegistrar, alTerminar: (Id) -> Unit, alCancelar: () -> Unit) {
    val estudio = LocalEstudio.current
    val avisar = LocalAvisar.current
    val scope = rememberCoroutineScope()
    val estado = remember(ruta) { RegistrarAccionEstado(estudio, ruta) }
    val f by estado.form.collectAsState()
    val d by estudio.datos.collectAsState()
    val exp = f.expedienteId?.let { d.expPorId[it] }
    var whatsapp by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        Pagina {
            Column(Modifier.padding(bottom = 32.dp)) {
                EncabezadoPagina(
                    "Registrar acción",
                    estado.notificacionAsunto?.let { "Atiende la notificación «$it»" } ?: "Escritos, visitas, llamadas y revisiones del CEJ",
                    acciones = if (ruta.notificacionId == null) ({ OutlinedButton({ whatsapp = true }) { Text("Importar de WhatsApp") } }) else null,
                    ayuda = "registrar",
                )
                if (whatsapp) ImportarWhatsApp(alCerrar = { whatsapp = false })
                Tarjeta(Modifier.widthIn(max = 760.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        // Expediente
                        if (exp != null) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("Expediente", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(etiquetaExp(exp), style = MaterialTheme.typography.bodyLarge.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium))
                                    Text(partes(exp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (ruta.notificacionId == null) TextButton({ estado.elegirExpediente(null) }) { Text("Cambiar") }
                            }
                        } else {
                            OutlinedTextField(
                                f.busqueda,
                                estado::buscar,
                                Modifier.fillMaxWidth(),
                                label = { Text("Expediente") },
                                placeholder = { Text("Busca por código, número o cliente") },
                                singleLine = true,
                                isError = f.errores["exp"] != null,
                                supportingText = f.errores["exp"]?.let { { Text(it) } },
                            )
                            val q = f.busqueda.trim().lowercase()
                            if (q.isNotEmpty()) {
                                val res = d.expedientes.filter {
                                    listOf(it.codigo, it.numero, it.cliente, it.demandante, it.demandado).joinToString(" ") { s -> s ?: "" }.lowercase().contains(q)
                                }.take(6)
                                if (res.isEmpty()) Text("Ningún expediente coincide.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                for (e in res) {
                                    Column(Modifier.fillMaxWidth().clickable { estado.elegirExpediente(e.id) }.padding(vertical = 6.dp)) {
                                        Text(etiquetaExp(e), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium))
                                        Text(partes(e), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    HorizontalDivider()
                                }
                            }
                        }

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            CampoFechaTexto(
                                f.fecha,
                                estado::fecha,
                                "Fecha",
                                Modifier.widthIn(min = 180.dp, max = 240.dp),
                                error = f.errores["fecha"],
                                maximo = d.hoy,
                            )
                            Selector("Tipo de acción", f.tipo, TIPOS_ACCION, { it.texto }, Modifier.widthIn(min = 240.dp, max = 420.dp), alElegir = estado::tipo)
                        }

                        OutlinedTextField(
                            f.descripcion,
                            estado::descripcion,
                            Modifier.fillMaxWidth(),
                            label = { Text("Detalle") },
                            placeholder = { Text("Ej.: Se presentó escrito solicitando se expida sentencia.") },
                            minLines = 3,
                            isError = f.errores["descripcion"] != null,
                            supportingText = f.errores["descripcion"]?.let { { Text(it) } },
                        )
                        val frases = FRASES_POR_TIPO[f.tipo].orEmpty()
                        if (frases.isNotEmpty()) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                for (fr in frases) AssistChip(onClick = { estado.agregarFrase(fr) }, label = { Text(fr) })
                            }
                        }

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedTextField(
                                f.responsable,
                                estado::responsable,
                                Modifier.widthIn(min = 220.dp, max = 340.dp),
                                label = { Text("Responsable") },
                                supportingText = { Text(f.errores["responsable"] ?: "Se recuerda en este dispositivo.") },
                                isError = f.errores["responsable"] != null,
                                singleLine = true,
                            )
                            OutlinedTextField(f.cargo, estado::cargo, Modifier.widthIn(min = 220.dp, max = 340.dp), label = { Text("N.° de cargo o ingreso (opcional)") }, singleLine = true)
                        }

                        val etapas = exp?.let { VIAS[it.via]?.etapas }.orEmpty()
                        Selector(
                            if (exp?.etapa != null) "Etapa después de esta acción (actual: ${exp.etapa})" else "Etapa después de esta acción",
                            f.etapa,
                            listOf("") + etapas,
                            { it.ifEmpty { "Sin cambio" } },
                            Modifier.widthIn(max = 520.dp),
                            habilitado = exp != null,
                            alElegir = estado::etapa,
                        )

                        HorizontalDivider()
                        Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Text("Próxima acción", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold))
                            if (!f.proximaManual && f.propuestaDias != null) {
                                Text(
                                    "Propuesta según el tipo (${f.propuestaDias} ${if (f.propuestaDias == 1) "día hábil" else "días hábiles"}). ",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                TextButton(estado::quitarPropuesta) { Text("Quitar") }
                            }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedTextField(
                                f.proxima,
                                estado::proxima,
                                Modifier.widthIn(min = 260.dp, max = 420.dp),
                                label = { Text("¿Qué sigue? (opcional)") },
                                placeholder = { Text("Ej.: Revisar CEJ") },
                                singleLine = true,
                                isError = f.errores["proxima"] != null,
                                supportingText = f.errores["proxima"]?.let { { Text(it) } },
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                CampoFechaTexto(
                                    f.proximaFecha,
                                    estado::proximaFecha,
                                    "Fecha límite",
                                    Modifier.widthIn(min = 180.dp, max = 240.dp),
                                    error = f.errores["proximaFecha"],
                                    ayuda = if (f.proximaFecha.isBlank()) "Atajos en días hábiles" else null,
                                    opcional = true,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    for (n in listOf(5, 10, 15)) OutlinedButton({ estado.sumarHabiles(n) }) { Text("+$n hábiles") }
                                }
                            }
                        }

                        Text(
                            "Al guardar, las próximas acciones abiertas de este expediente se marcan como cumplidas" +
                                (if (ruta.notificacionId != null) " y la notificación queda atendida." else "."),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                enabled = !f.guardando,
                                onClick = {
                                    scope.launch {
                                        val r = estado.enviar()
                                        r.onSuccess { id ->
                                            avisar("Acción registrada")
                                            alTerminar(id)
                                        }.onFailure { e ->
                                            if (e.message != null) avisar(e.message!!)
                                        }
                                    }
                                },
                            ) { Text(if (f.guardando) "Guardando…" else "Registrar acción") }
                            TextButton(alCancelar) { Text("Cancelar") }
                        }
                    }
                }
            }
        }
    }
}
