package pe.expedita.ui.registrar


import pe.expedita.ui.componentes.ChipFiltro
import pe.expedita.ui.componentes.CampoTextoLargo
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import pe.expedita.ui.tema.ExpeditaTema
import pe.expedita.ui.componentes.BotonContorno
import pe.expedita.ui.componentes.BotonPrimario
import pe.expedita.ui.componentes.BotonTexto
import pe.expedita.ui.componentes.CampoTexto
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
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import pe.expedita.ui.anchoMaximo
import pe.expedita.ui.esCompacto
import pe.expedita.ui.margenLateral
import pe.expedita.ui.componentes.AccionMenu
import pe.expedita.ui.componentes.FilaCampos
import pe.expedita.ui.componentes.Seccion
import pe.expedita.ui.expedientes.MasOpciones
import pe.expedita.ui.tema.tweenCorto
import pe.expedita.ui.componentes.Pagina
import pe.expedita.ui.componentes.Selector
import pe.expedita.ui.componentes.Tarjeta
import pe.expedita.ui.etiquetaExp
import pe.expedita.ui.fecha
import pe.expedita.ui.leerFecha
import pe.expedita.ui.partes

private const val CLAVE_RESPONSABLE = "expedita.responsable"

private val ACCIONES_FRECUENTES = listOf(
    "Presenté escrito" to "Presenté escrito.",
    "Revisé en mesa de partes" to "Revisé en mesa de partes.",
    "Audiencia realizada" to "Audiencia realizada.",
)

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

    if (whatsapp) ImportarWhatsApp(alCerrar = { whatsapp = false })
    val guardar: () -> Unit = {
        scope.launch {
            val r = estado.enviar()
            r.onSuccess { id ->
                avisar("Acción registrada")
                alTerminar(id)
            }.onFailure { e ->
                if (e.message != null) avisar(e.message!!)
            }
        }
    }
    val x = ExpeditaTema.colores

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
            Pagina {
                Column(Modifier.widthIn(max = 760.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
                    EncabezadoPagina(
                        "Registrar acción",
                        estado.notificacionAsunto?.let { "Atiende la notificación «$it»" } ?: "Escritos, visitas, llamadas y revisiones del CEJ",
                        accionesSecundarias = if (ruta.notificacionId == null) listOf(AccionMenu("Importar de WhatsApp", { whatsapp = true })) else emptyList(),
                        ayuda = "registrar",
                    )

                    Seccion("Expediente") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.animateContentSize(tweenCorto())) {
                            if (exp != null) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(etiquetaExp(exp), style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium))
                                        Text(partes(exp), style = MaterialTheme.typography.bodySmall, color = x.grafito, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                    if (ruta.notificacionId == null) BotonTexto("Cambiar", { estado.elegirExpediente(null) })
                                }
                            } else {
                                CampoTexto(
                                    f.busqueda,
                                    estado::buscar,
                                    "Expediente",
                                    Modifier.fillMaxWidth(),
                                    placeholder = "Busca por código, número o cliente",
                                    error = f.errores["exp"],
                                )
                                val q = f.busqueda.trim().lowercase()
                                if (q.isNotEmpty()) {
                                    val res = d.expedientes.filter {
                                        listOf(it.codigo, it.numero, it.cliente, it.demandante, it.demandado).joinToString(" ") { s -> s ?: "" }.lowercase().contains(q)
                                    }.take(6)
                                    if (res.isEmpty()) Text("Ningún expediente coincide.", style = MaterialTheme.typography.bodySmall, color = x.grafito)
                                    for (e in res) {
                                        Column(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { estado.elegirExpediente(e.id) }.padding(vertical = 6.dp)) {
                                            Text(etiquetaExp(e), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                                            Text(partes(e), style = MaterialTheme.typography.bodySmall, color = x.grafito, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        HorizontalDivider(color = x.linea)
                                    }
                                }
                            }
                        }
                    }

                    Seccion("Qué hiciste") {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            FilaCampos {
                                CampoFechaTexto(f.fecha, estado::fecha, "Fecha", Modifier.fillMaxWidth(), error = f.errores["fecha"], maximo = d.hoy)
                                Selector("Tipo de acción", f.tipo, TIPOS_ACCION, { it.texto }, Modifier.fillMaxWidth(), alElegir = estado::tipo)
                            }
                            CampoTextoLargo(f.descripcion, estado::descripcion, "Detalle", placeholder = "Ej.: Se presentó escrito solicitando se expida sentencia.", minLineas = 3, error = f.errores["descripcion"], validar = { if (it.isBlank()) "Cuéntame qué se hizo." else null })
                            if (exp != null) {
                                // Acciones frecuentes sobre este expediente: un toque rellena el detalle (si ya hay texto, se agrega).
                                Text("Lo más frecuente", style = MaterialTheme.typography.labelMedium, color = ExpeditaTema.colores.grafito)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(0.dp)) {
                                    for ((corto, frase) in ACCIONES_FRECUENTES) ChipFiltro(corto, f.descripcion.trim() == frase, { estado.agregarFrase(frase) })
                                }
                            }
                            val frases = FRASES_POR_TIPO[f.tipo].orEmpty()
                            if (frases.isNotEmpty()) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(0.dp)) {
                                    for (fr in frases) ChipFiltro(fr, false, { estado.agregarFrase(fr) })
                                }
                            }
                            CampoTexto(f.responsable, estado::responsable, "Responsable", Modifier.fillMaxWidth(), error = f.errores["responsable"], ayuda = "Se recuerda en este dispositivo.", validar = { if (it.isBlank()) "Indica quién lo hizo." else null })
                            MasOpciones(inicialAbierto = f.cargo.isNotEmpty() || f.etapa.isNotEmpty()) {
                                CampoTexto(f.cargo, estado::cargo, "N.° de cargo o ingreso (opcional)", Modifier.fillMaxWidth(), mono = true)
                                val etapas = exp?.let { VIAS[it.via]?.etapas }.orEmpty()
                                Selector(
                                    if (exp?.etapa != null) "Etapa después de esta acción (actual: ${exp.etapa})" else "Etapa después de esta acción",
                                    f.etapa,
                                    listOf("") + etapas,
                                    { it.ifEmpty { "Sin cambio" } },
                                    Modifier.fillMaxWidth(),
                                    habilitado = exp != null,
                                    alElegir = estado::etapa,
                                )
                            }
                        }
                    }

                    Seccion("Qué sigue") {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.animateContentSize(tweenCorto())) {
                            if (!f.proximaManual && f.propuestaDias != null) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        "Propuesta según el tipo (${f.propuestaDias} ${if (f.propuestaDias == 1) "día hábil" else "días hábiles"}).",
                                        Modifier.weight(1f),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = x.sello,
                                    )
                                    BotonTexto("Quitar", estado::quitarPropuesta)
                                }
                            }
                            FilaCampos {
                                CampoTexto(f.proxima, estado::proxima, "¿Qué sigue? (opcional)", Modifier.fillMaxWidth(), placeholder = "Ej.: Revisar CEJ", error = f.errores["proxima"])
                                CampoFechaTexto(
                                    f.proximaFecha,
                                    estado::proximaFecha,
                                    "Fecha límite",
                                    Modifier.fillMaxWidth(),
                                    error = f.errores["proximaFecha"],
                                    ayuda = if (f.proximaFecha.isBlank()) "Atajos en días hábiles" else null,
                                    opcional = true,
                                )
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                for (n in listOf(5, 10, 15)) BotonContorno("+$n hábiles", { estado.sumarHabiles(n) })
                            }
                            Text(
                                "Al guardar, las próximas acciones abiertas de este expediente se marcan como cumplidas" +
                                    (if (ruta.notificacionId != null) " y la notificación queda atendida." else "."),
                                style = MaterialTheme.typography.bodySmall,
                                color = x.sello,
                            )
                        }
                    }
                }
            }
        }
        // Barra fija abajo: Cancelar y Guardar.
        HorizontalDivider(color = x.linea)
        Box(Modifier.fillMaxWidth().background(x.hoja).navigationBarsPadding(), contentAlignment = Alignment.TopCenter) {
            Row(
                Modifier.widthIn(max = anchoMaximo()).fillMaxWidth().padding(horizontal = margenLateral(), vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, if (esCompacto()) Alignment.CenterHorizontally else Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BotonContorno("Cancelar", alCancelar, if (esCompacto()) Modifier.weight(1f) else Modifier)
                BotonPrimario(if (f.guardando) "Guardando…" else "Registrar acción", guardar, if (esCompacto()) Modifier.weight(1f) else Modifier, habilitado = !f.guardando)
            }
        }
    }
}
