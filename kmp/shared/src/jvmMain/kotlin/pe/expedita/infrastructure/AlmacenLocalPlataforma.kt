package pe.expedita.infrastructure

// TODO: persistencia real en esta plataforma (por ahora, memoria).
actual fun almacenLocalPlataforma(): AlmacenLocal = AlmacenEnMemoria()
