package pe.expedita.ui.expedientes

import pe.expedita.ui.componentes.CampoTextoLargo
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import pe.expedita.application.Cambios
import pe.expedita.domain.Expediente
import pe.expedita.domain.plazos.VIAS
import pe.expedita.domain.plazos.ViaId
import pe.expedita.ui.LocalAvisar
import pe.expedita.ui.LocalEstudio
import pe.expedita.ui.componentes.FilaCampos
import pe.expedita.ui.componentes.PanelFormulario
import pe.expedita.ui.componentes.Selector

/** «Editar datos» de la ficha (EditarExpediente de FichaExpediente.tsx). Cambiar la materia lo mueve de carpeta. */
@Composable
fun EditarExpediente(exp: Expediente, alCerrar: () -> Unit) {
    val estudio = LocalEstudio.current
    val d by estudio.datos.collectAsState()
    val avisar = LocalAvisar.current
    val scope = rememberCoroutineScope()
    var codigo by remember { mutableStateOf(exp.codigo ?: "") }
    var materia by remember { mutableStateOf(exp.materia ?: "") }
    var via by remember { mutableStateOf(exp.via) }
    var etapa by remember { mutableStateOf(exp.etapa ?: "") }
    var cliente by remember { mutableStateOf(exp.cliente ?: "") }
    var demandante by remember { mutableStateOf(exp.demandante ?: "") }
    var demandado by remember { mutableStateOf(exp.demandado ?: "") }
    var organo by remember { mutableStateOf(exp.organo ?: "") }
    var especialista by remember { mutableStateOf(exp.especialista ?: "") }
    var distrito by remember { mutableStateOf(exp.distrito ?: "") }
    var actuacion by remember { mutableStateOf(exp.actuacionPendiente ?: "") }
    var estadoProceso by remember { mutableStateOf(exp.estadoProceso ?: "") }
    var notas by remember { mutableStateOf(exp.notas ?: "") }
    var guardando by remember { mutableStateOf(false) }
    val materias = remember(d.expedientes) { d.expedientes.mapNotNull { it.materia?.ifEmpty { null } }.distinct().sorted() }

    fun guardar() {
        guardando = true
        scope.launch {
            try {
                fun String.o(): String? = trim().ifEmpty { null }
                estudio.c.expedientes.actualizar(
                    exp.id,
                    Cambios<Expediente>()
                        .fijar("codigo", codigo.o())
                        .fijar("materia", materia.o())
                        .fijar("via", via.id)
                        .fijar("etapa", etapa.o())
                        .fijar("cliente", cliente.o())
                        .fijar("demandante", demandante.o())
                        .fijar("demandado", demandado.o())
                        .fijar("organo", organo.o())
                        .fijar("especialista", especialista.o())
                        .fijar("distrito", distrito.o())
                        .fijar("actuacion_pendiente", actuacion.o())
                        .fijar("estado_proceso", estadoProceso.o())
                        .fijar("notas", notas.o()),
                )
                avisar("Expediente actualizado")
                alCerrar()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                avisar(e.message ?: "No se pudo guardar.")
            } finally {
                guardando = false
            }
        }
    }

    @Composable
    fun texto(valor: String, alCambiar: (String) -> Unit, etiqueta: String) =
        CampoTexto(valor, alCambiar, etiqueta, Modifier.fillMaxWidth())

    PanelFormulario(
        abierto = true,
        titulo = "Editar expediente",
        alCerrar = { if (!guardando) alCerrar() },
        guardarTexto = if (guardando) "Guardando…" else "Guardar cambios",
        guardarHabilitado = !guardando,
        alGuardar = ::guardar,
    ) {
        Text("Cambia la materia para moverlo de carpeta.", style = MaterialTheme.typography.bodySmall, color = ExpeditaTema.colores.sello)
        texto(codigo, { codigo = it }, "Código interno")
        CampoTexto(
            materia, { materia = it }, "Materia (carpeta)", Modifier.fillMaxWidth(),
            ayuda = if (materias.isNotEmpty()) "Existentes: ${materias.joinToString(", ")}" else null,
        )
        Selector("Vía procesal", via, VIAS.values.map { it.id }, { VIAS[it]?.nombre ?: it.id }, Modifier.fillMaxWidth()) { v: ViaId ->
            via = v
            if (etapa !in (VIAS[v]?.etapas ?: emptyList())) etapa = ""
        }
        Selector("Etapa", etapa, listOf("") + (VIAS[via]?.etapas ?: emptyList()), { it.ifEmpty { "Sin etapa" } }, Modifier.fillMaxWidth()) { etapa = it }
        FilaCampos {
            texto(cliente, { cliente = it }, "Cliente")
            texto(organo, { organo = it }, "Juzgado / órgano")
        }
        FilaCampos {
            texto(demandante, { demandante = it }, "Demandante")
            texto(demandado, { demandado = it }, "Demandado")
        }
        FilaCampos {
            texto(especialista, { especialista = it }, "Especialista")
            texto(distrito, { distrito = it }, "Distrito judicial")
        }
        texto(actuacion, { actuacion = it }, "Actuación pendiente")
        texto(estadoProceso, { estadoProceso = it }, "Estado del proceso (cuadro)")
        CampoTextoLargo(notas, { notas = it }, "Notas", minLineas = 3)
    }
}
