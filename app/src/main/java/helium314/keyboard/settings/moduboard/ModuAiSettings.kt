// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.moduboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import helium314.keyboard.latin.moduboard.ai.ModuAi
import helium314.keyboard.latin.moduboard.ai.ModuAiAction
import helium314.keyboard.latin.moduboard.ai.ModuAiClient
import helium314.keyboard.latin.moduboard.ai.ModuAiPrompt
import helium314.keyboard.latin.moduboard.ai.ModuAiProvider
import helium314.keyboard.settings.SettingsActivity
import helium314.keyboard.latin.utils.getActivity
import kotlinx.coroutines.launch

/**
 * Controles do módulo Assistente de IA, exibidos em `Módulos → Assistente de IA`
 * quando o módulo está ativo: provedor, API Key mascarada, modelo, teste de conexão
 * e os prompts personalizados que viram chips no painel do teclado.
 */
@Composable
fun ModuAiSettingsGroup(tick: Int, onChanged: () -> Unit) {
    val ctx = LocalContext.current
    val c = moduColors()
    val scope = rememberCoroutineScope()

    var provider by remember(tick) { mutableStateOf(ModuAi.provider(ctx)) }
    var apiKey by remember(tick) { mutableStateOf(ModuAi.apiKey(ctx)) }
    var model by remember(tick) { mutableStateOf(ModuAi.model(ctx)) }
    var endpoint by remember(tick) { mutableStateOf(ModuAi.endpoint(ctx)) }
    var showKey by remember { mutableStateOf(false) }
    var testing by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    var statusIsError by remember { mutableStateOf(false) }
    var prompts by remember(tick) { mutableStateOf(ModuAi.loadPrompts(ctx)) }
    var adding by remember { mutableStateOf(false) }

    fun notifyChanged() {
        (ctx.getActivity() as? SettingsActivity)?.prefChanged()
    }

    ModuGroup(title = "Assistente de IA") {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Provedor", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            ModuAiProvider.entries.chunked(2).forEach { rowProviders ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    rowProviders.forEach { item ->
                        ModuPillButton(
                            text = item.title,
                            filled = provider == item,
                            onClick = {
                                val previous = provider
                                provider = item
                                ModuAi.saveProvider(ctx, item)
                                if (model.isBlank() || model == previous.defaultModel) {
                                    model = item.defaultModel
                                    ModuAi.saveModel(ctx, model)
                                }
                                if (item == ModuAiProvider.CUSTOM && endpoint.isBlank()) {
                                    endpoint = item.defaultEndpoint
                                    ModuAi.saveEndpoint(ctx, endpoint)
                                }
                                status = null
                                notifyChanged()
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            Text("API Key", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            OutlinedTextField(
                value = apiKey,
                onValueChange = {
                    apiKey = it
                    ModuAi.saveApiKey(ctx, it)
                    notifyChanged()
                },
                singleLine = true,
                placeholder = { Text(provider.keyHint, fontSize = 13.sp) },
                visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    Text(
                        if (showKey) "Ocultar" else "Mostrar",
                        color = c.accentText,
                        fontSize = 12.sp,
                        modifier = Modifier
                            .clickable { showKey = !showKey }
                            .padding(8.dp),
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            )

            Text("Modelo", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            OutlinedTextField(
                value = model,
                onValueChange = {
                    model = it
                    ModuAi.saveModel(ctx, it)
                    notifyChanged()
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ModuAi.modelSuggestions(provider).forEach { suggestion ->
                    ModuPillButton(
                        text = suggestion,
                        filled = suggestion == model,
                        onClick = {
                            model = suggestion
                            ModuAi.saveModel(ctx, suggestion)
                            notifyChanged()
                        },
                    )
                }
            }

            if (provider == ModuAiProvider.CUSTOM) {
                Text("Endpoint (protocolo OpenAI / Ollama)", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                OutlinedTextField(
                    value = endpoint,
                    onValueChange = {
                        endpoint = it
                        ModuAi.saveEndpoint(ctx, it)
                        notifyChanged()
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    "Use a URL completa, por exemplo http://127.0.0.1:11434/v1/chat/completions no Ollama local.",
                    color = c.accentText,
                    fontSize = 11.5.sp,
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ModuPillButton(
                    text = if (testing) "Testando…" else "Testar Conexão",
                    filled = true,
                    onClick = {
                        if (testing) return@ModuPillButton
                        testing = true
                        status = null
                        scope.launch {
                            val config = ModuAi.config(ctx)
                            val result = ModuAiClient.complete(
                                config,
                                "Teste de conexão do teclado. Responda apenas com a palavra OK.",
                                "",
                            )
                            result.fold(
                                onSuccess = { answer ->
                                    status = "Conexão OK · ${config.provider.title} · ${answer.take(40)}"
                                    statusIsError = false
                                },
                                onFailure = { error ->
                                    status = error.message ?: "Falha ao conectar"
                                    statusIsError = true
                                },
                            )
                            testing = false
                        }
                    },
                )
                if (testing) {
                    Text("Consultando o provedor…", color = c.subtle, fontSize = 12.sp)
                }
            }
            status?.let {
                Text(it, color = if (statusIsError) c.accentText else c.successText, fontSize = 12.sp)
            }
            Text(
                "A chave fica apenas nas preferências privadas do app e nunca entra no backup .modubackup.",
                color = c.subtle,
                fontSize = 11.5.sp,
            )
        }
        ModuDivider()
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Prompts personalizados", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                ModuPillButton(text = "Adicionar", filled = false, onClick = { adding = true })
            }
            if (prompts.isEmpty()) {
                Text("Nenhum prompt próprio. Crie atalhos como “Transformar em commit Git”.", color = c.subtle, fontSize = 12.sp)
            } else {
                prompts.forEach { prompt ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .background(c.press, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(prompt.label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text(prompt.instruction, fontSize = 11.5.sp, color = c.subtle, maxLines = 2)
                        }
                        Text(
                            "Excluir",
                            color = c.accentText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clickable {
                                    prompts = ModuAi.deletePrompt(ctx, prompt.id)
                                    notifyChanged()
                                }
                                .padding(6.dp),
                        )
                    }
                }
            }
            Text(
                "Ações rápidas fixas: " + ModuAiAction.entries.joinToString(" · ") { it.label } + ".",
                color = c.subtle,
                fontSize = 11.5.sp,
            )
        }
    }

    if (adding) {
        ModuAiPromptDialog(
            onDismiss = { adding = false },
            onConfirm = { label, instruction ->
                prompts = ModuAi.addPrompt(ctx, label, instruction)
                adding = false
                notifyChanged()
            },
        )
    }
}

@Composable
private fun ModuAiPromptDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit,
) {
    val c = moduColors()
    var label by remember { mutableStateOf("") }
    var instruction by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Novo prompt") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    singleLine = true,
                    label = { Text("Nome do atalho") },
                    placeholder = { Text("Transformar em commit Git") },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = instruction,
                    onValueChange = { instruction = it },
                    label = { Text("Instrução enviada à IA") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    "O atalho aparece como chip no painel ✨ do teclado.",
                    color = c.subtle,
                    fontSize = 11.5.sp,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(label, instruction) },
                enabled = label.isNotBlank() && instruction.isNotBlank(),
            ) { Text("Salvar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        },
    )
}
