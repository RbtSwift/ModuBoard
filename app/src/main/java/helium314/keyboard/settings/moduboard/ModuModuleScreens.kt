// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.moduboard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import helium314.keyboard.latin.settings.Defaults
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.settings.createPrefKeyForBooleanSettings
import helium314.keyboard.latin.utils.prefs
import helium314.keyboard.moduboard.AiProvider
import helium314.keyboard.moduboard.AiRequest
import helium314.keyboard.moduboard.ModuAiClient
import helium314.keyboard.settings.SettingsDestination
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ModuTextFieldRow(
    title: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String = "",
    subtitle: String? = null,
    secret: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    val p = moduPalette()
    var revealed by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = p.text, modifier = Modifier.weight(1f))
            if (secret) {
                Text(
                    if (revealed) "Ocultar" else "Mostrar",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = p.accentText,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { revealed = !revealed }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
        if (subtitle != null) Text(subtitle, fontSize = 12.sp, color = p.textSecondary)
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { if (placeholder.isNotEmpty()) Text(placeholder, fontSize = 13.sp, color = p.textSecondary) },
            singleLine = true,
            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.5.sp, color = p.text),
            visualTransformation = if (secret && !revealed) PasswordVisualTransformation() else VisualTransformation.None,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = p.accent,
                unfocusedBorderColor = p.border,
                focusedContainerColor = p.surfaceAlt,
                unfocusedContainerColor = p.surfaceAlt,
                cursorColor = p.accent,
            ),
        )
    }
    ModuDivider()
}

@Composable
fun ModuModuleScreen(
    moduleKey: ModuModuleKey,
    onBack: () -> Unit,
    navigate: (String) -> Unit,
    onNotify: (String) -> Unit,
) {
    val context = LocalContext.current
    val prefs = context.prefs()
    val p = moduPalette()
    val module = moduModule(moduleKey)
    var enabled by remember(moduleKey) { mutableStateOf(ModuPrefs.module(prefs, moduleKey)) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ModuPageHeader(module.title, module.badge, onBack)

        ModuCard(
            container = if (enabled) p.accent.copy(alpha = if (p.dark) 0.12f else 0.06f) else p.surface,
            borderColor = if (enabled) p.accent.copy(alpha = 0.3f) else p.border,
        ) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(44.dp).clip(CircleShape).background(module.accent), contentAlignment = Alignment.Center) {
                    ModuIcon(module.glyph, size = 21.dp, color = Color.White)
                }
                Spacer(Modifier.size(13.dp))
                Column(Modifier.weight(1f)) {
                    Text(module.description, fontSize = 12.5.sp, color = p.textSecondary, lineHeight = 16.sp)
                }
                Spacer(Modifier.size(8.dp))
                ModuSwitch(enabled) {
                    enabled = it
                    ModuPrefs.setModule(prefs, moduleKey, it)
                    onNotify((if (it) "Ativado: " else "Desativado: ") + module.title)
                }
            }
        }

        when (moduleKey) {
            ModuModuleKey.AI_ASSISTANT -> AiAssistantModule(navigate, onNotify)
            ModuModuleKey.CLIPBOARD -> ClipboardModule(navigate)
            ModuModuleKey.CURSOR_TOUCHPAD -> CursorModule()
            ModuModuleKey.TEXT_EXPANDER -> ExpanderModule(navigate)
            ModuModuleKey.MULTILINGUAL -> MultilingualModule(navigate)
            ModuModuleKey.KEY_POPUPS -> KeyPopupsModule(navigate)
            ModuModuleKey.GLIDE_TYPING -> GlideModule(navigate)
            ModuModuleKey.SPLIT_KEYBOARD -> SplitModule()
            ModuModuleKey.PRIVACY_INCOGNITO -> PrivacyModule()
            ModuModuleKey.PHYSICAL_KEYBOARD -> PhysicalModule()
        }
    }
}

@Composable
private fun ModuleCard(content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    ModuCard { Column(Modifier.fillMaxWidth()) { content() } }
}

