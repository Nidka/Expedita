package pe.expedita.ui.expedientes

import pe.expedita.ui.esCompacto
import pe.expedita.ui.componentes.ChipFiltro
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import pe.expedita.ui.componentes.BotonContorno
import pe.expedita.ui.componentes.BotonDestructivo
import pe.expedita.ui.componentes.BotonPrimario
import pe.expedita.ui.componentes.BotonTexto
import pe.expedita.ui.componentes.FilaPlazo
import pe.expedita.ui.componentes.TipoPlazo
import pe.expedita.ui.fechaCorta
import pe.expedita.ui.plural
import pe.expedita.ui.tema.ExpeditaTema
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import pe.expedita.application.Cambios
import pe.expedita.application.casosuso.CambiosAccion
import pe.expedita.application.casosuso.RegistrarAccionCmd
import pe.expedita.application.casosuso.editarAccion
import pe.expedita.application.casosuso.eliminarAccion
import pe.expedita.application.casosuso.registrarAccion
import pe.expedita.domain.Accion
import pe.expedita.domain.EstadoExpediente
import pe.expedita.domain.EstadoNotificacion
import pe.expedita.domain.Expediente
import pe.expedita.domain.OrigenAccion
import pe.expedita.domain.TipoAccion
import pe.expedita.domain.agenda.NivelAbandono
import pe.expedita.domain.agenda.Severidad
import pe.expedita.domain.agenda.URL_CEJ
import pe.expedita.domain.agenda.estadoMovimiento
import pe.expedita.domain.plazos.SUGERENCIA_POR_ETAPA
import pe.expedita.domain.plazos.VIAS
import pe.expedita.domain.puedeEliminar
import pe.expedita.ui.Datos
import pe.expedita.ui.LocalNavegar
import pe.expedita.ui.avance.DialogoCompartirAvance
import pe.expedita.ui.LocalProgramarAudiencia
import pe.expedita.ui.LocalSnackbar
import pe.expedita.domain.Notificacion
import pe.expedita.domain.expediente.ESPECIALIDADES
import pe.expedita.domain.expediente.INSTANCIAS
import pe.expedita.domain.expediente.parsearNumeroExpediente
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import pe.expedita.ui.LocalAnchoAmplio
import pe.expedita.ui.LocalEstudio
import pe.expedita.ui.LocalAvisar
import pe.expedita.ui.componentes.EncabezadoPagina
import pe.expedita.ui.componentes.EstadoVacio
import pe.expedita.ui.componentes.Fila
import pe.expedita.ui.componentes.Insignia
import pe.expedita.ui.componentes.Lista
import pe.expedita.ui.componentes.Mono
import pe.expedita.ui.componentes.Pagina
import pe.expedita.ui.componentes.Pose
import pe.expedita.ui.componentes.Seccion
import pe.expedita.ui.componentes.Tarjeta
import pe.expedita.ui.componentes.Vence
import pe.expedita.ui.fecha
import pe.expedita.ui.partes
import pe.expedita.ui.soles
import pe.expedita.ui.tema.Iconos

private class ItemHistorial(
    val clave: String,
    val fecha: LocalDate,
    val tipo: String,
    val titulo: String,
    val texto: String,
    val meta: String,
    val accion: Accion? = null,
)

