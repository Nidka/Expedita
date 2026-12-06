package pe.expedita.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class PermisosTest {
    @Test
    fun elAdministradorEliminaTodoElAbogadoSoloLoSuyo() {
        assertEquals(true, puedeEliminar(Rol.ADMIN, "a", "b"))
        assertEquals(true, puedeEliminar(Rol.ABOGADO, "b", "b"))
        assertEquals(false, puedeEliminar(Rol.ABOGADO, "b", "c"))
        assertEquals(false, puedeEliminar(Rol.ABOGADO, "b", null))
    }
}
