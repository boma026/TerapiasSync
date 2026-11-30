package br.ufrn.imd.massosync.presentation.screens

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.runComposeUiTest
import br.ufrn.imd.massosync.domain.model.Cliente
import br.ufrn.imd.massosync.domain.model.Sessao
import br.ufrn.imd.massosync.domain.model.Tecnica
import br.ufrn.imd.massosync.fakes.FakeMassoRepository
import br.ufrn.imd.massosync.presentation.state.DetalheClienteEstado
import br.ufrn.imd.massosync.presentation.state.EstadoTela
import br.ufrn.imd.massosync.presentation.state.TipoErroTela
import br.ufrn.imd.massosync.presentation.theme.MassoSyncTheme
import br.ufrn.imd.massosync.presentation.viewmodel.MassoViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
class MassoUiTest {

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `ClientesScreen deve exibir lista de clientes quando estado for Sucesso`() = runComposeUiTest {
        val clientes = listOf(
            Cliente("1", "Maria Silva", "(11) 98765-4321"),
            Cliente("2", "João Souza", "(11) 91234-5678")
        )

        setContent {
            MassoSyncTheme {
                ClientesScreen(
                    estadoTela = EstadoTela.Sucesso(clientes = clientes, sessoes = emptyList()),
                    onClienteClick = {},
                    onNovoClienteClick = {},
                    onTentarNovamente = {}
                )
            }
        }

        onNodeWithText("MassoSync — Clientes").assertIsDisplayed()
        onNodeWithText("Maria Silva").assertIsDisplayed()
        onNodeWithText("João Souza").assertIsDisplayed()
        onNodeWithContentDescription("Cadastrar novo cliente").assertIsDisplayed()
    }

    @Test
    fun `ClientesScreen deve exibir mensagem e convite quando estado for Vazio`() = runComposeUiTest {
        var clicouNovoCliente = false

        setContent {
            MassoSyncTheme {
                ClientesScreen(
                    estadoTela = EstadoTela.Vazio,
                    onClienteClick = {},
                    onNovoClienteClick = { clicouNovoCliente = true },
                    onTentarNovamente = {}
                )
            }
        }

        onNodeWithText("Nenhum cliente cadastrado").assertIsDisplayed()
        onNodeWithText("Cadastrar primeiro cliente").assertIsDisplayed().performClick()
        assertTrue(clicouNovoCliente)
    }

    @Test
    fun `ClientesScreen deve exibir mensagem e botao tentar novamente quando estado for Erro`() = runComposeUiTest {
        var clicouTentarNovamente = false

        setContent {
            MassoSyncTheme {
                ClientesScreen(
                    estadoTela = EstadoTela.Erro(
                        tipo = TipoErroTela.SEM_CONEXAO,
                        mensagem = "Sem conexão com o servidor. Verifique sua internet e tente novamente."
                    ),
                    onClienteClick = {},
                    onNovoClienteClick = {},
                    onTentarNovamente = { clicouTentarNovamente = true }
                )
            }
        }

        onNodeWithText("Sem conexão com a internet").assertIsDisplayed()
        onNodeWithText("Sem conexão com o servidor. Verifique sua internet e tente novamente.")
            .assertIsDisplayed()
        onNodeWithText("Tentar novamente").assertIsDisplayed().performClick()
        assertTrue(clicouTentarNovamente)
    }

    @Test
    fun `DetalheClienteScreen deve exibir dados do cliente e historico de sessoes`() = runComposeUiTest {
        val cliente = Cliente("1", "Maria Silva", "(11) 98765-4321")
        val sessoes = listOf(
            Sessao(
                id = "101",
                clienteId = "1",
                tecnica = Tecnica.MASSAGEM_RELAXANTE.titulo,
                data = "10/10/2026",
                observacoes = "Alívio de dores lombares."
            )
        )

        setContent {
            MassoSyncTheme {
                DetalheClienteScreen(
                    estado = DetalheClienteEstado.Sucesso(cliente, sessoes),
                    onNovaSessaoClick = {},
                    onTentarNovamente = {}
                )
            }
        }

        onNodeWithText("Dados do Cliente").assertIsDisplayed()
        onNodeWithText("Nome: Maria Silva").assertIsDisplayed()
        onNodeWithText("Histórico de Sessões").assertIsDisplayed()
        onNodeWithText("10/10/2026").assertIsDisplayed()
        onNodeWithText(Tecnica.MASSAGEM_RELAXANTE.titulo).assertIsDisplayed()
    }

