package pe.expedita.ui.primerospasos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import pe.expedita.domain.OrigenAccion
import pe.expedita.domain.Rol
import pe.expedita.domain.guia.ConfigGuia
import pe.expedita.domain.guia.EstadoParaGuia
import pe.expedita.domain.guia.PasoGuia
import pe.expedita.domain.guia.PasoId
import pe.expedita.domain.guia.pasosDeLaGuia
import pe.expedita.domain.guia.progreso
import pe.expedita.domain.guia.siguientePaso
import pe.expedita.infrastructure.almacenLocalPlataforma
import pe.expedita.ui.LocalEstudio
import pe.expedita.ui.LocalSesionApp
import pe.expedita.ui.cuenta.CLAVE_DEFINIDA

/**
 * Estado de la guía de primeros pasos (guia.ts). Lo que se detecta sale de los datos; lo que se marca a mano
 * se guarda en el dispositivo (es solo una ayuda visual, no un dato del estudio).
 */
private val version = MutableStateFlow(0)
private val solicitudesRecorrido = MutableStateFlow(0)

private fun claveMarcados(org: String, usuario: String) = "expedita:guia:$org:$usuario"
private fun claveOculta(org: String, usuario: String) = "expedita:guia-oculta:$org:$usuario"

internal fun leerLocal(clave: String): String? = runCatching { almacenLocalPlataforma().leer(clave) }.getOrNull()

internal fun escribirLocal(clave: String, valor: String?) {
    runCatching {
        val a = almacenLocalPlataforma()
        if (valor == null) a.quitar(clave) else a.escribir(clave, valor)
    }
    version.update { it + 1 }
}

private fun marcadosDe(org: String, usuario: String): Set<String> =
    leerLocal(claveMarcados(org, usuario))?.split(',')?.filter { it.isNotEmpty() }?.toSet() ?: emptySet()

/** Marca un paso desde cualquier parte (p. ej. al copiar la dirección del calendario). */
fun marcarPaso(org: String, usuario: String, id: PasoId, hecho: Boolean = true) {
    val s = marcadosDe(org, usuario).toMutableSet()
    if (hecho) s.add(id.id) else s.remove(id.id)
    escribirLocal(claveMarcados(org, usuario), s.joinToString(","))
}

/** Abre el recorrido de bienvenida (lo escucha [DialogoBienvenida], que va en el Shell). */
fun abrirRecorrido() {
    solicitudesRecorrido.update { it + 1 }
}

internal val recorridoSolicitado get() = solicitudesRecorrido

class Guia(
    val pasos: List<PasoGuia>,
    val hechos: Int,
    val total: Int,
    val completo: Boolean,
    val siguiente: PasoGuia?,
    val esAdmin: Boolean,
    val oculta: Boolean,
    val marcar: (PasoId, Boolean) -> Unit,
    val ocultar: (Boolean) -> Unit,
)

@Composable
fun rememberGuia(): Guia {
    val estudio = LocalEstudio.current
    val demo = LocalSesionApp.current.demo
    val d by estudio.datos.collectAsState()
    val miembro = d.sesion.miembro
    val esAdmin = miembro.rol == Rol.ADMIN
    val v by version.collectAsState()
    var equipo by remember { mutableStateOf(0 to 0) }

    LaunchedEffect(esAdmin, v) {
        if (!esAdmin) return@LaunchedEffect
        try {
            val m = estudio.c.equipo.miembros()
            val i = estudio.c.equipo.invitaciones()
            equipo = m.size to i.size
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }

    // `v` fuerza la relectura cuando cambia una marca
    val marcados = remember(miembro.orgId, miembro.userId, v) { marcadosDe(miembro.orgId, miembro.userId) }
    val oculta = remember(miembro.orgId, miembro.userId, v) { leerLocal(claveOculta(miembro.orgId, miembro.userId)) == "1" }

    val pasos = pasosDeLaGuia(
        EstadoParaGuia(
            esAdmin = esAdmin,
            expedientes = d.expedientes.size,
            miembros = if (equipo.first == 0) 1 else equipo.first,
            invitaciones = equipo.second,
            accionesPropias = d.acciones.count { it.creadoPor == miembro.userId || (demo && it.origen == OrigenAccion.MANUAL) },
            claveDefinida = demo || leerLocal(CLAVE_DEFINIDA) == "1",
            config = ConfigGuia(
                membreteTitulo = d.config.membreteTitulo,
                sinoe = !d.config.gmailUrl.isNullOrEmpty() || d.notificaciones.any { it.origen == pe.expedita.domain.OrigenNotificacion.GMAIL },
                driveUrl = d.config.driveUrl,
                diasInhabiles = d.config.diasInhabiles,
            ),
            marcados = marcados,
        ),
    )
    val p = progreso(pasos)
    return Guia(
        pasos = pasos,
        hechos = p.hechos,
        total = p.total,
        completo = p.completo,
        siguiente = siguientePaso(pasos),
        esAdmin = esAdmin,
        oculta = oculta,
        marcar = { id, hecho -> marcarPaso(miembro.orgId, miembro.userId, id, hecho) },
        ocultar = { oc -> escribirLocal(claveOculta(miembro.orgId, miembro.userId), if (oc) "1" else null) },
    )
}
