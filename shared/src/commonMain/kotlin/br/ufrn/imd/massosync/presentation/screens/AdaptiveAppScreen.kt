package br.ufrn.imd.massosync.presentation.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navDeepLink
import androidx.navigation.toRoute
import androidx.window.core.layout.WindowWidthSizeClass
import br.ufrn.imd.massosync.presentation.components.EmptyStateView
import br.ufrn.imd.massosync.presentation.navigation.DeepLinkConfig
import br.ufrn.imd.massosync.presentation.navigation.Routes
import br.ufrn.imd.massosync.presentation.state.ClientesUiState
import br.ufrn.imd.massosync.presentation.state.DetalheClienteEstado
import br.ufrn.imd.massosync.presentation.state.EstadoTela
import br.ufrn.imd.massosync.presentation.state.PainelDireito
import br.ufrn.imd.massosync.presentation.viewmodel.MassoViewModel

@Composable
fun AdaptiveAppScreen(
    viewModel: MassoViewModel,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val adaptiveInfo = currentWindowAdaptiveInfo()
    val isLargo = adaptiveInfo.windowSizeClass.windowWidthSizeClass != WindowWidthSizeClass.COMPACT

    if (isLargo) {
        LayoutLargo(
            uiState = uiState,
            viewModel = viewModel,
            modifier = modifier
        )
    } else {
        LayoutCompacto(
            uiState = uiState,
            viewModel = viewModel,
            navController = navController,
            modifier = modifier
        )
    }
}

private fun ClientesUiState.obterEstadoDetalhe(clienteId: String): DetalheClienteEstado {
    return when (val estado = estadoTela) {
        is EstadoTela.Carregando -> DetalheClienteEstado.Carregando
        is EstadoTela.Erro -> DetalheClienteEstado.Erro(
            tipo = estado.tipo,
            mensagem = estado.mensagem
        )
        is EstadoTela.Vazio -> DetalheClienteEstado.NaoEncontrado
        is EstadoTela.Sucesso -> {
            val cliente = buscarClientePorId(clienteId)
            if (cliente == null) {
                DetalheClienteEstado.NaoEncontrado
            } else {
                val sessoesDoCliente = listarSessoesPorCliente(clienteId)
                if (sessoesDoCliente.isEmpty()) {
                    DetalheClienteEstado.Vazio(cliente)
                } else {
                    DetalheClienteEstado.Sucesso(cliente, sessoesDoCliente)
                }
            }
        }
    }
}

@Composable
private fun LayoutCompacto(
    uiState: ClientesUiState,
    viewModel: MassoViewModel,
    navController: NavHostController,
    modifier: Modifier = Modifier
) {
    val mensagemAviso = uiState.avisoFalhaSalvar ?: uiState.mensagemAvisoOffline
    val mostrarAviso = uiState.mostrarAvisoDesatualizado || uiState.avisoFalhaSalvar != null

    NavHost(
        navController = navController,
        startDestination = Routes.Clientes,
        modifier = modifier.fillMaxSize()
    ) {
        composable<Routes.Clientes> {
            ClientesScreen(
                estadoTela = uiState.estadoTela,
                mostrarAvisoDesatualizado = mostrarAviso,
                mensagemAvisoOffline = mensagemAviso,
                onClienteClick = { id ->
                    viewModel.selecionarCliente(id)
                    navController.navigate(Routes.DetalheCliente(clienteId = id))
                },
                onNovoClienteClick = {
                    viewModel.limparFormularioCliente()
                    navController.navigate(Routes.CadastroCliente)
                },
                onTentarNovamente = {
                    viewModel.tentarNovamente()
                },
                obterUltimaSessao = { id ->
                    uiState.obterResumoUltimaSessao(id)
                }
            )
        }

        composable<Routes.CadastroCliente> {
            CadastroClienteScreen(
                viewModel = viewModel,
                onSalvar = { nome, telefone ->
                    viewModel.adicionarCliente(nome, telefone)
                    navController.popBackStack()
                },
                onVoltar = {
                    navController.popBackStack()
                }
            )
        }

        composable<Routes.DetalheCliente>(
            deepLinks = listOf(
                navDeepLink<Routes.DetalheCliente>(basePath = DeepLinkConfig.CLIENTE_BASE_URL)
            )
        ) { backStackEntry ->
            val route = backStackEntry.toRoute<Routes.DetalheCliente>()

            DetalheClienteScreen(
                estado = uiState.obterEstadoDetalhe(route.clienteId),
                onNovaSessaoClick = { id ->
                    viewModel.limparFormularioSessao()
                    navController.navigate(Routes.NovaSessao(clienteId = id))
                },
                onTentarNovamente = {
                    viewModel.tentarNovamente()
                },
                onVoltar = {
                    navController.popBackStack()
                }
            )
        }

        composable<Routes.NovaSessao> { backStackEntry ->
            val route = backStackEntry.toRoute<Routes.NovaSessao>()
            val cliente = uiState.buscarClientePorId(route.clienteId)

            NovaSessaoScreen(
                viewModel = viewModel,
                cliente = cliente,
                onSalvar = { tecnica, data, obs ->
                    viewModel.adicionarSessao(route.clienteId, tecnica, data, obs)
                    navController.popBackStack()
                },
                onVoltar = {
                    navController.popBackStack()
                }
            )
        }
    }
}