    @Test
    fun `CadastroClienteScreen deve manter botao desabilitado quando formulario for invalido`() = runComposeUiTest {
        val repository = FakeMassoRepository(demoraVirtualMs = 0L)
        val viewModel = MassoViewModel(repository)

        setContent {
            MassoSyncTheme {
                CadastroClienteScreen(
                    viewModel = viewModel,
                    onSalvar = { _, _ -> }
                )
            }
        }

        onNodeWithText("Cadastrar Cliente").assertIsNotEnabled()
        onNodeWithText("Nome completo *").performTextInput("Maria")
        onNodeWithText("Telefone / WhatsApp *").performTextInput("123")
        onNodeWithText("Informe um telefone válido (mínimo 8 dígitos)").assertIsDisplayed()
        onNodeWithText("Cadastrar Cliente").assertIsNotEnabled()
    }

    @Test
    fun `CadastroClienteScreen deve habilitar botao e salvar quando formulario for valido`() = runComposeUiTest {
        val repository = FakeMassoRepository(demoraVirtualMs = 0L)
        val viewModel = MassoViewModel(repository)
        var nomeSalvo = ""
        var telefoneSalvo = ""

        setContent {
            MassoSyncTheme {
                CadastroClienteScreen(
                    viewModel = viewModel,
                    onSalvar = { nome, telefone ->
                        nomeSalvo = nome
                        telefoneSalvo = telefone
                    }
                )
            }
        }

        onNodeWithText("Nome completo *").performTextInput("Ana Beatriz")
        onNodeWithText("Telefone / WhatsApp *").performTextInput("(84) 99988-7766")
        onNodeWithText("Cadastrar Cliente").assertIsEnabled().performClick()

        assertEquals("Ana Beatriz", nomeSalvo)
        assertEquals("(84) 99988-7766", telefoneSalvo)
    }

    @Test
    fun `NovaSessaoScreen deve validar data e registrar atendimento valido`() = runComposeUiTest {
        val repository = FakeMassoRepository(demoraVirtualMs = 0L)
        val viewModel = MassoViewModel(repository)
        val cliente = Cliente("1", "Maria Silva", "(11) 98765-4321")
        var tecnicaRegistrada = ""
        var dataRegistrada = ""

        setContent {
            MassoSyncTheme {
                NovaSessaoScreen(
                    viewModel = viewModel,
                    cliente = cliente,
                    onSalvar = { tecnica, data, _ ->
                        tecnicaRegistrada = tecnica
                        dataRegistrada = data
                    }
                )
            }
        }

        onNodeWithText("Cliente: Maria Silva").assertIsDisplayed()
        onNodeWithText("Data do Atendimento (DD/MM/AAAA) *").performTextClearance()
        onNodeWithText("A data deve conter dia, mês e ano").assertIsDisplayed()
        onNodeWithText("Registrar Atendimento").assertIsNotEnabled()

        onNodeWithText("Data do Atendimento (DD/MM/AAAA) *").performTextInput("20/11/2026")
        onNodeWithText(Tecnica.TERMOTERAPIA.titulo).performClick()
        onNodeWithText("Registrar Atendimento").assertIsEnabled().performClick()

        assertEquals(Tecnica.TERMOTERAPIA.titulo, tecnicaRegistrada)
        assertEquals("20/11/2026", dataRegistrada)
    }

    @Test
    fun `AdaptiveAppScreen deve navegar para cadastro de novo cliente e exibir na tela`() = runComposeUiTest {
        val repository = FakeMassoRepository(demoraVirtualMs = 0L)
        val viewModel = MassoViewModel(repository)

        setContent {
            MassoSyncTheme {
                AdaptiveAppScreen(viewModel = viewModel)
            }
        }

        onNodeWithContentDescription("Cadastrar novo cliente").performClick()
        onNodeWithText("Informações de Contato").assertIsDisplayed()

        onNodeWithText("Nome completo *").performTextInput("Pedro Henrique")
        onNodeWithText("Telefone / WhatsApp *").performTextInput("(84) 98765-1234")
        onNodeWithText("Cadastrar Cliente").performClick()

        onNodeWithContentDescription("Cliente Pedro Henrique, telefone (84) 98765-1234")
            .assertIsDisplayed()
        onNodeWithText("Nome: Pedro Henrique").assertIsDisplayed()
    }
}
