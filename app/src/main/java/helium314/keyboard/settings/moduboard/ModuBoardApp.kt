// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.moduboard

import android.content.SharedPreferences
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import helium314.keyboard.latin.utils.prefs
import helium314.keyboard.settings.SettingsDestination

private sealed interface ModuRoute {
    data object Home : ModuRoute
    data object Modules : ModuRoute
    data class Category(val category: ModuCategory, val advanced: Boolean = false) : ModuRoute
    data class Module(val key: ModuModuleKey, val advanced: Boolean = false) : ModuRoute
}

@Composable
fun ModuBoardApp() {
    val context = LocalContext.current
    val prefs = context.prefs()

    // Aparência: observa as preferências para manter a UI sincronizada (inclusive após backup).
    DisposableEffect(prefs) {
        ModuAppearance.sync(context)
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == ModuPrefs.APPEARANCE) ModuAppearance.sync(context)
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    var onboarding by remember { mutableStateOf(!prefs.getBoolean(ModuPrefs.ONBOARDING_DONE, false)) }
    var route by remember { mutableStateOf<ModuRoute>(ModuRoute.Home) }
    var searchOpen by remember { mutableStateOf(false) }
    var themeStudioOpen by remember { mutableStateOf(false) }
    var themeStudioEditId by remember { mutableStateOf<String?>(null) }
    var keyboardTestOpen by remember { mutableStateOf(false) }
    var toast by remember { mutableStateOf<String?>(null) }
    var stateVersion by remember { mutableIntStateOf(0) }

    LaunchedEffect(toast) {
        if (toast != null) {
            kotlinx.coroutines.delay(2600)
            toast = null
        }
    }

    val navigate: (String) -> Unit = { SettingsDestination.navigateTo(it) }
    fun notify(message: String) { toast = message }

    ModuTheme {
        val p = moduPalette()
        val topLevel = route is ModuRoute.Home || route is ModuRoute.Modules

        BackHandler(enabled = !onboarding && !topLevel) {
            route = when (route) {
                is ModuRoute.Module -> ModuRoute.Modules
                else -> ModuRoute.Home
            }
        }
        BackHandler(enabled = !onboarding && searchOpen) { searchOpen = false }
        BackHandler(enabled = !onboarding && (themeStudioOpen || keyboardTestOpen)) {
            themeStudioOpen = false
            themeStudioEditId = null
            keyboardTestOpen = false
        }

        Box(Modifier.fillMaxSize().background(p.background)) {
            ModuTopGlow(height = if (topLevel) 300.dp else 220.dp)

            Column(Modifier.fillMaxSize().statusBarsPadding()) {
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .then(if (topLevel) Modifier else Modifier.windowInsetsPadding(WindowInsets.navigationBars)),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Box(Modifier.widthIn(max = 620.dp).fillMaxSize()) {
                    if (onboarding) {
                        ModuOnboardingScreen(
                            onFinish = {
                                onboarding = false
                                route = ModuRoute.Home
                                stateVersion++
                            },
                            onSkip = {
                                onboarding = false
                                route = ModuRoute.Home
                                stateVersion++
                            },
                            onNotify = ::notify,
                        )
                    } else {
                        when (val current = route) {
                            is ModuRoute.Home -> androidx.compose.runtime.key(stateVersion) {
                                ModuHomeScreen(
                                    stateVersion = stateVersion,
                                    onOpenSearch = { searchOpen = true },
                                    onOpenCategory = { route = ModuRoute.Category(it) },
                                    onOpenThemeStudio = { themeStudioEditId = null; themeStudioOpen = true },
                                    onOpenOnboarding = { onboarding = true },
                                    onNotify = ::notify,
                                )
                            }
                            is ModuRoute.Modules -> androidx.compose.runtime.key(stateVersion) {
                                ModuModulesScreen(
                                    stateVersion = stateVersion,
                                    onOpenModule = { route = ModuRoute.Module(it) },
                                    onNotify = ::notify,
                                )
                            }
                            is ModuRoute.Category -> ModuCategoryScreen(
                                category = current.category,
                                forceAdvanced = current.advanced,
                                onBack = { route = ModuRoute.Home },
                                navigate = navigate,
                                onOpenModule = { route = ModuRoute.Module(it) },
                                onOpenThemeStudio = { themeStudioEditId = null; themeStudioOpen = true },
                                onEditTheme = { id -> themeStudioEditId = id; themeStudioOpen = true },
                                onOpenOnboarding = { onboarding = true },
                                onNotify = ::notify,
                            )
                            is ModuRoute.Module -> ModuModuleScreen(
                                moduleKey = current.key,
                                onBack = { stateVersion++; route = ModuRoute.Modules },
                                navigate = navigate,
                                onNotify = ::notify,
                                forceAdvanced = current.advanced,
                            )
                        }
                    }
                    }
                }

                if (!onboarding && topLevel) {
                    ModuBottomBar(
                        homeSelected = route is ModuRoute.Home,
                        onHome = { route = ModuRoute.Home },
                        onModules = { route = ModuRoute.Modules },
                        onTestKeyboard = { keyboardTestOpen = true },
                    )
                }
            }

            ModuToast(toast, aboveBottomBar = !onboarding && topLevel)

            if (searchOpen) {
                ModuSearchOverlay(
                    onClose = { searchOpen = false },
                    onSelect = { item ->
                        searchOpen = false
                        when (val target = item.target) {
                            is ModuSearchTarget.Category -> route = ModuRoute.Category(target.category, item.isAdvanced)
                            is ModuSearchTarget.Module -> route = ModuRoute.Module(target.module, target.advanced)
                            is ModuSearchTarget.Legacy -> navigate(target.destination)
                            ModuSearchTarget.KeyboardTest -> keyboardTestOpen = true
                            ModuSearchTarget.ThemeStudio -> { themeStudioEditId = null; themeStudioOpen = true }
                            ModuSearchTarget.Onboarding -> {
                                onboarding = true
                                route = ModuRoute.Home
                            }
                        }
                    },
                )
            }
            if (themeStudioOpen) {
                ModuThemeStudioOverlay(
                    editThemeId = themeStudioEditId,
                    onClose = {
                        themeStudioOpen = false
                        themeStudioEditId = null
                        stateVersion++
                    },
                    onNotify = ::notify,
                )
            }
            if (keyboardTestOpen) {
                ModuKeyboardTestOverlay(onClose = { keyboardTestOpen = false })
            }
        }
    }
}

