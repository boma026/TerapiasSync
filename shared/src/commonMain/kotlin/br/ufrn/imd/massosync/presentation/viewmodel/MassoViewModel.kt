package br.ufrn.imd.massosync.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.ufrn.imd.massosync.domain.model.FalhaDominio
import br.ufrn.imd.massosync.domain.repository.MassoRepository
import br.ufrn.imd.massosync.presentation.state.ClientesUiState
import br.ufrn.imd.massosync.presentation.state.EstadoTela
import br.ufrn.imd.massosync.presentation.state.TipoErroTela
import br.ufrn.imd.massosync.presentation.state.paraEstadoErro
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MassoViewModel(
    private val repository: MassoRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ClientesUiState())
    val uiState: StateFlow<ClientesUiState> = _uiState.asStateFlow()

    init {
        carregarDados()
    }

    fun carregarDados() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    estadoTela = EstadoTela.Carregando,
                    mostrarAvisoDesatualizado = false,
                    mensagemAvisoOffline = null
                )
            }
            try {
                val dados = repository.obterDados()
                val estadoTela = if (dados.clientes.isEmpty()) {
                    EstadoTela.Vazio
                } else {
                    EstadoTela.Sucesso(
                        clientes = dados.clientes,
                        sessoes = dados.sessoes
                    )
                }
                val idSelecionado = _uiState.value.clienteSelecionadoId
                    ?.takeIf { id -> dados.clientes.any { it.id == id } }
                    ?: dados.clientes.firstOrNull()?.id

                val mensagemOffline = if (dados.origemLocalDesatualizada) {
                    "Modo offline: exibindo os últimos dados salvos no dispositivo (podem estar desatualizados)."
                } else {
                    null
                }

                _uiState.update {
                    it.copy(
                        estadoTela = estadoTela,
                        clientes = dados.clientes,
                        sessoes = dados.sessoes,
                        clienteSelecionadoId = idSelecionado,
                        mostrarAvisoDesatualizado = dados.origemLocalDesatualizada,
                        mensagemAvisoOffline = mensagemOffline
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (falha: FalhaDominio) {
                _uiState.update {
                    it.copy(
                        estadoTela = falha.paraEstadoErro(),
                        mostrarAvisoDesatualizado = false,
                        mensagemAvisoOffline = null
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        estadoTela = EstadoTela.Erro(
                            tipo = TipoErroTela.SEM_CONEXAO,
                            mensagem = e.message ?: "Não foi possível carregar os dados."
                        ),
                        mostrarAvisoDesatualizado = false,
                        mensagemAvisoOffline = null
                    )
                }
            }
        }
    }

    fun tentarNovamente() {
        carregarDados()
    }

    fun selecionarCliente(clienteId: String) {
        _uiState.update {
            it.copy(clienteSelecionadoId = clienteId)
        }
    }

    fun adicionarCliente(
        nome: String,
        telefone: String,
        aoConcluir: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            val novoCliente = repository.adicionarCliente(nome, telefone)
            val novaListaClientes = _uiState.value.clientes + novoCliente
            val sessoesAtuais = _uiState.value.sessoes
            _uiState.update {
                it.copy(
                    estadoTela = EstadoTela.Sucesso(
                        clientes = novaListaClientes,
                        sessoes = sessoesAtuais
                    ),
                    clientes = novaListaClientes,
                    clienteSelecionadoId = novoCliente.id
                )
            }
            aoConcluir(novoCliente.id)
        }
    }

    fun adicionarSessao(
        clienteId: String,
        tecnica: String,
        data: String,
        observacoes: String,
        aoConcluir: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val novaSessao = repository.adicionarSessao(
                clienteId = clienteId,
                tecnica = tecnica,
                data = data,
                observacoes = observacoes
            )
            val clientesAtuais = _uiState.value.clientes
            val novaListaSessoes = _uiState.value.sessoes + novaSessao
            val estadoAtualizado = if (clientesAtuais.isEmpty()) {
                EstadoTela.Vazio
            } else {
                EstadoTela.Sucesso(
                    clientes = clientesAtuais,
                    sessoes = novaListaSessoes
                )
            }
            _uiState.update {
                it.copy(
                    estadoTela = estadoAtualizado,
                    sessoes = novaListaSessoes
                )
            }
            aoConcluir()
        }
    }
}
