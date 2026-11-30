package br.ufrn.imd.massosync.domain.model

sealed class FalhaDominio(override val message: String) : Exception(message) {
    data object SemConexao : FalhaDominio(
        "Sem conexão com o servidor. Verifique sua internet e tente novamente."
    )

    data class RespostaInvalida(
        val detalhe: String = "Resposta inválida recebida do servidor."
    ) : FalhaDominio(detalhe)
}
