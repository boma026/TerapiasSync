# Registro de Uso de Inteligência Artificial — Sprints 1 e 2

**Projeto:** MassoSync  
**Disciplina:** DIM0524 — Desenvolvimento de Sistemas para Dispositivos Móveis  
**Equipe:** boma026  

---

## 1. Ferramentas Utilizadas
- **Antigravity CLI (Google DeepMind / Gemini)**: Utilizado como assistente de desenvolvimento em modo pair programming para aceleração de escrita de código, estruturação de arquitetura em camadas, configuração de testes multiplataforma e boas práticas da plataforma.

---

## 2. Escopo de Uso na Sprint 1

Na Sprint 1, o foco esteve na interface, navegação, adaptatividade e acessibilidade do MVP:

1. **Arquitetura de Telas e Componentes Reutilizáveis:**
   - Apoio na estruturação dos modelos de dados (`Cliente`, `Sessao`, `Tecnica`).
   - Criação de componentes próprios reutilizáveis (`ClienteCard`, `SessaoCard`, `TecnicaSelector`, `MassoTopBar`, `EmptyStateView`).
   - Implementação das telas do MVP com estado elevado (`ClientesScreen`, `DetalheClienteScreen`, `CadastroClienteScreen`, `NovaSessaoScreen`).
   - Inclusão de `@Preview` com dados simulados e cobertura de casos vazios (lista vazia e histórico sem atendimentos).

2. **Navegação com Rotas Tipadas e Deep Links:**
   - Configuração do **Navigation Compose** no `commonMain` com destinos tipados `@Serializable`.
   - Isolamento do `NavController` no `NavHost`, fornecendo callbacks para as telas.
   - Configuração de Deep Link tipado (`massosync://cliente/{clienteId}`) com suporte no manifesto Android (`AndroidManifest.xml`).

3. **Tema, Responsividade e Adaptatividade:**
   - Definição do tema Material 3 claro e escuro (`MassoSyncTheme`), utilizando estritamente os papéis de cores (`primary`, `surface`, `onSurface`, etc.).
   - Suporte adaptativo com base na largura da janela (`currentWindowAdaptiveInfo().windowSizeClass`):
     - Largura Compacta (< 600 dp): navegação em pilha padrão.
     - Largura Média/Expandida (≥ 600 dp): layout Master-Detail (dois painéis: lista de clientes à esquerda e detalhes/atendimentos à direita).
   - Prevenção de overflow com rolagem e `safeDrawingPadding()`.

4. **Acessibilidade:**
   - Adição de `contentDescription` em todos os elementos interativos sem rótulo visível.
   - Marcação de cabeçalhos semânticos com `semantics { heading() }`.
   - Garantia de alvos de toque mínimos de 48 × 48 dp.
   - Uso de `Modifier.selectable` com `Role.RadioButton` no seletor de técnicas.

---

## 3. Escopo de Uso na Sprint 2

Na Sprint 2, o foco esteve na arquitetura em camadas (`domain`, `data`, `presentation`), gerenciamento de estado com `ViewModel` e `StateFlow`, integração com backend via Ktor Client, persistência local com DataStore e suíte de testes automatizados:

1. **Separação em Camadas (`domain`, `data`, `presentation`) e Koin:**
   - Reorganização do `commonMain` garantindo que `domain` não dependa de Compose, Ktor, DataStore ou Koin.
   - Declaração da interface `MassoRepository` no domínio e implementação `MassoRepositoryImpl` em `data`.
   - Configuração do módulo de injeção de dependência com **Koin** (`AppModule.kt`).

2. **ViewModel Multiplataforma e Estados Selados:**
   - Implementação de `MassoViewModel` e `DetalheClienteViewModel` expondo `StateFlow` imutável e mantendo `MutableStateFlow` privado.
   - Criação das interfaces seladas `EstadoTela` e `DetalheClienteEstado` (`Carregando`, `Vazio`, `Sucesso`, `Erro`), consumidas nas telas via `collectAsStateWithLifecycle()` e tratadas com `when` exaustivo sem `else`.

3. **Cliente HTTP (Ktor), DTOs e Tratamento de Falhas de Rede:**
   - Criação de `ClienteDto`, `SessaoDto` e `CachePayloadDto` com funções explícitas `toDomain()` e `toDto()`.
   - Configuração do `KtorMassoRemoteDataSource` com `expectSuccess = true` e `ignoreUnknownKeys = true`.
   - Mapeamento das exceções de rede e serialização para `FalhaDominio.SemConexao` e `FalhaDominio.RespostaInvalida`, cada uma refletida em um `TipoErroTela` próprio na interface.
   - Configuração de `expect`/`actual` para URL do backend (`obterUrlBaseBackend()`) e caminho de persistência (`obterCaminhoPersistencia()`), além da permissão `INTERNET` no `AndroidManifest.xml`.

4. **Persistência Local e Funcionamento Offline:**
   - Implementação do `DataStoreMassoLocalDataSource` com `androidx.datastore:datastore-preferences-core`.
   - Estratégia offline-first em `MassoRepositoryImpl`: exibição do último conteúdo salvo localmente quando não há conexão, acompanhado do banner de aviso de dados potencialmente desatualizados (`OfflineWarningBanner`).

5. **Testes de ViewModel (Turbine) e de Interface (`runComposeUiTest`):**
   - Implementação de testes de ViewModel com `Turbine`, `runTest`, `StandardTestDispatcher` e dublês (`FakeMassoRepository`), cobrindo sequências de carregamento, lista vazia, erros de conexão/resposta inválida, tentativa de recuperação (`tentarNovamente`) e adição de clientes/sessões.
   - Implementação de testes de repositório com `MockEngine` do Ktor Client.
   - Implementação de testes de interface no alvo desktop (`runComposeUiTest`) verificando as telas principais, validação de formulários (casos inválido e válido), estados vazio e de erro, e fluxo de navegação.
   - Atualização do pipeline de CI (`.github/workflows/ci.yml`) com instalação de `libgl1`, `libegl1` e `libfontconfig1` e execução dos testes desktop.

---

## 4. Validação e Controle Humano
- Todas as sugestões e códigos gerados foram inspecionados quanto ao cumprimento dos critérios da rubrica da disciplina.
- O código foi validado localmente com as tarefas do Gradle:
  - `./gradlew ktlintCheck detekt` (aprovado sem violações)
  - `./gradlew :desktopApp:desktopTest` e `./gradlew :shared:desktopTest` (todos os testes de ViewModel, Repositório e UI verdes)
  - `./gradlew :androidApp:assembleDebug` (APK gerado com sucesso)
