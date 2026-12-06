package pe.expedita.ui.escritos

import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.border
import pe.expedita.ui.componentes.BotonContorno
import pe.expedita.ui.componentes.BotonDestructivo
import pe.expedita.ui.componentes.BotonPrimario
import pe.expedita.ui.componentes.BotonTexto
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonPrimitive
import pe.expedita.application.Cambios
import pe.expedita.application.Membrete
import pe.expedita.domain.ConfigOrg
import pe.expedita.domain.Id
import pe.expedita.domain.Rol
import pe.expedita.domain.escritos.CategoriaModelo
import pe.expedita.domain.escritos.MODELOS_BASE
import pe.expedita.domain.escritos.ModeloEscrito
import pe.expedita.domain.escritos.VARIABLES
import pe.expedita.domain.escritos.datosDeExpediente
import pe.expedita.domain.escritos.nombreArchivo
import pe.expedita.domain.escritos.pendientes
import pe.expedita.domain.escritos.rellenar
import pe.expedita.domain.puedeEliminar
import pe.expedita.ui.LocalAnchoAmplio
import pe.expedita.ui.LocalAvisar
import pe.expedita.ui.LocalEstudio
import pe.expedita.ui.componentes.EncabezadoPagina
import pe.expedita.ui.componentes.EstadoVacio
import pe.expedita.ui.componentes.Pagina
import pe.expedita.ui.componentes.Selector
import pe.expedita.ui.fase2b.CampoTexto
import pe.expedita.ui.fase2b.Confirmar
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.items
import pe.expedita.ui.ClaseAncho
import pe.expedita.ui.LocalClaseAncho
import pe.expedita.ui.componentes.AccionMenu
import pe.expedita.ui.componentes.AccionPrincipal
import pe.expedita.ui.componentes.ChipFiltro
import pe.expedita.ui.componentes.EstadoContenido
import pe.expedita.ui.componentes.EstadoPlazo
import pe.expedita.ui.componentes.Fila
import pe.expedita.ui.componentes.PanelFormulario
import pe.expedita.ui.componentes.PlantillaLista
import pe.expedita.ui.componentes.TipoPlazo
import pe.expedita.ui.expedientes.HerramientasLista
import pe.expedita.ui.tema.ExpeditaTema
import pe.expedita.ui.tema.Iconos
import pe.expedita.ui.tema.IconosEstudio
import pe.expedita.ui.tema.tweenCorto
import pe.expedita.ui.fase2b.Pestanas
import pe.expedita.ui.fase2b.SelectorExpedienteCampo
import pe.expedita.ui.fase2b.rememberCopiar
import pe.expedita.ui.plataforma.guardarArchivo

private const val MIME_DOCX = "application/vnd.openxmlformats-officedocument.wordprocessingml.document"

private class Elegido(val id: String, val titulo: String, val contenido: String)

