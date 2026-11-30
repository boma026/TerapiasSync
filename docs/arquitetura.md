# Arquitetura do Aplicativo — MassoSync

**Disciplina:** DIM0524 — Desenvolvimento de Sistemas para Dispositivos Móveis  
**Equipe:** boma026  

---

## 1. Visão Geral e Diagrama de Camadas

O aplicativo **MassoSync** adota uma arquitetura em camadas no módulo compartilhado (`shared/src/commonMain`), separando responsabilidades em **Apresentação (`presentation`)**, **Domínio (`domain`)** e **Dados (`data`)**, seguindo o padrão **MVVM (Model-View-ViewModel)** com fluxo unidirecional de dados (UDF) e estratégia **offline-first**.

```mermaid
flowchart TD
    subgraph Presentation["Camada de Apresentação (presentation)"]
        UI["Telas Compose (@Composable)<br/>ClientesScreen, DetalheClienteScreen,<br/>CadastroClienteScreen, NovaSessaoScreen"]
        VM["ViewModels Multiplataforma<br/>MassoViewModel, DetalheClienteViewModel"]
        State["Estado Imutável (StateFlow)<br/>ClientesUiState, DetalheClienteUiState,<br/>EstadoTela (Carregando, Vazio, Sucesso, Erro)"]
    end

    subgraph Domain["Camada de Domínio (domain)"]
        Entities["Entidades de Negócio<br/>Cliente, Sessao, Tecnica, FalhaDominio"]
        RepoInterface["Interface do Repositório<br/>MassoRepository"]
    end

    subgraph Data["Camada de Dados (data)"]
        RepoImpl["Implementação do Repositório<br/>MassoRepositoryImpl"]
        Remote["Fonte Remota (Ktor Client)<br/>KtorMassoRemoteDataSource / InMemory"]
        Local["Fonte Local (DataStore Preferences)<br/>DataStoreMassoLocalDataSource"]
        DTOs["DTOs e Mapeadores<br/>ClienteDto, SessaoDto, CachePayloadDto"]
    end

    UI -- "Eventos (funções)" --> VM
    VM -- "collectAsStateWithLifecycle()" --> State
    State -- "when exaustivo (sem else)" --> UI
    VM -- "Injeção pelo construtor (Koin)" --> RepoInterface
    RepoImpl -. "Implementa" .-> RepoInterface
    RepoImpl --> Remote
    RepoImpl --> Local
    Remote --> DTOs
    Local --> DTOs
    DTOs -- "toDomain() / toDto()" --> Entities
```

---

## 2. Responsabilidades de Cada Camada

### 2.1. Camada de Domínio (`br.ufrn.imd.massosync.domain`)
- **Isolamento Puro:** O pacote `domain` contém exclusivamente código Kotlin puro. Ele **não importa** Compose, Ktor, DataStore nem Koin.
- **Modelos de Domínio (`domain.model`):**
  - `Cliente`: representa o cliente atendido pelo terapeuta.
  - `Sessao`: representa um atendimento realizado vinculado a um cliente.
  - `Tecnica`: enumeração das técnicas do MVP (*Massagem Relaxante*, *Reflexologia Podal* e *Termoterapia*).
  - `FalhaDominio`: hierarquia selada de erros de negócio (`FalhaDominio.SemConexao` e `FalhaDominio.RespostaInvalida`), desacoplando o restante do app de exceções específicas de bibliotecas HTTP ou de serialização.
- **Contratos (`domain.repository`):**
  - `MassoRepository`: interface declarada no domínio e consumida pelos ViewModels via injeção de dependência.

### 2.2. Camada de Dados (`br.ufrn.imd.massosync.data`)
- **DTOs e Conversão Explícita (`data.dto`):**
  - `ClienteDto`, `SessaoDto` e `CachePayloadDto` anotados com `@Serializable` (`kotlinx.serialization`).
  - Funções de extensão explícitas (`toDomain()` e `toDto()`) garantem que alterações no contrato JSON do backend não afetem as entidades do domínio.
- **Fonte de Dados Remota (`data.remote`):**
  - `KtorMassoRemoteDataSource` utiliza o **Ktor Client** configurado com `expectSuccess = true` (para que status HTTP `4xx` e `5xx` lancem exceção) e `ignoreUnknownKeys = true` (para tolerar campos novos do backend).
  - Captura exceções de infraestrutura (`ClientRequestException`, `ServerResponseException`, `JsonConvertException`, `SerializationException` e erros de socket/IO) e as traduz para `FalhaDominio.SemConexao` ou `FalhaDominio.RespostaInvalida`.
  - O endereço base do backend é resolvido por plataforma via `expect fun obterUrlBaseBackend(): String` (`10.0.2.2:8080` no Android, `localhost:8080` ou variável `MASSOSYNC_API_URL` no Desktop).
