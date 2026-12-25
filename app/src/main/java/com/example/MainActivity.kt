package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.model.KeyboardLanguage
import com.example.ui.TyporaViewModel
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.EnableKeyboardScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.KeyboardPreviewScreen
import com.example.ui.screens.LanguageSettingsScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PrivacySettingsScreen
import com.example.ui.screens.SelectKeyboardScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.ThemeCollectionScreen
import com.example.ui.screens.ThemeStudioScreen
import com.example.ui.screens.TypingSettingsScreen
import com.example.ui.theme.TyporaTheme

object Routes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val ENABLE_KEYBOARD = "enable_keyboard"
    const val SELECT_KEYBOARD = "select_keyboard"
    const val HOME = "home"
    const val KEYBOARD_PREVIEW = "keyboard_preview"
    const val THEME_STUDIO = "theme_studio"
    const val THEME_COLLECTION = "theme_collection"
    const val LANGUAGE_SETTINGS = "language_settings"
    const val TYPING_SETTINGS = "typing_settings"
    const val PRIVACY_SETTINGS = "privacy_settings"
    const val ABOUT = "about"
}

private data class NavTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val tag: String
)

class MainActivity : ComponentActivity() {

    private val viewModel: TyporaViewModel by viewModels {
        TyporaViewModel.Factory(
            applicationContext,
            (application as TyporaApplication).container
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val initialTarget = intent?.getStringExtra("navigate_to")

        setContent {
            TyporaTheme {
                TyporaAppRoot(viewModel = viewModel, deepLinkRoute = initialTarget)
            }
        }
    }
}

@Composable
private fun TyporaAppRoot(
    viewModel: TyporaViewModel,
    deepLinkRoute: String?
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val themes by viewModel.themes.collectAsStateWithLifecycle()
    val activeTheme by viewModel.activeTheme.collectAsStateWithLifecycle()
    val studioDraft by viewModel.studioDraft.collectAsStateWithLifecycle()
    val imeStatus by viewModel.imeStatus.collectAsStateWithLifecycle()
    val clipboardItems by viewModel.clipboardItems.collectAsStateWithLifecycle()
    val dictionaryWords by viewModel.dictionaryWords.collectAsStateWithLifecycle()
    val shortcuts by viewModel.shortcuts.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    val navTabs = remember {
        listOf(
            NavTab(Routes.HOME, "Home", Icons.Rounded.Home, "nav_home"),
            NavTab(Routes.THEME_COLLECTION, "Themes", Icons.Rounded.Palette, "nav_themes"),
            NavTab(Routes.THEME_STUDIO, "Studio", Icons.Rounded.AutoAwesome, "nav_studio"),
            NavTab(Routes.TYPING_SETTINGS, "Settings", Icons.Rounded.Tune, "nav_settings")
        )
    }
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val showBottomBar = currentRoute in listOf(Routes.HOME, Routes.THEME_COLLECTION)

    Scaffold(
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            AnimatedVisibility(
                visible = showBottomBar,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
                ) {
                    navTabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                if (tab.route == Routes.THEME_STUDIO) {
                                    viewModel.openThemeInStudio(activeTheme)
                                }
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) },
                            modifier = Modifier.testTag(tab.tag)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(bottom = if (showBottomBar) innerPadding.calculateBottomPadding() else innerPadding.calculateBottomPadding() * 0f)) {
            NavHost(
                navController = navController,
                startDestination = deepLinkRoute?.takeIf {
                    it in listOf(Routes.THEME_STUDIO, Routes.TYPING_SETTINGS)
                } ?: Routes.SPLASH
            ) {
                composable(Routes.SPLASH) {
                    SplashScreen(
                        onFinished = {
                            viewModel.refreshImeStatus()
                            val dest = if (settings.onboardingCompleted) Routes.HOME else Routes.ONBOARDING
                            navController.navigate(dest) {
                                popUpTo(Routes.SPLASH) { inclusive = true }
                            }
                        }
                    )
                }
                composable(Routes.ONBOARDING) {
                    OnboardingScreen(
                        onFinish = {
                            viewModel.completeOnboarding()
                            navController.navigate(Routes.ENABLE_KEYBOARD) {
                                popUpTo(Routes.ONBOARDING) { inclusive = true }
                            }
                        }
                    )
                }
                composable(Routes.ENABLE_KEYBOARD) {
                    EnableKeyboardScreen(
                        imeStatus = imeStatus,
                        onRefreshStatus = viewModel::refreshImeStatus,
                        onNextSelect = { navController.navigate(Routes.SELECT_KEYBOARD) },
                        onSkipToHome = {
                            navController.navigate(Routes.HOME) {
                                popUpTo(Routes.ENABLE_KEYBOARD) { inclusive = true }
                            }
                        },
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(Routes.SELECT_KEYBOARD) {
                    SelectKeyboardScreen(
                        imeStatus = imeStatus,
                        onRefreshStatus = viewModel::refreshImeStatus,
                        onDone = {
                            navController.navigate(Routes.HOME) {
                                popUpTo(Routes.ENABLE_KEYBOARD) { inclusive = true }
                            }
                        },
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(Routes.HOME) {
                    HomeDashboardScreen(
                        imeStatus = imeStatus,
                        activeTheme = activeTheme,
                        allThemes = themes,
                        settings = settings,
                        suggestionEngine = viewModel.suggestionEngine,
                        customWords = dictionaryWords,
                        shortcuts = shortcuts,
                        clipboardItems = clipboardItems,
                        onRefreshIme = viewModel::refreshImeStatus,
                        onOpenEnableFlow = {
                            val target = if (imeStatus.isEnabled) Routes.SELECT_KEYBOARD else Routes.ENABLE_KEYBOARD
                            navController.navigate(target)
                        },
                        onOpenPreview = { navController.navigate(Routes.KEYBOARD_PREVIEW) },
                        onOpenThemeStudio = { theme ->
                            viewModel.openThemeInStudio(theme)
                            navController.navigate(Routes.THEME_STUDIO)
                        },
                        onOpenThemesCollection = { navController.navigate(Routes.THEME_COLLECTION) },
                        onOpenLanguages = { navController.navigate(Routes.LANGUAGE_SETTINGS) },
                        onOpenTypingSettings = { navController.navigate(Routes.TYPING_SETTINGS) },
                        onOpenPrivacy = { navController.navigate(Routes.PRIVACY_SETTINGS) },
                        onOpenAbout = { navController.navigate(Routes.ABOUT) },
                        onSelectTheme = { viewModel.selectTheme(it) },
                        onToggleLanguage = {
                            viewModel.updateSettings { cur ->
                                when {
                                    cur.activeLanguage == KeyboardLanguage.ENGLISH ->
                                        cur.copy(activeLanguage = KeyboardLanguage.BANGLA, banglaMode = com.example.data.model.BanglaInputMode.PHONETIC)
                                    cur.banglaMode == com.example.data.model.BanglaInputMode.PHONETIC ->
                                        cur.copy(activeLanguage = KeyboardLanguage.BANGLA, banglaMode = com.example.data.model.BanglaInputMode.PROBHAT)
                                    else -> cur.copy(activeLanguage = KeyboardLanguage.ENGLISH)
                                }
                            }
                        }
                    )
                }
                composable(Routes.KEYBOARD_PREVIEW) {
                    KeyboardPreviewScreen(
                        theme = activeTheme,
                        settings = settings,
                        suggestionEngine = viewModel.suggestionEngine,
                        customWords = dictionaryWords,
                        shortcuts = shortcuts,
                        clipboardItems = clipboardItems,
                        onLanguageSwitch = {
                            viewModel.updateSettings { cur ->
                                when {
                                    cur.activeLanguage == KeyboardLanguage.ENGLISH ->
                                        cur.copy(activeLanguage = KeyboardLanguage.BANGLA, banglaMode = com.example.data.model.BanglaInputMode.PHONETIC)
                                    cur.banglaMode == com.example.data.model.BanglaInputMode.PHONETIC ->
                                        cur.copy(activeLanguage = KeyboardLanguage.BANGLA, banglaMode = com.example.data.model.BanglaInputMode.PROBHAT)
                                    else -> cur.copy(activeLanguage = KeyboardLanguage.ENGLISH)
                                }
                            }
                        },
                        onOpenThemeStudio = {
                            viewModel.openThemeInStudio(activeTheme)
                            navController.navigate(Routes.THEME_STUDIO)
                        },
                        onAddClipboardSample = viewModel::addClipboardSample,
                        onClipboardPin = viewModel::togglePinClipboard,
                        onClipboardDelete = { viewModel.deleteClipboard(it.id) },
                        onClipboardClear = { viewModel.clearClipboardHistory(false) },
                        onNotify = viewModel::showMessage,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(Routes.THEME_STUDIO) {
                    val draft = studioDraft ?: activeTheme
                    ThemeStudioScreen(
                        draft = draft,
                        settings = settings,
                        suggestionEngine = viewModel.suggestionEngine,
                        customWords = dictionaryWords,
                        shortcuts = shortcuts,
                        clipboardItems = clipboardItems,
                        onEnsureDraft = viewModel::ensureStudioDraft,
                        onUpdateDraft = viewModel::updateStudioDraft,
                        onSaveAndApply = { viewModel.saveStudioDraft(applyImmediately = true) },
                        onSaveAsNew = { viewModel.saveStudioDraftAsNew(it) },
                        onResetDraft = viewModel::resetStudioDraft,
                        onPickBackgroundUri = viewModel::importBackgroundFromPicker,
                        onLanguageSwitch = {
                            viewModel.updateSettings { cur ->
                                when {
                                    cur.activeLanguage == KeyboardLanguage.ENGLISH ->
                                        cur.copy(activeLanguage = KeyboardLanguage.BANGLA, banglaMode = com.example.data.model.BanglaInputMode.PHONETIC)
                                    cur.banglaMode == com.example.data.model.BanglaInputMode.PHONETIC ->
                                        cur.copy(activeLanguage = KeyboardLanguage.BANGLA, banglaMode = com.example.data.model.BanglaInputMode.PROBHAT)
                                    else -> cur.copy(activeLanguage = KeyboardLanguage.ENGLISH)
                                }
                            }
                        },
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(Routes.THEME_COLLECTION) {
                    ThemeCollectionScreen(
                        themes = themes,
                        activeThemeId = activeTheme.id,
                        onSelectTheme = { viewModel.selectTheme(it) },
                        onCustomizeTheme = { theme ->
                            viewModel.openThemeInStudio(theme)
                            navController.navigate(Routes.THEME_STUDIO)
                        },
                        onDuplicateTheme = viewModel::duplicateTheme,
                        onRenameTheme = viewModel::renameTheme,
                        onDeleteTheme = viewModel::deleteCustomTheme,
                        onImportJson = viewModel::importThemeJson,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(Routes.LANGUAGE_SETTINGS) {
                    LanguageSettingsScreen(
                        settings = settings,
                        dictionaryWords = dictionaryWords,
                        shortcuts = shortcuts,
                        onUpdateSettings = viewModel::updateSettings,
                        onAddWord = viewModel::addDictionaryWord,
                        onDeleteWord = viewModel::deleteDictionaryWord,
                        onAddShortcut = viewModel::addShortcut,
                        onDeleteShortcut = viewModel::deleteShortcut,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(Routes.TYPING_SETTINGS) {
                    TypingSettingsScreen(
                        settings = settings,
                        onUpdateSettings = viewModel::updateSettings,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(Routes.PRIVACY_SETTINGS) {
                    PrivacySettingsScreen(
                        settings = settings,
                        clipboardCount = clipboardItems.size,
                        onUpdateSettings = viewModel::updateSettings,
                        onClearClipboard = viewModel::clearClipboardHistory,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(Routes.ABOUT) {
                    AboutScreen(onBack = { navController.popBackStack() })
                }
            }
        }
    }
}
