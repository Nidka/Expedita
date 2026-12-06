package pe.expedita.application

/** Error de regla de negocio con un mensaje listo para mostrar al usuario (el `Error` del TS). */
class ErrorDeNegocio(mensaje: String) : Exception(mensaje)
