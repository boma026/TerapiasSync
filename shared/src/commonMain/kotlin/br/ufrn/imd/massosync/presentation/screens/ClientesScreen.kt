package br.ufrn.imd.massosync.presentation.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import br.ufrn.imd.massosync.domain.model.Cliente
import br.ufrn.imd.massosync.domain.model.Sessao
import br.ufrn.imd.massosync.presentation.components.ClienteCard
import br.ufrn.imd.massosync.presentation.components.EmptyStateView
import br.ufrn.imd.massosync.presentation.components.ErrorStateView
import br.ufrn.imd.massosync.presentation.components.LoadingStateView
import br.ufrn.imd.massosync.presentation.components.MassoTopBar
import br.ufrn.imd.massosync.presentation.components.OfflineWarningBanner
import br.ufrn.imd.massosync.presentation.state.EstadoTela
import br.ufrn.imd.massosync.presentation.state.TipoErroTela
import br.ufrn.imd.massosync.presentation.theme.MassoSyncTheme

@Composable
fun ClientesScreen(
    estadoTela: EstadoTela,
    onClienteClick: (String) -> Unit,
    onNovoClienteClick: () -> Unit,
    onTentarNovamente: () -> Unit,
    modifier: Modifier = Modifier,
    mostrarAvisoDesatualizado: Boolean = false,
    mensagemAvisoOffline: String? = null,
    obterUltimaSessao: (String) -> String? = { null }
) {
    Scaffold(
        topBar = {
            MassoTopBar(titulo = "MassoSync — Clientes")
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNovoClienteClick,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .semantics {
                        contentDescription = "Cadastrar novo cliente"
                    }
            ) {
                Text(
                    text = "+",
                    style = MaterialTheme.typography.headlineMedium
                )
            }
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (mostrarAvisoDesatualizado) {
                OfflineWarningBanner(
                    mensagem = mensagemAvisoOffline
                        ?: "Modo offline: exibindo os últimos dados salvos no dispositivo (podem estar desatualizados)."
                )
            }

            when (estadoTela) {
                is EstadoTela.Carregando -> {
                    LoadingStateView(
                        descricao = "Carregando clientes",
                        modifier = Modifier.fillMaxSize()
                    )
                }
                is EstadoTela.Vazio -> {
                    EmptyStateView(
                        titulo = "Nenhum cliente cadastrado",
                        mensagem = "Toque no botão '+' abaixo ou no convite para cadastrar " +
                            "seu primeiro cliente e começar o acompanhamento.",
                        textoAcao = "Cadastrar primeiro cliente",
                        onAcaoClick = onNovoClienteClick,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                is EstadoTela.Erro -> {
                    ErrorStateView(
                        titulo = estadoTela.tipo.titulo,
                        mensagem = estadoTela.mensagem,
                        onTentarNovamente = onTentarNovamente,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                is EstadoTela.Sucesso -> {
                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            top = 8.dp,
                            end = 16.dp,
                            bottom = 80.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(estadoTela.clientes, key = { it.id }) { cliente ->
                            ClienteCard(
                                cliente = cliente,
                                ultimaSessao = obterUltimaSessao(cliente.id),
                                onClick = { onClienteClick(cliente.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview
@Composable
fun ClientesScreenComDadosPreview() {
    val mockClientes = listOf(
        Cliente("1", "Maria Silva", "(11) 98765-4321"),
        Cliente("2", "João Souza", "(11) 91234-5678"),
        Cliente("3", "Ana Costa", "(21) 99999-0000")
    )
    MassoSyncTheme {
        ClientesScreen(
            estadoTela = EstadoTela.Sucesso(clientes = mockClientes, sessoes = emptyList<Sessao>()),
            onClienteClick = {},
            onNovoClienteClick = {},
            onTentarNovamente = {},
            obterUltimaSessao = { id -> if (id == "1") "10/10/2026 - Massagem Relaxante" else null }
        )
    }
}

@Preview
@Composable
fun ClientesScreenVaziaPreview() {
    MassoSyncTheme {
        ClientesScreen(
            estadoTela = EstadoTela.Vazio,
            onClienteClick = {},
            onNovoClienteClick = {},
            onTentarNovamente = {}
        )
    }
}

@Preview
@Composable
fun ClientesScreenErroPreview() {
    MassoSyncTheme {
        ClientesScreen(
            estadoTela = EstadoTela.Erro(
                tipo = TipoErroTela.SEM_CONEXAO,
                mensagem = "Sem conexão com o servidor. Verifique sua internet e tente novamente."
            ),
            onClienteClick = {},
            onNovoClienteClick = {},
            onTentarNovamente = {}
        )
    }
}
