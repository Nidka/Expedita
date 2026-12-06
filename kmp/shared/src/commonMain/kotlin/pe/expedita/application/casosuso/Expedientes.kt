package pe.expedita.application.casosuso

import pe.expedita.application.Contenedor
import pe.expedita.application.ErrorDeNegocio
import pe.expedita.domain.EstadoExpediente
import pe.expedita.domain.Expediente
import pe.expedita.domain.expediente.parsearNumeroExpediente
import pe.expedita.domain.plazos.viaPorEspecialidad

data class AgregarExpedienteCmd(
    val numero: String,
    val codigo: String? = null,
    val cliente: String? = null,
    val materia: String? = null,
    val organo: String? = null,
)

/** Deduce el nombre del distrito judicial a partir de otros expedientes con el mismo código (p. ej. 1801). */
fun distritoConocido(numero: String, expedientes: List<Expediente>): String? {
    val n = parsearNumeroExpediente(numero) ?: return null
    return expedientes.firstOrNull { !it.distrito.isNullOrEmpty() && parsearNumeroExpediente(it.numero)?.distrito == n.distrito }?.distrito
}

private fun String?.recortado(): String? = this?.trim()?.ifEmpty { null }

/** Alta rápida: basta el número; la vía se deduce de la especialidad. */
suspend fun agregarExpediente(c: Contenedor, cmd: AgregarExpedienteCmd): Expediente {
    val n = parsearNumeroExpediente(cmd.numero)
        ?: throw ErrorDeNegocio("El número no tiene el formato del Poder Judicial: 00000-0000-0-0000-XX-XX-00.")
    if (c.expedientes.porNumero(n.valor) != null) throw ErrorDeNegocio("Ese expediente ya está registrado.")
    val todos = c.expedientes.listar()
    return c.expedientes.crear(
        Expediente(
            numero = n.valor,
            codigo = cmd.codigo.recortado(),
            cliente = cmd.cliente.recortado(),
            materia = cmd.materia.recortado(),
            organo = cmd.organo.recortado(),
            distrito = distritoConocido(n.valor, todos),
            via = viaPorEspecialidad(n.especialidad),
            etapa = "Postulatoria",
            estado = EstadoExpediente.ACTIVO,
            origen = "Alta manual",
        ),
    )
}