private fun historial(d: Datos, exp: Expediente): List<ItemHistorial> {
    val items = ArrayList<ItemHistorial>()
    for (a in d.acciones) if (a.expedienteId == exp.id) {
        val meta = listOfNotNull(
            a.responsable,
            a.cargo?.ifEmpty { null }?.let { "Cargo $it" },
            a.proxima?.ifEmpty { null }?.let { "Próximo: $it${a.proximaFecha?.let { f -> " (${fecha(f)})" } ?: ""}${if (a.proximaCumplida) " ✓" else ""}" },
        ).joinToString(" · ")
        items.add(ItemHistorial("a${a.id}", a.fecha, "Acción", a.tipo.texto, a.descripcion, meta, a))
    }
    for (n in d.notificaciones) if (n.expedienteId == exp.id) {
        val meta = "${if (n.estado == EstadoNotificacion.PENDIENTE) "Pendiente" else "Atendida"}${n.vencimiento?.let { " · vence ${fecha(it)}" } ?: ""}"
        items.add(ItemHistorial("n${n.id}", n.recibido, "Notificación", n.asunto, n.resumen ?: "", meta))
    }
    for (a in d.audiencias) if (a.expedienteId == exp.id) {
        items.add(ItemHistorial("h${a.id}", a.fecha, "Audiencia", "Audiencia de ${a.tipo.texto.lowercase()}", a.lugar ?: "", "${a.hora ?: ""} · ${a.modalidad.valor} · ${a.estado.valor}"))
    }
    return items.sortedByDescending { it.fecha }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PantallaFicha(id: String, alVolver: () -> Unit, alRegistrar: (String) -> Unit, alRegistrarNotificacion: (String) -> Unit) {
    val estudio = LocalEstudio.current
    val c = estudio.c
    val d by estudio.datos.collectAsState()
    val avisar = LocalAvisar.current
    val scope = rememberCoroutineScope()
    val amplio = LocalAnchoAmplio.current
    val uri = LocalUriHandler.current
    val exp = d.expPorId[id]
    var borrando by remember { mutableStateOf<Accion?>(null) }
    var menu by remember { mutableStateOf(false) }
    var compartiendo by remember { mutableStateOf(false) }
    val navegar = LocalNavegar.current
    var editandoExp by remember { mutableStateOf(false) }
    var editandoAccion by remember { mutableStateOf<Accion?>(null) }
    val programarAudiencia = LocalProgramarAudiencia.current
    val snackbar = LocalSnackbar.current

    if (exp == null) {
        if (!d.cargando) Pagina { EstadoVacio("No se encontró el expediente", Pose.ESPALDAS, accion = { BotonContorno("Volver", alVolver) }) }
        return
    }

    val items = remember(d, exp.id) { historial(d, exp) }
    val mov = estadoMovimiento(exp, d.ultimaAccion, d.contexto)
    val via = VIAS[exp.via]
    val sugerencia = exp.etapa?.let { SUGERENCIA_POR_ETAPA[it] }

    fun intentar(ok: String, bloque: suspend () -> Unit) {
        scope.launch {
            try {
                bloque()
                avisar(ok)
            } catch (e: Exception) {
                avisar(e.message ?: "No se pudo completar la operación.")
            }
        }
    }

    LazyColumn(Modifier.fillMaxWidth()) {
        item {
            Pagina {
                Column(verticalArrangement = Arrangement.spacedBy(24.dp), modifier = Modifier.padding(bottom = 32.dp)) {
                    Column {
                        BotonTexto("Expedientes", alVolver, Modifier.padding(top = 8.dp), icono = Iconos.Izquierda)
                        EncabezadoPagina(
                            titulo = exp.codigo?.ifEmpty { null } ?: "Expediente",
                            descripcion = "${exp.numero} · ${partes(exp)}",
                            acciones = {
                                BotonPrimario("Registrar acción", { alRegistrar(exp.id) }, icono = Iconos.Registrar)
                                Box {
                                    IconButton({ menu = true }) { Icon(Iconos.Mas, contentDescription = "Más acciones") }
                                    DropdownMenu(menu, { menu = false }) {
                                        DropdownMenuItem(
                                            text = { Text("Revisado en CEJ: sin novedad") },
                                            onClick = {
                                                menu = false
                                                intentar("Revisión registrada") {
                                                    registrarAccion(
                                                        c,
                                                        RegistrarAccionCmd(
                                                            expedienteId = exp.id,
                                                            fecha = d.hoy,
                                                            tipo = TipoAccion.REVISION_EN_CEJ,
                                                            descripcion = "Revisión en CEJ: sin novedad.",
                                                            responsable = d.sesion.miembro.nombre,
                                                            origen = OrigenAccion.CEJ,
                                                            cumplirProximas = false,
                                                        ),
                                                    )
                                                }
                                            },
                                        )
                                        DropdownMenuItem(text = { Text("Programar audiencia") }, onClick = { menu = false; programarAudiencia(exp.id) })
                                        DropdownMenuItem(text = { Text("Redactar escrito") }, onClick = { menu = false; navegar("/escritos?exp=${exp.id}") })
                                        DropdownMenuItem(text = { Text("Compartir avance") }, onClick = { menu = false; compartiendo = true })
                                        DropdownMenuItem(text = { Text("Editar datos") }, onClick = { menu = false; editandoExp = true })
                                        DropdownMenuItem(text = { Text("Abrir el buscador del CEJ") }, onClick = { menu = false; uri.openUri(URL_CEJ) })
                                        val activo = exp.estado == EstadoExpediente.ACTIVO
                                        DropdownMenuItem(
                                            text = { Text(if (activo) "Archivar expediente" else "Reactivar expediente") },
                                            onClick = {
                                                menu = false
                                                intentar(if (activo) "Expediente archivado" else "Expediente reactivado") {
                                                    c.expedientes.actualizar(exp.id, Cambios<Expediente>().fijar("estado", if (activo) "archivado" else "activo"))
                                                }
                                            },
                                        )
                                    }
                                }
                            },
                        )
                    }

                    val principal: @Composable () -> Unit = {
                        Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
                            Tarjeta {
                                Text(via?.nombre ?: "", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
                                if (via != null) RutaEtapas(via.etapas, exp.etapa)
                                if (mov?.abandono != null) {
                                    Insignia(
                                        if (mov.abandono == NivelAbandono.RIESGO) Severidad.VENCIDO else Severidad.URGENTE,
                                        "${if (mov.abandono == NivelAbandono.RIESGO) "Riesgo de abandono" else "Aviso de abandono"}: ${mov.dias} días sin impulso",
                                    )
                                }
                                if (sugerencia != null) {
                                    Text(
                                        androidx.compose.ui.text.buildAnnotatedString {
                                            pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface))
                                            append("Sugerencia: ")
                                            pop()
                                            append(sugerencia)
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ExpeditaTema.colores.grafito,
                                    )
                                }
                            }
                            Plazos(d, exp, alRegistrarNotificacion, alAtendida = { nid ->
                                scope.launch {
                                    try {
                                        c.notificaciones.actualizar(nid, Cambios<Notificacion>().fijar("estado", "atendida").fijar("atendida_en", d.hoy))
                                        val r = snackbar.showSnackbar("Marcada como atendida", actionLabel = "Deshacer", duration = SnackbarDuration.Long)
                                        if (r == SnackbarResult.ActionPerformed) {
                                            runCatching { c.notificaciones.actualizar(nid, Cambios<Notificacion>().fijar("estado", "pendiente").fijar("atendida_en", null as LocalDate?)) }
                                        }
                                    } catch (e: Exception) {
                                        avisar(e.message ?: "No se pudo guardar.")
                                    }
                                }
                            }) { cambios, ok, id -> intentar(ok) { editarAccion(c, id, cambios) } }
                            Seccion("Historial") {
                                if (items.isEmpty()) {
                                    EstadoVacio("Sin movimientos registrados", Pose.MARTILLO, texto = "Registra la primera acción de impulso.")
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(start = 4.dp)) {
                                        for (h in items) ItemHistorialVista(h, puedeBorrar = h.accion != null && puedeEliminar(d.sesion.miembro, h.accion.creadoPor), alEditar = { editandoAccion = it }) { borrando = it }
                                    }
                                }
                            }
                        }
                    }
                    val datos: @Composable () -> Unit = { TarjetaDatos(exp, d, mov?.dias) }
                    val cej: @Composable () -> Unit = { DesgloseCej(exp.numero) { alRegistrar(exp.id) } }
                    if (amplio) {
                        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(24.dp)) { principal(); cej() }
                            Box(Modifier.width(300.dp)) { datos() }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(24.dp)) { datos(); principal(); cej() }
                    }
                }
            }
        }
    }

    if (editandoExp) EditarExpediente(exp, alCerrar = { editandoExp = false })
    if (compartiendo) DialogoCompartirAvance(exp, abierto = true, alCerrar = { compartiendo = false })
    editandoAccion?.let { EditarAccion(it, alCerrar = { editandoAccion = null }) }

    val aBorrar = borrando
    if (aBorrar != null) {
        AlertDialog(
            modifier = pe.expedita.ui.fase2b.modificadorConfirmacion(),
            properties = pe.expedita.ui.fase2b.propiedadesConfirmacion(),
            onDismissRequest = { borrando = null },
            title = { Text("Eliminar acción") },
            text = { Text("Se eliminará «${aBorrar.tipo.texto}» del ${fecha(aBorrar.fecha)}. Esta acción no se puede deshacer.") },
            confirmButton = {
                BotonDestructivo("Eliminar", {
                    borrando = null
                    scope.launch {
                        try {
                            val r = eliminarAccion(c, aBorrar)
                            avisar(if (r.notificacionReabierta) "Acción eliminada. La notificación volvió a quedar pendiente." else "Acción eliminada")
                        } catch (e: Exception) {
                            avisar(e.message ?: "No se pudo eliminar.")
                        }
                    }
                })
            },
            dismissButton = { BotonTexto("Cancelar", { borrando = null }) },
        )
    }
}

