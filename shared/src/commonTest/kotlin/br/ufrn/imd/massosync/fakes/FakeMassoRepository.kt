package br.ufrn.imd.massosync.fakes

import br.ufrn.imd.massosync.data.dto.CachePayloadDto
import br.ufrn.imd.massosync.data.dto.ClienteDto
import br.ufrn.imd.massosync.data.dto.SessaoDto
import br.ufrn.imd.massosync.data.local.MassoLocalDataSource
import br.ufrn.imd.massosync.domain.model.Cliente
import br.ufrn.imd.massosync.domain.model.FalhaDominio
import br.ufrn.imd.massosync.domain.model.Sessao
import br.ufrn.imd.massosync.domain.model.Tecnica
import br.ufrn.imd.massosync.domain.repository.DadosMasso
import br.ufrn.imd.massosync.domain.repository.MassoRepository
import kotlinx.coroutines.delay

class FakeMassoRepository(
    clientesIniciais: List<Cliente> = clientesPadrao(),
    sessoesIniciais: List<Sessao> = sessoesPadrao(),
    var falhaParaLancar: FalhaDominio? = null,
    var falhaAoSalvar: FalhaDominio? = null,
    var origemLocalDesatualizada: Boolean = false,
    var demoraVirtualMs: Long = 50L
) : MassoRepository {

    private val clientes = clientesIniciais.toMutableList()
    private val sessoes = sessoesIniciais.toMutableList()

    override suspend fun obterDados(): DadosMasso {
        if (demoraVirtualMs > 0) {
            delay(demoraVirtualMs)
        }
        falhaParaLancar?.let { throw it }
        return DadosMasso(
            clientes = clientes.toList(),
            sessoes = sessoes.toList(),
            origemLocalDesatualizada = origemLocalDesatualizada,
            falhaSincronizacao = null
        )
    }

    override suspend fun adicionarCliente(nome: String, telefone: String): Cliente {
        if (demoraVirtualMs > 0) {
            delay(demoraVirtualMs)
        }
        falhaAoSalvar?.let { throw it }
        val novo = Cliente(
            id = (clientes.size + 1).toString(),
            nome = nome.trim(),
            telefone = telefone.trim()
        )
        clientes.add(novo)
        return novo
    }

    override suspend fun adicionarSessao(
        clienteId: String,
        tecnica: String,
        data: String,
        observacoes: String
    ): Sessao {
        if (demoraVirtualMs > 0) {
            delay(demoraVirtualMs)
        }
        falhaAoSalvar?.let { throw it }
        val nova = Sessao(
            id = (sessoes.size + 101).toString(),
            clienteId = clienteId,
            tecnica = tecnica,
            data = data.trim(),
            observacoes = observacoes.trim()
        )
        sessoes.add(nova)
        return nova
    }

    companion object {
        fun clientesPadrao(): List<Cliente> = listOf(
            Cliente(id = "1", nome = "Maria Silva", telefone = "(11) 98765-4321"),
            Cliente(id = "2", nome = "João Souza", telefone = "(11) 91234-5678")
        )

        fun sessoesPadrao(): List<Sessao> = listOf(
            Sessao(
                id = "101",
                clienteId = "1",
                tecnica = Tecnica.MASSAGEM_RELAXANTE.titulo,
                data = "10/10/2026",
                observacoes = "Alívio de dores lombares."
            )
        )
    }
}

class FakeMassoLocalDataSource(
    cacheInicial: CachePayloadDto? = null
) : MassoLocalDataSource {

    private var cache: CachePayloadDto? = cacheInicial

    override suspend fun lerCache(): CachePayloadDto? = cache

    override suspend fun salvarCache(clientes: List<ClienteDto>, sessoes: List<SessaoDto>) {
        cache = CachePayloadDto(clientes = clientes, sessoes = sessoes)
    }
}
