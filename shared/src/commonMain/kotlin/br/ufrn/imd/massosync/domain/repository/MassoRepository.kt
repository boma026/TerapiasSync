package br.ufrn.imd.massosync.domain.repository

import br.ufrn.imd.massosync.domain.model.Cliente
import br.ufrn.imd.massosync.domain.model.FalhaDominio
import br.ufrn.imd.massosync.domain.model.Sessao

data class DadosMasso(
    val clientes: List<Cliente>,
    val sessoes: List<Sessao>,
    val origemLocalDesatualizada: Boolean = false,
    val falhaSincronizacao: FalhaDominio? = null
)

interface MassoRepository {
    suspend fun obterDados(): DadosMasso
    suspend fun adicionarCliente(nome: String, telefone: String): Cliente
    suspend fun adicionarSessao(
        clienteId: String,
        tecnica: String,
        data: String,
        observacoes: String
    ): Sessao
}
