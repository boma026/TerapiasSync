package br.ufrn.imd.massosync.data.dto

import kotlinx.serialization.Serializable

@Serializable
data class CachePayloadDto(
    val clientes: List<ClienteDto> = emptyList(),
    val sessoes: List<SessaoDto> = emptyList()
)
