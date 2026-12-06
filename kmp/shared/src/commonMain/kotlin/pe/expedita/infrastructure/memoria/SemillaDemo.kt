package pe.expedita.infrastructure.memoria

import pe.expedita.application.Contenedor
import pe.expedita.domain.*
import pe.expedita.domain.plazos.CalendarioHabil
import pe.expedita.domain.plazos.FERIADOS_NACIONALES
import pe.expedita.domain.plazos.ViaId
import pe.expedita.domain.shared.sumarDias

/** Datos ficticios para el modo demo. No corresponden a clientes reales. */
suspend fun sembrarDemo(c: Contenedor) {
    if (c.expedientes.listar().isNotEmpty()) return
    val hoy = c.reloj.hoy()
    val cal = CalendarioHabil(FERIADOS_NACIONALES)
    fun habil(n: Int) = cal.sumarHabiles(hoy, n)
    val exps = c.expedientes.crearVarios(
        listOf(
            Expediente(
                numero = "01234-2025-0-1801-JR-LA-05",
                codigo = "LA-01",
                via = ViaId.LAB_ORD,
                etapa = "Audiencia de juzgamiento",
                estado = EstadoExpediente.ACTIVO,
                distrito = "Lima",
                organo = "5° Juzgado Especializado de Trabajo Permanente",
                especialista = "Especialista A",
                demandante = "María Pérez (ficticio)",
                demandado = "Empresa Ejemplo S.A.C.",
                cliente = "María Pérez (ficticio)",
                materia = "Beneficios sociales",
                estadoProceso = "En proceso",
                ultimoActo = "Resolución que programa audiencia",
                fechaUltimoActo = sumarDias(hoy, -12),
                actuacionPendiente = "I.P",
            ),
            Expediente(
                numero = "00456-2024-0-1801-JP-LA-02",
                codigo = "LA-02",
                via = ViaId.LAB_ORD,
                etapa = "Sentencia",
                estado = EstadoExpediente.ACTIVO,
                distrito = "Lima",
                organo = "2° Juzgado de Paz Letrado Laboral",
                demandante = "Juan Torres (ficticio)",
                demandado = "Comercial Demo E.I.R.L.",
                cliente = "Juan Torres (ficticio)",
                materia = "Asignación familiar",
                estadoProceso = "Espera de Sentencia",
                fechaUltimoActo = sumarDias(hoy, -45),
            ),
            Expediente(
                numero = "07890-2023-0-1601-JR-CI-03",
                codigo = "CI-01",
                via = ViaId.CIV_CON,
                etapa = "Probatoria",
                estado = EstadoExpediente.ACTIVO,
                distrito = "La Libertad",
                organo = "3° Juzgado Civil de Trujillo",
                demandante = "Inversiones Norte (ficticio)",
                demandado = "Constructora Demo S.A.",
                cliente = "Inversiones Norte (ficticio)",
                materia = "Obligación de dar suma de dinero",
                fechaUltimoActo = sumarDias(hoy, -100),
            ),
            Expediente(
                numero = "03311-2025-0-1801-JR-LA-12",
                codigo = "LA-03",
                via = ViaId.LAB_ORD,
                etapa = "Postulatoria",
                estado = EstadoExpediente.ACTIVO,
                distrito = "Lima",
                organo = "12° Juzgado de Trabajo Transitorio",
                cliente = "Rosa Quispe (ficticio)",
                demandante = "Rosa Quispe (ficticio)",
                demandado = "Servicios Demo S.A.",
                materia = "Desnaturalización de contrato",
                actuacionPendiente = "Verificar admisión de la demanda",
                fechaUltimoActo = sumarDias(hoy, -20),
            ),
        ),
    )
    c.notificaciones.crear(
        Notificacion(
            expedienteId = exps[0].id,
            numero = exps[0].numero,
            asunto = "Resolución N.° 4: Traslado de escrito",
            recibido = sumarDias(hoy, -2),
            casilla = true,
            estado = EstadoNotificacion.PENDIENTE,
            origen = OrigenNotificacion.MANUAL,
            vencimiento = habil(2),
        ),
    )
    c.acciones.crear(
        Accion(
            expedienteId = exps[1].id,
            fecha = sumarDias(hoy, -10),
            tipo = TipoAccion.PEDIDO_DE_SENTENCIA,
            descripcion = "Se presentó escrito solicitando se expida sentencia.",
            responsable = "Usuario demo",
            cargo = "4521-2026",
            proxima = "Revisar CEJ si se expidió sentencia",
            proximaFecha = habil(4),
            proximaCumplida = false,
            origen = OrigenAccion.MANUAL,
        ),
    )
    c.audiencias.crear(
        Audiencia(
            expedienteId = exps[0].id,
            tipo = TipoAudiencia.JUZGAMIENTO,
            fecha = habil(3),
            hora = "09:30",
            modalidad = ModalidadAudiencia.VIRTUAL,
            estado = EstadoAudiencia.PROGRAMADA,
            lugar = "Google Meet (enlace del juzgado)",
            responsable = "Usuario demo",
        ),
    )
}
