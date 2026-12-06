package pe.expedita.application.casosuso

import pe.expedita.application.Contenedor
import pe.expedita.domain.expediente.ExpedienteImportado

data class ResultadoImportar(val creados: Int, val omitidos: List<String>)

/** RF-03: crea los expedientes nuevos y omite los que ya existen (por número). */
suspend fun importarExpedientes(c: Contenedor, expedientes: List<ExpedienteImportado>): ResultadoImportar {
    val existentes = c.expedientes.listar().map { it.numero }.toSet()
    val nuevos = expedientes.filter { it.numero !in existentes }
    if (nuevos.isNotEmpty()) c.expedientes.crearVarios(nuevos.map { it.aExpediente() })
    return ResultadoImportar(nuevos.size, expedientes.filter { it.numero in existentes }.map { it.numero })
}