@Composable
private fun LayoutLargo(
    uiState: ClientesUiState,
    viewModel: MassoViewModel,
    modifier: Modifier = Modifier
) {
    val mensagemAviso = uiState.avisoFalhaSalvar ?: uiState.mensagemAvisoOffline
    val mostrarAviso = uiState.mostrarAvisoDesatualizado || uiState.avisoFalhaSalvar != null

    Row(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .width(360.dp)
                .fillMaxHeight()
        ) {
            ClientesScreen(
                estadoTela = uiState.estadoTela,
                mostrarAvisoDesatualizado = mostrarAviso,
                mensagemAvisoOffline = mensagemAviso,
                onClienteClick = { id ->
                    viewModel.selecionarCliente(id)
                },
                onNovoClienteClick = {
                    viewModel.definirPainelDireito(PainelDireito.NovoCliente)
                },
                onTentarNovamente = {
                    viewModel.tentarNovamente()
                },
                obterUltimaSessao = { id ->
                    uiState.obterResumoUltimaSessao(id)
                }
            )
        }

        VerticalDivider()

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            when (val painel = uiState.painelDireito) {
                is PainelDireito.NovoCliente -> {
                    CadastroClienteScreen(
                        viewModel = viewModel,
                        onSalvar = { nome, telefone ->
                            viewModel.adicionarCliente(nome, telefone)
                        },
                        onVoltar = {
                            viewModel.definirPainelDireito(PainelDireito.Nenhum)
                        }
                    )
                }
                is PainelDireito.NovaSessao -> {
                    val cliente = uiState.buscarClientePorId(painel.clienteId)
                    NovaSessaoScreen(
                        viewModel = viewModel,
                        cliente = cliente,
                        onSalvar = { tecnica, data, obs ->
                            viewModel.adicionarSessao(painel.clienteId, tecnica, data, obs)
                        },
                        onVoltar = {
                            viewModel.definirPainelDireito(PainelDireito.Nenhum)
                        }
                    )
                }
                PainelDireito.Nenhum -> {
                    val idAtual = uiState.clienteSelecionadoId
                    if (idAtual != null) {
                        DetalheClienteScreen(
                            estado = uiState.obterEstadoDetalhe(idAtual),
                            onNovaSessaoClick = { id ->
                                viewModel.definirPainelDireito(PainelDireito.NovaSessao(id))
                            },
                            onTentarNovamente = {
                                viewModel.tentarNovamente()
                            },
                            onVoltar = null
                        )
                    } else {
                        EmptyStateView(
                            titulo = "Nenhum cliente selecionado",
                            mensagem = "Selecione um cliente na lista lateral para " +
                                "ver seus dados e histórico de sessões.",
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(32.dp)
                        )
                    }
                }
            }
        }
    }
}
