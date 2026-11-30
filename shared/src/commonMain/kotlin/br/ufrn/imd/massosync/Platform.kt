package br.ufrn.imd.massosync

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform

expect fun obterUrlBaseBackend(): String

expect fun obterCaminhoPersistencia(): String