// ---------------------------------------------------------------------------------------------
// Assistente de IA
// ---------------------------------------------------------------------------------------------

@Composable
private fun AiAssistantModule(navigate: (String) -> Unit, onNotify: (String) -> Unit) {
    val context = LocalContext.current
    val prefs = context.prefs()
    val p = moduPalette()
    val scope = rememberCoroutineScope()

    var provider by remember { mutableStateOf(ModuPrefs.aiProvider(prefs)) }
    var baseUrl by remember { mutableStateOf(ModuPrefs.aiBaseUrl(prefs)) }
    var apiKey by remember { mutableStateOf(ModuPrefs.aiKey(prefs)) }
    var model by remember { mutableStateOf(ModuPrefs.aiModel(prefs)) }
    var testing by remember { mutableStateOf(false) }
    var testResult by remember { mutableStateOf<String?>(null) }
    var testOk by remember { mutableStateOf(false) }
    var actions by remember { mutableStateOf(readAiActions(prefs)) }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ModuSection("Provedor") {
            ModuleCard {
                ModuSelectRow(
                    "Provedor",
                    "Cliente HTTP unificado no formato OpenAI-compatible",
                    provider.label,
                    AiProvider.entries.map { it.label to it.label },
                    onSelect = { label ->
                        val selected = AiProvider.entries.first { it.label == label }
                        provider = selected
                        if (model.isBlank() || AiProvider.entries.any { it.defaultModel == model }) {
                            model = selected.defaultModel
                            prefs.edit { putString(ModuPrefs.AI_MODEL, model) }
                        }
                        prefs.edit {
                            putString(ModuPrefs.AI_PROVIDER, selected.label)
                            putString(ModuPrefs.AI_BASE_URL, baseUrl)
                        }
                    },
                    divider = false,
                )
            }
        }

        ModuSection("Conexão") {
            ModuleCard {
                if (provider == AiProvider.CUSTOM) {
                    ModuTextFieldRow(
                        "URL base",
                        baseUrl,
                        { baseUrl = it },
                        placeholder = "https://meu-servidor/v1",
                        subtitle = "O endpoint final é <base>/chat/completions",
                        keyboardType = KeyboardType.Uri,
                    )
                } else {
                    ModuActionRow(
                        "Endpoint",
                        "Definido pelo provedor",
                        valueText = ModuAiClient.endpoint(provider, baseUrl).removePrefix("https://"),
                    )
                }
                ModuTextFieldRow(
                    "Chave de API",
                    apiKey,
                    { apiKey = it },
                    placeholder = "sk-…",
                    subtitle = "Guardada apenas no armazenamento privado do app",
                    secret = true,
                )
                ModuTextFieldRow(
                    "Modelo",
                    model,
                    { model = it },
                    placeholder = provider.defaultModel.ifEmpty { "nome-do-modelo" },
                    subtitle = if (provider.description.isNotEmpty()) provider.description else null,
                )
                Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Text("Presets rápidos", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = p.textSecondary)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        presetsFor(provider).forEach { preset ->
                            val selected = preset == model
                            Box(
                                Modifier
                                    .clip(CircleShape)
                                    .background(if (selected) p.accentSoft else p.surfaceAlt)
                                    .border(1.dp, if (selected) p.accent else p.border, CircleShape)
                                    .clickable {
                                        model = preset
                                        prefs.edit { putString(ModuPrefs.AI_MODEL, preset) }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                            ) {
                                Text(preset, fontSize = 11.5.sp, color = if (selected) p.accentText else p.textSecondary, maxLines = 1)
                            }
                        }
                    }
                }
                ModuDivider()
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ModuPillButton(
                            if (testing) "Testando…" else "Testar conexão",
                            onClick = {
                                prefs.edit {
                                    putString(ModuPrefs.AI_PROVIDER, provider.label)
                                    putString(ModuPrefs.AI_BASE_URL, baseUrl)
                                    putString(ModuPrefs.AI_KEY, apiKey)
                                    putString(ModuPrefs.AI_MODEL, model)
                                }
                                testing = true
                                testResult = null
                                scope.launch {
                                    val result = withContext(Dispatchers.IO) {
                                        ModuAiClient.complete(
                                            AiRequest(
                                                provider = provider,
                                                baseUrl = baseUrl,
                                                apiKey = apiKey,
                                                model = model,
                                                systemPrompt = "Você é um verificador de conexão. Responda apenas OK.",
                                                userPrompt = "ping",
                                                maxTokens = 8,
                                            )
                                        )
                                    }
                                    withContext(Dispatchers.Main) {
                                        testing = false
                                        testOk = result.success
                                        testResult = if (result.success) {
                                            "Conectado em ${result.latencyMs} ms · ${result.content.take(60)}"
                                        } else {
                                            "Falha: ${result.error}"
                                        }
                                    }
                                }
                            },
                            enabled = !testing,
                            icon = ModuGlyph.SEND,
                        )
                        if (testResult != null) {
                            Text(
                                testResult!!,
                                fontSize = 11.5.sp,
                                color = if (testOk) p.green else p.danger,
                                lineHeight = 15.sp,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "A internet é usada apenas quando você dispara uma ação de IA ou testa a conexão.",
                        fontSize = 11.5.sp,
                        color = p.textSecondary,
                    )
                }
            }
        }

        ModuSection("Ações rápidas", action = {
            ModuPillButton("Adicionar", {
                actions = actions + AiAction("Nova ação", "Descreva o que a IA deve fazer com o texto.")
                writeAiActions(prefs, actions)
            }, variant = "secondary", icon = ModuGlyph.PLUS)
        }) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                actions.forEachIndexed { index, action ->
                    ModuCard {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    action.label,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = p.text,
                                    modifier = Modifier.weight(1f),
                                )
                                Box(
                                    Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(p.surfaceAlt)
                                        .clickable {
                                            actions = actions.filterIndexed { i, _ -> i != index }
                                            writeAiActions(prefs, actions)
                                        },
                                    contentAlignment = Alignment.Center,
                                ) { ModuIcon(ModuGlyph.TRASH, size = 14.dp, color = p.textSecondary) }
                            }
                            OutlinedTextField(
                                value = action.label,
                                onValueChange = { newLabel ->
                                    actions = actions.toMutableList().also { it[index] = action.copy(label = newLabel) }
                                    writeAiActions(prefs, actions)
                                },
                                label = { Text("Rótulo do chip", fontSize = 11.sp) },
                                singleLine = true,
                                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp, color = p.text),
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = p.accent,
                                    unfocusedBorderColor = p.border,
                                    focusedContainerColor = p.surfaceAlt,
                                    unfocusedContainerColor = p.surfaceAlt,
                                ),
                            )
                            OutlinedTextField(
                                value = action.prompt,
                                onValueChange = { newPrompt ->
                                    actions = actions.toMutableList().also { it[index] = action.copy(prompt = newPrompt) }
                                    writeAiActions(prefs, actions)
                                },
                                label = { Text("Instrução enviada à IA", fontSize = 11.sp) },
                                minLines = 2,
                                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp, color = p.text),
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = p.accent,
                                    unfocusedBorderColor = p.border,
                                    focusedContainerColor = p.surfaceAlt,
                                    unfocusedContainerColor = p.surfaceAlt,
                                ),
                            )
                        }
                    }
                }
                ModuActionRow(
                    "Slot Superior no teclado",
                    "Abra pelo botão de IA na barra superior do teclado",
                    onClick = { onNotify("Ative o módulo e toque no ícone de IA na barra do teclado") },
                )
                ModuActionRow(
                    "Chave de API",
                    "Armazenamento privado do app; nenhum dado sai do aparelho sem sua ação",
                    trailing = { },
                    divider = false,
                )
            }
        }
    }
}

