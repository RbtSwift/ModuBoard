# ModuBoard 2.0

Teclado Android open-source baseado no [HeliBoard 4.2](https://github.com/HeliBorg/HeliBoard), reconstruído sobre a regra do **Chassi Limpo**: o núcleo do teclado (QWERTY, sugestões, painel nativo de emojis, área de transferência, dispatch de toque, insets e altura) é 100% original do HeliBoard, e todo o app de configurações foi reescrito em Jetpack Compose.

- **Versão:** 2.0.0 (`versionCode 20`)
- **Pacote:** `com.rbtswift.moduboard`
- **Licença:** GPL-3.0 (código), Apache-2.0 e CC-BY-SA-4.0 (materiais de terceiros)

## Destaques

- **8 categorias** com ajustes essenciais e sanfona de *Ajustes avançados*, sem gaveta "Extras" e sem menu legado.
- **Busca Global** que indexa categorias, itens avançados e os 10 módulos.
- **10 módulos**: 9 nativos ligados às preferências reais do motor e o **Assistente de IA** exclusivo.
- **Slot Superior de IA** acoplado acima da barra do teclado, no fluxo vertical, sem sobrepor teclas nem a barra de gestos.
- **Onboarding em 3 passos**, Estúdio de Temas `.modutheme`, backup `.modubackup` e Barra Superior configurável.
- **Pronto de fábrica:** tecla de emoji visível, barra superior em *Teclas + sugestões*, autocorreção, backspace desfaz correção, ponto com dois espaços, busca de emojis e dicionários PT-BR + emojis embutidos.

## Assistente de IA

O cliente HTTP é único, no formato OpenAI-compatible, com cinco provedores: Gemini, OpenAI, Groq, OpenRouter e um endpoint customizado. A chave fica apenas no armazenamento privado do app. A permissão `INTERNET` é usada **exclusivamente** quando você dispara uma ação de IA ou toca em *Testar conexão*; o teclado permanece offline em todo o resto.

## Build

```bash
export JAVA_HOME=/caminho/para/jdk-21
export ANDROID_HOME=/caminho/para/android-sdk
./gradlew :app:assembleDebug      # app/build/outputs/apk/debug/ModuBoard_2.0.0-debug.apk
./gradlew :app:assembleRelease    # app/build/outputs/apk/release/ModuBoard_2.0.0-release.apk
./gradlew :app:testDebugUnitTest
```

A assinatura de release lê `keystore.properties` e o keystore local, ambos fora do controle de versão.

## Créditos e licenças

- Núcleo do teclado: [HeliBoard](https://github.com/HeliBorg/HeliBoard) 4.2 (GPL-3.0).
- Dicionários: [aosp-dictionaries](https://codeberg.org/Helium314/aosp-dictionaries) (Apache-2.0 / CC-BY-SA-4.0), incluindo PT-BR e emojis CLDR.
- Design e identidade visual: [ModuBoard-Design](https://github.com/RbtSwift/ModuBoard-Design).
- Licenças completas: [`LICENSE`](LICENSE), [`LICENSE-Apache-2.0`](LICENSE-Apache-2.0), [`LICENSE-CC-BY-SA-4.0`](LICENSE-CC-BY-SA-4.0).

## Links

- Repositório: https://github.com/RbtSwift/ModuBoard
- Releases: https://github.com/RbtSwift/ModuBoard/releases
