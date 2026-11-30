package br.ufrn.imd.massosync.domain.model

data class Sessao(
    val id: String,
    val clienteId: String,
    val tecnica: String,
    val data: String,
    val observacoes: String = ""
)
