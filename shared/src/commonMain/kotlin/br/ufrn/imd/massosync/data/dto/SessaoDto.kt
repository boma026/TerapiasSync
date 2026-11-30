package br.ufrn.imd.massosync.data.dto

import br.ufrn.imd.massosync.domain.model.Sessao
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SessaoDto(
    val id: String,
    @SerialName("cliente_id")
    val clienteId: String,
    val tecnica: String,
    val data: String,
    val observacoes: String = ""
)

fun SessaoDto.toDomain(): Sessao = Sessao(
    id = id,
    clienteId = clienteId,
    tecnica = tecnica,
    data = data,
    observacoes = observacoes
)

fun Sessao.toDto(): SessaoDto = SessaoDto(
    id = id,
    clienteId = clienteId,
    tecnica = tecnica,
    data = data,
    observacoes = observacoes
)
