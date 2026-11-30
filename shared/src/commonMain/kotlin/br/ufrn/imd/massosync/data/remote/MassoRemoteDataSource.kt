package br.ufrn.imd.massosync.data.remote

import br.ufrn.imd.massosync.data.dto.ClienteDto
import br.ufrn.imd.massosync.data.dto.SessaoDto
import br.ufrn.imd.massosync.domain.model.FalhaDominio
import br.ufrn.imd.massosync.obterUrlBaseBackend
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.HttpResponseValidator
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.ServerResponseException
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.serialization.JsonConvertException
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

interface MassoRemoteDataSource {
    suspend fun buscarClientes(): List<ClienteDto>
    suspend fun buscarSessoes(): List<SessaoDto>
    suspend fun criarCliente(dto: ClienteDto): ClienteDto
    suspend fun criarSessao(dto: SessaoDto): SessaoDto
}

fun criarHttpClientPadrao(): HttpClient = HttpClient {
    expectSuccess = true
    install(ContentNegotiation) {
        json(
            Json {
                ignoreUnknownKeys = true
                isLenient = true
                encodeDefaults = true
            }
        )
    }
}

class KtorMassoRemoteDataSource(
    private val httpClient: HttpClient = criarHttpClientPadrao(),
    private val baseUrlProvider: () -> String = { obterUrlBaseBackend() }
) : MassoRemoteDataSource {

    override suspend fun buscarClientes(): List<ClienteDto> = executarChamada {
        val baseUrl = baseUrlProvider().trimEnd('/')
        httpClient.get("$baseUrl/clientes").body()
    }

    override suspend fun buscarSessoes(): List<SessaoDto> = executarChamada {
        val baseUrl = baseUrlProvider().trimEnd('/')
        httpClient.get("$baseUrl/sessoes").body()
    }

    override suspend fun criarCliente(dto: ClienteDto): ClienteDto = executarChamada {
        val baseUrl = baseUrlProvider().trimEnd('/')
        httpClient.post("$baseUrl/clientes") {
            contentType(ContentType.Application.Json)
            setBody(dto)
        }.body()
    }

    override suspend fun criarSessao(dto: SessaoDto): SessaoDto = executarChamada {
        val baseUrl = baseUrlProvider().trimEnd('/')
        httpClient.post("$baseUrl/sessoes") {
            contentType(ContentType.Application.Json)
            setBody(dto)
        }.body()
    }

    private suspend fun <T> executarChamada(bloco: suspend () -> T): T {
        return try {
            bloco()
        } catch (e: CancellationException) {
            throw e
        } catch (e: FalhaDominio) {
            throw e
        } catch (e: ClientRequestException) {
            throw FalhaDominio.RespostaInvalida(
                "Servidor retornou erro HTTP ${e.response.status.value}."
            )
        } catch (e: ServerResponseException) {
            throw FalhaDominio.RespostaInvalida(
                "Falha no servidor (HTTP ${e.response.status.value})."
            )
        } catch (e: ResponseException) {
            throw FalhaDominio.RespostaInvalida(
                "Resposta inesperada do servidor (HTTP ${e.response.status.value})."
            )
        } catch (e: JsonConvertException) {
            throw FalhaDominio.RespostaInvalida(
                "Os dados recebidos do servidor estão em um formato inválido."
            )
        } catch (e: SerializationException) {
            throw FalhaDominio.RespostaInvalida(
                "Falha ao interpretar o JSON retornado pelo servidor."
            )
        } catch (_: Throwable) {
            throw FalhaDominio.SemConexao
        }
    }
}
