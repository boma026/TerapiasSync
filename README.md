# TerapiasSync (MassoSync) 💆‍♀️📱

**MassoSync** é um aplicativo multiplataforma voltado para terapeutas autônomos registrarem seus atendimentos. O aplicativo centraliza os dados dos clientes e os tratamentos realizados de forma rápida, funcionando com estratégia **offline-first** (dados reais via backend com cópia local persistida em disco para uso sem internet).

Este projeto é desenvolvido com **Kotlin Multiplatform (KMP)** e **Compose Multiplatform**, compartilhando 100% da interface e da lógica de negócios no `commonMain`.

---

## 🎯 Visão e MVP
O MVP (Produto Mínimo Viável) foca no essencial para o terapeuta no momento do atendimento:
* Cadastro simplificado de clientes.
* Registro de sessões com detalhamento da técnica (*Massagem Relaxante*, *Reflexologia Podal* e *Termoterapia*).
* Visualização do histórico de evolução ordenado da sessão mais recente para a mais antiga.
* Funcionamento offline com persistência local (sobrevive ao fechamento do app e abre sem rede exibindo o último conteúdo salvo com aviso de dados offline).

Documentação complementar:
* [Proposta do Projeto](docs/proposta.md)
* [Histórias de Usuário](docs/user-stories.md)
* [Arquitetura e Gerenciamento de Estado (`docs/arquitetura.md`)](docs/arquitetura.md)
* [Registro de Uso de IA (`docs/uso-de-ia.md`)](docs/uso-de-ia.md)

---

## 🛠️ Tecnologias e Arquitetura
* **Linguagem:** Kotlin Multiplatform (`commonMain`, `androidMain`, `jvmMain`, `iosMain`)
* **Interface:** Compose Multiplatform com Material 3 e layout adaptativo (`WindowWidthSizeClass`)
* **Arquitetura:** Camadas separadas (`domain`, `data`, `presentation`) + MVVM com `ViewModel` multiplataforma e `StateFlow` imutável
* **Estados de Interface:** Classes seladas (`EstadoTela` e `DetalheClienteEstado`: `Carregando`, `Vazio`, `Sucesso` e `Erro`) tratadas com `when` exaustivo (sem `else`)
* **Injeção de Dependência:** Koin (`koin-core`, `koin-compose`, `koin-compose-viewmodel`)
* **Rede e Serialização:** Ktor Client (`expectSuccess = true`) + `kotlinx.serialization` (`ignoreUnknownKeys = true`) com DTOs separados das entidades de domínio e mapeamento para falhas do domínio (`FalhaDominio.SemConexao` e `FalhaDominio.RespostaInvalida`)
* **Persistência Local:** Jetpack DataStore Preferences Core multiplataforma (`filesDir` no Android e diretório do usuário no Desktop)
* **Testes Automatizados:** Turbine + `kotlinx-coroutines-test` (ViewModel), Ktor `MockEngine` (Repositório) e `runComposeUiTest` (Testes de Interface no alvo Desktop)

---

## 🚀 Como Rodar o Projeto (em menos de 15 minutos)

### 1. Pré-requisitos
* **JDK 17** ou superior instalado e configurado no `JAVA_HOME`.
* **Android SDK** (API 34+) caso deseje compilar/executar o alvo Android (via Android Studio).
* Não é necessária nenhuma configuração manual de chave para rodar localmente: o aplicativo possui persistência local automática e suporte a servidor configurável.

### 2. Como Apontar para o Backend
O endereço base do backend é resolvido por plataforma via `expect`/`actual` (`obterUrlBaseBackend()`):
* **Android (Emulador):** aponta por padrão para `http://10.0.2.2:8080` (com permissão `android.permission.INTERNET` no `AndroidManifest.xml`).
* **Desktop (JVM):** aponta por padrão para `http://localhost:8080`, podendo ser sobrescrito pela variável de ambiente `MASSOSYNC_API_URL` ou propriedade JVM `-Dmassosync.api.url`.
  * **Modo API REST / Backend:** aponte `MASSOSYNC_API_URL` para a URL do servidor (endpoints `GET/POST /clientes` e `GET/POST /sessoes`).
  * **Modo Memória (sem servidor externo):** defina `MASSOSYNC_API_URL=memoria` para simular respostas online imediatas em memória.
  * **Modo Offline (sem rede):** se o backend não estiver acessível na porta configurada, o app faz fallback automático para a cópia local persistida no **DataStore**, exibindo o último conteúdo recebido e um aviso de que os dados podem estar desatualizados.

Exemplo no Desktop apontando para um backend específico ou modo memória:
```bash
# Linux / macOS
MASSOSYNC_API_URL=http://localhost:8080 ./gradlew :desktopApp:run

# Windows (PowerShell)
$env:MASSOSYNC_API_URL="memoria"; .\gradlew.bat :desktopApp:run
```

