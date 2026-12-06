package pk.farmapp.ui

import android.content.Intent
import android.app.DownloadManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.with
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import pk.farmapp.R
import pk.farmapp.data.FarmViewModel
import pk.farmapp.data.tr
import pk.farmapp.ui.theme.RefError
import pk.farmapp.ui.theme.RefHeaderGreen

/** Bottom navigation exactly as in the user's reference, screenshot 01. */
enum class Tab { HOME, FIELDS, LEDGER, PROFILE }
enum class MorePage { MAIN, CALENDAR, REMINDERS, WORKERS, TRACTOR, STOCK, SALES, LAND, FAMILY, MANDI, DOCTOR, SETTINGS, REPORTS, TUBEWELL }

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun FarmAppScreen(vm: FarmViewModel) {
    val state by vm.state.collectAsState()
    val lang = state.settings.language
    val context = LocalContext.current
    var tab by remember { mutableStateOf(Tab.HOME) }
    var pill by remember { mutableStateOf(HomePill.SABZIYAN) }
    var morePage by remember { mutableStateOf<MorePage?>(null) }
    var selectedCropId by remember { mutableStateOf<String?>(null) }
    var selectedUdharId by remember { mutableStateOf<String?>(null) }
    // C1: read the saved PIN synchronously from EncryptedSharedPreferences.
    // The PIN is stored in BOTH pinPrefs and settings.pin (see the Settings
    // PIN row), so a PIN set in either place must lock the app on cold start.
    // `state.settings.pin` is empty until state finishes loading, so the old
    // `remember { state.settings.pin.isEmpty() }` was always true and the
    // PIN screen never showed.
    val savedPin = remember {
        try {
            FarmViewModel.pinPrefs(context).getString("pin", "") ?: ""
        } catch (_: Exception) { "" }
    }
    var unlocked by remember { mutableStateOf(false) }
    var fieldsAutoOpen by remember { mutableStateOf(false) }
    // Quick entry bottom sheet (v6): FAB on Home / Fields tabs opens it.
    var showQuick by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    // In-app splash (user complaint, build 40): the logo never showed on
    // open — windowBackground is only a fraction-of-a-second flash. A real
    // splash screen now shows on every cold start for ~1.8s, then fades to
    // the normal first screen (PIN or Home). rememberSaveable so a rotation
    // does not replay it.
    var showSplash by rememberSaveable { mutableStateOf(true) }
    var splashGone by rememberSaveable { mutableStateOf(false) }
    // Duration from the user's saved settings (Settings > Size Settings).
    // Teacher fix: keyed on state.loaded, NOT on the duration itself.
    // The old key restarted the timer when the loaded value replaced the
    // 1800ms default, so the splash ran (load time + full saved duration)
    // instead of the duration the user set. Now the effect waits until
    // the saved settings are in, then runs the saved duration EXACTLY ONCE.
    // Default 1800ms behaves exactly as before.
    LaunchedEffect(state.loaded) {
        if (!state.loaded) return@LaunchedEffect
        delay(state.settings.splashDurationMs.toLong())
        showSplash = false
        delay(400)
        splashGone = true
    }
    // In-app auto-update (user request 2026-12-05): once per cold start,
    // after the state is loaded, check the latest GitHub release. When a
    // newer build exists, the update dialog appears BY ITSELF on the main
    // screen — the user taps Update and the new APK downloads, then the
    // install prompt opens. Offline or up to date: nothing happens.
    var updateAvailable by remember { mutableStateOf<UpdateCheckResult.Available?>(null) }
    LaunchedEffect(state.loaded) {
        if (!state.loaded) return@LaunchedEffect
        when (val r = UpdateChecker.checkForUpdate()) {
            is UpdateCheckResult.Available -> updateAvailable = r
            else -> { }
        }
    }
    if (!splashGone) {
        AnimatedVisibility(
            visible = showSplash,
            enter = fadeIn(animationSpec = tween(300)),
            exit = fadeOut(animationSpec = tween(400)),
            label = "splash"
        ) {
            // Principal fix: do not show the logo until the saved settings
            // are loaded — before that it would render at the 80% default
            // and then snap to the user's saved size. Plain green until then.
            if (state.loaded) SplashScreen(state.settings.splashLogoSize)
            else Box(Modifier.fillMaxSize().background(Color(0xFF0C6138)))
        }
        return
    }

    // Do not decide anything about the lock until the saved state is loaded.
    if (!state.loaded) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(tr(lang, "loading"), fontSize = 16.sp)
        }
        return
    }

    val pinRequired = savedPin.isNotEmpty() || state.settings.pin.isNotEmpty()
    if (pinRequired && !unlocked) {
        PinScreen(
            lang = lang,
            onUnlock = { unlocked = true },
            vm = vm
        )
        return
    }

    // Welcome screen (v6): first-run setup only. Existing users have
    // onboarded=true (migration default in Settings.fromJson), so they
    // never see this; a fresh install has onboarded=false (seedAppState).
    if (!state.settings.onboarded) {
        WelcomeScreen(vm)
        return
    }

    // M1: system Back walks back through detail / page / tab instead of
    // exiting the app. Disabled on the home tab with nothing open, so the
    // system exits the app normally from there.
    BackHandler(enabled = selectedCropId != null || selectedUdharId != null || morePage != null || tab != Tab.HOME) {
        when {
            selectedCropId != null -> selectedCropId = null
            selectedUdharId != null -> selectedUdharId = null
            morePage != null -> morePage = null
            else -> tab = Tab.HOME
        }
    }

    // Minor 4: surface save/delete feedback and load errors as snackbars.
    LaunchedEffect(state.uiMessage) {
        state.uiMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            vm.clearUiMessage()
        }
    }
    // #2: a failed save must not hide behind the "Saved" message that was
    // already shown — warn with a retry action. Retrying re-runs save();
    // if it fails again the flag is set again and the warning returns.
    LaunchedEffect(state.saveFailed) {
        if (state.saveFailed) {
            val result = snackbarHostState.showSnackbar(
                message = tr(lang, "saveFailed"),
                actionLabel = tr(lang, "retry"),
                duration = SnackbarDuration.Long
            )
            if (result == SnackbarResult.ActionPerformed) {
                vm.save()
            }
            vm.clearSaveFailed()
        }
    }
    LaunchedEffect(state.loadError) {
        if (state.loadError) {
            val result = snackbarHostState.showSnackbar(
                message = tr(lang, "dataError"),
                actionLabel = tr(lang, "restore"),
                duration = SnackbarDuration.Indefinite
            )
            if (result == SnackbarResult.ActionPerformed) {
                // #3: use the restore result — a failed restore used to
                // look exactly like a successful one (silent + flag cleared).
                val ok = vm.restoreBackup()
                vm.clearLoadError()
                vm.showMessage(tr(lang, if (ok) "restoreDone" else "restoreFailed"))
            } else {
                vm.clearLoadError()
            }
        }
    }

    val shareText: (String) -> Unit = { text ->
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, tr(lang, "share")))
    }

    val openMore: (MorePage) -> Unit = { morePage = it }
    val closeMore: () -> Unit = { morePage = null }
    val goHomePill: (HomePill) -> Unit = { p -> pill = p; tab = Tab.HOME; morePage = null }

    // Quick entry bottom sheet (v6): opened by the FAB below.
    if (showQuick) QuickEntrySheet(vm, lang) { showQuick = false }

    // Manual form sizes (Settings > Size Settings): every entry dialog reads
    // them from LocalFormSizes, so the user's saved sizes apply everywhere.
    // Card size + cards per row (same section): every card/list screen reads
    // them from LocalCardSizes, so the user's saved sizes apply everywhere.
    CompositionLocalProvider(
        LocalFormSizes provides FormSizes(
            titleSp = state.settings.formTitleSize,
            textSp = state.settings.formTextSize,
            fieldHeightDp = state.settings.formFieldHeightDp
        ),
        LocalCardSizes provides CardSizes(
            size = state.settings.cardSize,
            perRow = state.settings.cardsPerRow
        )
    ) {
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            // Quick entry (v6): only on Home / Fields with nothing open.
            if (morePage == null && selectedCropId == null && selectedUdharId == null &&
                (tab == Tab.HOME || tab == Tab.FIELDS)
            ) {
                FloatingActionButton(
                    onClick = { showQuick = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) { Icon(Icons.Filled.Add, contentDescription = "+") }
            }
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                val items = listOf(
                    Triple(Tab.HOME, Icons.Filled.Home, tr(lang, "home")),
                    Triple(Tab.FIELDS, Icons.Filled.Layers, tr(lang, "fields")),
                    Triple(Tab.LEDGER, Icons.Filled.MenuBook, tr(lang, "ledger")),
                    Triple(Tab.PROFILE, Icons.Filled.Person, tr(lang, "profile"))
                )
                items.forEach { (t, icon, label) ->
                    NavigationBarItem(
                        selected = tab == t && morePage == null && selectedCropId == null && selectedUdharId == null,
                        onClick = {
                            fieldsAutoOpen = false
                            tab = t
                            morePage = null
                            selectedCropId = null
                            selectedUdharId = null
                        },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label, fontSize = 12.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = RefHeaderGreen,
                            selectedTextColor = RefHeaderGreen,
                            indicatorColor = MaterialTheme.colorScheme.secondaryContainer
                        )
                    )
                }
            }
        }
    ) { inner ->
        Box(Modifier.fillMaxSize().padding(inner)) {
            AnimatedContent(
                targetState = "$tab-$pill-$morePage-$selectedCropId-$selectedUdharId",
                transitionSpec = {
                    (slideInHorizontally { it / 3 } + fadeIn()) with
                        (slideOutHorizontally { -it / 3 } + fadeOut())
                },
                label = "screen"
            ) {
                Column(Modifier.fillMaxSize()) {
                    when {
                        selectedCropId != null -> {
                            val crop = state.crops.firstOrNull { it.id == selectedCropId }
                            if (crop != null) CropDetailScreen(vm, lang, crop) { selectedCropId = null }
                            else selectedCropId = null
                        }
                        selectedUdharId != null -> {
                            val contact = state.udhar.firstOrNull { it.id == selectedUdharId }
                            if (contact != null) UdharDetailScreen(vm, lang, contact, shareText) { selectedUdharId = null }
                            else selectedUdharId = null
                        }
                        morePage != null -> {
                            MoreScreen(vm, lang, morePage!!,
                                onNavigate = { morePage = it },
                                onBack = { morePage = null },
                                onOpenCrop = { selectedCropId = it },
                                shareText = shareText)
                        }
                        tab == Tab.HOME -> HomeScreen(
                            vm, lang, pill, onPill = { pill = it }, onMore = openMore,
                            onOpenCrop = { selectedCropId = it },
                            onOpenUdhar = { selectedUdharId = it },
                            onOpenSettings = { morePage = MorePage.SETTINGS },
                            onGoFields = { fieldsAutoOpen = true; tab = Tab.FIELDS }
                        )
                        tab == Tab.FIELDS -> CropListScreen(
                            vm, lang, pill, onPill = goHomePill,
                            onOpen = { selectedCropId = it },
                            onOpenUdhar = { selectedUdharId = it },
                            onOpenTubewell = { morePage = MorePage.TUBEWELL },
                            autoOpenAdd = fieldsAutoOpen,
                            onMenu = { morePage = MorePage.MAIN }
                        )
                        tab == Tab.LEDGER -> UdharListScreen(vm, lang) { selectedUdharId = it }
                        tab == Tab.PROFILE -> SettingsScreen(vm, lang, onBack = { tab = Tab.HOME }, shareText = shareText)
                    }
                }
            }
        }
    }

    // Update dialog (auto-update): shows by itself when a newer build
    // exists. "Update" downloads the APK (the install prompt opens when
    // the download finishes, via the receiver in FarmApp); "Baad mein"
    // dismisses it until the next cold start.
    updateAvailable?.let { available ->
        AlertDialog(
            onDismissRequest = { updateAvailable = null },
            title = { Text(tr(lang, "appUpdate"), fontSize = 18.sp, fontWeight = FontWeight.Bold) },
            text = { Text("${tr(lang, "updateAvailable")} — ${available.tag}", fontSize = 14.sp) },
            confirmButton = {
                TextButton(onClick = {
                    updateAvailable = null
                    // Install the file ONLY when it is the finished
                    // download of THIS version (same tag + successful
                    // status) — otherwise an older downloaded APK would
                    // install instead of the new one.
                    val pending = UpdateChecker.pendingDownload(context)
                    val ready = pending != null && pending.tag == available.tag &&
                        UpdateChecker.downloadedApkFile(context).exists() &&
                        UpdateChecker.downloadStatus(context, pending.id) == DownloadManager.STATUS_SUCCESSFUL
                    if (ready) {
                        UpdateChecker.installDownloadedApk(context)
                    } else {
                        UpdateChecker.startDownload(context, available.downloadUrl, available.tag, available.versionCode)
                    }
                }) { Text(tr(lang, "updateNow"), fontSize = 14.sp) }
            },
            dismissButton = {
                TextButton(onClick = { updateAvailable = null }) { Text(tr(lang, "later"), fontSize = 14.sp) }
            }
        )
    }
    }
}

