@file:OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)

package pe.expedita.ui.plataforma

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.create
import platform.UIKit.UIApplication
import platform.UIKit.UIViewController
import platform.posix.memcpy

internal fun ByteArray.aNSData(): NSData =
    if (isEmpty()) NSData() else usePinned { NSData.create(bytes = it.addressOf(0), length = size.toULong()) }

internal fun NSData.aByteArray(): ByteArray {
    val n = length.toInt()
    if (n == 0) return ByteArray(0)
    val salida = ByteArray(n)
    salida.usePinned { memcpy(it.addressOf(0), bytes, length) }
    return salida
}

/** El controlador visible más arriba (el de la ventana clave, siguiendo los modales presentados). */
internal fun controladorSuperior(): UIViewController? {
    val app = UIApplication.sharedApplication
    var actual: UIViewController? =
        (app.keyWindow ?: app.windows.firstOrNull() as? platform.UIKit.UIWindow)?.rootViewController
    while (true) {
        val siguiente = actual?.presentedViewController ?: break
        actual = siguiente
    }
    return actual
}