- **Persistência Local (`data.local`):**
  - `DataStoreMassoLocalDataSource` utiliza o **Jetpack DataStore Preferences Core** multiplataforma para persistir a cópia local dos clientes e sessões em disco.
  - O caminho do arquivo é obtido por plataforma via `expect fun obterCaminhoPersistencia(): String` (usando `filesDir` no Android e diretório do usuário no Desktop/iOS).
- **Sincronização Offline-First (`data.repository.MassoRepositoryImpl`):**
  - Ao buscar dados (`obterDados()`), consulta a fonte remota e atualiza a cópia local no DataStore.
  - Caso ocorra falha de rede (`FalhaDominio`), verifica o cache local: se houver dados persistidos, retorna o último conteúdo salvo com a flag `origemLocalDesatualizada = true`, permitindo que o aplicativo abra sem rede e exiba um aviso ao usuário; se não houver cache local, propaga a `FalhaDominio` para exibição da tela de erro.

### 2.3. Camada de Apresentação (`br.ufrn.imd.massosync.presentation`)
- **ViewModels Multiplataforma (`presentation.viewmodel`):**
  - `MassoViewModel` e `DetalheClienteViewModel` recebem `MassoRepository` pelo construtor (injetado via **Koin**).
  - Mantêm um `MutableStateFlow` privado (`_uiState`) e expõem apenas um `StateFlow` imutável (`uiState`).
- **Estados Selados (`presentation.state`):**
  - `EstadoTela` é uma `sealed interface` com os estados `Carregando`, `Vazio`, `Sucesso` e `Erro` (diferenciando `TipoErroTela.SEM_CONEXAO` e `TipoErroTela.RESPOSTA_INVALIDA`).
  - `DetalheClienteEstado` modela os estados da tela de histórico do cliente (`Carregando`, `NaoEncontrado`, `Vazio`, `Sucesso` e `Erro`).
- **Telas Compose (`presentation.screens`):**
  - Coletam o estado com `collectAsStateWithLifecycle()` e utilizam expressões `when` exaustivas (**sem `else`**) sobre a classe selada, garantindo em tempo de compilação que todos os estados tenham representação visual adequada (indicador de progresso acessível, estado vazio com convite à ação, erro com botão de tentar novamente e lista de sucesso).

---

## 3. Justificativa do Gerenciamento de Estado

A escolha de **ViewModel multiplataforma + `StateFlow` com `data class` imutável e `sealed interface`** justifica-se por quatro motivos principais:

1. **Previsibilidade e Fluxo Unidirecional (UDF):** Toda mutação ocorre exclusivamente dentro do ViewModel em resposta a eventos explícitos (`carregarDados()`, `tentarNovamente()`, `adicionarCliente()`, `adicionarSessao()`). As funções `@Composable` apenas leem o estado imutável e emitem callbacks, eliminando efeitos colaterais e regras de negócio na UI.
2. **Segurança em Tempo de Compilação:** O uso de `sealed interface` (`EstadoTela` e `DetalheClienteEstado`) aliado ao `when` sem ramo `else` impede estados inconsistentes (como exibir simultaneamente um indicador de carregamento e uma mensagem de erro) e força o tratamento visual de qualquer novo estado adicionado.
3. **Sobrevivência a Mudanças de Configuração e Ciclo de Vida:** O `ViewModel` preserva o estado em rotações de tela no Android e redimensionamentos de janela no Desktop (incluindo a transição adaptativa entre o layout compacto em pilha e o layout Master-Detail em duas colunas), enquanto `collectAsStateWithLifecycle()` interrompe coletas desnecessárias quando a interface está em segundo plano.
4. **Testabilidade Determinística:** Por expor um `StateFlow` puro e receber o repositório por injeção de dependência no construtor, o ViewModel pode ser testado de maneira determinística em `commonTest` com `runTest`, `StandardTestDispatcher` e **Turbine**, validando toda a sequência de emissões (`Carregando → Sucesso`, `Carregando → Vazio`, `Carregando → Erro → Tentar Novamente → Sucesso`) sem depender de emulador.
