package br.ufrn.imd.massosync.data.remote

import br.ufrn.imd.massosync.data.dto.ClienteDto
import br.ufrn.imd.massosync.data.dto.SessaoDto
import br.ufrn.imd.massosync.domain.model.Tecnica

class InMemoryMassoRemoteDataSource(
    clientesIniciais: List<ClienteDto> = clientesPadrao(),
    sessoesIniciais: List<SessaoDto> = sessoesPadrao()
) : MassoRemoteDataSource {

    private val clientes = clientesIniciais.toMutableList()
    private val sessoes = sessoesIniciais.toMutableList()

    override suspend fun buscarClientes(): List<ClienteDto> = clientes.toList()

    override suspend fun buscarSessoes(): List<SessaoDto> = sessoes.toList()

    override suspend fun criarCliente(dto: ClienteDto): ClienteDto {
        clientes.add(dto)
        return dto
    }

    override suspend fun criarSessao(dto: SessaoDto): SessaoDto {
        sessoes.add(dto)
        return dto
    }

    companion object {
        fun clientesPadrao(): List<ClienteDto> = listOf(
            ClienteDto(id = "1", nome = "Maria Silva", telefone = "(11) 98765-4321"),
            ClienteDto(id = "2", nome = "João Souza", telefone = "(11) 91234-5678"),
            ClienteDto(id = "3", nome = "Ana Costa", telefone = "(21) 99999-0000")
        )

        fun sessoesPadrao(): List<SessaoDto> = listOf(
            SessaoDto(
                id = "101",
                clienteId = "1",
                tecnica = Tecnica.MASSAGEM_RELAXANTE.titulo,
                data = "10/10/2026",
                observacoes = "Alívio de dores e tensão na região lombar."
            ),
            SessaoDto(
                id = "102",
                clienteId = "1",
                tecnica = Tecnica.TERMOTERAPIA.titulo,
                data = "02/10/2026",
                observacoes = "Aplicação de calor nos ombros e trapézio."
            ),
            SessaoDto(
                id = "103",
                clienteId = "3",
                tecnica = Tecnica.REFLEXOLOGIA_PODAL.titulo,
                data = "01/10/2026",
                observacoes = "Estímulo a pontos de relaxamento e combate à insônia."
            )
        )
    }
}
