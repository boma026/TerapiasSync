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
  - `KtorMassoRemoteDataSource` utiliza o **Ktor Client** (com engine **OkHttp** no Android e **CIO** no Desktop) configurado com `expectSuccess = true` (para que status HTTP `4xx` e `5xx` lancem exceção) e `ignoreUnknownKeys = true` (para tolerar campos novos do backend).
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
  - Mantêm `MutableStateFlow` privados (`_uiState`, `_cadastroFormState`, `_novaSessaoFormState`) e expõem apenas `StateFlow` imutáveis, de modo que nenhuma tela com dados guarda estado de negócio em `remember`.
- **Estados Selados (`presentation.state`):**
  - `EstadoTela` é uma `sealed interface` com os estados `Carregando`, `Vazio`, `Sucesso` e `Erro` (diferenciando `TipoErroTela.SEM_CONEXAO` e `TipoErroTela.RESPOSTA_INVALIDA`).
  - `DetalheClienteEstado` modela os estados da tela de histórico do cliente (`Carregando`, `NaoEncontrado`, `Vazio`, `Sucesso` e `Erro`).
- **Telas Compose (`presentation.screens`):**
  - Coletam o estado com `collectAsStateWithLifecycle()` e utilizam expressões `when` exaustivas (**sem `else`**) sobre a classe selada, garantindo em tempo de compilação que todos os estados tenham representação visual adequada (indicador de progresso acessível, estado vazio com convite à ação, erro com botão de tentar novamente e lista de sucesso).

---

## 3. Caminho de um Dado do Backend até a Tela

1. **Requisição HTTP (`KtorMassoRemoteDataSource`):** O `MassoViewModel` inicia uma corrotina em `viewModelScope` emitindo `EstadoTela.Carregando` e invoca `repository.obterDados()`. O repositório chama o Ktor Client (`GET /clientes` e `GET /sessoes`).
2. **Desserialização em DTO (`ClienteDto` / `SessaoDto`):** O plugin `ContentNegotiation` com `kotlinx.serialization` (`ignoreUnknownKeys = true`) converte o payload JSON em objetos `ClienteDto` e `SessaoDto`. Se o servidor retornar status 4xx/5xx (`expectSuccess = true`) ou JSON inválido, a exceção é traduzida para `FalhaDominio.RespostaInvalida`; se houver falha de socket/rede, para `FalhaDominio.SemConexao`.
3. **Atualização do Cache Local e Mapeamento para o Domínio (`MassoRepositoryImpl`):** Com resposta válida, os DTOs são gravados no `DataStoreMassoLocalDataSource` e convertidos para entidades puras do domínio (`Cliente` e `Sessao`) via `toDomain()`. Caso a rede falhe, o repositório lê o último `CachePayloadDto` salvo no DataStore e devolve as entidades marcadas com `origemLocalDesatualizada = true`.
4. **Atualização do `StateFlow` (`MassoViewModel`):** O ViewModel recebe `DadosMasso` e atualiza o `_uiState` (`MutableStateFlow`) com `EstadoTela.Vazio` (se a lista estiver vazia) ou `EstadoTela.Sucesso(clientes, sessoes)` (ou `EstadoTela.Erro` caso não haja rede nem cache).
5. **Recomposição da Interface (`@Composable`):** A tela coleta o `StateFlow` com `collectAsStateWithLifecycle()` e avalia a `sealed interface` em um `when` sem `else`, renderizando a lista de clientes/sessões (e o banner `OfflineWarningBanner` se os dados vierem do cache local ou se houver falha ao salvar no servidor).

---

## 4. Justificativa do Gerenciamento de Estado e da Persistência Local

### 4.1. Gerenciamento de Estado (`ViewModel` + `StateFlow` + `sealed interface`)
1. **Previsibilidade e Fluxo Unidirecional (UDF):** Toda mutação ocorre exclusivamente dentro do ViewModel em resposta a eventos explícitos (`carregarDados()`, `tentarNovamente()`, `adicionarCliente()`, `adicionarSessao()`). As funções `@Composable` apenas leem o estado imutável e emitem callbacks, eliminando efeitos colaterais e regras de negócio na UI.
2. **Segurança em Tempo de Compilação:** O uso de `sealed interface` (`EstadoTela` e `DetalheClienteEstado`) aliado ao `when` sem ramo `else` impede estados inconsistentes (como exibir simultaneamente um indicador de carregamento e uma mensagem de erro) e força o tratamento visual de qualquer novo estado adicionado.
3. **Sobrevivência a Mudanças de Configuração e Ciclo de Vida:** O `ViewModel` preserva o estado em rotações de tela no Android e redimensionamentos de janela no Desktop (incluindo a transição adaptativa entre o layout compacto em pilha e o layout Master-Detail em duas colunas), enquanto `collectAsStateWithLifecycle()` interrompe coletas desnecessárias quando a interface está em segundo plano.
4. **Testabilidade Determinística:** Por expor um `StateFlow` puro e receber o repositório por injeção de dependência no construtor, o ViewModel pode ser testado de maneira determinística em `commonTest` com `runTest`, `StandardTestDispatcher` e **Turbine** sem depender de emulador.

### 4.2. Persistência Local (`Jetpack DataStore Preferences Core`)
- **Adequação ao Volume e Formato do MVP:** O domínio do MassoSync no MVP consiste na carteira de clientes e histórico de sessões de um terapeuta autônomo, cuja representação serializada em JSON (`CachePayloadDto`) é compacta e lida/atualizada de forma atômica a cada sincronização com o backend.
- **Suporte Nativo Multiplataforma e Coroutines:** O `androidx.datastore:datastore-preferences-core` funciona diretamente em `commonMain` (Android, Desktop JVM e iOS) sobre `coroutines` e `Flow`, garantindo gravações atômicas em disco sem bloquear a thread principal (`UI thread`) e exigindo apenas a resolução do caminho do arquivo (`filesDir` no Android e pasta do usuário no Desktop) via `expect`/`actual`.
