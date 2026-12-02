# ModuBoard

Teclado Android nativo do ecossistema ModuDock, construído sobre o chassi do
[HeliBoard](https://github.com/Helium314/HeliBoard).

| | |
|---|---|
| applicationId | `com.rbtswift.moduboard` (convive com o HeliBoard instalado) |
| Nome exibido / serviço de IME | ModuBoard |
| minSdk / targetSdk / compileSdk | 21 / 37 / 37 |
| Destaque padrão | `#FF6EA0` |
| Tema | segue o sistema (dia/noite automático a partir do Android 10) |

## Fase 1 — chassi pronto

- Chassi completo do HeliBoard 4.2 (motor de digitação, dicionários em
  `app/src/main/assets/dicts`, JNI, gestos, emoji, clipboard, previsões).
- Identidade ModuBoard: label do app, do serviço de IME, do verificador
  ortográfico e das configurações; authorities de provider próprias
  (`com.rbtswift.moduboard.clipprovider`, `com.rbtswift.moduboard.gestureprovider`).
- Ícone oficial (`art/moduboard/`) aplicado em `mipmap-*` (normal e redondo) e
  no ícone adaptativo: fundo gradiente violeta-magenta
  (`drawable/ic_launcher_background.xml`) com o teclado do logo como camada
  foreground. Regeneração: `python3 tools/generate_app_icons.py`.
- Cores: destaque `#FF6EA0` no teclado (trilha de gesto e teclas de ação), nas
  configurações e no assistente de configuração.

## Fase 2 — interface portada para Compose

A `SettingsActivity` agora abre na tela ModuBoard portada do protótipo, em
`app/src/main/java/helium314/keyboard/settings/moduboard/`:

| Arquivo | Conteúdo |
|---|---|
| `ModuTheme.kt` | paleta Adwaita (claro `#FAFAFA`/`#FFFFFF`, escuro `#1E1E1E`/`#2A2A2A`) com destaque `#FF6EA0`, tipografia e chave `moduboard_theme_mode` (Sistema/Claro/Escuro) |
| `ModuComponents.kt` | cartões agrupados, linhas de ação/switch/slider, switches Adwaita, botões-pílula, ícones circulares coloridos e glifos vetoriais desenhados em Compose |
| `ModuPrefs.kt` | leitura/escrita reativa de `SharedPreferences`, catálogo dos 6 módulos (`moduboard_module_*`) |
| `ModuBoardHomeScreen.kt` | cartão hero com status real do IME (`InputMethodManager`), idioma ativo, seletor rápido de tema, busca em tempo real e o `ModalBottomSheet` de teste com o teclado real |
| `ModuScreensWriting.kt` | Idiomas & Layouts, Correção de texto, Dicionários |
| `ModuScreensVisual.kt` | Aparência, Barra de Ferramentas, Layouts secundários, Módulos |
| `ModuScreensSystem.kt` | Preferências, Avançado (backup/restauração reais), Sobre |

Cada controle grava nas chaves reais do motor (`show_suggestions`,
`auto_correction`, `theme_key_borders`, `keyboard_height_scale_*`,
`toolbar_keys`, `show_number_row`, `key_longpress_timeout`, `vibrate_on`,
`horizontal_space_swipe`, `always_incognito_mode`, etc.). As telas originais do
HeliBoard continuam acessíveis pela tela inicial e pelas subtelas.

Duas flags são próprias do ModuBoard: os 6 módulos (`moduboard_module_*`) e
`moduboard_action_icons_on_enter`. O tema Claro/Escuro vale para o app; o teclado
segue o sistema quando o modo é Sistema (na Fase 3 o override passou a valer
também para o teclado real).

## Fase 3 — onboarding e os três primeiros módulos

**Onboarding de primeira abertura** (`settings/moduboard/ModuOnboarding.kt`):
quando o ModuBoard ainda não está ativado ou selecionado no
`InputMethodManager` e não existe `moduboard_onboarding_dismissed`, a
`SettingsActivity` abre nessa tela em vez da home. Dois passos nativos, com `✓`
quando concluídos:

1. ativar o IME (`Settings.ACTION_INPUT_METHOD_SETTINGS`);
2. selecionar o teclado (`InputMethodManager.showInputMethodPicker()`).

A tela observa o estado a cada 600 ms e libera a `moduboard_home` sozinha quando
os dois passos ficam prontos; o botão-pílula “Ir para Configurações” grava a flag
e libera na hora.

**Módulos desativados por padrão**: todas as chaves `moduboard_module_*` são
lidas com `false`, então o teclado abre idêntico ao HeliBoard/Gboard. O catálogo
de `ModuPrefs.kt` mostra primeiro os três implementados e depois os reservados
(`_diagonal_gestures`, `_offline_voice`, `_modudock_sync`).

| Módulo | Chave | Implementação |
|---|---|---|
| Calculadora & Conversor | `moduboard_module_calc` | `latin/moduboard/ModuCalc.kt` faz o parser (`+ - * / %`, parênteses, `=` final) e as conversões (`km`, `mi`, `m`, `cm`, `kg`, `lb`, `c`, `f`, `usd` com taxa fixa offline); `SuggestionStripView.setModuCalcResult` desenha a pílula com o resultado e o toque substitui o texto antes do cursor |
| Modo Dev & Terminal | `moduboard_module_dev` | botão “Dev” na barra superior alterna uma fileira (`Esc`, `Tab`, `Ctrl` sticky, `Alt`, `← ↓ ↑ →`, `{ } [ ] ; \| ~ >`); `latin/moduboard/ModuBoardBridge.kt` envia `KeyEvent` com `META_CTRL_ON`/`META_ALT_ON` ou insere o símbolo |
| Uma Mão / Teclas Gigantes | `moduboard_module_onehand` | ligar o módulo grava `one_handed_mode_enabled_false_false_false` + escala `0.85` e adiciona o botão “⇤” na barra superior, que dispara o `KeyCode.TOGGLE_ONE_HANDED_MODE` nativo |

Também na Fase 3: `KeyboardTheme.getColorsForCurrentTheme` passou a respeitar
`moduboard_theme_mode` (Claro/Escuro) no teclado real, e
`moduboard_action_icons_on_enter` controla os ícones de ação (Go/Buscar/Enviar/
Feito) no rótulo do Enter em `KeyLabel.kt`.

## Fase 3.1 — revisão contra Hacker's Keyboard, CodeBoard e Thumb-Key

Os três projetos foram clonados em `/tmp` e lidos no código-fonte. O que cada um
resolveu e o que entrou no ModuBoard:

| Referência | O que foi lido | O que mudou aqui |
|---|---|---|
| [Hacker's Keyboard](https://github.com/klausw/hackerskeyboard) | `LatinIME.getMetaState/sendModifiedKeyDownUp/sendKeyDown/Up`, `ModifierKeyState`, o hack de ConnectBot (`CTRL_SEQUENCES`/`ESC_SEQUENCES`) | Ctrl/Alt deixaram de ser flags próprias: a fileira Dev despacha `KeyCode.CTRL`/`ALT` pelo `LatinIME.onCodeInput`, então o `metaState` é o do motor e a próxima tecla sai por `InputLogic.sendDownUpKeyEventWithMetaState` (com `KeyCharacterMap.VIRTUAL_KEYBOARD` e `FLAG_SOFT_KEYBOARD \| FLAG_KEEP_TOUCH_MODE`), que é o formato que Termux/SSH aceitam. O estado decai sozinho depois da tecla, como no HK |
| [CodeBoard](https://github.com/gazlaws-dev/codeboard) | `layout/Definitions.addArrowsRow`, `addCopyPasteRow`, `addCustomRow`, `KeyboardLayoutBuilder.asRepeatable` | Fileira dev na ordem do CodeBoard (Esc, Tab, setas, depois símbolos agrupados `{ } ( ) [ ] < > ; : \| ~ / \\ = + - * & #`), setas e Tab com repetição ao segurar (60 ms), símbolos por `commitText` |
| [Thumb-Key](https://github.com/dessalines/thumb-key) | `KeyboardPosition`, `getAutoKeyWidth`, `keyPadding`, `ToggleCtrlMode`, `sendDownUpKeyEvent` | O módulo uma mão virou um ciclo de um toque: desligado → esquerda → direita → desligado, gravando `one_handed_mode_enabled/gravity/scale_*` com escala 0,92 (teclas folgadas) e o botão da barra superior refletindo o estado (`1M`/`⇤`/`⇥`) |

Outros ajustes da revisão:

- **Feedback visual dos modificadores**: `KeyboardActionListenerImpl` passou a
expor `currentMetaState` e um listener; a fileira Dev pinta Ctrl/Alt com o accent
enquanto estão armados e volta ao normal quando a tecla consome o modificador.
- **Calculadora**: guarda contra disparar no meio de um identificador
(`form10km`, `x=25c`) e teste unitário cobrindo `1250*0.15=`, `(45+15)/2=`,
`48/3`, `150+275`, divisão por zero e as conversões; o texto anterior na linha
fica intacto porque só o token da expressão é substituído.
- **Onboarding/estado padrão**: segue checando `InputMethodManager` a cada 600 ms
e todas as `moduboard_module_*` continuam nascendo em `false`.

## Fase 4 — gestos diagonais / cantos nas teclas

Módulo `moduboard_module_gestures`, desligado por padrão. Com ele desligado o
`PointerTracker` nem coleta estado de canto: toque, long-press e glide typing
ficam exatamente como no HeliBoard.

**Referências lidas em `/tmp`**

| Projeto | O que foi estudado | O que foi usado |
|---|---|---|
| [Unexpected Keyboard](https://github.com/Julow/Unexpected-Keyboard) | `Pointers.onTouchMove`: deadzone `|dx| + |dy| < swipe_dist_px`, direção por `atan2(dy,dx)` em 16 setores, `moved_to_center()` para desarmar o gesto, `getNearestKeyAtDirection` | Deadzone em soma absoluta (fração da tecla + piso de 10 px), quatro cantos por quadrante e cancelamento ao voltar ao centro |
| [FlickBoard](https://github.com/nightkr/flickboard) | `ui/Key.kt`: `swipeSlopSquared`, comparação de distância ao ponto inicial, `mostExtremePosFromDown`, release antes do slop = tap | Canto só dispara no up; abaixo do limiar continua letra; relativo ao ponto de descida, não à tecla |

**Como funciona** (`latin/moduboard/ModuCorners.kt`)

- `distance = |dx| + |dy|`; abaixo de `thresholdPx` o toque é letra normal.
- Limiar = `min(altura, 1,2 × largura) × fator`, com sensibilidade
`Curto 0,15` / `Padrão 0,25` / `Longo 0,38` e piso de 10 px.
- Arrastos quase retos (um eixo < 30% do outro) não são canto — evita símbolo
acidental em deslizes horizontais.
- Canto ativo cancela o timer de long-press; voltar ao centro desarma o canto e
**rearma** o long-press (padrão do FlickBoard).
- Sair da tecla (margem de 35% da altura) devolve o evento ao fluxo normal: o
glide typing e a seleção por arrasto continuam funcionando.

`PointerTracker` integra nos três pontos do ciclo de toque: `onDownEventInternal`
marca a tecla mapeada, `onMoveEventInternal` atualiza o canto e
`onUpEventInternal` despacha o canto **no lugar** da letra (com
`callListenerOnRelease` para fechar o estado da tecla). Texto entra por
`onCodeInput`; atalhos como `Ctrl+Z` saem como `KeyEvent` com
`KeyCharacterMap.VIRTUAL_KEYBOARD` e flags de teclado virtual
(`ModuBoardBridge.sendKeyChord`), o mesmo formato do Thumb-Key que Termux aceita.

**Mapa dos cantos**

| Teclas | NW | NE | SW / SE |
|---|---|---|---|
| Q..P | `1`..`0` | `! @ # $ % ^ & * ( )` | `@ # $ _ & - + ( )` |
| A..L | `! ? / : ; " ' = *` | símbolos seguintes | pontuação de programação |
| Z..M | `{ } [ ] \| ~` | `Ctrl+Z`, `Ctrl+C`, `Ctrl+V` em Z, C, V | `< > \| ~ _ + [ ]` |

**Dicas visuais** (`latin/moduboard/ModuCornerHints.kt`)

`MainKeyboardView.onDrawKeyTopVisuals` desenha os quatro rótulos por tecla, com
fonte reduzida (~20% da altura) e texto `KEY_TEXT` em alfa 0x70 — logo acompanha
Claro/Escuro/AMOLED. O canto alvo ganha fundo e texto no accent `#FF6EA0`;
`DrawingProxy.showModuCornerPreview` liga o `PointerTracker` ao desenho via
`invalidateKey`. Um cache de 500 ms evita ler preferências a cada tecla.

**Ajustes na UI**

Com o módulo ligado, a subtela **Módulos** mostra o grupo “Gestos Diagonais” com
os botões *Curto / Padrão / Longo*, o switch “Mostrar dicas nos cantos” e uma
prévia de tecla com os quatro cantos. Tudo recarrega o teclado na hora.

## Fase 5 — voz offline local (Whisper)

O módulo `_voice` (`moduboard_module_voice`, desligado por padrão) dita em
português sem sair do aparelho. A lista de módulos foi limpa: o card *Ponte
ModuDock (PC Sync)* e a chave `moduboard_module_modudock_sync` saíram, e o
contador da tela inicial agora reflete exatamente os 5 módulos reais
(`_calc`, `_dev`, `_onehand`, `_gestures`, `_voice`) — sem itens “em breve”.

**Modelo sob demanda** — nenhum `.bin` entra no APK. `ModuVoice` baixa
`ggml-tiny-q5_1.bin` (~32 MB, *Rápido*) ou `ggml-base-q5_1.bin` (~60 MB,
*Equilibrado*) por HTTPS do repositório oficial do whisper.cpp no Hugging
Face para `filesDir/whisper/`, com barra de progresso real, retomada por
`Range` (arquivo `.part`) e botão *Excluir modelo*. A subtela **Módulos**
mostra os controles inline quando o módulo está ativo, com idioma padrão
`Português (pt)`.

**Pipeline nativo** — o build nativo migrou de `ndk-build` para CMake
(`app/src/main/cpp/CMakeLists.txt`), que compila o `libjni_latinime.so`
(dicionários, a partir de `app/src/main/jni`) e o `libmoduwhisper.so` com
whisper.cpp 1.9.6 vendorizado (só CPU, `ggml` estático, NDK 28). A ponte
`ModuWhisper` expõe `initContext` / `transcribePcm` / `releaseContext`; o
contexto é carregado em `Dispatchers.IO` na primeira transcrição e reusado
enquanto o teclado está aberto.

**Captura e painel** — o microfone da barra superior chama `ModuVoiceHost`.
Sem permissão, um trampolim transparente (`ModuVoicePermissionActivity`) pede
`RECORD_AUDIO`; sem modelo, o painel avisa e leva direto à configuração de
download. Com tudo pronto, um painel compacto Adwaita (destaque `#FF6EA0`)
substitui a área das teclas com tempo decorrido, visualizador de nível RMS
e **Cancelar** / **Concluir**. A gravação usa `AudioRecord` em 16 kHz mono
PCM 16 bits, convertido para `FloatArray` em `[-1, 1]`; a transcrição roda no
`whisper.cpp` e o texto entra por `InputConnection.commitText` com
espaçamento inteligente e limpeza de marcações (`[MÚSICA]`, `(risos)`).

**Testes** — `ModuSpeechTest` cobre PCM→Float, RMS, limpeza do texto e
formatação do tempo. Versão `0.5.0-phase5` (`versionCode 5`).

## Fase 6 — memória de escrita (.modubackup)

Exportação e restauração da memória do teclado em um arquivo **`.modubackup`**
(ZIP comum, abre no seletor de arquivos do Android):

| Entrada | Conteúdo |
| --- | --- |
| `manifest.json` | `formatVersion = 1`, versão do app, `createdAtIso`, modelo do aparelho, contagem de palavras e de arquivos de histórico, flags de camadas |
| `history_dicts/` | cópia dos `UserHistoryDictionary.<locale>.dict` de `filesDir` (gírias, nomes, frequências, previsões contextuais) |
| `user_dictionary.json` | palavras, atalhos, locale e frequência do dicionário pessoal |
| `preferences.json` | preferências `moduboard_*`, idiomas ativos e idioma padrão (opcional) |

`ModuMemoryBackupManager` fecha o `DictionaryFacilitator` antes de ler os
`.dict` — o `closeDictionaries()` faz o flush das alterações pendentes — e, ao
final de exportar ou importar, chama `moduReloadDictionaries()`, que fecha e
refaz o `resetDictionaries`, então o teclado usa a memória restaurada na hora.

**Importação com pré-visualização** — o `.modubackup` escolhido é copiado para o
cache, tem só o `manifest.json` lido e validado (versão de formato, JSON, ZIP) e
um diálogo Adwaita mostra data, aparelho de origem e o resumo
(*“3 arquivos de aprendizado histórico · 48 palavras pessoais · Preferências
incluídas”*), com switches por camada. A restauração grava os históricos,
**mescla** o dicionário pessoal sem duplicar `palavra|atalho|locale` (a entrada
local vence) e só aplica preferências se o usuário pedir. Entradas com `..`,
caminho absoluto, barras invertidas ou subpastas são rejeitadas (Zip Slip).

**UI** — cartão *Memória de Escrita & Backup* na subtela **Dicionários**, com
switches do que exportar, pílula **Exportar Memória**
(`CreateDocument`, sugere `ModuBoard_Memoria_AAAA-MM-DD.modubackup`),
**Importar Memória** (`OpenDocument`) e **Compartilhar backup** (FileProvider com
authority `${applicationId}.moduboard.backup`). A subtela **Avançado** ganhou um
atalho para o mesmo cartão.

**Testes** — `ModuMemoryBackupTest` cobre geração do ZIP, leitura/validação do
manifesto, manifesto ausente, JSON malformado, versão desconhecida, Zip Slip e
mesclagem sem duplicatas. Versão `0.6.0-phase6` (`versionCode 6`).

## Fase 7 — Assistente de IA (opcional)

Módulo `moduboard_module_ai`, **desligado por padrão**, agnóstico de provedor e
sem SDK: `ModuAiClient` fala REST direto com `HttpURLConnection` em
`Dispatchers.IO`, usando `kotlinx.serialization` para montar o corpo e ler a
resposta.

| Provedor | Protocolo | Endpoint padrão | Modelo padrão |
| --- | --- | --- | --- |
| Google Gemini | `generateContent` | `generativelanguage.googleapis.com/v1beta/models/{model}:generateContent` | `gemini-2.5-flash` |
| OpenAI | OpenAI | `api.openai.com/v1/chat/completions` | `gpt-4o-mini` |
| Groq | OpenAI | `api.groq.com/openai/v1/chat/completions` | `llama-3.3-70b-versatile` |
| Customizado / Ollama | OpenAI | endpoint informado pelo usuário | `llama3.1` |

**Configuração** — em **Módulos → Assistente de IA** (quando ligado) aparecem,
no Design System Adwaita: seletor de provedor, **API Key mascarada**, campo de
modelo com sugestões rápidas (ex.: `gemini-2.5-flash`, `gpt-4o-mini`,
`llama-3.3-70b-versatile`), botão **Testar Conexão** com feedback imediato e o
gerenciador de **Prompts Personalizados** (criar/excluir atalhos como
*Transformar em commit Git*).

**Painel ✨** — com o módulo ativo, o ícone ✨ entra na barra superior; ao toque
um painel do tamanho do teclado substitui as teclas, lê `getSelectedText` ou,
sem seleção, `getTextBeforeCursor`, e mostra os chips *Corrigir Gramática*,
*Tom Profissional*, *Tom Casual*, *Resumir / Direto*, *Traduzir (PT ↔ EN)* e os
prompts do usuário. O comando livre abre um teclado compacto dentro do painel
(a janela do IME não é focável, então um `EditText` ali não receberia texto).
O resultado tem estado de carregamento, mensagens claras de erro (chave, limite,
rede) e as ações **Substituir**, **Inserir abaixo** e **Copiar**.

**Segurança** — a chave vive só nas preferências privadas do app. O
`.modubackup` exporta preferências `moduboard_*`, mas
`ModuBackupArchive.isExportablePreference` bloqueia qualquer chave com
`api_key`/`secret`/`token`/`password`, então compartilhar o backup nunca leva a
sua chave. O tráfego é HTTPS; HTTP em texto claro é liberado apenas para
`127.0.0.1`, `localhost` e `10.0.2.2` (Ollama local).

**Testes** — `ModuAiClientTest` cobre a montagem e o parsing dos dois protocolos,
normalização de endpoint, erros HTTP 401/429/400, resposta bloqueada, limpeza de
cercas de código e a garantia de que a API Key não aparece no `.modubackup`.
Versão `0.7.0-phase7` (`versionCode 7`).

## Fase 8 — Engine completa de temas & Estúdio `.modutheme` (v1.0.x)

O tema deixa de ser só cor de fundo: `ModuThemeEngine` resolve um `ModuTheme`
completo e o `ModuThemeColors` (implementação de `Colors` do chassi) desenha
fundo/gradiente, forma das teclas, bordas, sombra, texto, dicas, accent e
rastro do swipe. Também alimenta a calculadora, a fileira Dev, os gestos
diagonais, a voz offline e o painel de IA — nada fica com cor fixa.

### Galeria de fábrica (Aparência)

Quatro temas com prévia real das teclas em miniatura, gravados nas
preferências do motor e recarregados na hora:

| Tema | O que faz |
| --- | --- |
| **ModuBoard Padrão** | Claro/escuro adaptável com destaque `#FF6EA0` |
| **AMOLED Preto Puro** | Fundo `#000000` absoluto e teclas `#0A0A0A` |
| **Minimal Sem Bordas** | `STYLE_FLAT`, gap compacto e sem animação de toque |
| **Material Dinâmico** | Cores do papel de parede via `DynamicColors` (Android 12+) |

O seletor **Seguir Sistema / Claro / Escuro** continua no topo da tela e agora
recarrega o teclado renderizado no mesmo toque.

### Estúdio de criação

Editor em Compose com **prévia ao vivo** (barra superior, três fileiras,
funcionais, Enter em accent, dicas de canto e rastro) enquanto se ajusta:

- **Cores** — fundo (sólido ou **gradiente linear/radial** de 2 cores), teclas
  comuns, teclas funcionais, texto, dicas, accent e borda. Cores em hex
  `#RRGGBB`/`#AARRGGBB`, com validação e paleta de atalhos.
- **Formato** — *Arredondado*, *Sem bordas (flat)*, *Pílula*, *Retrô* (borda
  marcada) ou *Vidro translúcido*; raio de `0dp` a `24dp`; gap *Compacto*,
  *Padrão* ou *Folgado*; sombra/relevo 3D sutil.
- **Tipografia & efeitos** — fonte *Padrão*, *Arredondada*, *Mono* ou
  *Negrito*; toque *Padrão*, *Brilho na borda*, *Pop-up* ou *Minimal*; cor e
  espessura (`50%`–`200%`) do rastro.

### Meus Temas & `.modutheme`

Temas do usuário ficam em `filesDir/themes/*.modutheme` (JSON,
`formatVersion = 1`, `name`, `author`, cores, gradiente, forma, fonte, efeitos)
e aparecem em **Meus Temas** com aplicar, editar, duplicar, **exportar**
(`CreateDocument` sugerindo `NomeDoTema.modutheme`), **compartilhar** pelo
`FileProvider` e excluir. **Importar Tema** usa `OpenDocument`
(`.modutheme`/`.json`), valida o esquema, adiciona à lista e aplica na hora;
arquivo inválido mostra um diálogo claro.

### Integração com os módulos

- `MainKeyboardView` — fundo/gradiente, forma, raio, borda, fonte e rastro.
- Barra superior e pílula da **Calculadora** — accent do tema.
- Fileira **Dev & Terminal** — `Ctrl`/`Alt` armados em accent.
- **Gestos diagonais** — dicas no texto do tema e realce em accent.
- **Voz Offline** e **Assistente de IA** — painéis usam fundo, texto e accent
  da paleta ativa em vez dos valores fixos.

### Testes

`ModuThemeEngineTest` cobre round-trip de serialização, `formatVersion`
inválido, campos ausentes (fallback), chaves desconhecidas, hex inválido,
limites de raio/rastro, enums desconhecidos, gradiente inválido, nome de
arquivo, o slug ASCII dos nomes (`Cópia` → `copia`) e a geração dos quatro
temas de fábrica. Versão **1.0.1** (`versionCode 9`) — corrige o crash ao abrir
as configurações (`painterResource` não aceita o XML do adaptive icon; a marca
agora usa o PNG raster).

## Fase 9 — correções de runtime dos módulos (v1.0.2)

Testes funcionais e visuais no emulador Android 15 (x86_64) com todos os módulos
ligados expuseram quatro defeitos, corrigidos nesta versão (`versionCode 10`):

- **Painéis de Voz e IA sem toque**: os painéis eram somados ao `InputView`
  escondendo o `main_keyboard_frame` inteiro, o que deixava o painel desenhado
  porém fora da região tocável da janela do IME (a barra de navegação recebia o
  toque). Agora os painéis entram **dentro** do frame substituindo apenas a strip
  e as teclas, com altura fixa igual à do teclado.
- **Botões dos módulos escondidos**: 🎤, ✨, `Dev` e `1M` eram anexados ao fim da
  barra do HeliBoard, atrás do scroll. Passaram para o **início** da barra.
- **Ícones fora da paleta**: 🎤 e ✨ eram emoji coloridos; viraram vetores
  (`ic_modu_mic`, `ic_modu_sparkle`) tingidos com o `accent` do tema ativo.
- **Fileira Dev sem saída**: com a fileira aberta a barra (e o botão `Dev`)
  ficava escondida, prendendo o usuário. A fileira ganhou uma tecla `✕` de saída.
- **Rodapé dos painéis sob a barra de gestos**: os botões (`Copiar`, `Concluir`)
  caíam na área da barra de navegação e o toque era do sistema. O painel agora
  reserva o espaço da barra de navegação (insets + recurso do sistema) e a linha
  de ações ficou alinhada à esquerda, longe do atalho de troca de teclado.
- **Cabeçalho fora da área tocável**: o `✕` ficava acima do topo do frame do
  teclado e não recebia toque. O conteúdo do painel desceu para dentro da janela
  do IME.

Também validados em runtime nesta versão: download do `ggml-tiny-q5_1.bin` com
barra de progresso real; `libmoduwhisper.so` carregando e transcrevendo sem
crash; `Testar Conexão` e o painel ✨ contra um endpoint OpenAI-compatible local
(`http://10.0.2.2:8080/v1/chat/completions`) com `Substituir`, `Inserir abaixo`
e `Copiar`; e o ciclo completo exportar `.modubackup` → apagar palavras →
importar com prévia → 2 palavras restauradas.

## Protótipo de UI

`_ui-prototype/` guarda intacto o protótipo React/Vite (Design System Adwaita,
telas de configuração, preview de teclado) que serve de referência para a
Fase 2. Ele está fora do build do Gradle e não entra no APK:

```bash
cd _ui-prototype && bun install && bun run dev
```

## Build

Requisitos: JDK 17+, Android SDK com `platforms;android-37.0`,
`build-tools;37.0.0` e `ndk;28.0.13004108`.

```bash
echo "sdk.dir=/caminho/do/android-sdk" > local.properties
./gradlew assembleDebug assembleRelease
```

Nesta máquina o SDK fica em `Projetos/.android_tools/android-sdk` e o único JDK
com `javac` em `Projetos/.android_tools/jdk-21` (o `java` do sistema é um JRE
sem compilador):

```bash
export JAVA_HOME=/home/eusolravi/Projetos/.android_tools/jdk-21
export PATH="$JAVA_HOME/bin:$PATH"
export ANDROID_HOME=/home/eusolravi/Projetos/.android_tools/android-sdk
./gradlew assembleDebug assembleRelease
```

APKs em `app/build/outputs/apk/{debug,release}/ModuBoard_<versão>-<tipo>.apk`.

### Assinatura de release

`keystore.properties` + `release-keystore.jks` ficam fora do Git (ver
`.gitignore`). Sem esses arquivos o build de release usa a chave de debug.
Formato do `keystore.properties`:

```properties
storeFile=release-keystore.jks
storePassword=...
keyAlias=...
keyPassword=...
```

## Upstream e licença

Fork do HeliBoard (GPL-3.0). O README original está em
`docs/HELIBOARD-README.md`; o código herdado mantém os avisos de licença
originais (`LICENSE`, `LICENSE-Apache-2.0`, `LICENSE-CC-BY-SA-4.0`).
Alterações do ModuBoard: identidade, ícone, cores e empacotamento.

## Fase 9 — Configurações unificadas + central de emojis Emojibase (v1.1.0)

O menu legado do HeliBoard saiu da Home: **não existe mais "Todas as configurações
do HeliBoard"** e nenhuma rota abre as telas antigas. Todo ajuste vive no app
Compose do ModuBoard, com o mesmo Adwaita escuro/claro.

### Home e telas

- **Escrita e Idiomas:** Idiomas, Digitação e Tamanho, Correção e Sugestões.
- **Visual, Emojis e Barra:** Aparência e Temas, Emojis, Barra Superior.
- **Módulos e Memória:** 10 módulos, Dicionários e Memória.
- **Extras e Sobre:** três seções expansíveis (Layouts Avançados, Ajustes Finos
  de Teclas, Motor e Depuração) e a tela Sobre com versão, licença, créditos,
  GitHub e **Salvar log**.
- A **busca** (lupa no topo) indexa Home, os 10 módulos e todos os itens de
  Extras, abrindo a tela nativa correspondente.
- A **Coleta de Dados de Gestos** foi descartada de vez (sem tela, sem diálogo).

### Módulos

Além dos seis da v1.0.x (Calculadora, Fileira Dev, Uma Mão, Gestos Diagonais,
Voz Offline e Assistente de IA), entraram **Área de Transferência**, **Cursor e
Touchpad**, **Teclado Dividido** e **Digitação por Deslize** — todos ligados às
preferências reais do motor e desligados por padrão.

### Emojibase offline

`tools/build_emojibase.py` baixa o `emojibase-data` (pt/en compact + shortcodes)
e gera `app/src/main/assets/emojibase/emojibase.json` com ~1.900 emojis
(emoji, hexcode, label PT/EN, tags, grupo e variantes de tom de pele).

O painel de emojis do teclado (`ModuEmojiPanel`/`ModuEmojiHost`) substitui a
`EmojiPalettesView` com:

- busca offline sem acento em PT-BR e EN (`coracao` → ❤️, `risada` → 😂, `fire` → 🔥);
- abas de categorias + **Recentes** persistidos (`moduboard_emoji_recents`);
- popup de tons de pele no toque longo, respeitando o tom padrão configurado;
- rodapé `ABC`/`⌫` sempre acima da barra de gestos e cores herdadas do tema
  (Padrão, AMOLED, Material Dinâmico e `.modutheme`).

Com **Sugestões de emojis** ligadas, o painel abre já filtrado pela palavra antes
do cursor usando o mesmo índice offline.