/** Etapas de la vía: la actual resaltada. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RutaEtapas(etapas: List<String>, actual: String?) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (e in etapas) ChipFiltro(e, e == actual, {})
    }
}

/** Próximas acciones y plazos abiertos de este expediente. */
@Composable
private fun Plazos(d: Datos, exp: Expediente, alRegistrarNotificacion: (String) -> Unit, alAtendida: (String) -> Unit, alCambiar: (CambiosAccion, String, String) -> Unit) {
    val proximas = d.acciones.filter { it.expedienteId == exp.id && !it.proximaCumplida && it.proximaFecha != null && !it.proxima.isNullOrEmpty() }
        .sortedBy { it.proximaFecha }
    val notis = d.notificaciones.filter { it.expedienteId == exp.id && it.estado == EstadoNotificacion.PENDIENTE }
        .sortedBy { it.vencimiento ?: LocalDate(9999, 12, 31) }
    if (proximas.isEmpty() && notis.isEmpty()) return
    Seccion("Plazos y próximas acciones", cantidad = proximas.size + notis.size) {
        ListaPlazos {
            for (n in notis) {
                val v = n.vencimiento
                val hab = v?.let { d.calendario.habilesEntre(d.hoy, it) }
                val (tipo, texto) = textoPlazo(v, hab, d.hoy, "Sin plazo definido")
                FilaPlazo(
                    tipo = tipo,
                    textoEstado = texto,
                    titulo = n.asunto.ifEmpty { "Notificación pendiente" },
                    juzgado = "Notificación pendiente",
                    acciones = {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            BotonContorno("Hecho", { alAtendida(n.id) }, icono = Iconos.Check)
                            BotonContorno("Registrar acción", { alRegistrarNotificacion(n.id) })
                        }
                    },
                )
            }
            for (a in proximas) {
                val f = a.proximaFecha!!
                val hab = d.calendario.habilesEntre(d.hoy, f)
                val (tipo, texto) = textoPlazo(f, hab, d.hoy, "")
                FilaPlazo(
                    tipo = tipo,
                    textoEstado = texto,
                    titulo = a.proxima!!,
                    juzgado = "Próxima acción",
                    acciones = { BotonContorno("Hecho", { alCambiar(CambiosAccion(proximaCumplida = true), "Marcada como hecha", a.id) }, icono = Iconos.Check) },
                )
            }
        }
    }
}

