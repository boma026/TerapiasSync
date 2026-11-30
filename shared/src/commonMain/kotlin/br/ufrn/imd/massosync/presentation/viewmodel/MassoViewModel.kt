package br.ufrn.imd.massosync.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.ufrn.imd.massosync.domain.model.FalhaDominio
import br.ufrn.imd.massosync.domain.repository.MassoRepository
import br.ufrn.imd.massosync.presentation.state.CadastroClienteFormState
import br.ufrn.imd.massosync.presentation.state.ClientesUiState
import br.ufrn.imd.massosync.presentation.state.EstadoTela
import br.ufrn.imd.massosync.presentation.state.NovaSessaoFormState
import br.ufrn.imd.massosync.presentation.state.PainelDireito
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

    private val _cadastroFormState = MutableStateFlow(CadastroClienteFormState())
    val cadastroFormState: StateFlow<CadastroClienteFormState> = _cadastroFormState.asStateFlow()

    private val _novaSessaoFormState = MutableStateFlow(NovaSessaoFormState())
    val novaSessaoFormState: StateFlow<NovaSessaoFormState> = _novaSessaoFormState.asStateFlow()

    init {
        carregarDados()
    }

    fun carregarDados() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    estadoTela = EstadoTela.Carregando,
                    mostrarAvisoDesatualizado = false,
                    mensagemAvisoOffline = null,
                    avisoFalhaSalvar = null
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
            it.copy(
                clienteSelecionadoId = clienteId,
                painelDireito = PainelDireito.Nenhum
            )
        }
    }

    fun definirPainelDireito(painel: PainelDireito) {
        if (painel is PainelDireito.NovoCliente) {
            limparFormularioCliente()
        } else if (painel is PainelDireito.NovaSessao) {
            limparFormularioSessao()
        }
        _uiState.update {
            it.copy(painelDireito = painel)
        }
    }

    fun atualizarNomeCadastro(nome: String) {
        _cadastroFormState.update {
            it.copy(nome = nome, nomeModificado = true)
        }
    }

    fun atualizarTelefoneCadastro(telefone: String) {
        _cadastroFormState.update {
            it.copy(telefone = telefone, telefoneModificado = true)
        }
    }

    fun limparFormularioCliente() {
        _cadastroFormState.value = CadastroClienteFormState()
    }

    fun atualizarTecnicaSessao(tecnica: String) {
        _novaSessaoFormState.update {
            it.copy(tecnicaSelecionada = tecnica)
        }
    }

    fun atualizarDataSessao(data: String) {
        _novaSessaoFormState.update {
            it.copy(data = data, dataModificada = true)
        }
    }

    fun atualizarObservacoesSessao(observacoes: String) {
        _novaSessaoFormState.update {
            it.copy(observacoes = observacoes)
        }
    }

    fun limparFormularioSessao() {
        _novaSessaoFormState.value = NovaSessaoFormState()
    }

    fun adicionarCliente(
        nome: String,
        telefone: String,
        aoConcluir: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            try {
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
                        clienteSelecionadoId = novoCliente.id,
                        painelDireito = PainelDireito.Nenhum,
                        avisoFalhaSalvar = null
                    )
                }
                limparFormularioCliente()
                aoConcluir(novoCliente.id)
            } catch (e: CancellationException) {
                throw e
            } catch (falha: FalhaDominio) {
                _uiState.update {
                    it.copy(
                        avisoFalhaSalvar = "Não foi possível salvar no servidor: ${falha.message}",
                        painelDireito = PainelDireito.Nenhum
                    )
                }
            }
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
            try {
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
                        sessoes = novaListaSessoes,
                        painelDireito = PainelDireito.Nenhum,
                        avisoFalhaSalvar = null
                    )
                }
                limparFormularioSessao()
                aoConcluir()
            } catch (e: CancellationException) {
                throw e
            } catch (falha: FalhaDominio) {
                _uiState.update {
                    it.copy(
                        avisoFalhaSalvar = "Não foi possível salvar a sessão: ${falha.message}",
                        painelDireito = PainelDireito.Nenhum
                    )
                }
            }
        }
    }
}
