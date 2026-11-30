package br.ufrn.imd.massosync

import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDomainMask
import platform.UIKit.UIDevice

class IOSPlatform : Platform {
    override val name: String =
        UIDevice.currentDevice.systemName() + " " + UIDevice.currentDevice.systemVersion
}

actual fun getPlatform(): Platform = IOSPlatform()

actual fun obterUrlBaseBackend(): String {
    return "http://localhost:8080"
}

actual fun obterCaminhoPersistencia(): String {
    val paths = NSSearchPathForDirectoriesInDomains(
        directory = NSDocumentDirectory,
        domainMask = NSUserDomainMask,
        expandTilde = true
    )
    val documentDir = (paths.firstOrNull() as? String) ?: "."
    return "$documentDir/massosync_cache.preferences_pb"
}