/** Tipo y frase de estado de un plazo: «Vence hoy», «Vencido hace 2 días hábiles», «Lun 7 · faltan 2 días hábiles». */
private fun textoPlazo(f: LocalDate?, habiles: Int?, hoy: LocalDate, sinPlazo: String): Pair<TipoPlazo, String> = when {
    f == null || habiles == null -> TipoPlazo.HOY to sinPlazo
    f < hoy -> TipoPlazo.VENCIDO to "Vencido hace ${plural(maxOf(-habiles, 1), "día hábil", "días hábiles")}"
    f == hoy -> TipoPlazo.HOY to "Vence hoy"
    else -> TipoPlazo.PROXIMO to "${fechaCorta(f)} · faltan ${plural(habiles, "día hábil", "días hábiles")}"
}

/** En escritorio las filas van en una lista con borde; en celular, cada una como tarjeta. */
@Composable
private fun ListaPlazos(contenido: @Composable () -> Unit) {
    if (!esCompacto()) Lista { contenido() } else Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { contenido() }
}

@Composable
private fun ItemHistorialVista(h: ItemHistorial, puedeBorrar: Boolean, alEditar: (Accion) -> Unit, alBorrar: (Accion) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.padding(top = 6.dp).size(10.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("${fecha(h.fecha)} · ${h.tipo}", style = MaterialTheme.typography.labelMedium, color = ExpeditaTema.colores.grafito)
            Text(h.titulo, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium))
            if (h.texto.isNotEmpty()) Text(h.texto, style = MaterialTheme.typography.bodyMedium)
            if (h.meta.isNotEmpty()) Text(h.meta, style = MaterialTheme.typography.labelMedium, color = ExpeditaTema.colores.grafito)
            if (h.accion != null) {
                Row {
                    BotonTexto("Editar", { alEditar(h.accion) })
                    if (puedeBorrar) BotonDestructivo("Eliminar", { alBorrar(h.accion) })
                }
            }
        }
    }
}