@Composable
private fun ModuToast(message: String?, aboveBottomBar: Boolean) {
    if (message == null) return
    val p = moduPalette()
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        Row(
            Modifier
                .padding(bottom = if (aboveBottomBar) 96.dp else 28.dp)
                .clip(CircleShape)
                .background(if (p.dark) Color(0xFFF3F4F6).copy(alpha = 0.95f) else Color(0xFF1E1E1E).copy(alpha = 0.92f))
                .padding(horizontal = 16.dp, vertical = 9.dp),
        ) {
            Text(
                message,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = if (p.dark) Color(0xFF1E1E1E) else Color.White,
            )
        }
    }
}

@Composable
private fun ModuBottomBar(
    homeSelected: Boolean,
    onHome: () -> Unit,
    onModules: () -> Unit,
    onTestKeyboard: () -> Unit,
) {
    val p = moduPalette()
    Box(Modifier.fillMaxWidth()) {
      Surface(color = p.navSurface, shadowElevation = 14.dp) {
        Box(Modifier.fillMaxWidth().navigationBarsPadding()) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(p.border)
                    .align(Alignment.TopCenter)
            )
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(62.dp)
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BottomTab("Início", ModuGlyph.HOME, homeSelected, onHome)
                Spacer(Modifier.size(64.dp))
                BottomTab("Módulos", ModuGlyph.GRID, !homeSelected, onModules)
            }
        }
      }
      // FAB circular rosa central — teste do teclado (fora do Surface para não ser recortado)
      Box(
          Modifier
              .align(Alignment.TopCenter)
              .offset(y = (-24).dp)
              .size(58.dp)
              .clip(CircleShape)
              .background(p.background)
              .padding(4.dp)
              .clip(CircleShape)
              .background(p.accent)
              .semantics { contentDescription = "Testar Teclado" }
              .clickable(onClickLabel = "Testar Teclado") { onTestKeyboard() },
          contentAlignment = Alignment.Center,
      ) {
          ModuIcon(ModuGlyph.KEYBOARD, size = 25.dp, color = Color.White)
      }
    }
}

@Composable
private fun BottomTab(label: String, glyph: ModuGlyph, selected: Boolean, onClick: () -> Unit) {
    val p = moduPalette()
    val scale by animateFloatAsState(if (selected) 1f else 0.97f, label = "tab")
    Column(
        Modifier
            .scale(scale)
            .clip(CircleShape)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        ModuIcon(glyph, size = 21.dp, color = if (selected) p.accent else p.textSecondary)
        Text(
            label,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) p.accentText else p.textSecondary,
        )
    }
}