private fun presetsFor(provider: AiProvider): List<String> = when (provider) {
    AiProvider.GEMINI -> listOf("gemini-2.5-flash", "gemini-2.5-pro", "gemini-2.0-flash")
    AiProvider.OPENAI -> listOf("gpt-4o-mini", "gpt-4o", "gpt-4.1-mini")
    AiProvider.GROQ -> listOf("llama-3.3-70b-versatile", "llama-3.1-8b-instant", "mixtral-8x7b-32768")
    AiProvider.OPENROUTER -> listOf("google/gemini-2.5-flash", "openai/gpt-4o-mini", "anthropic/claude-3.5-sonnet")
    AiProvider.CUSTOM -> listOf("gpt-4o-mini", "llama3", "qwen2.5")
}

// ---------------------------------------------------------------------------------------------
// Área de Transferência
// ---------------------------------------------------------------------------------------------

@Composable
private fun ClipboardModule(navigate: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ModuleCard {
            PrefToggle(Settings.PREF_ENABLE_CLIPBOARD_HISTORY, "Histórico da área de transferência", Defaults.PREF_ENABLE_CLIPBOARD_HISTORY, "Guarda o que você copiou no teclado")
            PrefIntSlider(
                Settings.PREF_CLIPBOARD_HISTORY_RETENTION_TIME,
                "Tempo de retenção",
                Defaults.PREF_CLIPBOARD_HISTORY_RETENTION_TIME,
                1..121,
                valueLabel = { if (it > 120) "Sem limite" else "$it min" },
            )
            PrefToggle(Settings.PREF_CLIPBOARD_HISTORY_PINNED_FIRST, "Fixados no topo", Defaults.PREF_CLIPBOARD_HISTORY_PINNED_FIRST)
            PrefToggle(Settings.PREF_CLIPBOARD_USE_FILES, "Guardar imagens e arquivos", Defaults.PREF_CLIPBOARD_USE_FILES)
            PrefIntSlider(
                Settings.PREF_CLIPBOARD_FILES_SIZE_LIMIT,
                "Limite de tamanho",
                Defaults.PREF_CLIPBOARD_FILES_SIZE_LIMIT,
                1..1001,
                valueLabel = { if (it > 1000) "Sem limite" else "$it MB" },
            )
            PrefToggle(Settings.PREF_SUGGEST_CLIPBOARD_CONTENT, "Sugerir conteúdo copiado", Defaults.PREF_SUGGEST_CLIPBOARD_CONTENT)
            PrefToggle(Settings.PREF_ABC_AFTER_CLIP, "Voltar ao alfabético após colar", false, divider = false)
        }
        ModuleCard {
            ModuActionRow("Teclas da barra de clipboard", "Fixar, apagar, colar sem formatação", onClick = { navigate(SettingsDestination.Toolbar) })
            ModuActionRow("Layout da linha inferior", "Padrão, compacto ou estendido", onClick = { navigate(SettingsDestination.Layouts) }, divider = false)
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Cursor & Touchpad
// ---------------------------------------------------------------------------------------------

@Composable
private fun CursorModule() {
    val context = LocalContext.current
    val prefs = context.prefs()
    val horizontalOptions = listOf(
        "Mover cursor" to "MOVE_CURSOR",
        "Trocar idioma" to "SWITCH_LANGUAGE",
        "Alternar teclado numérico" to "TOGGLE_NUMPAD",
        "Alternar D-pad" to "TOGGLE_DPAD",
        "Nenhuma ação" to "NONE",
    )
    val verticalOptions = horizontalOptions + listOf("Modo touchpad" to "TOUCHPAD_MODE", "Ocultar teclado" to "HIDE_KEYBOARD")
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ModuleCard {
            PrefSelect(Settings.PREF_SPACE_HORIZONTAL_SWIPE, "Deslize horizontal na barra de espaço", readString(prefs, Settings.PREF_SPACE_HORIZONTAL_SWIPE, "MOVE_CURSOR"), horizontalOptions)
            PrefSelect(Settings.PREF_SPACE_VERTICAL_SWIPE, "Deslize vertical na barra de espaço", readString(prefs, Settings.PREF_SPACE_VERTICAL_SWIPE, "NONE"), verticalOptions)
            PrefToggle(Settings.PREF_DELETE_SWIPE, "Deslizar na tecla apagar", Defaults.PREF_DELETE_SWIPE, "Apaga palavras inteiras em vez de letras")
            PrefToggle(Settings.PREF_TOOLBAR_SWIPE_DOWN_TO_HIDE, "Ocultar teclado com deslize para baixo", true)
            PrefToggle(Settings.PREF_SHOW_DPAD_KEY, "Tecla D-pad", Defaults.PREF_SHOW_DPAD_KEY)
        }
        ModuleCard {
            PrefIntSlider(Settings.PREF_LANGUAGE_SWIPE_DISTANCE, "Distância para trocar de idioma", Defaults.PREF_LANGUAGE_SWIPE_DISTANCE, 1..40, valueLabel = { "nível $it" })
            PrefIntSlider(Settings.PREF_TOUCHPAD_SENSITIVITY, "Sensibilidade do touchpad", Defaults.PREF_TOUCHPAD_SENSITIVITY, 10..100, valueLabel = { "$it%" })
            PrefToggle(Settings.PREF_TOUCHPAD_EDGE_SCROLL, "Rolagem nas bordas do touchpad", true, divider = false)
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Expansor de Texto
// ---------------------------------------------------------------------------------------------

@Composable
private fun ExpanderModule(navigate: (String) -> Unit) {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ModuleCard {
            PrefToggle(Settings.PREF_AUTOCORRECT_SHORTCUTS, "Correção automática de atalhos", Defaults.PREF_AUTOCORRECT_SHORTCUTS, "Expande atalhos ao digitar")
            ModuActionRow("Atalhos (Atalho → Frase)", "Criar, editar e excluir no dicionário pessoal", onClick = { navigate(SettingsDestination.PersonalDictionaries) })
            ModuActionRow("Dicionário pessoal", "Palavras e frases por idioma", onClick = { navigate(SettingsDestination.PersonalDictionaries) }, divider = false)
        }
        ModuleCard {
            var format by remember { mutableStateOf(readString(context.prefs(), Settings.PREF_TIMESTAMP_FORMAT, Defaults.PREF_TIMESTAMP_FORMAT)) }
            var preview by remember(format) { mutableStateOf(runCatching { helium314.keyboard.latin.utils.getTimestampFormatter(context) }.getOrNull()?.format(java.util.Calendar.getInstance().time) ?: "") }
            ModuTextFieldRow(
                "Formato da tecla de data/hora",
                format,
                { new ->
                    format = new
                    if (helium314.keyboard.latin.utils.checkTimestampFormat(new)) {
                        context.prefs().edit { putString(Settings.PREF_TIMESTAMP_FORMAT, new) }
                        applyPrefChange(context, Settings.PREF_TIMESTAMP_FORMAT)
                        preview = runCatching { helium314.keyboard.latin.utils.getTimestampFormatter(context) }.getOrNull()?.format(java.util.Calendar.getInstance().time) ?: preview
                    }
                },
                placeholder = Defaults.PREF_TIMESTAMP_FORMAT,
                subtitle = "Prévia: $preview",
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Modo Multilíngue
// ---------------------------------------------------------------------------------------------

@Composable
private fun MultilingualModule(navigate: (String) -> Unit) {
    val context = LocalContext.current
    val prefs = context.prefs()
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ModuleCard {
            PrefToggle(Settings.PREF_SAVE_SUBTYPE_PER_APP, "Salvar idioma por aplicativo", Defaults.PREF_SAVE_SUBTYPE_PER_APP, "Cada app lembra o idioma usado")
            PrefToggle(Settings.PREF_SHOW_LANGUAGE_SWITCH_KEY, "Tecla de troca de idioma", Defaults.PREF_SHOW_LANGUAGE_SWITCH_KEY)
            PrefSelect(
                Settings.PREF_LANGUAGE_SWITCH_KEY,
                "Comportamento da tecla",
                readString(prefs, Settings.PREF_LANGUAGE_SWITCH_KEY, Defaults.PREF_LANGUAGE_SWITCH_KEY),
                listOf(
                    "Trocar idioma" to "internal",
                    "Trocar para outros métodos de entrada" to "input_method",
                    "Trocar ambos" to "both",
                ),
            )
            PrefToggle(Settings.PREF_SPACE_TO_CHANGE_LANG, "Pressão longa na barra de espaço", false, "Troca o idioma ao segurar o espaço", divider = false)
        }
        ModuleCard {
            ModuActionRow("Idiomas simultâneos", "Escolher os idiomas secundários do teclado", onClick = { navigate(SettingsDestination.Languages) })
            ModuActionRow("Idiomas ativados", "Adicionar ou remover idiomas", onClick = { navigate(SettingsDestination.Languages) }, divider = false)
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Atalhos nas Teclas
// ---------------------------------------------------------------------------------------------

@Composable
private fun KeyPopupsModule(navigate: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ModuleCard {
            PrefToggle(Settings.PREF_SHOW_HINTS, "Mostrar dicas nas teclas", Defaults.PREF_SHOW_HINTS)
            PrefToggle(Settings.PREF_SHOW_POPUP_HINTS, "Dicas nas teclas de pop-up", Defaults.PREF_SHOW_POPUP_HINTS)
            PrefSelect(
                Settings.PREF_MORE_POPUP_KEYS,
                "Nível das pop-ups",
                Defaults.PREF_MORE_POPUP_KEYS,
                listOf(
                    "Normal" to "NORMAL",
                    "Principal" to "MAIN",
                    "Mais" to "MORE",
                    "Todas" to "ALL",
                ),
            )
            PrefToggle(Settings.PREF_REMOVE_REDUNDANT_POPUPS, "Remover pop-ups redundantes", Defaults.PREF_REMOVE_REDUNDANT_POPUPS)
            PrefToggle(Settings.PREF_SHOW_TLD_POPUP_KEYS, "Teclas TLD (.com, .br)", Defaults.PREF_SHOW_TLD_POPUP_KEYS, divider = false)
        }
        ModuleCard {
            ModuActionRow("Ordem das pop-ups", "Ordem e fonte das dicas", onClick = { navigate(SettingsDestination.Advanced) })
            ModuActionRow("Moedas personalizadas", "Símbolos de moeda nas pop-ups", onClick = { navigate(SettingsDestination.Advanced) })
            ModuActionRow("Pontuação personalizada", "Símbolos de pontuação disponíveis", onClick = { navigate(SettingsDestination.Advanced) }, divider = false)
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Digitação por Deslize
// ---------------------------------------------------------------------------------------------

@Composable
private fun GlideModule(navigate: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ModuleCard {
            PrefToggle(Settings.PREF_GESTURE_INPUT, "Ativar gestos de deslize", Defaults.PREF_GESTURE_INPUT)
            PrefToggle(Settings.PREF_GESTURE_PREVIEW_TRAIL, "Mostrar trilha", Defaults.PREF_GESTURE_PREVIEW_TRAIL, "Cor definida pelo tema")
            PrefIntSlider(Settings.PREF_GESTURE_TRAIL_FADEOUT_DURATION, "Duração da trilha", Defaults.PREF_GESTURE_TRAIL_FADEOUT_DURATION, 100..600, valueLabel = { "$it ms" })
            PrefToggle(Settings.PREF_GESTURE_FLOATING_PREVIEW_TEXT, "Prévia flutuante", Defaults.PREF_GESTURE_FLOATING_PREVIEW_TEXT)
            PrefToggle(Settings.PREF_GESTURE_FLOATING_PREVIEW_DYNAMIC, "Prévia dinâmica", Defaults.PREF_GESTURE_FLOATING_PREVIEW_DYNAMIC, divider = false)
        }
        ModuleCard {
            PrefIntSlider(Settings.PREF_GESTURE_FAST_TYPING_COOLDOWN, "Intervalo de digitação rápida", Defaults.PREF_GESTURE_FAST_TYPING_COOLDOWN, 50..300, valueLabel = { "$it ms" })
            PrefToggle(Settings.PREF_AUTOSPACE_BEFORE_GESTURE_TYPING, "Espaço automático antes do gesto", Defaults.PREF_AUTOSPACE_BEFORE_GESTURE_TYPING)
            PrefToggle(Settings.PREF_AUTOSPACE_AFTER_GESTURE_TYPING, "Espaço automático após o gesto", Defaults.PREF_AUTOSPACE_AFTER_GESTURE_TYPING)
            ModuActionRow("Biblioteca externa de gestos", "Carregar uma biblioteca .so compatível", onClick = { navigate(SettingsDestination.GestureTyping) }, divider = false)
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Teclado Dividido
// ---------------------------------------------------------------------------------------------

@Composable
private fun SplitModule() {
    val spacerKeys = (0 until 4).map { createPrefKeyForBooleanSettings(Settings.PREF_SPLIT_SPACER_SCALE_PREFIX, it, 2) }
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ModuleCard {
            PrefToggle(Settings.PREF_ENABLE_SPLIT_KEYBOARD, "Retrato", Defaults.PREF_ENABLE_SPLIT_KEYBOARD)
            PrefToggle(Settings.PREF_ENABLE_SPLIT_KEYBOARD_LANDSCAPE, "Paisagem", false)
            PrefToggle(Settings.PREF_ENABLE_SPLIT_KEYBOARD_FOLDED, "Dobrado", false)
            PrefToggle(Settings.PREF_ENABLE_SPLIT_KEYBOARD_FOLDED_LANDSCAPE, "Dobrado em paisagem", false, divider = false)
        }
        ModuleCard {
            PrefScaleSlider(spacerKeys, "Espaçamento do divisor central", 1f, null, 0.4f..1.6f, steps = 11, divider = false)
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Privacidade & Modo Anônimo
// ---------------------------------------------------------------------------------------------

@Composable
private fun PrivacyModule() {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ModuleCard {
            PrefToggle(Settings.PREF_ALWAYS_INCOGNITO_MODE, "Modo anônimo", Defaults.PREF_ALWAYS_INCOGNITO_MODE, "Não aprende nem salva o que você digita")
            PrefToggle(Settings.PREF_KEY_USE_PERSONALIZED_DICTS, "Sugestões personalizadas", Defaults.PREF_KEY_USE_PERSONALIZED_DICTS)
            PrefToggle(Settings.PREF_ADD_TO_PERSONAL_DICTIONARY, "Adicionar palavras automaticamente", Defaults.PREF_ADD_TO_PERSONAL_DICTIONARY, divider = false)
        }
        ModuleCard {
            PrefToggle(Settings.PREF_USE_CONTACTS, "Procurar nomes de contatos", false, "Requer permissão de contatos")
            PrefToggle(Settings.PREF_USE_APPS, "Procurar nomes de aplicativos", false, divider = false)
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Teclado Físico
// ---------------------------------------------------------------------------------------------

@Composable
private fun PhysicalModule() {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ModuleCard {
            PrefToggle(Settings.PREF_ENABLE_HARDWARE_KEYBOARD, "Suporte a teclado físico", Defaults.PREF_ENABLE_HARDWARE_KEYBOARD, "Bluetooth ou USB")
            PrefToggle(Settings.PREF_SHOW_ONLY_TOOLBAR_WITH_HARDWARE_KEYBOARD, "Barra apenas com teclado físico", Defaults.PREF_SHOW_ONLY_TOOLBAR_WITH_HARDWARE_KEYBOARD)
            PrefToggle(Settings.PREF_ENABLE_EMOJI_ALT_PHYSICAL_KEY, "Alt + tecla abre emojis", Defaults.PREF_ENABLE_EMOJI_ALT_PHYSICAL_KEY, divider = false)
        }
    }
}
