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

APKs em `app/build/outputs/apk/{debug,release}/ModuBoard_0.1.0-phase1-*.apk`.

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