### 3. Executando o App
#### Desktop (Windows / macOS / Linux)
```bash
./gradlew :desktopApp:run
```

#### Android (APK de Debug)
Para gerar o APK de debug via linha de comando:
```bash
./gradlew :androidApp:assembleDebug
```
O APK gerado ficará em `androidApp/build/outputs/apk/debug/androidApp-debug.apk` (também anexado na Release do GitHub).

### 4. Como Rodar os Testes e Linters
Todos os testes de ViewModel (com Turbine e dublês), testes de repositório (Ktor MockEngine) e testes de interface (`runComposeUiTest`) rodam no alvo Desktop:

```bash
# Rodar todos os testes (ViewModel + Repositório + UI Compose Desktop)
./gradlew :desktopApp:desktopTest
# ou diretamente no módulo compartilhado:
./gradlew :shared:jvmTest

# Rodar verificação de estilo e análise estática (ktlint + detekt)
./gradlew ktlintCheck detekt
```
> **Nota para Linux (CI / Ubuntu):** Para executar os testes de UI do Compose Desktop em ambientes Linux headless, instale antes as bibliotecas gráficas: `sudo apt-get install -y libgl1 libegl1 libfontconfig1`.

---

## 📦 Entregas por Sprint

### Sprint 2 — Arquitetura, Dados Reais, Persistência Offline e Testes
1. **Estado e Arquitetura (`domain`, `data`, `presentation`):**
   - `MassoViewModel` e `DetalheClienteViewModel` com `StateFlow` imutável e `MutableStateFlow` privado.
   - Telas coletando estado com `collectAsStateWithLifecycle()` sem regras de negócio em `@Composable`.
   - Domínio puro em `br.ufrn.imd.massosync.domain` sem dependências de Compose, Ktor, DataStore ou Koin.
   - Repositório definido por interface no domínio (`MassoRepository`) e injetado via Koin.
2. **Estados da Interface:**
   - Classes seladas `EstadoTela` e `DetalheClienteEstado` (`Carregando`, `Vazio`, `Sucesso`, `Erro`) renderizadas com `when` sem `else`.
   - Indicador de carregamento com `contentDescription`, tela vazia com mensagem e botão de ação, e tela de erro com mensagem específica e botão `"Tentar novamente"`.
3. **Dados Reais e Tratamento de Erros de Rede:**
   - Cliente HTTP Ktor com `expectSuccess = true` e `kotlinx.serialization` com `ignoreUnknownKeys = true`.
   - DTOs (`ClienteDto`, `SessaoDto`) isolados no pacote `data.dto` com mapeamento explícito (`toDomain()` / `toDto()`).
   - Conversão de falhas HTTP/JSON/IO para `FalhaDominio.SemConexao` e `FalhaDominio.RespostaInvalida`, cada uma com estado visual próprio (`TipoErroTela.SEM_CONEXAO` e `TipoErroTela.RESPOSTA_INVALIDA`).
4. **Persistência Local (Offline-First):**
   - Persistência multiplataforma com Jetpack DataStore Preferences (`DataStoreMassoLocalDataSource`).
   - Os dados cadastrados sobrevivem ao fechamento do aplicativo e permitem abrir o app sem rede exibindo o último conteúdo salvo com banner informativo.
5. **Testes Automatizados e CI:**
   - **7 testes de ViewModel** com Turbine, `runTest`, `StandardTestDispatcher` e dublês (`MassoViewModelTest`).
   - **3 testes de Repositório/Rede** com Ktor `MockEngine` (`MassoRepositoryImplTest`).
   - **8 testes de Interface** com `runComposeUiTest` cobrindo todas as telas, formulário válido/inválido, navegação e estados vazio/erro (`MassoUiTest`).

### Sprint 1 — Interface, Navegação, Adaptatividade e Acessibilidade
- **Telas do MVP:** `ClientesScreen`, `DetalheClienteScreen`, `CadastroClienteScreen` e `NovaSessaoScreen`.
- **Navegação Tipada e Deep Link:** Rotas `@Serializable` e suporte a `massosync://cliente/{clienteId}`:
  ```bash
  adb shell am start -a android.intent.action.VIEW -d "massosync://cliente/1"
  ```
- **Adaptatividade:** Layout em pilha para telas compactas (< 600 dp) e **Master-Detail** em duas colunas para telas médias/expandidas (≥ 600 dp).
- **Acessibilidade:** `contentDescription`, cabeçalhos semânticos (`heading()`), alvos de toque mínimos de 48 × 48 dp e `Role.RadioButton`.

---

## 🎥 Vídeo de Demonstração (5 minutos)
* 🔗 **Link do vídeo:** *(Inserir aqui o link do YouTube/Google Drive gravado pela equipe)*
