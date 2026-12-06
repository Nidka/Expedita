package pe.expedita.ui.ajustes

import pe.expedita.ui.esCompacto
import pe.expedita.ui.componentes.BotonDestructivo
import pe.expedita.ui.componentes.BotonPrimario
import pe.expedita.ui.componentes.BotonTexto
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import pe.expedita.application.Invitacion
import pe.expedita.domain.Miembro
import pe.expedita.domain.Rol
import pe.expedita.ui.LocalAvisar
import pe.expedita.ui.LocalEstudio
import pe.expedita.ui.componentes.Selector
import pe.expedita.ui.componentes.Separador
import pe.expedita.ui.componentes.Tarjeta
import pe.expedita.ui.fase2b.CampoTexto
import pe.expedita.ui.fase2b.Dialogo
import pe.expedita.ui.fase2b.TituloTarjeta

private fun nombreRol(r: Rol) = if (r == Rol.ADMIN) "Administrador" else "Abogado"

@Composable
internal fun PestanaEquipo() {
    val estudio = LocalEstudio.current
    val d by estudio.datos.collectAsState()
    val c = estudio.c
    val avisar = LocalAvisar.current
    val alcance = rememberCoroutineScope()
    var miembros by remember { mutableStateOf<List<Miembro>>(emptyList()) }
    var invs by remember { mutableStateOf<List<Invitacion>>(emptyList()) }
    var email by remember { mutableStateOf("") }
    var nombre by remember { mutableStateOf("") }
    var rol by remember { mutableStateOf(Rol.ABOGADO) }
    var quitando by remember { mutableStateOf<Miembro?>(null) }

    suspend fun cargar() {
        try {
            miembros = c.equipo.miembros()
            invs = c.equipo.invitaciones()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            avisar(e.message ?: "No se pudo cargar el equipo")
        }
    }
    LaunchedEffect(Unit) { cargar() }

    fun accion(f: suspend () -> Unit) {
        alcance.launch {
            try {
                f()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                avisar(e.message ?: "No se pudo completar")
            }
        }
    }

    quitando?.let { q ->
        Dialogo(
            titulo = "¿Quitar a ${q.nombre} del estudio?",
            descripcion = "Dejará de ver los expedientes de inmediato. Las acciones que registró se conservan. Puedes volver a invitarla cuando quieras.",
            alCerrar = { quitando = null },
            botones = {
                BotonTexto("Cancelar", { quitando = null })
                BotonDestructivo("Quitar acceso", {
                        accion {
                            c.equipo.quitarMiembro(q.id)
                            avisar("${q.nombre} ya no tiene acceso al estudio")
                            quitando = null
                            cargar()
                        }
                })
            },
        ) {}
    }

    PanelesAjustes(
        {
            Tarjeta {
                TituloTarjeta("Miembros")
                for (m in miembros) {
                    val yo = m.userId == d.sesion.miembro.userId
                    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val compacto = esCompacto()
                        val controles: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {
                            Selector(
                                "Rol",
                                m.rol,
                                listOf(Rol.ADMIN, Rol.ABOGADO),
                                ::nombreRol,
                                if (compacto) Modifier.weight(1f) else Modifier.width(150.dp),
                                habilitado = !yo,
                            ) { r -> accion { c.equipo.cambiarRol(m.id, r); avisar("Rol actualizado"); cargar() } }
                            if (!yo) BotonDestructivo("Quitar", { quitando = m })
                        }
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Column(Modifier.weight(1f)) {
                                Text(m.nombre, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                                Text(m.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                            }
                            if (!compacto) controles()
                        }
                        if (compacto) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) { controles() }
                    }
                    Separador()
                }
            }
        },
        {
            Tarjeta {
                TituloTarjeta("Invitar", "La persona entra con su correo (enlace o contraseña). No se envía nada automáticamente: avísale tú.")
                CampoTexto(email, { email = it }, "Correo", teclado = KeyboardType.Email)
                CampoTexto(nombre, { nombre = it }, "Nombre")
                Selector("Rol", rol, listOf(Rol.ABOGADO, Rol.ADMIN), ::nombreRol, Modifier.fillMaxWidth()) { rol = it }
                Text(
                    if (rol == Rol.ADMIN) "Todo, incluidos ajustes, equipo, historial de cambios y eliminar registros."
                    else "Registra y edita todo; solo elimina las acciones y modelos que creó.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                BotonPrimario("Invitar", {
                        accion {
                            c.equipo.invitar(Invitacion(email = email.trim(), nombre = nombre.trim(), rol = rol))
                            avisar("Invitación guardada. ${email.trim()} entrará al estudio la primera vez que inicie sesión.")
                            email = ""
                            nombre = ""
                            cargar()
                        }
                    }, habilitado = email.isNotBlank() && nombre.isNotBlank())
                if (invs.isNotEmpty()) {
                    Separador()
                    for (i in invs) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("${i.nombre} · ${i.email} · ${i.rol.valor}", Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, maxLines = 2)
                            BotonTexto("Quitar", { accion { c.equipo.quitarInvitacion(i.id); cargar() } })
                        }
                    }
                }
            }
        },
    )
}
