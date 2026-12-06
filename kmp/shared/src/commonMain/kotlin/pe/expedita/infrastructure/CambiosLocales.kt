package pe.expedita.infrastructure

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.merge
import pe.expedita.application.*
import pe.expedita.domain.*

/**
 * Las escrituras propias se reflejan al instante, sin depender de que Realtime devuelva el evento
 * (puede tardar, perder la conexión o no enviar los borrados filtrados). Realtime sigue trayendo
 * los cambios de los demás usuarios.
 *
 * Cada repositorio se envuelve con un decorador que avisa tras cada escritura (las lecturas no avisan).
 * Se envuelven los mismos repositorios que en la versión web: expedientes, acciones, notificaciones,
 * audiencias, visitas, juzgados y config.
 */
fun conCambiosLocales(c: Contenedor): Contenedor {
    val locales = MutableSharedFlow<String>(extraBufferCapacity = 256)
    fun avisar(tabla: String) {
        locales.tryEmit(tabla)
    }

    val remoto = c.cambios
    val cambios = object : CanalCambios {
        override fun suscribir(tablas: List<String>): Flow<String> =
            merge(locales.filter { it in tablas }, remoto.suscribir(tablas))
    }
    return c.copy(
        cambios = cambios,
        expedientes = ExpedientesAvisa(c.expedientes) { avisar("expedientes") },
        acciones = AccionesAvisa(c.acciones) { avisar("acciones") },
        notificaciones = RepoAvisa(c.notificaciones) { avisar("notificaciones") },
        audiencias = RepoAvisa(c.audiencias) { avisar("audiencias") },
        visitas = VisitasAvisa(c.visitas) { avisar("visitas") },
        juzgados = JuzgadosAvisa(c.juzgados) { avisar("juzgados") },
        config = ConfigAvisa(c.config) { avisar("config") },
    )
}

private class RepoAvisa<T : Any>(private val r: Repositorio<T>, private val aviso: () -> Unit) : Repositorio<T> by r {
    override suspend fun crear(datos: T): T = r.crear(datos).also { aviso() }
    override suspend fun crearVarios(datos: List<T>): List<T> = r.crearVarios(datos).also { aviso() }
    override suspend fun actualizar(id: Id, cambios: Cambios<T>): T = r.actualizar(id, cambios).also { aviso() }
    override suspend fun eliminar(id: Id) {
        r.eliminar(id)
        aviso()
    }
}

private class ExpedientesAvisa(private val r: ExpedienteRepo, private val aviso: () -> Unit) : ExpedienteRepo by r {
    override suspend fun crear(datos: Expediente): Expediente = r.crear(datos).also { aviso() }
    override suspend fun crearVarios(datos: List<Expediente>): List<Expediente> = r.crearVarios(datos).also { aviso() }
    override suspend fun actualizar(id: Id, cambios: Cambios<Expediente>): Expediente = r.actualizar(id, cambios).also { aviso() }
    override suspend fun eliminar(id: Id) {
        r.eliminar(id)
        aviso()
    }
}

private class AccionesAvisa(private val r: AccionRepo, private val aviso: () -> Unit) : AccionRepo by r {
    override suspend fun crear(datos: Accion): Accion = r.crear(datos).also { aviso() }
    override suspend fun crearVarios(datos: List<Accion>): List<Accion> = r.crearVarios(datos).also { aviso() }
    override suspend fun actualizar(id: Id, cambios: Cambios<Accion>): Accion = r.actualizar(id, cambios).also { aviso() }
    override suspend fun eliminar(id: Id) {
        r.eliminar(id)
        aviso()
    }

    override suspend fun cumplirProximasAbiertas(expedienteId: Id, excepto: Id?) {
        r.cumplirProximasAbiertas(expedienteId, excepto)
        aviso()
    }
}

private class VisitasAvisa(private val r: VisitaRepo, private val aviso: () -> Unit) : VisitaRepo by r {
    override suspend fun crear(datos: Visita): Visita = r.crear(datos).also { aviso() }
    override suspend fun crearVarios(datos: List<Visita>): List<Visita> = r.crearVarios(datos).also { aviso() }
    override suspend fun actualizar(id: Id, cambios: Cambios<Visita>): Visita = r.actualizar(id, cambios).also { aviso() }
    override suspend fun eliminar(id: Id) {
        r.eliminar(id)
        aviso()
    }

    override suspend fun crearConItems(visita: Visita, items: List<NuevoVisitaItem>): Visita = r.crearConItems(visita, items).also { aviso() }
    override suspend fun actualizarItem(id: Id, cambios: Cambios<VisitaItem>) {
        r.actualizarItem(id, cambios)
        aviso()
    }
}

private class JuzgadosAvisa(private val r: JuzgadoRepo, private val aviso: () -> Unit) : JuzgadoRepo by r {
    override suspend fun guardarSede(clave: String, nombre: String, sede: String) {
        r.guardarSede(clave, nombre, sede)
        aviso()
    }
}

private class ConfigAvisa(private val r: ConfigRepo, private val aviso: () -> Unit) : ConfigRepo by r {
    override suspend fun guardar(cambios: Cambios<ConfigOrg>): ConfigOrg = r.guardar(cambios).also { aviso() }
}
