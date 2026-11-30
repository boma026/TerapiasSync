package br.ufrn.imd.massosync

import android.content.Context
import android.os.Build

class AndroidPlatform : Platform {
    override val name: String = "Android ${Build.VERSION.SDK_INT}"
}

actual fun getPlatform(): Platform = AndroidPlatform()

object AndroidAppContext {
    var applicationContext: Context? = null
}

actual fun obterUrlBaseBackend(): String {
    return "http://10.0.2.2:8080"
}

actual fun obterCaminhoPersistencia(): String {
    val dir = AndroidAppContext.applicationContext?.filesDir?.absolutePath
        ?: System.getProperty("java.io.tmpdir")
        ?: "."
    return "$dir/massosync_cache.preferences_pb"
}
