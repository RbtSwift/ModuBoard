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

Duas flags são próprias do ModuBoard, para as próximas fases: os 6 módulos
(`moduboard_module_*`) e `moduboard_action_icons_on_enter`. O tema Claro/Escuro
vale para o app; o teclado segue o sistema quando o modo é Sistema.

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