/**
 * RF-36 y RF-37: redactar escritos desde modelos del estudio y descargarlos en Word con membrete (Escritos.tsx).
 *
 * @param expedienteIdInicial `?exp=` de la web
 * @param textoInicial texto traído del Asistente (`state.texto`)
 * @param abrirMembrete `?membrete=1` de la web
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PantallaEscritos(
    expedienteIdInicial: Id? = null,
    textoInicial: String? = null,
    abrirMembrete: Boolean = false,
) {
    val estudio = LocalEstudio.current
    val c = estudio.c
    val d by estudio.datos.collectAsState()
    val avisar = LocalAvisar.current
    val alcance = rememberCoroutineScope()
    val copiar = rememberCopiar()
    val esAdmin = d.sesion.miembro.rol == Rol.ADMIN

    var modelos by remember { mutableStateOf<List<ModeloEscrito>>(emptyList()) }
    var pestana by remember { mutableStateOf(CategoriaModelo.ESCRITO) }
    var expId by remember { mutableStateOf(expedienteIdInicial) }
    var elegido by remember { mutableStateOf<Elegido?>(null) }
    var campo by remember { mutableStateOf(TextFieldValue(textoInicial ?: "")) }
    var editado by remember { mutableStateOf(!textoInicial.isNullOrEmpty()) }
    var editor by remember { mutableStateOf<ModeloEscrito?>(null) }
    var editorNuevo by remember { mutableStateOf<ModeloEscrito?>(null) }
    var membreteAbierto by remember { mutableStateOf(abrirMembrete) }
    var porReemplazar by remember { mutableStateOf<Elegido?>(null) }
    var porEliminar by remember { mutableStateOf<ModeloEscrito?>(null) }

    val texto = campo.text

    suspend fun cargar() {
        try {
            modelos = c.modelos.listar()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            avisar("No se pudo cargar la biblioteca")
        }
    }
    LaunchedEffect(Unit) { cargar() }

    val exp = expId?.let { d.expPorId[it] }
    fun datosPara(e: pe.expedita.domain.Expediente?) =
        datosDeExpediente(e, d.sesion.miembro.nombre, d.sesion.orgNombre, d.config.ciudad, d.hoy)

    val faltan = pendientes(texto)

    fun poner(t: String) {
        campo = TextFieldValue(t, TextRange(t.length))
    }

    fun aplicar(m: Elegido) {
        elegido = m
        poner(rellenar(m.contenido, datosPara(exp)))
        editado = false
    }

    fun usar(m: Elegido) {
        if (editado && texto.isNotBlank()) porReemplazar = m else aplicar(m)
    }

    fun cambiarExpediente(id: Id?) {
        expId = id
        val m = elegido
        if (m != null && !editado) poner(rellenar(m.contenido, datosPara(id?.let { d.expPorId[it] })))
    }

    fun insertar(contenido: String) {
        val pos = campo.selection.start.coerceIn(0, texto.length)
        val bloque = "\n${rellenar(contenido, datosPara(exp))}\n"
        campo = TextFieldValue(texto.substring(0, pos) + bloque + texto.substring(pos), TextRange(pos + bloque.length))
        editado = true
        avisar("Jurisprudencia insertada")
    }

    fun descargarWord() {
        if (texto.isBlank()) return avisar("El escrito está vacío.")
        val titulo = elegido?.titulo ?: "Escrito"
        val bytes = c.word.generar(
            texto,
            Membrete(d.config.membreteTitulo?.ifEmpty { null } ?: d.sesion.orgNombre, d.config.membreteDetalle),
            titulo,
        )
        if (!guardarArchivo(nombreArchivo(titulo, exp), MIME_DOCX, bytes)) return avisar("La descarga de archivos aún no está disponible en esta plataforma.")
        avisar(if (faltan.isNotEmpty()) "Descargado con datos por completar: ${faltan.joinToString(", ")}" else "Escrito descargado")
    }

    val muyAmplio = LocalClaseAncho.current == ClaseAncho.MUY_AMPLIO
    var busqueda by remember { mutableStateOf("") }
    var vista by remember { mutableStateOf<ItemBiblioteca?>(null) }
    var porSalir by remember { mutableStateOf(false) }
    val enEditor = elegido != null || texto.isNotEmpty()

    fun salirDelEditor() {
        elegido = null
        poner("")
        editado = false
    }

    val q = busqueda.trim().lowercase()
    val biblioteca = remember(modelos, pestana, q) {
        val base = if (pestana == CategoriaModelo.ESCRITO) MODELOS_BASE.map { ItemBiblioteca(it.id, it.titulo, it.contenido, "Incluido", null) } else emptyList()
        val propios = modelos.filter { it.categoria == pestana }.map {
            ItemBiblioteca(it.id, it.titulo, it.contenido, if (it.categoria == CategoriaModelo.JURISPRUDENCIA) "Insertar en el texto" else "Del estudio", it)
        }
        (base + propios).filter { q.isEmpty() || (it.titulo + " " + it.contenido).lowercase().contains(q) }
    }
    val nuevoModelo = { editorNuevo = ModeloEscrito(titulo = "", categoria = pestana, contenido = "") }
    fun elegirItem(it: ItemBiblioteca) {
        val m = it.modelo
        if (m != null && m.categoria == CategoriaModelo.JURISPRUDENCIA) insertar(m.contenido) else usar(Elegido(it.id, it.titulo, it.contenido))
    }

    AnimatedContent(enEditor, transitionSpec = { fadeIn(tweenCorto()) togetherWith fadeOut(tweenCorto()) }, label = "escritos") { editando ->
        if (!editando) {
            PlantillaLista(
                titulo = "Escritos",
                cantidad = biblioteca.size,
                accionPrincipal = AccionPrincipal(if (pestana == CategoriaModelo.ESCRITO) "Nuevo modelo" else "Nueva jurisprudencia", nuevoModelo, Iconos.Registrar),
                herramientas = {
                    HerramientasLista(
                        busqueda = busqueda,
                        alBuscar = { busqueda = it },
                        placeholder = "Título o contenido del modelo",
                        contador = "Elige un modelo, revisa el texto y descárgalo en Word con el membrete del estudio.",
                        filtros = {
                            ChipFiltro("Modelos", pestana == CategoriaModelo.ESCRITO, { pestana = CategoriaModelo.ESCRITO; vista = null })
                            ChipFiltro("Jurisprudencia", pestana == CategoriaModelo.JURISPRUDENCIA, { pestana = CategoriaModelo.JURISPRUDENCIA; vista = null })
                            BotonTexto("Membrete", { membreteAbierto = true })
                            BotonTexto("Empezar en blanco", { elegido = Elegido("vacio", "Escrito", ""); poner(" ") })
                        },
                    )
                },
                estado = when {
                    biblioteca.isEmpty() && q.isNotEmpty() -> EstadoContenido.Vacio("Nada coincide con tu búsqueda", icono = Iconos.Buscar)
                    biblioteca.isEmpty() -> EstadoContenido.Vacio(
                        "Aún no hay jurisprudencia guardada",
                        detalle = "Guarda aquí casaciones, plenos y criterios que usen seguido. Al elegir una, se inserta donde está el cursor.",
                        accion = AccionPrincipal("Nueva jurisprudencia", nuevoModelo),
                        icono = IconosEstudio.Escritos,
                    )
                    else -> EstadoContenido.Listo
                },
                contenido = {
                    items(biblioteca, key = { it.id }) { it ->
                        Column(Modifier.animateItem()) {
                            Fila(
                                titulo = it.titulo,
                                subtitulo = it.detalle,
                                rapidas = {
                                    if (it.modelo != null) {
                                        BotonTexto("Editar", { editor = it.modelo })
                                        if (puedeEliminar(d.sesion.miembro, it.modelo.creadoPor)) BotonDestructivo("Eliminar", { porEliminar = it.modelo })
                                    }
                                },
                                alPulsar = { if (muyAmplio) vista = it else elegirItem(it) },
                            )
                        }
                    }
                },
                detalle = {
                    val v = vista
                    if (v == null) {
                        EstadoVacio("Elige un modelo", icono = IconosEstudio.Escritos, detalle = "Verás su texto aquí antes de usarlo.")
                    } else {
                        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Text(v.titulo, style = MaterialTheme.typography.headlineSmall)
                            BotonPrimario(if (v.modelo?.categoria == CategoriaModelo.JURISPRUDENCIA) "Insertar en el texto" else "Usar este modelo", { elegirItem(v) })
                            Text(v.contenido, style = MaterialTheme.typography.bodyMedium.copy(fontFamily = ExpeditaTema.serif), color = ExpeditaTema.colores.textoCuerpo)
                        }
                    }
                },
            )
        } else {
            val m = elegido
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                Pagina {
                    Column(Modifier.padding(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Column {
                            BotonTexto("Escritos", { if (editado && texto.isNotBlank()) porSalir = true else salirDelEditor() }, Modifier.padding(top = 8.dp), icono = Iconos.Izquierda)
                            EncabezadoPagina(
                                titulo = m?.titulo ?: "Escrito",
                                descripcion = "Revisa el texto y descárgalo en Word con el membrete del estudio.",
                                acciones = { BotonPrimario("Descargar Word", ::descargarWord) },
                                accionesSecundarias = listOf(
                                    AccionMenu("Copiar texto", {
                                        copiar(texto.replace(Regex("(?m)^(>>|\\^\\^) "), "").replace("**", ""))
                                        avisar("Texto copiado")
                                    }),
                                    AccionMenu("Guardar como modelo", {
                                        editorNuevo = ModeloEscrito(
                                            titulo = if (!m?.titulo.isNullOrEmpty()) "${m!!.titulo} (copia)" else "",
                                            categoria = CategoriaModelo.ESCRITO,
                                            contenido = m?.contenido?.ifEmpty { null } ?: texto,
                                        )
                                    }),
                                    AccionMenu("Membrete", { membreteAbierto = true }),
                                ),
                                ayuda = "escritos",
                            )
                        }
                        SelectorExpedienteCampo(d, expId, { cambiarExpediente(it?.id) }, etiqueta = "Expediente (opcional)")
                        Text("Completa número, juzgado, partes y especialista.", style = MaterialTheme.typography.bodySmall, color = ExpeditaTema.colores.sello)
                        if (m != null && editado && m.id != "vacio") BotonTexto("Volver al modelo", { aplicar(m) })
                        pe.expedita.ui.componentes.EtiquetaCampo("Texto del escrito", Modifier.fillMaxWidth()) {
                            val interaccion = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                            val enfocado by interaccion.collectIsFocusedAsState()
                            pe.expedita.ui.componentes.CajaCampo(enfocado = enfocado) {
                                androidx.compose.foundation.text.BasicTextField(
                                    value = campo,
                                    onValueChange = { campo = it; if (it.text != texto) editado = true },
                                    modifier = Modifier.weight(1f).padding(vertical = 10.dp),
                                    minLines = 18,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = ExpeditaTema.serif, color = MaterialTheme.colorScheme.onSurface),
                                    cursorBrush = androidx.compose.ui.graphics.SolidColor(ExpeditaTema.colores.sello),
                                    interactionSource = interaccion,
                                )
                            }
                        }
                        Text(
                            ">> derecha · ^^ centro · **negrita**",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = ExpeditaTema.mono.fontFamily),
                            color = ExpeditaTema.colores.grafito,
                        )
                        if (faltan.isNotEmpty()) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                                Text("Por completar:", style = MaterialTheme.typography.bodySmall, color = ExpeditaTema.colores.grafito)
                                for (f in faltan) {
                                    EstadoPlazo(TipoPlazo.HOY, f)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (porSalir) {
        Confirmar(
            "Se descartará el texto que estás editando. ¿Continuar?",
            alConfirmar = { porSalir = false; salirDelEditor() },
            alCancelar = { porSalir = false },
        )
    }

    porReemplazar?.let { m ->
        Confirmar(
            "Se reemplazará el texto que estás editando. ¿Continuar?",
            alConfirmar = { porReemplazar = null; aplicar(m) },
            alCancelar = { porReemplazar = null },
        )
    }
    porEliminar?.let { m ->
        Confirmar(
            "¿Eliminar «${m.titulo}» de la biblioteca?",
            etiqueta = "Eliminar",
            destructivo = true,
            alConfirmar = {
                porEliminar = null
                alcance.launch {
                    try {
                        c.modelos.eliminar(m.id)
                        cargar()
                        avisar("Eliminado de la biblioteca")
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        avisar("No se pudo eliminar")
                    }
                }
            },
            alCancelar = { porEliminar = null },
        )
    }
    (editor ?: editorNuevo)?.let { m ->
        EditorModelo(m, alCerrar = { editor = null; editorNuevo = null }, alGuardado = { cargar() })
    }
    if (membreteAbierto) EditorMembrete(puedeEditar = esAdmin, alCerrar = { membreteAbierto = false })
}

/** Una fila de la biblioteca: un modelo incluido (sin [modelo]) o uno del estudio. */
private class ItemBiblioteca(val id: String, val titulo: String, val contenido: String, val detalle: String, val modelo: ModeloEscrito?)

