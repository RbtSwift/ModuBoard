// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings

import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import helium314.keyboard.latin.common.LocaleUtils.constructLocale
import helium314.keyboard.latin.settings.SettingsSubtype.Companion.toSettingsSubtype
import helium314.keyboard.latin.settings.getTransitionAnimationScale
import helium314.keyboard.settings.screens.DictionaryScreen
import helium314.keyboard.settings.screens.LanguageScreen
import helium314.keyboard.settings.screens.PersonalDictionariesScreen
import helium314.keyboard.settings.screens.PersonalDictionaryScreen
import helium314.keyboard.settings.screens.SubtypeScreen
import helium314.keyboard.settings.moduboard.ModuAboutScreen
import helium314.keyboard.settings.moduboard.ModuAppearanceScreen
import helium314.keyboard.settings.moduboard.ModuBoardHomeScreen
import helium314.keyboard.settings.moduboard.ModuCategory
import helium314.keyboard.settings.moduboard.ModuCorrectionScreen
import helium314.keyboard.settings.moduboard.ModuEmojiScreen
import helium314.keyboard.settings.moduboard.ModuExtrasScreen
import helium314.keyboard.settings.moduboard.ModuLanguagesScreen
import helium314.keyboard.settings.moduboard.ModuMemoryScreen
import helium314.keyboard.settings.moduboard.ModuModulesScreen
import helium314.keyboard.settings.moduboard.ModuToolbarScreen
import helium314.keyboard.settings.moduboard.ModuTypingScreen
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

@Composable
fun SettingsNavHost(
    onClickBack: () -> Unit,
    startDestination: String? = null,
) {
    val navController = rememberNavController()
    val dir = if (LocalLayoutDirection.current == LayoutDirection.Ltr) 1 else -1
    val target = SettingsDestination.navTarget.collectAsState()

    // duration does not change when system setting changes, but that's rare enough to not care
    val duration = (250 * getTransitionAnimationScale(LocalContext.current)).toInt()
    val animation = tween<IntOffset>(durationMillis = duration)

    fun goBack() {
        if (!navController.popBackStack()) onClickBack()
    }

    NavHost(
        navController = navController,
        startDestination = startDestination ?: ModuDestination.Home,
        enterTransition = { slideInHorizontally(initialOffsetX = { +it * dir }, animationSpec = animation) },
        exitTransition = { slideOutHorizontally(targetOffsetX = { -it * dir }, animationSpec = animation) },
        popEnterTransition = { slideInHorizontally(initialOffsetX = { -it * dir }, animationSpec = animation) },
        popExitTransition = { slideOutHorizontally(targetOffsetX = { +it * dir }, animationSpec = animation) }
    ) {
        /* ---- ModuBoard: Home + 10 telas nativas (nenhuma tela legada do HeliBoard) ---- */
        composable(ModuDestination.Home) {
            ModuBoardHomeScreen(onOpenCategory = { navController.navigate(it.route) })
        }
        composable(ModuCategory.LANGUAGES.route) {
            ModuLanguagesScreen(
                onBack = ::goBack,
                onManageLanguages = { navController.navigate(SettingsDestination.Languages) },
            )
        }
        composable(ModuCategory.TYPING.route) {
            ModuTypingScreen(onBack = ::goBack)
        }
        composable(ModuCategory.CORRECTION.route) {
            ModuCorrectionScreen(onBack = ::goBack)
        }
        composable(ModuCategory.APPEARANCE.route) {
            ModuAppearanceScreen(onBack = ::goBack)
        }
        composable(ModuCategory.EMOJIS.route) {
            ModuEmojiScreen(onBack = ::goBack)
        }
        composable(ModuCategory.TOOLBAR.route) {
            ModuToolbarScreen(onBack = ::goBack)
        }
        composable(ModuCategory.MODULES.route) {
            ModuModulesScreen(onBack = ::goBack)
        }
        composable(ModuCategory.MEMORY.route) {
            ModuMemoryScreen(
                onBack = ::goBack,
                onOpenPersonalDictionaries = { navController.navigate(SettingsDestination.PersonalDictionaries) },
                onOpenDictionaries = { navController.navigate(SettingsDestination.Dictionaries) },
            )
        }
        composable(ModuCategory.EXTRAS.route) {
            ModuExtrasScreen(onBack = ::goBack)
        }
        composable(ModuCategory.ABOUT.route) {
            ModuAboutScreen(onBack = ::goBack)
        }

        /* ---- Editores de dados (idiomas, dicionário pessoal e .dict) ---- */
        composable(SettingsDestination.Languages) {
            LanguageScreen(onClickBack = ::goBack)
        }
        composable(SettingsDestination.Subtype + "{subtype}") {
            SubtypeScreen(
                initialSubtype = it.arguments?.getString("subtype")!!.toSettingsSubtype(),
                onClickBack = ::goBack,
            )
        }
        composable(SettingsDestination.PersonalDictionaries) {
            PersonalDictionariesScreen(onClickBack = ::goBack)
        }
        composable(SettingsDestination.PersonalDictionary + "{locale}") {
            val locale = it.arguments?.getString("locale")?.takeIf { loc -> loc.isNotBlank() }?.constructLocale()
            PersonalDictionaryScreen(onClickBack = ::goBack, locale = locale)
        }
        composable(SettingsDestination.Dictionaries) {
            DictionaryScreen(onClickBack = ::goBack)
        }
    }
    if (target.value != SettingsDestination.Settings)
        navController.navigate(route = target.value)
}

object ModuDestination {
    const val Home = "moduboard_home"
}

/**
 * Rotas de detalhe (editores de dados) usadas pelos `navigateTo` internos do motor.
 * As antigas telas de configuração do HeliBoard não têm mais rota.
 */
object SettingsDestination {
    /** Rota vazia: usada apenas como "nenhum destino pendente" pelo fluxo de navegação. */
    const val Settings = "settings"
    const val PersonalDictionaries = "personal_dictionaries"
    const val PersonalDictionary = "personal_dictionary/"
    const val Languages = "languages"
    const val Subtype = "subtype/"
    const val Dictionaries = "dictionaries"

    // Rotas de editores usados por diálogos internos do motor. Não fazem parte da
    // navegação do ModuBoard; existem só para manter os diálogos compilando.
    const val Colors = "colors/"
    const val ColorsNight = "colors_night/"
    const val Debug = "debug"
    const val DataGathering = "data_gathering"
    const val DataReview = "data_review"
    val navTarget = MutableStateFlow(Settings)

    private val navScope = CoroutineScope(Dispatchers.Default)
    fun navigateTo(target: String) {
        if (navTarget.value == target) {
            // triggers recompose twice, but that's ok as it's a rare event
            navTarget.value = Settings
            navScope.launch { delay(10); navTarget.value = target }
        } else
            navTarget.value = target
        navScope.launch { delay(50); navTarget.value = Settings }
    }
}
