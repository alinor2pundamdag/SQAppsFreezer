package com.sqappsfreezer

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sqappsfreezer.nav.GlassyNavBar
import com.sqappsfreezer.nav.NavItem
import com.sqappsfreezer.theme.GlassyNavPrefs
import com.sqappsfreezer.theme.GlassyNavVariant
import com.sqappsfreezer.theme.ThemeMode
import com.sqappsfreezer.ui.AboutScreen
import com.sqappsfreezer.ui.AppListScreen
import com.sqappsfreezer.ui.DashboardScreen
import com.sqappsfreezer.ui.DeepSpace
import com.sqappsfreezer.ui.GlassyNavTabScreen
import com.sqappsfreezer.ui.HelpScreen
import com.sqappsfreezer.ui.HomeTopBar
import com.sqappsfreezer.ui.LiveDemoScreen
import com.sqappsfreezer.ui.LoadingScreen
import com.sqappsfreezer.ui.MainViewModel
import com.sqappsfreezer.ui.MonitorScreen
import com.sqappsfreezer.ui.ProfilesScreen
import com.sqappsfreezer.ui.RamDetailScreen
import com.sqappsfreezer.ui.SQTheme
import com.sqappsfreezer.ui.SchedulesScreen
import com.sqappsfreezer.ui.SettingsScreen
import com.sqappsfreezer.ui.SetupScreen
import com.sqappsfreezer.ui.TextPrimary
import com.sqappsfreezer.ui.ThemesScreen
import com.sqappsfreezer.ui.ZombieSuggestions
import com.sqappsfreezer.watchdog.WatchdogService

class SQApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Persist any crash to filesDir/crash.log so it can be shown in Setup (diagnosis).
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            val entry = "\n=== ${java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US).format(java.util.Date())} ===\n" +
                e.stackTraceToString() + "\n"
            // Internal storage only (never external — other apps/USB could
            // read it), rotated so a crash loop cannot fill the disk.
            try {
                val f = java.io.File(filesDir, "crash.log")
                if (f.exists() && f.length() > 256 * 1024) {
                    val bak = java.io.File(filesDir, "crash.log.bak")
                    try { f.renameTo(bak) } catch (ignored: Exception) { }
                }
                f.appendText(entry)
            } catch (ignored: Exception) { }
            previous?.uncaughtException(t, e)
        }
        try { WatchdogService.start(this) } catch (e: Exception) { /* FGS limits on some OEMs */ }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Synchronous read BEFORE setContent -> zero theme flash.
        val prefs = GlassyNavPrefs(applicationContext)
        val snap = prefs.snapshot()

        // Cold-start loader. Plays as its OWN full screen on the very first
        // launch, once after a device reboot, and once after every app update.
        // Warm resumes (process still alive) skip it entirely.
        val launchPrefs = getSharedPreferences("sq_launch", MODE_PRIVATE)
        val firstEver = !launchPrefs.getBoolean("first_launch_done", false)
        val afterBoot = launchPrefs.getBoolean("loader_after_boot", false)
        val versionChanged = launchPrefs.getInt("last_version_code", -1) != BuildConfig.VERSION_CODE
        val showLoader = savedInstanceState == null && (firstEver || afterBoot || versionChanged)
        // "AI Live Demo" on first launch and after every update (once per version).
        val showDemo = savedInstanceState == null &&
            (firstEver || versionChanged) &&
            launchPrefs.getInt("demo_seen_code", -1) != BuildConfig.VERSION_CODE
        launchPrefs.edit()
            .putBoolean("first_launch_done", true)
            .putBoolean("loader_after_boot", false)
            .putInt("last_version_code", BuildConfig.VERSION_CODE)
            .apply()

        setContent {
            var loading by remember { mutableStateOf(showLoader) }
            var demo by remember { mutableStateOf(showDemo) }
            LaunchedEffect(Unit) {
                if (loading) { kotlinx.coroutines.delay(3000); loading = false }
            }
            var variant by remember { mutableStateOf(snap.variant) }
            var mode by remember { mutableStateOf(snap.themeMode) }
            var reduceMotion by remember { mutableStateOf(snap.reduceMotion) }
            var bgAnim by remember { mutableStateOf(snap.backgroundAnimation) }
            val overlays = remember { mutableStateListOf<String>() }

            fun push(route: String) { overlays.add(route) }
            fun pop() { if (overlays.isNotEmpty()) overlays.removeAt(overlays.lastIndex) }

            Box(Modifier.fillMaxSize()) {
            if (!loading) {
            SQTheme(mode) {
                val vm: MainViewModel = viewModel()
                val state by vm.state.collectAsState()
                val snackbar = remember { SnackbarHostState() }

                LaunchedEffect(state.message) {
                    state.message?.let { snackbar.showSnackbar(it); vm.clearMessage() }
                }

                BackHandler(enabled = overlays.isNotEmpty()) { pop() }

                var tab by remember { mutableStateOf(0) }
                // Live RAM sampling only while the Monitor tab is visible.
                LaunchedEffect(tab) {
                    if (tab == 3) vm.startRamMonitor() else vm.stopRamMonitor()
                }
                val navItems = remember {
                    listOf(
                        NavItem("Home", Icons.Filled.Home),
                        NavItem("Apps", Icons.Filled.List),
                        NavItem("Profiles", Icons.Filled.Person),
                        NavItem("Monitor", Icons.Filled.Star),
                        NavItem("Help", Icons.Filled.Info)
                    )
                }

                Scaffold(
                    containerColor = DeepSpace,
                    snackbarHost = { SnackbarHost(snackbar) },
                    bottomBar = {
                        if (overlays.isEmpty() && !loading) {
                            GlassyNavBar(
                                items = navItems,
                                currentIndex = tab,
                                variant = variant,
                                mode = mode,
                                reduceMotion = reduceMotion,
                                onSelect = { tab = it }
                            )
                        }
                    }
                ) { padding ->
                    Box(Modifier.fillMaxSize()) {
                        // Backdrop: live SQAF animation when ON, else the BVC logo.
                        if (bgAnim) {
                            com.sqappsfreezer.ui.BackgroundAnimation(Modifier.fillMaxSize())
                        } else {
                            androidx.compose.foundation.Image(
                                painter = androidx.compose.ui.res.painterResource(com.sqappsfreezer.R.drawable.bvc_bg),
                                contentDescription = null,
                                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                alpha = 0.78f,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Box(
                            Modifier
                                .fillMaxSize()
                                .background(
                                    androidx.compose.ui.graphics.Brush.verticalGradient(
                                        listOf(
                                            DeepSpace.copy(alpha = 0.34f),
                                            DeepSpace.copy(alpha = 0.16f),
                                            DeepSpace.copy(alpha = 0.24f),
                                            DeepSpace.copy(alpha = 0.62f)
                                        )
                                    )
                                )
                        )
                        Box(Modifier.fillMaxSize().padding(padding)) {
                        val overlay = overlays.lastOrNull()
                        LaunchedEffect(overlay) {
                            when (overlay) {
                                "setup" -> vm.refreshSetupStatus()
                                "ramdetail" -> {
                                    vm.refreshRamDetail()
                                    while (true) {
                                        kotlinx.coroutines.delay(2000)
                                        vm.refreshRamDetail()
                                    }
                                }
                            }
                        }
                        if (overlay != null) {
                            when (overlay) {
                                "themes" -> ThemesScreen(
                                    onBack = { pop() },
                                    onOpenGlassyNavTab = { push("glassy_navtab") },
                                    mode = mode,
                                    onSetMode = { m -> mode = m; prefs.themeMode = m },
                                    variant = variant,
                                    onPickVariant = { v -> variant = v; prefs.variant = v }
                                )
                                "glassy_navtab" -> GlassyNavTabScreen(
                                    variant = variant,
                                    mode = mode,
                                    reduceMotion = reduceMotion,
                                    onPick = { v -> variant = v; prefs.variant = v; pop() },
                                    onBack = { pop() }
                                )
                                "settings" -> SettingsScreen(
                                    mode = mode,
                                    reduceMotion = reduceMotion,
                                    backgroundAnimation = bgAnim,
                                    onSetMode = { m -> mode = m; prefs.themeMode = m },
                                    onToggleReduceMotion = { r -> reduceMotion = r; prefs.reduceMotion = r },
                                    onToggleBackgroundAnimation = { b -> bgAnim = b; prefs.backgroundAnimation = b },
                                    onOpenNavPicker = { push("glassy_navtab") },
                                    onOpenSetup = { push("setup") },
                                    onOpenSchedules = { push("schedules") },
                                    onReset = {
                                        prefs.reset()
                                        variant = prefs.variant
                                        mode = prefs.themeMode
                                        reduceMotion = prefs.reduceMotion
                                        bgAnim = prefs.backgroundAnimation
                                    },
                                    onBack = { pop() }
                                )
                                "setup" -> SetupScreen(
                                    setup = state.setup,
                                    onRefresh = { vm.refreshSetupStatus() },
                                    onIntegrityCheck = { vm.runIntegrityCheck() },
                                    onBack = { pop() }
                                )
                                "schedules" -> SchedulesScreen(
                                    schedules = state.schedules,
                                    profiles = state.profiles,
                                    onCreate = vm::createSchedule,
                                    onToggle = vm::toggleSchedule,
                                    onDelete = vm::deleteSchedule,
                                    onRunNow = vm::runScheduleNow,
                                    onBack = { pop() }
                                )
                                "ramdetail" -> RamDetailScreen(
                                    apps = state.ramApps,
                                    totalKb = state.ramAppsTotalKb,
                                    onRefresh = { vm.refreshRamDetail() },
                                    onBack = { pop() }
                                )
                                "about" -> AboutScreen(onBack = { pop() })
                                "demo" -> LiveDemoScreen(onDone = { pop() })
                            }
                        } else {
                            when (tab) {
                                0 -> DashboardScreen(
                                    state = state,
                                    onPanic = vm::panicUnfreezeAll,
                                    onOpenSetup = { push("setup") },
                                    onFreezeZombie = vm::freeze,
                                    onUnfreezeZombie = vm::unfreeze,
                                    onThemes = { push("themes") },
                                    onSettings = { push("settings") },
                                    onAbout = { push("about") }
                                )
                                1 -> AppListScreen(
                                    state = state,
                                    onFreeze = vm::freeze,
                                    onUnfreeze = vm::unfreeze,
                                    onFreezeAll = vm::freezeAll,
                                    onUnfreezeAll = vm::unfreezeAll,
                                    onToggleException = vm::toggleException,
                                    onScanClones = { vm.scanClones() }
                                )
                                2 -> ProfilesScreen(
                                    state = state,
                                    onCreate = vm::createProfile,
                                    onUpdate = vm::updateProfile,
                                    onApply = vm::applyProfile,
                                    onThaw = vm::thawProfile,
                                    onDelete = vm::deleteProfile,
                                    onExport = vm::exportProfile,
                                    onImport = vm::importProfileJson
                                )
                                3 -> MonitorScreen(state, reduceMotion, onOpenRamDetail = { push("ramdetail") })
                                else -> HelpScreen(onOpenDemo = { push("demo") })
                            }
                        }
                    }
                    }
                }
            }
            }
            androidx.compose.animation.AnimatedVisibility(
                visible = loading,
                enter = androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(220)),
                exit = androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(600))
            ) { LoadingScreen() }
            if (demo && !loading) {
                LiveDemoScreen(onDone = {
                    demo = false
                    launchPrefs.edit().putInt("demo_seen_code", BuildConfig.VERSION_CODE).apply()
                })
            }
            }
        }
    }
}