@Composable
private fun EditorModelo(inicial: ModeloEscrito, alCerrar: () -> Unit, alGuardado: suspend () -> Unit) {
    val estudio = LocalEstudio.current
    val avisar = LocalAvisar.current
    val alcance = rememberCoroutineScope()
    var titulo by remember { mutableStateOf(inicial.titulo) }
    var categoria by remember { mutableStateOf(inicial.categoria) }
    var contenido by remember { mutableStateOf(inicial.contenido) }
    var ocupado by remember { mutableStateOf(false) }

    fun guardar() {
        if (titulo.isBlank()) return avisar("Ponle un título.")
        ocupado = true
        alcance.launch {
            try {
                if (inicial.id.isNotEmpty()) {
                    estudio.c.modelos.actualizar(
                        inicial.id,
                        Cambios<ModeloEscrito>()
                            .fijar("titulo", titulo.trim())
                            .fijar("categoria", JsonPrimitive(if (categoria == CategoriaModelo.ESCRITO) "escrito" else "jurisprudencia"))
                            .fijar("contenido", contenido),
                    )
                } else {
                    estudio.c.modelos.crear(ModeloEscrito(titulo = titulo.trim(), categoria = categoria, contenido = contenido))
                }
                alGuardado()
                avisar("Guardado en la biblioteca")
                alCerrar()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                avisar("No se pudo guardar")
            } finally {
                ocupado = false
            }
        }
    }

    PanelFormulario(
        abierto = true,
        titulo = if (inicial.id.isNotEmpty()) "Editar" else "Agregar a la biblioteca",
        alCerrar = { if (!ocupado) alCerrar() },
        guardarTexto = if (ocupado) "Guardando…" else "Guardar",
        guardarHabilitado = !ocupado && titulo.isNotBlank(),
        alGuardar = ::guardar,
    ) {
        Text("Lo verá todo el estudio.", style = MaterialTheme.typography.bodySmall, color = ExpeditaTema.colores.sello)
        CampoTexto(titulo, { titulo = it }, "Título", marcador = "Ej.: Pedido de embargo")
        Selector(
            "Tipo",
            categoria,
            listOf(CategoriaModelo.ESCRITO, CategoriaModelo.JURISPRUDENCIA),
            { if (it == CategoriaModelo.ESCRITO) "Modelo de escrito" else "Jurisprudencia" },
        ) { categoria = it }
        CampoTexto(
            contenido,
            { contenido = it },
            "Contenido",
            lineas = 10,
            maxLineas = 18,
            serif = true,
            ayuda = "Datos que se completan solos: " + VARIABLES.keys.joinToString(", ") { "{{$it}}" } + ".",
        )
    }
}