/** «Consulta en el CEJ»: el número separado en los campos del buscador, para copiarlo (DesgloseCej de la ficha web). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DesgloseCej(numero: String, alRegistrarRevision: () -> Unit) {
    val n = parsearNumeroExpediente(numero)
    val uri = LocalUriHandler.current
    val portapapeles = LocalClipboardManager.current
    val avisar = LocalAvisar.current
    Tarjeta {
        Text("Consulta en el CEJ", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
        if (n != null) {
            val campos = listOf(
                Triple("Número", n.numero, null), Triple("Año", n.anio, null), Triple("Incidente", n.incidente, null),
                Triple("Distrito", n.distrito, null), Triple("Instancia", n.instancia, INSTANCIAS[n.instancia]),
                Triple("Especialidad", n.especialidad, ESPECIALIDADES[n.especialidad]), Triple("Juzgado", n.juzgado, null),
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((k, v, nombre) in campos) {
                    Column {
                        Text(k, style = MaterialTheme.typography.labelMedium, color = ExpeditaTema.colores.grafito)
                        Row {
                            Mono(v)
                            if (nombre != null) Text(" · $nombre", style = MaterialTheme.typography.bodySmall, color = ExpeditaTema.colores.grafito)
                        }
                    }
                }
            }
        }
        Text(
            "Usa «Por código de expediente» en el CEJ y resuelve el captcha. Al terminar, registra lo que encontraste.",
            style = MaterialTheme.typography.labelMedium,
            color = ExpeditaTema.colores.grafito,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            BotonContorno("Copiar número", { portapapeles.setText(AnnotatedString(numero)); avisar("Número copiado") })
            BotonContorno("Abrir CEJ", { uri.openUri(URL_CEJ) })
            BotonContorno("Registrar revisión del CEJ", alRegistrarRevision)
        }
    }
}

@Composable
private fun TarjetaDatos(exp: Expediente, d: Datos, diasSinMov: Int?) {
    val filas = listOf(
        "Estado" to if (exp.estado == EstadoExpediente.ACTIVO) "Activo" else "Archivado",
        "Materia" to exp.materia,
        "Juzgado" to exp.organo,
        "Especialista" to exp.especialista,
        "Distrito" to exp.distrito,
        "Demandante" to exp.demandante,
        "Demandado" to exp.demandado,
        "Petitorio" to exp.montoPetitorio?.let { soles(it) },
        "Sentenciado" to exp.montoSentenciado?.let { soles(it) },
        "Estado (cuadro)" to exp.estadoProceso,
        "Último acto" to exp.ultimoActo?.let { "$it${exp.fechaUltimoActo?.let { f -> " (${fecha(f)})" } ?: ""}" },
        "Actuación pendiente" to exp.actuacionPendiente,
        "Última revisión CEJ" to exp.ultimaRevisionCej?.let { fecha(it) },
        "Días sin movimiento" to diasSinMov?.toString(),
        "Notas" to exp.notas,
    ).filter { !it.second.isNullOrEmpty() }
    Tarjeta {
        Text("Datos", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for ((k, v) in filas) {
                Column {
                    Text(k, style = MaterialTheme.typography.labelMedium, color = ExpeditaTema.colores.grafito)
                    Text(v!!, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
