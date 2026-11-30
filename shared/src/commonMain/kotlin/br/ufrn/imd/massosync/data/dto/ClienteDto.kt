package br.ufrn.imd.massosync.data.dto

import br.ufrn.imd.massosync.domain.model.Cliente
import kotlinx.serialization.Serializable

@Serializable
data class ClienteDto(
    val id: String,
    val nome: String,
    val telefone: String
)

fun ClienteDto.toDomain(): Cliente = Cliente(
    id = id,
    nome = nome,
    telefone = telefone
)

fun Cliente.toDto(): ClienteDto = ClienteDto(
    id = id,
    nome = nome,
    telefone = telefone
)
