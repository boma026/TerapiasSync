package br.ufrn.imd.massosync.data.repository

import br.ufrn.imd.massosync.data.dto.CachePayloadDto
import br.ufrn.imd.massosync.data.dto.ClienteDto
import br.ufrn.imd.massosync.data.dto.SessaoDto
import br.ufrn.imd.massosync.data.remote.KtorMassoRemoteDataSource
import br.ufrn.imd.massosync.domain.model.FalhaDominio
import br.ufrn.imd.massosync.fakes.FakeMassoLocalDataSource
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MassoRepositoryImplTest {

    private fun criarClienteHttpMock(
        handler: suspend io.ktor.client.engine.mock.MockRequestHandleScope.(
            io.ktor.client.request.HttpRequestData
        ) -> io.ktor.client.request.HttpResponseData
    ): HttpClient {
        return HttpClient(MockEngine { request -> handler(request) }) {
            expectSuccess = true
            install(ContentNegotiation) {
                json(
                    Json {
                        ignoreUnknownKeys = true
                        isLenient = true
                    }
                )
            }
        }
    }

    @Test
    fun `deve converter DTOs ignorando campos desconhecidos e atualizar cache local`() = runTest {
        val client = criarClienteHttpMock { request ->
            val path = request.url.encodedPath
            val jsonBody = if (path.endsWith("/clientes")) {
                """[{"id":"1","nome":"Maria Silva","telefone":"(11) 98765-4321","campo_novo_backend":"ignorado"}]"""
            } else {
                """[{"id":"101","cliente_id":"1","tecnica":"Termoterapia",""" +
                    """"data":"10/10/2026","observacoes":"Ok","extra":123}]"""
            }
            respond(
                content = jsonBody,
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }

        val remote = KtorMassoRemoteDataSource(client) { "http://localhost:8080" }
        val local = FakeMassoLocalDataSource()
        val repository = MassoRepositoryImpl(remote, local)

        val dados = repository.obterDados()

        assertFalse(dados.origemLocalDesatualizada)
        assertEquals(1, dados.clientes.size)
        assertEquals("Maria Silva", dados.clientes.first().nome)
        assertEquals(1, dados.sessoes.size)
        assertEquals("Termoterapia", dados.sessoes.first().tecnica)
        assertEquals(1, local.lerCache()?.clientes?.size)
    }

    @Test
    fun `deve lancar RespostaInvalida quando servidor retornar erro HTTP 500 e nao houver cache`() = runTest {
        val client = criarClienteHttpMock {
            respond(
                content = "Erro interno",
                status = HttpStatusCode.InternalServerError,
                headers = headersOf(HttpHeaders.ContentType, "text/plain")
            )
        }

        val remote = KtorMassoRemoteDataSource(client) { "http://localhost:8080" }
        val local = FakeMassoLocalDataSource(cacheInicial = null)
        val repository = MassoRepositoryImpl(remote, local)

        assertFailsWith<FalhaDominio.RespostaInvalida> {
            repository.obterDados()
        }
    }

    @Test
    fun `deve retornar dados do cache com aviso de desatualizado quando faltar conexao`() = runTest {
        val client = criarClienteHttpMock {
            throw RuntimeException("Connection refused")
        }

        val remote = KtorMassoRemoteDataSource(client) { "http://localhost:8080" }
        val cacheSalvo = CachePayloadDto(
            clientes = listOf(ClienteDto("1", "Cliente Offline", "(84) 99999-1111")),
            sessoes = listOf(SessaoDto("101", "1", "Massagem Relaxante", "01/11/2026", "Cache local"))
        )
        val local = FakeMassoLocalDataSource(cacheInicial = cacheSalvo)
        val repository = MassoRepositoryImpl(remote, local)

        val dados = repository.obterDados()

        assertTrue(dados.origemLocalDesatualizada)
        assertEquals("Cliente Offline", dados.clientes.first().nome)
        assertEquals(FalhaDominio.SemConexao, dados.falhaSincronizacao)
    }
}
