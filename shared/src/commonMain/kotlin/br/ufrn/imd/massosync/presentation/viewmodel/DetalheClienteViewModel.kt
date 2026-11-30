package br.ufrn.imd.massosync.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.ufrn.imd.massosync.domain.model.FalhaDominio
import br.ufrn.imd.massosync.domain.repository.MassoRepository
import br.ufrn.imd.massosync.presentation.state.DetalheClienteEstado
import br.ufrn.imd.massosync.presentation.state.DetalheClienteUiState
import br.ufrn.imd.massosync.presentation.state.TipoErroTela
import br.ufrn.imd.massosync.presentation.state.paraEstadoErro
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class DetalheClienteViewModel(
    private val repository: MassoRepository,
    clienteIdInicial: String = ""
) : ViewModel() {

    private val _uiState = MutableStateFlow(DetalheClienteUiState(clienteId = clienteIdInicial))
    val uiState: StateFlow<DetalheClienteUiState> = _uiState.asStateFlow()

    init {
        if (clienteIdInicial.isNotBlank()) {
            carregarDetalhe(clienteIdInicial)
        }
    }

    fun carregarDetalhe(clienteId: String = _uiState.value.clienteId) {
        if (clienteId.isBlank()) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    clienteId = clienteId,
                    estado = DetalheClienteEstado.Carregando,
                    mostrarAvisoDesatualizado = false
                )
            }
            try {
                val dados = repository.obterDados()
                val cliente = dados.clientes.firstOrNull { it.id == clienteId }
                val sessoes = dados.sessoes.filter { it.clienteId == clienteId }.reversed()

                val novoEstado = when {
                    cliente == null -> DetalheClienteEstado.NaoEncontrado
                    sessoes.isEmpty() -> DetalheClienteEstado.Vazio(cliente)
                    else -> DetalheClienteEstado.Sucesso(cliente, sessoes)
                }

                _uiState.update {
                    it.copy(
                        clienteId = clienteId,
                        estado = novoEstado,
                        mostrarAvisoDesatualizado = dados.origemLocalDesatualizada
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (falha: FalhaDominio) {
                val erro = falha.paraEstadoErro()
                _uiState.update {
                    it.copy(
                        clienteId = clienteId,
                        estado = DetalheClienteEstado.Erro(erro.tipo, erro.mensagem),
                        mostrarAvisoDesatualizado = false
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        clienteId = clienteId,
                        estado = DetalheClienteEstado.Erro(
                            tipo = TipoErroTela.SEM_CONEXAO,
                            mensagem = e.message ?: "Erro ao carregar detalhes do cliente."
                        ),
                        mostrarAvisoDesatualizado = false
                    )
                }
            }
        }
    }

    fun tentarNovamente() {
        carregarDetalhe(_uiState.value.clienteId)
    }
}
