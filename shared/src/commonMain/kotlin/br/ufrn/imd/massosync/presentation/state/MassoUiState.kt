package br.ufrn.imd.massosync.presentation.state

import br.ufrn.imd.massosync.domain.model.Cliente
import br.ufrn.imd.massosync.domain.model.FalhaDominio
import br.ufrn.imd.massosync.domain.model.Sessao
import br.ufrn.imd.massosync.domain.model.Tecnica

sealed interface EstadoTela {
    data object Carregando : EstadoTela
    data object Vazio : EstadoTela
    data class Sucesso(
        val clientes: List<Cliente>,
        val sessoes: List<Sessao>
    ) : EstadoTela
    data class Erro(
        val tipo: TipoErroTela,
        val mensagem: String
    ) : EstadoTela
}

enum class TipoErroTela(val titulo: String) {
    SEM_CONEXAO("Sem conexão com a internet"),
    RESPOSTA_INVALIDA("Resposta inválida do servidor")
}

fun FalhaDominio.paraEstadoErro(): EstadoTela.Erro = when (this) {
    is FalhaDominio.SemConexao -> EstadoTela.Erro(
        tipo = TipoErroTela.SEM_CONEXAO,
        mensagem = message
    )
    is FalhaDominio.RespostaInvalida -> EstadoTela.Erro(
        tipo = TipoErroTela.RESPOSTA_INVALIDA,
        mensagem = message
    )
}

sealed interface PainelDireito {
    data object Nenhum : PainelDireito
    data object NovoCliente : PainelDireito
    data class NovaSessao(val clienteId: String) : PainelDireito
}

data class CadastroClienteFormState(
    val nome: String = "",
    val telefone: String = "",
    val nomeModificado: Boolean = false,
    val telefoneModificado: Boolean = false
) {
    val nomeValido: Boolean
        get() = nome.isNotBlank()

    val telefoneValido: Boolean
        get() = telefone.trim().length >= 8

    val formularioValido: Boolean
        get() = nomeValido && telefoneValido
}

data class NovaSessaoFormState(
    val tecnicaSelecionada: String = Tecnica.MASSAGEM_RELAXANTE.titulo,
    val data: String = "16/10/2026",
    val observacoes: String = "",
    val dataModificada: Boolean = false
) {
    val dataValida: Boolean
        get() = data.isNotBlank() && data.trim().length >= 8

    val formularioValido: Boolean
        get() = dataValida && tecnicaSelecionada.isNotBlank()
}

data class ClientesUiState(
    val estadoTela: EstadoTela = EstadoTela.Carregando,
    val clientes: List<Cliente> = emptyList(),
    val sessoes: List<Sessao> = emptyList(),
    val clienteSelecionadoId: String? = null,
    val painelDireito: PainelDireito = PainelDireito.Nenhum,
    val mostrarAvisoDesatualizado: Boolean = false,
    val mensagemAvisoOffline: String? = null,
    val avisoFalhaSalvar: String? = null
) {
    fun buscarClientePorId(id: String): Cliente? =
        clientes.firstOrNull { it.id == id }

    fun listarSessoesPorCliente(clienteId: String): List<Sessao> =
        sessoes.filter { it.clienteId == clienteId }.reversed()

    fun obterResumoUltimaSessao(clienteId: String): String? =
        sessoes.lastOrNull { it.clienteId == clienteId }?.let { "${it.data} - ${it.tecnica}" }
}

sealed interface DetalheClienteEstado {
    data object Carregando : DetalheClienteEstado
    data object NaoEncontrado : DetalheClienteEstado
    data class Vazio(val cliente: Cliente) : DetalheClienteEstado
    data class Sucesso(val cliente: Cliente, val sessoes: List<Sessao>) : DetalheClienteEstado
    data class Erro(val tipo: TipoErroTela, val mensagem: String) : DetalheClienteEstado
}

data class DetalheClienteUiState(
    val clienteId: String = "",
    val estado: DetalheClienteEstado = DetalheClienteEstado.Carregando,
    val mostrarAvisoDesatualizado: Boolean = false
)