@Composable
private fun EditorMembrete(puedeEditar: Boolean, alCerrar: () -> Unit) {
    val estudio = LocalEstudio.current
    val d by estudio.datos.collectAsState()
    val avisar = LocalAvisar.current
    val alcance = rememberCoroutineScope()
    var titulo by remember { mutableStateOf(d.config.membreteTitulo ?: d.sesion.orgNombre) }
    var detalle by remember { mutableStateOf(d.config.membreteDetalle ?: "") }
    var ciudad by remember { mutableStateOf(d.config.ciudad ?: "Lima") }
    var ocupado by remember { mutableStateOf(false) }

    fun guardar() {
        ocupado = true
        alcance.launch {
            try {
                estudio.c.config.guardar(
                    Cambios<ConfigOrg>()
                        .fijar("membrete_titulo", titulo.trim())
                        .fijar("membrete_detalle", detalle.trim())
                        .fijar("ciudad", ciudad.trim().ifEmpty { "Lima" }),
                )
                estudio.recargar("config")
                avisar("Membrete guardado")
                alCerrar()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                avisar("No se pudo guardar")
            } finally {
                ocupado = false
            }
        }
    }

    PanelFormulario(
        abierto = true,
        titulo = "Membrete del estudio",
        alCerrar = { if (!ocupado) alCerrar() },
        guardarTexto = if (ocupado) "Guardando…" else "Guardar",
        guardarHabilitado = puedeEditar && !ocupado,
        alGuardar = ::guardar,
    ) {
        Text("Aparece arriba de cada página de los escritos en Word.", style = MaterialTheme.typography.bodySmall, color = ExpeditaTema.colores.sello)
        // Vista previa
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(pe.expedita.ui.tema.ExpeditaTema.colores.hoja).border(1.dp, pe.expedita.ui.tema.ExpeditaTema.colores.linea, RoundedCornerShape(8.dp)).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(titulo.ifEmpty { "Nombre del estudio" }, color = pe.expedita.ui.tema.ExpeditaTema.colores.tinta, style = MaterialTheme.typography.titleLarge)
            Text(
                detalle.ifEmpty { "Dirección · teléfono · correo" },
                style = MaterialTheme.typography.labelSmall,
                color = pe.expedita.ui.tema.ExpeditaTema.colores.grafito,
            )
        }
        CampoTexto(titulo, { titulo = it }, "Nombre", habilitado = puedeEditar)
        CampoTexto(detalle, { detalle = it }, "Datos de contacto (opcional)", lineas = 3, ayuda = "Una línea por renglón: dirección, teléfono, correo.", habilitado = puedeEditar)
        CampoTexto(ciudad, { ciudad = it }, "Ciudad", ayuda = "Para la fecha al final del escrito.", habilitado = puedeEditar)
        if (!puedeEditar) Text("Solo un administrador puede cambiar el membrete.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
