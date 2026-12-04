package pk.farmapp.ui

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.with
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    val snackbarHostState = remember { SnackbarHostState() }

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
    LaunchedEffect(state.loadError) {
        if (state.loadError) {
            val result = snackbarHostState.showSnackbar(
                message = tr(lang, "dataError"),
                actionLabel = tr(lang, "restore"),
                duration = SnackbarDuration.Indefinite
            )
            if (result == SnackbarResult.ActionPerformed) {
                vm.restoreBackup()
                vm.clearLoadError()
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

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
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
                            autoOpenAdd = fieldsAutoOpen
                        )
                        tab == Tab.LEDGER -> UdharListScreen(vm, lang) { selectedUdharId = it }
                        tab == Tab.PROFILE -> SettingsScreen(vm, lang, onBack = { tab = Tab.HOME }, shareText = shareText)
                    }
                }
            }
        }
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
    }
}
