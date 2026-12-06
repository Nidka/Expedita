package pe.expedita.domain

/**
 * Permisos por rol (RF-38). La base de datos los hace cumplir; aquí solo se usan para no
 * mostrar botones que fallarían.
 * - Administrador: todo.
 * - Abogado: lee, crea y edita; elimina solo las acciones y modelos que él creó.
 */
fun puedeEliminar(rol: Rol, userId: Id, creadoPor: Id?): Boolean =
    rol == Rol.ADMIN || (!creadoPor.isNullOrEmpty() && creadoPor == userId)

fun puedeEliminar(m: Miembro, creadoPor: Id?): Boolean = puedeEliminar(m.rol, m.userId, creadoPor)

fun esAdmin(rol: Rol): Boolean = rol == Rol.ADMIN

fun esAdmin(m: Miembro): Boolean = esAdmin(m.rol)
