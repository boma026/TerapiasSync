package br.ufrn.imd.massosync.presentation.viewmodel

import app.cash.turbine.test
import br.ufrn.imd.massosync.domain.model.FalhaDominio
import br.ufrn.imd.massosync.domain.model.Tecnica
import br.ufrn.imd.massosync.fakes.FakeMassoRepository
import br.ufrn.imd.massosync.presentation.state.DetalheClienteEstado
import br.ufrn.imd.massosync.presentation.state.EstadoTela
import br.ufrn.imd.massosync.presentation.state.TipoErroTela
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class MassoViewModelTest {

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `deve emitir Carregando e depois Sucesso ao carregar clientes`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val repository = FakeMassoRepository()
        val viewModel = MassoViewModel(repository)

        viewModel.uiState.test {
            val estadoInicial = awaitItem()
            assertIs<EstadoTela.Carregando>(estadoInicial.estadoTela)

            val estadoSucesso = awaitItem()
            val tela = assertIs<EstadoTela.Sucesso>(estadoSucesso.estadoTela)
            assertEquals(2, tela.clientes.size)
            assertEquals("Maria Silva", tela.clientes.first().nome)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `deve emitir Carregando e depois Vazio quando repositorio nao possui clientes`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val repository = FakeMassoRepository(
            clientesIniciais = emptyList(),
            sessoesIniciais = emptyList()
        )
        val viewModel = MassoViewModel(repository)

        viewModel.uiState.test {
            val estadoInicial = awaitItem()
            assertIs<EstadoTela.Carregando>(estadoInicial.estadoTela)

            val estadoVazio = awaitItem()
            assertIs<EstadoTela.Vazio>(estadoVazio.estadoTela)
            assertTrue(estadoVazio.clientes.isEmpty())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `deve emitir Carregando e depois Erro de SemConexao quando ocorrer falha de rede`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val repository = FakeMassoRepository(
            falhaParaLancar = FalhaDominio.SemConexao
        )
        val viewModel = MassoViewModel(repository)

        viewModel.uiState.test {
            assertIs<EstadoTela.Carregando>(awaitItem().estadoTela)

            val estadoErro = awaitItem()
            val erro = assertIs<EstadoTela.Erro>(estadoErro.estadoTela)
            assertEquals(TipoErroTela.SEM_CONEXAO, erro.tipo)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `deve emitir Erro de RespostaInvalida e recuperar para Sucesso ao tentar novamente`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val repository = FakeMassoRepository(
            falhaParaLancar = FalhaDominio.RespostaInvalida("HTTP 500")
        )
        val viewModel = MassoViewModel(repository)

        viewModel.uiState.test {
            assertIs<EstadoTela.Carregando>(awaitItem().estadoTela)

            val estadoErro = awaitItem()
            val erro = assertIs<EstadoTela.Erro>(estadoErro.estadoTela)
            assertEquals(TipoErroTela.RESPOSTA_INVALIDA, erro.tipo)

            repository.falhaParaLancar = null
            viewModel.tentarNovamente()

            assertIs<EstadoTela.Carregando>(awaitItem().estadoTela)

            val estadoRecuperado = awaitItem()
            val sucesso = assertIs<EstadoTela.Sucesso>(estadoRecuperado.estadoTela)
            assertEquals(2, sucesso.clientes.size)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `deve adicionar cliente e atualizar estado para Sucesso selecionando o novo cliente`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val repository = FakeMassoRepository(
            clientesIniciais = emptyList(),
            sessoesIniciais = emptyList()
        )
        val viewModel = MassoViewModel(repository)

        viewModel.uiState.test {
            assertIs<EstadoTela.Carregando>(awaitItem().estadoTela)
            assertIs<EstadoTela.Vazio>(awaitItem().estadoTela)

            viewModel.adicionarCliente("Carlos Pereira", "(84) 98888-7777")

            val estadoAposAdicao = awaitItem()
            val sucesso = assertIs<EstadoTela.Sucesso>(estadoAposAdicao.estadoTela)
            assertEquals(1, sucesso.clientes.size)
            assertEquals("Carlos Pereira", sucesso.clientes.first().nome)
            assertEquals(sucesso.clientes.first().id, estadoAposAdicao.clienteSelecionadoId)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `deve registrar nova sessao e sinalizar aviso quando dados vierem do cache offline`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val repository = FakeMassoRepository(
            origemLocalDesatualizada = true
        )
        val viewModel = MassoViewModel(repository)

        viewModel.uiState.test {
            assertIs<EstadoTela.Carregando>(awaitItem().estadoTela)

            val estadoOffline = awaitItem()
            assertTrue(estadoOffline.mostrarAvisoDesatualizado)
            assertEquals(1, estadoOffline.sessoes.size)

            viewModel.adicionarSessao(
                clienteId = "1",
                tecnica = Tecnica.REFLEXOLOGIA_PODAL.titulo,
                data = "25/11/2026",
                observacoes = "Sessão de acompanhamento."
            )

            val estadoComNovaSessao = awaitItem()
            assertEquals(2, estadoComNovaSessao.sessoes.size)
            assertEquals("25/11/2026", estadoComNovaSessao.listarSessoesPorCliente("1").first().data)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `quando salvar falhar deve manter os dados na tela e mostrar um aviso`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val repository = FakeMassoRepository(
            falhaAoSalvar = FalhaDominio.SemConexao
        )
        val viewModel = MassoViewModel(repository)

        viewModel.uiState.test {
            assertIs<EstadoTela.Carregando>(awaitItem().estadoTela)

            val estadoCarregado = awaitItem()
            assertIs<EstadoTela.Sucesso>(estadoCarregado.estadoTela)
            assertEquals(2, estadoCarregado.clientes.size)

            viewModel.adicionarCliente("Cliente Com Erro", "(84) 99999-0000")

            val estadoAposFalha = awaitItem()
            val sucessoMantido = assertIs<EstadoTela.Sucesso>(estadoAposFalha.estadoTela)
            assertEquals(2, sucessoMantido.clientes.size)
            assertNotNull(estadoAposFalha.avisoFalhaSalvar)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `DetalheClienteViewModel deve emitir Carregando e Sucesso para cliente com sessoes`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val repository = FakeMassoRepository()
        val detalheViewModel = DetalheClienteViewModel(repository, clienteIdInicial = "1")

        detalheViewModel.uiState.test {
            assertIs<DetalheClienteEstado.Carregando>(awaitItem().estado)

            val estadoDetalhe = awaitItem()
            val sucesso = assertIs<DetalheClienteEstado.Sucesso>(estadoDetalhe.estado)
            assertEquals("Maria Silva", sucesso.cliente.nome)
            assertEquals(1, sucesso.sessoes.size)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