/**
 * In-app splash screen: full-screen deep green (same as the logo's own
 * background) with the user's Kisan YAR logo — size from the user's saved
 * settings (Settings > Size Settings), default 80% of the screen width,
 * aspect kept, never stretched.
 */
@Composable
fun SplashScreen(logoSize: Float = 0.8f) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0C6138)),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(R.drawable.splash_logo),
            contentDescription = "Kisan Yar",
            modifier = Modifier.fillMaxWidth(logoSize.coerceIn(0.4f, 1.0f)),
            contentScale = ContentScale.FillWidth
        )
    }
}

@Composable
fun PinScreen(lang: String, onUnlock: () -> Unit, vm: FarmViewModel) {
    val context = LocalContext.current
    val state by vm.state.collectAsState()
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    val savedPin = try {
        FarmViewModel.pinPrefs(context).getString("pin", "") ?: ""
    } catch (_: Exception) { state.settings.pin }
    val expected = savedPin.ifEmpty { state.settings.pin }
    Column(Modifier.fillMaxSize().padding(32.dp)) {
        VipHeader(tr(lang, "pinLock"), tr(lang, "app"), state.settings.theme)
        androidx.compose.foundation.layout.Spacer(Modifier.padding(16.dp))
        Field(tr(lang, "enterPin"), pin, { pin = it.filter { c -> c.isDigit() }.take(6) }, number = true)
        if (error) Icon(Icons.Filled.Error, contentDescription = null, tint = RefError, modifier = Modifier.padding(8.dp))
        GreenButton(tr(lang, "unlock")) {
            if (pin.isNotEmpty() && pin == expected) onUnlock() else error = true
        }
        // Fingerprint unlock (v6 BiometricHelper): optional — the PIN above
        // still works when biometrics are unavailable or fail.
        if (BiometricHelper.available(context)) {
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = {
                    BiometricHelper.findActivity(context)?.let { activity ->
                        BiometricHelper.prompt(activity, tr(lang, "fingerprint"), tr(lang, "cancel")) { onUnlock() }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.Fingerprint, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(tr(lang, "fingerprint"), fontSize = 14.sp)
            }
        }
    }
}
