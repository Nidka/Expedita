package pe.expedita.ui.tema

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** Iconos de trazo (estilo Lucide, licencia ISC) dibujados como vectores propios: sin depender de material-icons. */
private fun icono(nombre: String, vararg trazos: String): ImageVector =
    ImageVector.Builder(nombre, 24.dp, 24.dp, 24f, 24f).apply {
        for (t in trazos) {
            addPath(
                pathData = addPathNodes(t),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
    }.build()

object Iconos {
    val Hoy: ImageVector = icono(
        "Hoy",
        "M12 2v8", "M4.93 10.93l1.41 1.41", "M2 18h2", "M20 18h2", "M19.07 10.93l-1.41 1.41", "M22 22H2",
        "M16 6l-4 4-4-4", "M16 18a4 4 0 0 0-8 0",
    )
    val Agenda: ImageVector = icono(
        "Agenda",
        "M8 2v4", "M16 2v4", "M3 10h18", "M5 4h14a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z",
    )
    val Expedientes: ImageVector = icono(
        "Expedientes",
        "M20 20a2 2 0 0 0 2-2V8a2 2 0 0 0-2-2h-7.9a2 2 0 0 1-1.69-.9L9.6 3.9A2 2 0 0 0 7.93 3H4a2 2 0 0 0-2 2v13a2 2 0 0 0 2 2Z",
    )
    val Registrar: ImageVector = icono(
        "Registrar",
        "M12 20h9",
        "M16.376 3.622a1 1 0 0 1 3.002 3.002L7.368 18.635a2 2 0 0 1-.855.506l-2.872.838a.5.5 0 0 1-.62-.62l.838-2.872a2 2 0 0 1 .506-.854z",
    )
    val Buscar: ImageVector = icono("Buscar", "M21 21l-4.34-4.34", "M11 19a8 8 0 1 0 0-16 8 8 0 0 0 0 16z")
    val Check: ImageVector = icono("Check", "M20 6L9 17l-5-5")
    val Cerrar: ImageVector = icono("Cerrar", "M18 6L6 18", "M6 6l12 12")
    val Alerta: ImageVector = icono("Alerta", "M12 22a10 10 0 1 0 0-20 10 10 0 0 0 0 20z", "M12 8v4", "M12 16h.01")
    val Posponer: ImageVector = icono("Posponer", "M12 6v6l4 2", "M12 22a10 10 0 1 0 0-20 10 10 0 0 0 0 20z")
    val Izquierda: ImageVector = icono("Izquierda", "M15 18l-6-6 6-6")
    val Derecha: ImageVector = icono("Derecha", "M9 18l6-6-6-6")
    val Abajo: ImageVector = icono("Abajo", "M6 9l6 6 6-6")
    val Mas: ImageVector = icono("Mas", "M12 12h.01", "M19 12h.01", "M5 12h.01")
    val Ojo: ImageVector = icono(
        "Ojo",
        "M2.06 12.35a1 1 0 0 1 0-.7 10.75 10.75 0 0 1 19.88 0 1 1 0 0 1 0 .7 10.75 10.75 0 0 1-19.88 0",
        "M12 15a3 3 0 1 0 0-6 3 3 0 0 0 0 6z",
    )
    val OjoCerrado: ImageVector = icono(
        "OjoCerrado",
        "M10.73 5.08A10.43 10.43 0 0 1 12 5c4.5 0 8.33 2.7 9.94 6.65a1 1 0 0 1 0 .7 10.75 10.75 0 0 1-1.7 2.82",
        "M6.61 6.61A10.75 10.75 0 0 0 2.06 11.65a1 1 0 0 0 0 .7C3.67 16.3 7.5 19 12 19a10.4 10.4 0 0 0 5.39-1.61",
        "M2 2l20 20",
    )
}
