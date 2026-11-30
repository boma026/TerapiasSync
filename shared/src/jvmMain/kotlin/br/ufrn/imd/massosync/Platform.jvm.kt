package br.ufrn.imd.massosync

import java.io.File

class JVMPlatform : Platform {
    override val name: String = "Java ${System.getProperty("java.version")}"
}

actual fun getPlatform(): Platform = JVMPlatform()

actual fun obterUrlBaseBackend(): String {
    return System.getenv("MASSOSYNC_API_URL")
        ?: System.getProperty("massosync.api.url")
        ?: "http://localhost:8080"
}

actual fun obterCaminhoPersistencia(): String {
    val customDir = System.getProperty("massosync.cache.dir")
    val baseDir = if (!customDir.isNullOrBlank()) {
        File(customDir)
    } else {
        File(System.getProperty("user.home", "."), ".massosync")
    }
    if (!baseDir.exists()) {
        baseDir.mkdirs()
    }
    return File(baseDir, "massosync_cache.preferences_pb").absolutePath
}
