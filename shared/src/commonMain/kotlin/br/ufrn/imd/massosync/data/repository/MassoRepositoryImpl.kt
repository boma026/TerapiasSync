package br.ufrn.imd.massosync.data.repository

import br.ufrn.imd.massosync.data.dto.ClienteDto
import br.ufrn.imd.massosync.data.dto.SessaoDto
import br.ufrn.imd.massosync.data.dto.toDomain
import br.ufrn.imd.massosync.data.dto.toDto
import br.ufrn.imd.massosync.data.local.MassoLocalDataSource
import br.ufrn.imd.massosync.data.remote.MassoRemoteDataSource
import br.ufrn.imd.massosync.domain.model.Cliente
import br.ufrn.imd.massosync.domain.model.FalhaDominio
import br.ufrn.imd.massosync.domain.model.Sessao
import br.ufrn.imd.massosync.domain.repository.DadosMasso
import br.ufrn.imd.massosync.domain.repository.MassoRepository
import kotlinx.coroutines.CancellationException

class MassoRepositoryImpl(
    private val remoteDataSource: MassoRemoteDataSource,
    private val localDataSource: MassoLocalDataSource
) : MassoRepository {

    override suspend fun obterDados(): DadosMasso {
        return try {
            val clientesDto = remoteDataSource.buscarClientes()
            val sessoesDto = remoteDataSource.buscarSessoes()
            localDataSource.salvarCache(clientesDto, sessoesDto)
            DadosMasso(
                clientes = clientesDto.map { it.toDomain() },
                sessoes = sessoesDto.map { it.toDomain() },
                origemLocalDesatualizada = false,
                falhaSincronizacao = null
            )
        } catch (e: CancellationException) {
            throw e
        } catch (falha: FalhaDominio) {
            val cache = localDataSource.lerCache()
            if (cache != null) {
                DadosMasso(
                    clientes = cache.clientes.map { it.toDomain() },
                    sessoes = cache.sessoes.map { it.toDomain() },
                    origemLocalDesatualizada = true,
                    falhaSincronizacao = falha
                )
            } else {
                throw falha
            }
        }
    }

    override suspend fun adicionarCliente(nome: String, telefone: String): Cliente {
        val cacheAtual = localDataSource.lerCache()
        val clientesAtuais = cacheAtual?.clientes.orEmpty()
        val sessoesAtuais = cacheAtual?.sessoes.orEmpty()

        val novoId = gerarNovoClienteId(clientesAtuais)
        val candidatoDto = ClienteDto(
            id = novoId,
            nome = nome.trim(),
            telefone = telefone.trim()
        )

        val criadoDto = try {
            remoteDataSource.criarCliente(candidatoDto)
        } catch (e: CancellationException) {
            throw e
        } catch (_: FalhaDominio) {
            candidatoDto
        }

        val novaListaClientes = clientesAtuais + criadoDto
        localDataSource.salvarCache(novaListaClientes, sessoesAtuais)
        return criadoDto.toDomain()
    }

    override suspend fun adicionarSessao(
        clienteId: String,
        tecnica: String,
        data: String,
        observacoes: String
    ): Sessao {
        val cacheAtual = localDataSource.lerCache()
        val clientesAtuais = cacheAtual?.clientes.orEmpty()
        val sessoesAtuais = cacheAtual?.sessoes.orEmpty()

        val novoId = gerarNovaSessaoId(sessoesAtuais)
        val candidataDto = SessaoDto(
            id = novoId,
            clienteId = clienteId,
            tecnica = tecnica,
            data = data.trim(),
            observacoes = observacoes.trim()
        )

        val criadaDto = try {
            remoteDataSource.criarSessao(candidataDto)
        } catch (e: CancellationException) {
            throw e
        } catch (_: FalhaDominio) {
            candidataDto
        }

        val novaListaSessoes = sessoesAtuais + criadaDto
        localDataSource.salvarCache(clientesAtuais, novaListaSessoes)
        return criadaDto.toDomain()
    }

    private fun gerarNovoClienteId(clientes: List<ClienteDto>): String {
        val maiorId = clientes.mapNotNull { it.id.toIntOrNull() }.maxOrNull() ?: 0
        return (maiorId + 1).toString()
    }

    private fun gerarNovaSessaoId(sessoes: List<SessaoDto>): String {
        val maiorId = sessoes.mapNotNull { it.id.toIntOrNull() }.maxOrNull() ?: 100
        return (maiorId + 1).toString()
    }
}
