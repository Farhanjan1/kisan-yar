package pk.farmapp.ui

import android.Manifest
import android.app.DatePickerDialog
import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.os.Looper
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import pk.farmapp.BuildConfig
import pk.farmapp.data.FamilyMember
import pk.farmapp.data.Farm
import pk.farmapp.data.FarmViewModel
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import pk.farmapp.data.LandRecord
import pk.farmapp.data.MandiRate
import pk.farmapp.data.Sale
import pk.farmapp.data.StockItem
import pk.farmapp.data.TractorEntry
import pk.farmapp.data.Worker
import pk.farmapp.data.pkr
import pk.farmapp.data.todayStr
import pk.farmapp.data.tr
import pk.farmapp.ui.theme.RefDivider
import pk.farmapp.ui.theme.RefError
import pk.farmapp.ui.theme.RefHeaderGreen
import pk.farmapp.ui.theme.RefMuted
import pk.farmapp.ui.theme.RefProfitPillBg
import pk.farmapp.ui.theme.themePrimary
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun MoreScreen(vm: FarmViewModel, lang: String, page: MorePage, onNavigate: (MorePage) -> Unit, onBack: () -> Unit, shareText: (String) -> Unit, onOpenCrop: (String) -> Unit = {}) {
    when (page) {
        MorePage.MAIN -> MoreMainScreen(vm, lang, onNavigate)
        MorePage.CALENDAR -> CalendarScreen(vm, lang, onBack, onOpenCrop)
        MorePage.REMINDERS -> RemindersScreen(vm, lang, onBack)
        MorePage.REPORTS -> ReportsScreen(vm, lang, onBack, shareText)
        MorePage.WORKERS -> WorkersScreen(vm, lang, onBack)
        MorePage.TRACTOR -> TractorScreen(vm, lang, onBack)
        MorePage.TUBEWELL -> TubewellScreen(vm, lang, shareText)
        MorePage.STOCK -> StockScreen(vm, lang, onBack)
        MorePage.SALES -> SalesScreen(vm, lang, onBack)
        MorePage.LAND -> LandScreen(vm, lang, onBack)
        MorePage.FAMILY -> FamilyScreen(vm, lang, onBack)
        MorePage.MANDI -> MandiScreen(vm, lang, onBack)
        MorePage.DOCTOR -> DoctorScreen(vm, lang, onBack)
        MorePage.SETTINGS -> SettingsScreen(vm, lang, onBack, shareText)
    }
}

@Composable
fun MoreMainScreen(vm: FarmViewModel, lang: String, onNavigate: (MorePage) -> Unit) {
    val state by vm.state.collectAsState()
    Column(Modifier.fillMaxSize().padding(12.dp)) {
        VipHeader(tr(lang, "more"), state.settings.farmName.ifEmpty { tr(lang, "app") }, state.settings.theme)
        Spacer(Modifier.height(10.dp))
        LazyColumn(Modifier.weight(1f)) {
            val items = listOf(
                Triple(Icons.Filled.CalendarMonth, tr(lang, "calendar"), MorePage.CALENDAR),
                Triple(Icons.Filled.Notifications, tr(lang, "reminders"), MorePage.REMINDERS),
                Triple(Icons.Filled.Person, tr(lang, "workers"), MorePage.WORKERS),
                Triple(Icons.Filled.Build, tr(lang, "tractor"), MorePage.TRACTOR),
                Triple(Icons.Filled.WaterDrop, tr(lang, "tubewell"), MorePage.TUBEWELL),
                Triple(Icons.Filled.Archive, tr(lang, "stock"), MorePage.STOCK),
                Triple(Icons.Filled.ReceiptLong, tr(lang, "sales"), MorePage.SALES),
                Triple(Icons.Filled.Map, tr(lang, "land"), MorePage.LAND),
                Triple(Icons.Filled.Group, tr(lang, "family"), MorePage.FAMILY),
                Triple(Icons.Filled.Store, tr(lang, "mandiRate"), MorePage.MANDI),
                Triple(Icons.Filled.LocalHospital, tr(lang, "fasalDoctor"), MorePage.DOCTOR),
                Triple(Icons.Filled.BarChart, tr(lang, "reports"), MorePage.REPORTS),
                Triple(Icons.Filled.Settings, tr(lang, "settings"), MorePage.SETTINGS)
            )
            cardGridItems(items, perRow = state.settings.cardsPerRow, key = { it.third }) { (icon, label, page) ->
                // TEACHER FIX: at 4+ per row the icon + spacer + label +
                // chevron Row (52dp fixed) overflowed the narrow cell.
                val cs = LocalCardSizes.current
                VipCard(onClick = { onNavigate(page) }) {
                    if (cs.tiny) {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Icon(icon, contentDescription = null, tint = RefHeaderGreen, modifier = Modifier.size(20.dp))
                        }
                    } else if (cs.compact) {
                        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(icon, contentDescription = null, tint = RefHeaderGreen, modifier = Modifier.size(20.dp))
                            Text(label, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(icon, contentDescription = null, tint = RefHeaderGreen, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(12.dp))
                            Text(label, fontWeight = FontWeight.SemiBold, fontSize = LocalCardSizes.current.titleSp.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = RefMuted, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BackButton(lang: String, onBack: () -> Unit) {
    OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(tr(lang, "cancel"), fontSize = 14.sp) }
}

/** Parse a stored "yyyy-MM-dd" date; null when the text is not a valid date. */
private fun parseDateOrNull(value: String): Calendar? {
    return try {
        val f = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        f.isLenient = false
        val d = f.parse(value) ?: return null
        Calendar.getInstance().apply { time = d }
    } catch (_: Exception) { null }
}

private fun formatDate(cal: Calendar): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)

private fun yesterdayStr(): String {
    val c = Calendar.getInstance()
    c.add(Calendar.DAY_OF_YEAR, -1)
    return formatDate(c)
}

/** Compact date picker button: shows the stored date, opens a DatePickerDialog. */
@Composable
private fun DatePickerField(lang: String, label: String, value: String, onChange: (String) -> Unit) {
    val context = LocalContext.current
    val cal = parseDateOrNull(value) ?: Calendar.getInstance()
    Column(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(2.dp))
        OutlinedButton(
            onClick = {
                DatePickerDialog(
                    context,
                    { _, y, m, d ->
                        onChange(formatDate(Calendar.getInstance().apply { set(y, m, d) }))
                    },
                    cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)
                ).show()
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text(value.ifBlank { tr(lang, "pickDate") }, fontSize = 14.sp) }
    }
}

@Composable
fun WorkersScreen(vm: FarmViewModel, lang: String, onBack: () -> Unit) {
    val state by vm.state.collectAsState()
    var showForm by remember { mutableStateOf(false) }
    var editTarget by remember { mutableStateOf<Worker?>(null) }
    var name by remember { mutableStateOf("") }
    var wage by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(todayStr()) }
    var present by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf("") }
    var deleteId by remember { mutableStateOf<String?>(null) }

    fun openForm(w: Worker?) {
        editTarget = w
        name = w?.name ?: ""
        wage = w?.wage?.toString() ?: ""
        date = w?.date ?: todayStr()
        present = w?.present ?: true
        error = ""
        showForm = true
    }

    Column(Modifier.fillMaxSize().padding(12.dp)) {
        VipHeader(tr(lang, "workers"), "", state.settings.theme)
        Spacer(Modifier.height(10.dp))
        GreenButton(tr(lang, "add")) { openForm(null) }
        LazyColumn(Modifier.weight(1f)) {
            if (state.workers.isEmpty()) item { EmptyText(lang) }
            cardGridItems(state.workers, perRow = state.settings.cardsPerRow, key = { it.id }) { w ->
                val cs = LocalCardSizes.current
                DensityCard(
                    name = w.name,
                    keyLine = (if (w.present) tr(lang, "present") else tr(lang, "absent")) + " • " + pkr(w.wage),
                    onOpen = { openForm(w) },
                    onDelete = { deleteId = w.id }
                ) {
                    Text(w.name, fontWeight = FontWeight.Bold, fontSize = cs.titleSp.sp)
                    RowLabelValue(if (w.present) tr(lang, "present") else tr(lang, "absent"), pkr(w.wage))
                    Text(w.date, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = cs.bodySp.sp)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { openForm(w) }, modifier = Modifier.weight(1f)) { Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp), tint = RefHeaderGreen); Spacer(Modifier.width(4.dp)); Text(tr(lang, "edit"), fontSize = 14.sp) }
                        OutlinedButton(onClick = { deleteId = w.id }, modifier = Modifier.weight(1f)) { Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(16.dp), tint = RefError); Spacer(Modifier.width(4.dp)); Text(tr(lang, "delete"), fontSize = 14.sp) }
                    }
                }
            }
        }
        BackButton(lang, onBack)
    }
    if (showForm) {
        CompactDialog(
            lang = lang,
            title = tr(lang, "workers"),
            onDismiss = { showForm = false },
            onSave = {
                if (name.isBlank()) { error = tr(lang, "invalidInput"); return@CompactDialog }
                val w = editTarget?.copy(name = name, wage = wage.toLongOrNull() ?: 0L, present = present, date = date)
                    ?: Worker(name = name, wage = wage.toLongOrNull() ?: 0L, present = present, date = date)
                vm.upsertWorker(w)
                vm.showMessage(tr(lang, "saved"))
                showForm = false
            }
        ) {
            Field(tr(lang, "name"), name, { name = it })
            Field(tr(lang, "wage"), wage, { wage = normalizeDigits(it).filter { c -> c.isDigit() } }, number = true)
            DatePickerField(lang, tr(lang, "date"), date) { date = it }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(tr(lang, "present"))
                Switch(checked = present, onCheckedChange = { present = it })
            }
            if (error.isNotEmpty()) Text(error, color = RefError, fontSize = 12.sp)
        }
    }
    deleteId?.let { id ->
        ConfirmDeleteDialog(lang, onConfirm = { vm.deleteWorker(id); vm.showMessage(tr(lang, "deleted")); deleteId = null }, onDismiss = { deleteId = null })
    }
}

@Composable
fun TractorScreen(vm: FarmViewModel, lang: String, onBack: () -> Unit) {
    val state by vm.state.collectAsState()
    var showForm by remember { mutableStateOf(false) }
    var editTarget by remember { mutableStateOf<TractorEntry?>(null) }
    var label by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf("Diesel") }
    var amount by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(todayStr()) }
    var error by remember { mutableStateOf("") }
    var deleteId by remember { mutableStateOf<String?>(null) }

    fun openForm(t: TractorEntry?) {
        editTarget = t
        label = t?.label ?: ""
        kind = t?.kind ?: "Diesel"
        amount = t?.amount?.toString() ?: ""
        date = t?.date ?: todayStr()
        error = ""
        showForm = true
    }

    Column(Modifier.fillMaxSize().padding(12.dp)) {
        VipHeader(tr(lang, "tractor"), "", state.settings.theme)
        Spacer(Modifier.height(10.dp))
        GreenButton(tr(lang, "add")) { openForm(null) }
        LazyColumn(Modifier.weight(1f)) {
            if (state.tractor.isEmpty()) item { EmptyText(lang) }
            cardGridItems(state.tractor, perRow = state.settings.cardsPerRow, key = { it.id }) { t ->
                val cs = LocalCardSizes.current
                DensityCard(
                    name = "${t.kind} — ${t.label}",
                    keyLine = pkr(t.amount),
                    onOpen = { openForm(t) },
                    onDelete = { deleteId = t.id }
                ) {
                    RowLabelValue("${t.kind} — ${t.label}", pkr(t.amount))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(t.date, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = cs.bodySp.sp)
                        Row {
                            IconButton(onClick = { openForm(t) }) { Icon(Icons.Filled.Edit, contentDescription = tr(lang, "edit"), modifier = Modifier.size(20.dp), tint = RefHeaderGreen) }
                            IconButton(onClick = { deleteId = t.id }) { Icon(Icons.Filled.Delete, contentDescription = tr(lang, "delete"), modifier = Modifier.size(20.dp), tint = RefError) }
                        }
                    }
                }
            }
        }
        BackButton(lang, onBack)
    }
    if (showForm) {
        CompactDialog(
            lang = lang,
            title = tr(lang, "tractor"),
            onDismiss = { showForm = false },
            onSave = {
                val amt = amount.toLongOrNull() ?: 0L
                if (amt <= 0) { error = tr(lang, "invalidInput"); return@CompactDialog }
                val t = editTarget?.copy(label = label.ifBlank { kind }, kind = kind, amount = amt, date = date)
                    ?: TractorEntry(label = label.ifBlank { kind }, kind = kind, amount = amt, date = date)
                vm.upsertTractor(t)
                vm.showMessage(tr(lang, "saved"))
                showForm = false
            }
        ) {
            Field(tr(lang, "label"), label, { label = it })
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Diesel", "Murammat", "Kiraya").forEach { k ->
                    val sel = kind == k
                    OutlinedButton(
                        onClick = { kind = k },
                        modifier = Modifier.weight(1f),
                        colors = if (sel) ButtonDefaults.outlinedButtonColors(
                            containerColor = RefHeaderGreen, contentColor = MaterialTheme.colorScheme.onPrimary
                        ) else ButtonDefaults.outlinedButtonColors()
                    ) { Text(k, fontSize = 12.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal) }
                }
            }
            Field(tr(lang, "amount"), amount, { amount = normalizeDigits(it).filter { c -> c.isDigit() } }, number = true)
            DatePickerField(lang, tr(lang, "date"), date) { date = it }
            if (error.isNotEmpty()) Text(error, color = RefError, fontSize = 12.sp)
        }
    }
    deleteId?.let { id ->
        ConfirmDeleteDialog(lang, onConfirm = { vm.deleteTractor(id); vm.showMessage(tr(lang, "deleted")); deleteId = null }, onDismiss = { deleteId = null })
    }
}

@Composable
fun StockScreen(vm: FarmViewModel, lang: String, onBack: () -> Unit) {
    val state by vm.state.collectAsState()
    var showForm by remember { mutableStateOf(false) }
    var editTarget by remember { mutableStateOf<StockItem?>(null) }
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Beej") }
    var qty by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var deleteId by remember { mutableStateOf<String?>(null) }

    fun openForm(s: StockItem?) {
        editTarget = s
        name = s?.name ?: ""
        category = s?.category ?: "Beej"
        qty = if (s == null) "" else if (s.qty == s.qty.toLong().toDouble()) s.qty.toLong().toString() else s.qty.toString()
        error = ""
        showForm = true
    }

    Column(Modifier.fillMaxSize().padding(12.dp)) {
        VipHeader(tr(lang, "stock"), "", state.settings.theme)
        Spacer(Modifier.height(10.dp))
        GreenButton(tr(lang, "add")) { openForm(null) }
        LazyColumn(Modifier.weight(1f)) {
            if (state.stock.isEmpty()) item { EmptyText(lang) }
            cardGridItems(state.stock, perRow = state.settings.cardsPerRow, key = { it.id }) { s ->
                val cs = LocalCardSizes.current
                DensityCard(
                    name = "${s.name} — ${s.category}",
                    keyLine = "${s.qty} ${s.unit}",
                    onOpen = { openForm(s) },
                    onDelete = { deleteId = s.id }
                ) {
                    Text("${s.name} — ${s.category}", fontWeight = FontWeight.Bold, fontSize = cs.titleSp.sp)
                    RowLabelValue(tr(lang, "qty"), "${s.qty} ${s.unit}")
                    if (s.qty <= s.lowAt) Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Filled.Warning, contentDescription = null, tint = RefError, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text(tr(lang, "lowStock"), color = RefError, fontWeight = FontWeight.Bold, fontSize = 14.sp) }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { openForm(s) }, modifier = Modifier.weight(1f)) { Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp), tint = RefHeaderGreen); Spacer(Modifier.width(4.dp)); Text(tr(lang, "edit"), fontSize = 14.sp) }
                        OutlinedButton(onClick = { deleteId = s.id }, modifier = Modifier.weight(1f)) { Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(16.dp), tint = RefError); Spacer(Modifier.width(4.dp)); Text(tr(lang, "delete"), fontSize = 14.sp) }
                    }
                }
            }
        }
        BackButton(lang, onBack)
    }
    if (showForm) {
        CompactDialog(
            lang = lang,
            title = tr(lang, "stock"),
            onDismiss = { showForm = false },
            onSave = {
                if (name.isBlank()) { error = tr(lang, "invalidInput"); return@CompactDialog }
                val item = editTarget?.copy(name = name, category = category, qty = qty.toDoubleOrNull() ?: 0.0)
                    ?: StockItem(name = name, category = category, qty = qty.toDoubleOrNull() ?: 0.0)
                vm.upsertStock(item)
                vm.showMessage(tr(lang, "saved"))
                showForm = false
            }
        ) {
            Field(tr(lang, "name"), name, { name = it })
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Beej", "Khad", "Dawai").forEach { k ->
                    val sel = category == k
                    OutlinedButton(
                        onClick = { category = k },
                        modifier = Modifier.weight(1f),
                        colors = if (sel) ButtonDefaults.outlinedButtonColors(
                            containerColor = RefHeaderGreen, contentColor = MaterialTheme.colorScheme.onPrimary
                        ) else ButtonDefaults.outlinedButtonColors()
                    ) { Text(k, fontSize = 12.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal) }
                }
            }
            Field(tr(lang, "qty"), qty, { qty = normalizeDigits(it).filter { c -> c.isDigit() || c == '.' } }, number = true)
            if (error.isNotEmpty()) Text(error, color = RefError, fontSize = 12.sp)
        }
    }
    deleteId?.let { id ->
        ConfirmDeleteDialog(lang, onConfirm = { vm.deleteStock(id); vm.showMessage(tr(lang, "deleted")); deleteId = null }, onDismiss = { deleteId = null })
    }
}

@Composable
fun SalesScreen(vm: FarmViewModel, lang: String, onBack: () -> Unit) {
    val state by vm.state.collectAsState()
    var showForm by remember { mutableStateOf(false) }
    var editTarget by remember { mutableStateOf<Sale?>(null) }
    var buyer by remember { mutableStateOf("") }
    var crop by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(todayStr()) }
    var udhar by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var deleteId by remember { mutableStateOf<String?>(null) }

    fun openForm(s: Sale?) {
        editTarget = s
        buyer = s?.buyer ?: ""
        crop = s?.crop ?: ""
        amount = s?.amount?.toString() ?: ""
        date = s?.date ?: todayStr()
        udhar = s?.udhar ?: false
        error = ""
        showForm = true
    }

    Column(Modifier.fillMaxSize().padding(12.dp)) {
        VipHeader(tr(lang, "sales"), "", state.settings.theme)
        Spacer(Modifier.height(10.dp))
        GreenButton(tr(lang, "add")) { openForm(null) }
        LazyColumn(Modifier.weight(1f)) {
            if (state.sales.isEmpty()) item { EmptyText(lang) }
            cardGridItems(state.sales, perRow = state.settings.cardsPerRow, key = { it.id }) { s ->
                val cs = LocalCardSizes.current
                DensityCard(
                    name = "${s.buyer} — ${s.crop}",
                    keyLine = pkr(s.amount),
                    onOpen = { openForm(s) },
                    onDelete = { deleteId = s.id }
                ) {
                    RowLabelValue("${s.buyer} — ${s.crop}", pkr(s.amount))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(s.date + if (s.udhar) " • " + tr(lang, "udhar") else "", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = cs.bodySp.sp)
                        Row {
                            IconButton(onClick = { openForm(s) }) { Icon(Icons.Filled.Edit, contentDescription = tr(lang, "edit"), modifier = Modifier.size(20.dp), tint = RefHeaderGreen) }
                            IconButton(onClick = { deleteId = s.id }) { Icon(Icons.Filled.Delete, contentDescription = tr(lang, "delete"), modifier = Modifier.size(20.dp), tint = RefError) }
                        }
                    }
                }
            }
        }
        BackButton(lang, onBack)
    }
    if (showForm) {
        CompactDialog(
            lang = lang,
            title = tr(lang, "sales"),
            onDismiss = { showForm = false },
            onSave = {
                val amt = amount.toLongOrNull() ?: 0L
                if (amt <= 0 || buyer.isBlank()) { error = tr(lang, "invalidInput"); return@CompactDialog }
                val s = editTarget?.copy(buyer = buyer, crop = crop, amount = amt, udhar = udhar, date = date)
                    ?: Sale(buyer = buyer, crop = crop, amount = amt, udhar = udhar, date = date)
                vm.upsertSale(s)
                vm.showMessage(tr(lang, "saved"))
                showForm = false
            }
        ) {
            Field(tr(lang, "buyer"), buyer, { buyer = it })
            Field(tr(lang, "crops"), crop, { crop = it })
            Field(tr(lang, "amount"), amount, { amount = normalizeDigits(it).filter { c -> c.isDigit() } }, number = true)
            DatePickerField(lang, tr(lang, "date"), date) { date = it }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(tr(lang, "udhar"))
                Switch(checked = udhar, onCheckedChange = { udhar = it })
            }
            if (error.isNotEmpty()) Text(error, color = RefError, fontSize = 12.sp)
        }
    }
    deleteId?.let { id ->
        ConfirmDeleteDialog(lang, onConfirm = { vm.deleteSale(id); vm.showMessage(tr(lang, "deleted")); deleteId = null }, onDismiss = { deleteId = null })
    }
}

@Composable
fun LandScreen(vm: FarmViewModel, lang: String, onBack: () -> Unit) {
    val state by vm.state.collectAsState()
    var showForm by remember { mutableStateOf(false) }
    var editTarget by remember { mutableStateOf<LandRecord?>(null) }
    var name by remember { mutableStateOf("") }
    var acres by remember { mutableStateOf("") }
    var crop by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var deleteId by remember { mutableStateOf<String?>(null) }

    fun openForm(l: LandRecord?) {
        editTarget = l
        name = l?.name ?: ""
        acres = if (l == null) "" else if (l.acres == l.acres.toLong().toDouble()) l.acres.toLong().toString() else l.acres.toString()
        crop = l?.crop ?: ""
        error = ""
        showForm = true
    }

    Column(Modifier.fillMaxSize().padding(12.dp)) {
        VipHeader(tr(lang, "land"), "", state.settings.theme)
        Spacer(Modifier.height(10.dp))
        GreenButton(tr(lang, "add")) { openForm(null) }
        LazyColumn(Modifier.weight(1f)) {
            if (state.land.isEmpty()) item { EmptyText(lang) }
            cardGridItems(state.land, perRow = state.settings.cardsPerRow, key = { it.id }) { l ->
                val cs = LocalCardSizes.current
                DensityCard(
                    name = l.name,
                    keyLine = "${l.acres} " + tr(lang, "acres"),
                    onOpen = { openForm(l) },
                    onDelete = { deleteId = l.id }
                ) {
                    RowLabelValue(l.name, "${l.acres} " + tr(lang, "acres"))
                    Text(l.crop, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = cs.labelSp.sp)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { openForm(l) }, modifier = Modifier.weight(1f)) { Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp), tint = RefHeaderGreen); Spacer(Modifier.width(4.dp)); Text(tr(lang, "edit"), fontSize = 14.sp) }
                        OutlinedButton(onClick = { deleteId = l.id }, modifier = Modifier.weight(1f)) { Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(16.dp), tint = RefError); Spacer(Modifier.width(4.dp)); Text(tr(lang, "delete"), fontSize = 14.sp) }
                    }
                }
            }
        }
        BackButton(lang, onBack)
    }
    if (showForm) {
        CompactDialog(
            lang = lang,
            title = tr(lang, "land"),
            onDismiss = { showForm = false },
            onSave = {
                if (name.isBlank()) { error = tr(lang, "invalidInput"); return@CompactDialog }
                val l = editTarget?.copy(name = name, acres = acres.toDoubleOrNull() ?: 0.0, crop = crop)
                    ?: LandRecord(name = name, acres = acres.toDoubleOrNull() ?: 0.0, crop = crop)
                vm.upsertLand(l)
                vm.showMessage(tr(lang, "saved"))
                showForm = false
            }
        ) {
            Field(tr(lang, "name"), name, { name = it })
            Field(tr(lang, "acres"), acres, { acres = normalizeDigits(it).filter { c -> c.isDigit() || c == '.' } }, number = true)
            Field(tr(lang, "crops"), crop, { crop = it })
            if (error.isNotEmpty()) Text(error, color = RefError, fontSize = 12.sp)
        }
    }
    deleteId?.let { id ->
        ConfirmDeleteDialog(lang, onConfirm = { vm.deleteLand(id); vm.showMessage(tr(lang, "deleted")); deleteId = null }, onDismiss = { deleteId = null })
    }
}

@Composable
fun FamilyScreen(vm: FarmViewModel, lang: String, onBack: () -> Unit) {
    val state by vm.state.collectAsState()
    var showForm by remember { mutableStateOf(false) }
    var editTarget by remember { mutableStateOf<FamilyMember?>(null) }
    var name by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("view") }
    var error by remember { mutableStateOf("") }
    var deleteId by remember { mutableStateOf<String?>(null) }

    fun openForm(f: FamilyMember?) {
        editTarget = f
        name = f?.name ?: ""
        role = f?.role ?: "view"
        error = ""
        showForm = true
    }

    Column(Modifier.fillMaxSize().padding(12.dp)) {
        VipHeader(tr(lang, "family"), "", state.settings.theme)
        Spacer(Modifier.height(10.dp))
        GreenButton(tr(lang, "add")) { openForm(null) }
        LazyColumn(Modifier.weight(1f)) {
            if (state.family.isEmpty()) item { EmptyText(lang) }
            cardGridItems(state.family, perRow = state.settings.cardsPerRow, key = { it.id }) { f ->
                DensityCard(
                    name = f.name,
                    keyLine = if (f.role == "write") tr(lang, "canWrite") else tr(lang, "viewOnly"),
                    onOpen = { openForm(f) },
                    onDelete = { deleteId = f.id }
                ) {
                    RowLabelValue(f.name, if (f.role == "write") tr(lang, "canWrite") else tr(lang, "viewOnly"))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { openForm(f) }, modifier = Modifier.weight(1f)) { Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp), tint = RefHeaderGreen); Spacer(Modifier.width(4.dp)); Text(tr(lang, "edit"), fontSize = 14.sp) }
                        OutlinedButton(onClick = { deleteId = f.id }, modifier = Modifier.weight(1f)) { Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(16.dp), tint = RefError); Spacer(Modifier.width(4.dp)); Text(tr(lang, "delete"), fontSize = 14.sp) }
                    }
                }
            }
        }
        BackButton(lang, onBack)
    }
    if (showForm) {
        CompactDialog(
            lang = lang,
            title = tr(lang, "family"),
            onDismiss = { showForm = false },
            onSave = {
                if (name.isBlank()) { error = tr(lang, "invalidInput"); return@CompactDialog }
                val f = editTarget?.copy(name = name, role = role)
                    ?: FamilyMember(name = name, role = role)
                vm.upsertFamily(f)
                vm.showMessage(tr(lang, "saved"))
                showForm = false
            }
        ) {
            Field(tr(lang, "name"), name, { name = it })
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { role = "view" },
                    modifier = Modifier.weight(1f),
                    colors = if (role == "view") ButtonDefaults.outlinedButtonColors(
                        containerColor = RefHeaderGreen, contentColor = MaterialTheme.colorScheme.onPrimary
                    ) else ButtonDefaults.outlinedButtonColors()
                ) { Text(tr(lang, "viewOnly"), fontSize = 12.sp, fontWeight = if (role == "view") FontWeight.Bold else FontWeight.Normal) }
                OutlinedButton(
                    onClick = { role = "write" },
                    modifier = Modifier.weight(1f),
                    colors = if (role == "write") ButtonDefaults.outlinedButtonColors(
                        containerColor = RefHeaderGreen, contentColor = MaterialTheme.colorScheme.onPrimary
                    ) else ButtonDefaults.outlinedButtonColors()
                ) { Text(tr(lang, "canWrite"), fontSize = 12.sp, fontWeight = if (role == "write") FontWeight.Bold else FontWeight.Normal) }
            }
            Spacer(Modifier.height(6.dp))
            Text(tr(lang, "rolesNote"), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            if (error.isNotEmpty()) Text(error, color = RefError, fontSize = 12.sp)
        }
    }
    deleteId?.let { id ->
        ConfirmDeleteDialog(lang, onConfirm = { vm.deleteFamily(id); vm.showMessage(tr(lang, "deleted")); deleteId = null }, onDismiss = { deleteId = null })
    }
}

@Composable
fun MandiScreen(vm: FarmViewModel, lang: String, onBack: () -> Unit) {
    val state by vm.state.collectAsState()
    var showForm by remember { mutableStateOf(false) }
    var editTarget by remember { mutableStateOf<MandiRate?>(null) }
    var crop by remember { mutableStateOf("") }
    var rate by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(todayStr()) }
    var error by remember { mutableStateOf("") }
    var deleteId by remember { mutableStateOf<String?>(null) }

    fun openForm(m: MandiRate?) {
        editTarget = m
        crop = m?.crop ?: ""
        rate = m?.rate?.toString() ?: ""
        date = m?.date ?: todayStr()
        error = ""
        showForm = true
    }

    Column(Modifier.fillMaxSize().padding(12.dp)) {
        VipHeader(tr(lang, "mandiRate"), "", state.settings.theme)
        Spacer(Modifier.height(10.dp))
        GreenButton(tr(lang, "add")) { openForm(null) }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = {
                val yesterdays = state.mandi.filter { it.date == yesterdayStr() }
                yesterdays.forEach { vm.upsertMandi(MandiRate(crop = it.crop, rate = it.rate, date = todayStr())) }
                if (yesterdays.isNotEmpty()) vm.showMessage(tr(lang, "saved"))
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text(tr(lang, "copyYesterday"), fontSize = 14.sp) }
        LazyColumn(Modifier.weight(1f)) {
            if (state.mandi.isEmpty()) item { EmptyText(lang) }
            cardGridItems(state.mandi, perRow = state.settings.cardsPerRow, key = { it.id }) { m ->
                val cs = LocalCardSizes.current
                DensityCard(
                    name = m.crop,
                    keyLine = pkr(m.rate),
                    onOpen = { openForm(m) },
                    onDelete = { deleteId = m.id }
                ) {
                    RowLabelValue(m.crop, pkr(m.rate))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(m.date, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = cs.bodySp.sp)
                        Row {
                            IconButton(onClick = { openForm(m) }) { Icon(Icons.Filled.Edit, contentDescription = tr(lang, "edit"), modifier = Modifier.size(20.dp), tint = RefHeaderGreen) }
                            IconButton(onClick = { deleteId = m.id }) { Icon(Icons.Filled.Delete, contentDescription = tr(lang, "delete"), modifier = Modifier.size(20.dp), tint = RefError) }
                        }
                    }
                }
            }
        }
        BackButton(lang, onBack)
    }
    if (showForm) {
        CompactDialog(
            lang = lang,
            title = tr(lang, "mandiRate"),
            onDismiss = { showForm = false },
            onSave = {
                val r = rate.toLongOrNull() ?: 0L
                if (crop.isBlank() || r <= 0) { error = tr(lang, "invalidInput"); return@CompactDialog }
                val m = editTarget?.copy(crop = crop, rate = r, date = date)
                    ?: MandiRate(crop = crop, rate = r, date = date)
                vm.upsertMandi(m)
                vm.showMessage(tr(lang, "saved"))
                showForm = false
            }
        ) {
            Field(tr(lang, "crops"), crop, { crop = it })
            Field(tr(lang, "amount"), rate, { rate = normalizeDigits(it).filter { c -> c.isDigit() } }, number = true)
            DatePickerField(lang, tr(lang, "date"), date) { date = it }
            if (error.isNotEmpty()) Text(error, color = RefError, fontSize = 12.sp)
        }
    }
    deleteId?.let { id ->
        ConfirmDeleteDialog(lang, onConfirm = { vm.deleteMandi(id); vm.showMessage(tr(lang, "deleted")); deleteId = null }, onDismiss = { deleteId = null })
    }
}

@Composable
fun DoctorScreen(vm: FarmViewModel, lang: String, onBack: () -> Unit) {
    val state by vm.state.collectAsState()
    var selected by remember { mutableStateOf<String?>(null) }
    var photoUri by remember { mutableStateOf("") }
    var days by remember { mutableStateOf("") }
    var plants by remember { mutableStateOf("") }
    val advice = mapOf(
        "Pattay peelay" to "Pani kam karein, khad (urea) ki miqdar check karein. Peelay pattay aksar nitrogen ki kami se hote hain.",
        "Keeray" to "Neem ka spray ya manzoor-shuda dawa use karein. Subah ya shaam ko spray karein.",
        "Daagh" to "Mutasira pattay hata dein, pani pattay par na girayein. Fungicide ki zaroorat ho to qareebi zarai dukaan se poochhein.",
        "Sookhna" to "Pani ka waqfa kam karein, mulching karein. Jadon mein nami check karein."
    )
    Column(Modifier.fillMaxSize().padding(12.dp)) {
        VipHeader(tr(lang, "fasalDoctor"), "", state.settings.theme)
        Spacer(Modifier.height(10.dp))
        Text(tr(lang, "doctorSteps"), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        LazyColumn(Modifier.weight(1f)) {
            item {
                VipCard {
                    Text(tr(lang, "doctorPhoto"), fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(Modifier.height(6.dp))
                    PhotoPickerRow(lang, photoUri, onPhotoChanged = { photoUri = it }, customX = state.settings.cropCustomX, customY = state.settings.cropCustomY)
                }
            }
            cardGridItems(advice.keys.toList(), perRow = state.settings.cardsPerRow, key = { it }) { s ->
                val cs = LocalCardSizes.current
                // TEACHER FIX: icon + label Row overflowed dense cells; at
                // 4+ per row the days/plants Fields are unusable in a narrow
                // cell, so only the advice text expands there (the advice
                // itself is static per symptom, the Fields are just inputs).
                VipCard(onClick = { selected = s }) {
                    if (cs.compact) {
                        Text(s, fontWeight = FontWeight.Bold, fontSize = cs.titleSp.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (selected == s) {
                            Spacer(Modifier.height(4.dp))
                            Text(tr(lang, "advice") + ": " + advice[s], fontSize = cs.bodySp.sp)
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.LocalHospital, contentDescription = null, tint = RefHeaderGreen, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(s, fontWeight = FontWeight.Bold, fontSize = cs.titleSp.sp)
                        }
                        if (selected == s) {
                            Spacer(Modifier.height(8.dp))
                            Field(tr(lang, "days"), days, { days = normalizeDigits(it).filter { c -> c.isDigit() } }, number = true)
                            Field(tr(lang, "quantity"), plants, { plants = normalizeDigits(it).filter { c -> c.isDigit() } }, number = true)
                            Spacer(Modifier.height(6.dp))
                            Text(tr(lang, "advice") + ": " + advice[s], fontSize = cs.labelSp.sp)
                        }
                    }
                }
            }
        }
        BackButton(lang, onBack)
    }
}


/**
 * Settings / Profile — compact, WhatsApp-style list matching the approved
 * v3 mockup: small header, small profile card (tap to edit), grouped rows
 * with icons and switches, honest backup copy, danger zone, version footer.
 * The profile edit form lives on its own page (ProfileEditScreen) so this
 * screen stays dense and compact. Nothing above 18sp.
 */
@Composable
fun SettingsScreen(vm: FarmViewModel, lang: String, onBack: () -> Unit, shareText: (String) -> Unit) {
    val state by vm.state.collectAsState()
    val s = state.settings
    val context = LocalContext.current
    var showEdit by remember { mutableStateOf(false) }
    var pin by remember { mutableStateOf("") }
    var pinStored by remember {
        mutableStateOf(
            try { FarmViewModel.pinPrefs(context).getString("pin", "") ?: "" } catch (_: Exception) { "" }
        )
    }
    var locText by remember { mutableStateOf("") }
    var importMsg by remember { mutableStateOf("") }
    var showRemovePin by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }
    var showLangDialog by remember { mutableStateOf(false) }
    var showImportConfirm by remember { mutableStateOf(false) }
    var pendingImportText by remember { mutableStateOf<String?>(null) }
    var showClearDemo by remember { mutableStateOf(false) }
    // #8: in-app map screen (osmdroid).
    var showMap by remember { mutableStateOf(false) }
    // #6: farms section — edit/add dialog + delete dialog state.
    var farmEdit by remember { mutableStateOf<Farm?>(null) }
    var farmEditName by remember { mutableStateOf("") }
    var farmEditVillage by remember { mutableStateOf("") }
    var farmDelete by remember { mutableStateOf<Farm?>(null) }

    val pinIsSet = pinStored.isNotEmpty() || s.pin.isNotEmpty()
    val langName = when (s.language) {
        "pa" -> "Punjabi"
        "sk" -> "Saraiki"
        "ur" -> "اردو"
        else -> "Roman Urdu"
    }

    // Fresh location (one shot) — called from the permission callback too,
    // so granting permission saves the location with the same tap.
    fun fetchFreshLocation() {
        try {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) return
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            val provider = if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) LocationManager.GPS_PROVIDER else LocationManager.NETWORK_PROVIDER
            lm.requestSingleUpdate(provider, object : LocationListener {
                override fun onLocationChanged(loc: Location) {
                    vm.updateSettings(s.copy(farmLat = loc.latitude, farmLng = loc.longitude))
                    vm.refreshLocationData()
                    locText = tr(lang, "locationSaved")
                    vm.showMessage(tr(lang, "locationSaved"))
                }
                override fun onProviderDisabled(provider: String) {
                    locText = "Location nahi mili — GPS on karke bahar jayein, phir dobara try karein."
                }
            }, Looper.getMainLooper())
        } catch (_: Exception) { locText = "Location nahi mili." }
    }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        if (result.values.any { it }) fetchFreshLocation()
        else locText = "Permission dein, phir dobara dabayein."
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            try {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText() ?: ""
                pendingImportText = text
                showImportConfirm = true
            } catch (_: Exception) { importMsg = "Backup file theek nahi" }
        }
    }

    if (showEdit) {
        ProfileEditScreen(vm, lang, onBack = { showEdit = false })
        return
    }

    // #8: full-screen in-app map (osmdroid) — same back behaviour as the
    // profile edit above: back returns to the Settings list.
    if (showMap) {
        FarmMapScreen(vm, lang, onBack = { showMap = false })
        return
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        RefSubHeader(tr(lang, "settings"), theme = s.theme, onBack = onBack)
        LazyColumn(Modifier.weight(1f)) {
            item { Spacer(Modifier.height(8.dp)) }
            // ---- Profile card (compact, tap to edit) ----
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
                        .clickable { showEdit = true },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PhotoAvatar(
                            s.farmerName.ifBlank { s.farmName },
                            photoUri = s.profilePhotoUri, size = 40.dp, fontSize = 14
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(s.farmerName.ifBlank { tr(lang, "profile") }, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                listOf(s.farmName, s.village).filter { it.isNotBlank() }.joinToString(" • ").ifBlank { s.phone },
                                color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, maxLines = 1
                            )
                        }
                        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = RefMuted, modifier = Modifier.size(20.dp))
                    }
                }
            }
            // ---- General settings ----
            item { SettingsSectionHeader(tr(lang, "generalSettings")) }
            item {
                SettingsCard {
                    SettingsRow(
                        icon = Icons.Filled.Language,
                        title = tr(lang, "language"),
                        subtitle = langName,
                        onClick = { showLangDialog = true }
                    )
                    SettingsDivider()
                    // Theme: palette icon + label + 3 named dots (Sabz/Neela/Bhoora), 28dp, check on selected.
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.size(36.dp).clip(CircleShape).background(RefProfitPillBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Palette, contentDescription = null, tint = RefHeaderGreen, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(tr(lang, "theme"), fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                        // Principal fix: if the saved theme is one of the other 4
                        // (light/teal/darkgreen/olive), show it as a 4th dot with its
                        // colour + check, so the selection is never invisible.
                        val themeDots = listOf(
                            Triple("green", RefHeaderGreen, tr(lang, "themeSabz")),
                            Triple("blue", themePrimary("blue"), tr(lang, "themeBlue")),
                            Triple("brown", themePrimary("brown"), tr(lang, "themeBrown"))
                        )
                        val shownDots = if (s.theme in listOf("green", "blue", "brown")) themeDots
                            else themeDots + Triple(s.theme, themePrimary(s.theme), s.theme.replaceFirstChar { it.uppercase() })
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            shownDots.forEach { (code, color, label) ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(
                                        modifier = Modifier.size(28.dp).clip(CircleShape).background(color)
                                            .clickable { vm.updateSettings(s.copy(theme = code)) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (s.theme == code) {
                                            Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                        }
                                    }
                                    Spacer(Modifier.height(2.dp))
                                    Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    SettingsDivider()
                    SettingsRow(
                        icon = Icons.Filled.DarkMode,
                        title = tr(lang, "darkMode"),
                        trailing = {
                            SettingsSwitch(
                                checked = s.darkMode,
                                onCheckedChange = { vm.updateSettings(s.copy(darkMode = it)) }
                            )
                        }
                    )
                    SettingsDivider()
                    SettingsRow(
                        icon = Icons.Filled.Lock,
                        title = tr(lang, "pinLock"),
                        trailing = {
                            SettingsSwitch(
                                checked = pinIsSet,
                                onCheckedChange = { on ->
                                    if (on) showPinDialog = true else showRemovePin = true
                                }
                            )
                        }
                    )
                    SettingsDivider()
                    // In-app auto-update (user request 2026-12-05): current
                    // version + Check for Update / Update button.
                    AppUpdateRow(lang)
                }
            }
            // ---- Size Settings (manual controls, user request build 50) ----
            // The user sets crop / form / splash sizes himself; every change
            // saves immediately via updateSettings and applies on next use.
            item { SettingsSectionHeader(tr(lang, "sizeSettings")) }
            item {
                SettingsCard {
                    // Custom crop ratio: two small number inputs (width x height,
                    // each 1..16). Invalid input keeps the last good saved value.
                    var customXText by remember(s.cropCustomX) { mutableStateOf(s.cropCustomX.toString()) }
                    var customYText by remember(s.cropCustomY) { mutableStateOf(s.cropCustomY.toString()) }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(tr(lang, "cropCustomRatio"), fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                        Text(tr(lang, "cropWidth"), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(4.dp))
                        OutlinedTextField(
                            value = customXText,
                            onValueChange = { t ->
                                customXText = normalizeDigits(t).filter { it.isDigit() }.take(2)
                                val v = customXText.toIntOrNull()
                                if (v != null && v in 1..16) vm.updateSettings(s.copy(cropCustomX = v))
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            textStyle = TextStyle(fontSize = 14.sp, textAlign = TextAlign.Center),
                            // Teacher fix: invalid typed text (0, 17+, empty)
                            // used to linger in the field forever. On focus
                            // loss it reverts to the last saved value.
                            modifier = Modifier.width(56.dp).height(44.dp)
                                .onFocusChanged { focus ->
                                    if (!focus.isFocused) {
                                        val v = customXText.toIntOrNull()
                                        if (v == null || v !in 1..16) customXText = s.cropCustomX.toString()
                                    }
                                },
                            shape = RoundedCornerShape(12.dp)
                        )
                        Text("×", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(horizontal = 4.dp))
                        Text(tr(lang, "cropHeight"), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(4.dp))
                        OutlinedTextField(
                            value = customYText,
                            onValueChange = { t ->
                                customYText = normalizeDigits(t).filter { it.isDigit() }.take(2)
                                val v = customYText.toIntOrNull()
                                if (v != null && v in 1..16) vm.updateSettings(s.copy(cropCustomY = v))
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            textStyle = TextStyle(fontSize = 14.sp, textAlign = TextAlign.Center),
                            // Teacher fix: same revert-on-blur as the width
                            // field — invalid text never stays visible.
                            modifier = Modifier.width(56.dp).height(44.dp)
                                .onFocusChanged { focus ->
                                    if (!focus.isFocused) {
                                        val v = customYText.toIntOrNull()
                                        if (v == null || v !in 1..16) customYText = s.cropCustomY.toString()
                                    }
                                },
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                    SettingsDivider()
                    SizeStepperRow(
                        title = tr(lang, "formTitleSize"),
                        valueText = "${s.formTitleSize}sp",
                        onMinus = { if (s.formTitleSize > 14) vm.updateSettings(s.copy(formTitleSize = s.formTitleSize - 1)) },
                        onPlus = { if (s.formTitleSize < 24) vm.updateSettings(s.copy(formTitleSize = s.formTitleSize + 1)) },
                        minusEnabled = s.formTitleSize > 14,
                        plusEnabled = s.formTitleSize < 24
                    )
                    SettingsDivider()
                    SizeStepperRow(
                        title = tr(lang, "formTextSize"),
                        valueText = "${s.formTextSize}sp",
                        onMinus = { if (s.formTextSize > 12) vm.updateSettings(s.copy(formTextSize = s.formTextSize - 1)) },
                        onPlus = { if (s.formTextSize < 20) vm.updateSettings(s.copy(formTextSize = s.formTextSize + 1)) },
                        minusEnabled = s.formTextSize > 12,
                        plusEnabled = s.formTextSize < 20
                    )
                    SettingsDivider()
                    SizeStepperRow(
                        title = tr(lang, "formFieldHeight"),
                        valueText = "${s.formFieldHeightDp}dp",
                        onMinus = { if (s.formFieldHeightDp > 40) vm.updateSettings(s.copy(formFieldHeightDp = (s.formFieldHeightDp - 2).coerceAtLeast(40))) },
                        onPlus = { if (s.formFieldHeightDp < 64) vm.updateSettings(s.copy(formFieldHeightDp = (s.formFieldHeightDp + 2).coerceAtMost(64))) },
                        minusEnabled = s.formFieldHeightDp > 40,
                        plusEnabled = s.formFieldHeightDp < 64
                    )
                    SettingsDivider()
                    // Splash logo size: slider 40%..100% of screen width (5% steps).
                    // Drags update locally; the value saves when the drag ends.
                    var logoSize by remember(s.splashLogoSize) { mutableStateOf(s.splashLogoSize) }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(tr(lang, "splashLogoSize"), fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                        Text("${(logoSize * 100).toInt()}%", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    }
                    Slider(
                        value = logoSize,
                        onValueChange = { logoSize = (it / 0.05f).roundToInt() * 0.05f },
                        onValueChangeFinished = { vm.updateSettings(s.copy(splashLogoSize = logoSize)) },
                        valueRange = 0.4f..1.0f,
                        steps = 11,
                        modifier = Modifier.fillMaxWidth()
                    )
                    SettingsDivider()
                    SizeStepperRow(
                        title = tr(lang, "splashDuration"),
                        valueText = "%.1fs".format(s.splashDurationMs / 1000f),
                        onMinus = { if (s.splashDurationMs > 500) vm.updateSettings(s.copy(splashDurationMs = (s.splashDurationMs - 100).coerceAtLeast(500))) },
                        onPlus = { if (s.splashDurationMs < 5000) vm.updateSettings(s.copy(splashDurationMs = (s.splashDurationMs + 100).coerceAtMost(5000))) },
                        minusEnabled = s.splashDurationMs > 500,
                        plusEnabled = s.splashDurationMs < 5000
                    )
                    SettingsDivider()
                    // Card size (ALL screens, user correction build 71):
                    // 3 small chips — Chhota / Normal / Bara. The chosen
                    // chip is green; saves immediately, applies everywhere.
                    Text(tr(lang, "cardSize"), fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(Modifier.height(6.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            "small" to tr(lang, "cardSmall"),
                            "normal" to tr(lang, "cardNormal"),
                            "large" to tr(lang, "cardLarge")
                        ).forEach { (value, label) ->
                            OutlinedButton(
                                onClick = { vm.updateSettings(s.copy(cardSize = value)) },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (s.cardSize == value) RefHeaderGreen else Color.Transparent,
                                    contentColor = if (s.cardSize == value) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            ) {
                                Text(
                                    label, fontSize = 14.sp,
                                    fontWeight = if (s.cardSize == value) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                    SettingsDivider()
                    // Cards per row (ALL screens, user correction build 71):
                    // TEACHER FIX: cycles 1 → 2 → 3 → 4 → 5 → 10 → 1. The
                    // 1-per-row option restores the old full-width list view.
                    // Saves immediately; every card/list screen re-renders.
                    SizeStepperRow(
                        title = tr(lang, "cardsPerRow"),
                        valueText = "${s.cardsPerRow}",
                        onMinus = {
                            val opts = listOf(1, 2, 3, 4, 5, 10)
                            val i = opts.indexOf(s.cardsPerRow).takeIf { it >= 0 } ?: 1
                            vm.updateSettings(s.copy(cardsPerRow = opts[(i - 1 + opts.size) % opts.size]))
                        },
                        onPlus = {
                            val opts = listOf(1, 2, 3, 4, 5, 10)
                            val i = opts.indexOf(s.cardsPerRow).takeIf { it >= 0 } ?: 1
                            vm.updateSettings(s.copy(cardsPerRow = opts[(i + 1) % opts.size]))
                        }
                    )
                }
            }
            // ---- Data & Backup ----
            item { SettingsSectionHeader(tr(lang, "backup")) }
            item {
                SettingsCard {
                    Text(tr(lang, "backupInfo"), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { shareText(vm.exportJson()) }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Backup", fontSize = 14.sp)
                        }
                        OutlinedButton(onClick = { importLauncher.launch("application/json") }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Restore", fontSize = 14.sp)
                        }
                    }
                    if (importMsg.isNotEmpty()) Text(importMsg, fontSize = 12.sp)
                    SettingsDivider()
                    SettingsRow(
                        icon = Icons.Filled.Backup,
                        title = tr(lang, "autoBackup"),
                        trailing = {
                            SettingsSwitch(
                                checked = s.autoBackup,
                                onCheckedChange = { vm.updateSettings(s.copy(autoBackup = it)) }
                            )
                        }
                    )
                    SettingsDivider()
                    SettingsRow(
                        icon = Icons.Filled.Shield,
                        title = tr(lang, "wifiOnlySync"),
                        trailing = {
                            SettingsSwitch(
                                checked = s.wifiOnlySync,
                                onCheckedChange = { vm.updateSettings(s.copy(wifiOnlySync = it)) }
                            )
                        }
                    )
                }
            }
            // ---- Location (compact, kept) ----
            item { SettingsSectionHeader(tr(lang, "location")) }
            item {
                SettingsCard {
                    val area = state.areaName.ifEmpty { s.village }
                    if (area.isNotEmpty()) Text(
                        "${tr(lang, "area")}: $area",
                        fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        if (s.farmLat != 0.0) "Lat: ${s.farmLat}, Lng: ${s.farmLng}" else "—",
                        fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (locText.isNotEmpty()) Text(locText, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(6.dp))
                    GreenButton(tr(lang, "saveLocation")) {
                        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                        if (!fine && !coarse) {
                            permLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                            locText = "Permission dein, phir dobara dabayein."
                        } else {
                            fetchFreshLocation()
                        }
                    }
                    // Open the saved farm location in Google Maps (shows the area/ilaka on the map).
                    if (s.farmLat != 0.0) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                try {
                                    val uri = Uri.parse("geo:${s.farmLat},${s.farmLng}?q=${s.farmLat},${s.farmLng}(${Uri.encode(s.farmName)})")
                                    context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                                } catch (_: Exception) { locText = "Maps app nahi mila." }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.Map, contentDescription = null, tint = RefHeaderGreen, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(tr(lang, "openInMaps"), fontSize = 14.sp)
                        }
                    }
                    // #8: in-app map (osmdroid, free, no key) — the button
                    // above stays as the fallback. The map screen itself
                    // shows a message when no location is saved yet.
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { showMap = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Map, contentDescription = null, tint = RefHeaderGreen, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(tr(lang, "openMap"), fontSize = 14.sp)
                    }
                }
            }
            // ---- Farms / Meri Zameenein (#6) ----
            item { SettingsSectionHeader(tr(lang, "farms")) }
            item {
                SettingsCard {
                    // Tap a row to switch to that farm (✓ = active);
                    // the pencil edits its name/village.
                    s.farms.forEach { f ->
                        SettingsRow(
                            icon = Icons.Filled.Home,
                            title = f.name.ifBlank { tr(lang, "farm") } + if (f.id == s.activeFarmId) " ✓" else "",
                            subtitle = f.village,
                            onClick = { vm.setActiveFarm(f.id) },
                            trailing = {
                                IconButton(onClick = {
                                    farmEdit = f
                                    farmEditName = f.name
                                    farmEditVillage = f.village
                                }) {
                                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(20.dp), tint = RefHeaderGreen)
                                }
                            }
                        )
                        SettingsDivider()
                    }
                    GreenButton(tr(lang, "addFarm")) {
                        farmEdit = Farm()
                        farmEditName = ""
                        farmEditVillage = ""
                    }
                }
            }
            // ---- Danger zone: demo data ----
            item { SettingsSectionHeader(tr(lang, "dangerZone")) }
            item {
                SettingsCard {
                    SettingsRow(
                        icon = Icons.Filled.Delete,
                        title = tr(lang, "clearDemo"),
                        titleColor = RefError,
                        iconTint = RefError,
                        onClick = { showClearDemo = true }
                    )
                }
            }
            // ---- About ----
            item {
                SettingsCard {
                    Text(
                        "Kisan Yar • v${BuildConfig.VERSION_NAME}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp,
                        modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center
                    )
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
    // ---- Dialogs ----
    // #6: farm add/edit — name/village only (location stays in the
    // Location section above, per active farm).
    if (farmEdit != null) {
        val f = farmEdit!!
        val isNew = s.farms.none { it.id == f.id }
        CompactDialog(
            lang = lang,
            title = if (isNew) tr(lang, "addFarm") else tr(lang, "edit"),
            onDismiss = { farmEdit = null },
            onSave = {
                if (farmEditName.isBlank()) return@CompactDialog
                vm.upsertFarm(f.copy(name = farmEditName.trim(), village = farmEditVillage.trim()))
                vm.showMessage(tr(lang, "saved"))
                farmEdit = null
            }
        ) {
            Field(tr(lang, "farmName"), farmEditName, { farmEditName = it })
            Field(tr(lang, "village"), farmEditVillage, { farmEditVillage = it })
            // Delete: only for an existing farm, and never the last one.
            if (!isNew && s.farms.size > 1) {
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { farmDelete = f; farmEdit = null },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(tr(lang, "delete"), color = RefError, fontSize = 14.sp) }
            }
        }
    }
    // #6: farm delete — move its data to another farm, or delete with it.
    // The last farm has no delete button, so farms never becomes empty.
    farmDelete?.let { f ->
        AlertDialog(
            onDismissRequest = { farmDelete = null },
            title = { FormTitle(f.name.ifBlank { tr(lang, "farm") }) },
            text = {
                Column {
                    Text(tr(lang, "deleteFarmHint"), fontSize = 14.sp)
                    Spacer(Modifier.height(8.dp))
                    s.farms.filter { it.id != f.id }.forEach { target ->
                        OutlinedButton(
                            onClick = {
                                vm.deleteFarm(f.id, target.id)
                                vm.showMessage(tr(lang, "deleted"))
                                farmDelete = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(tr(lang, "moveData") + ": " + target.name, fontSize = 14.sp) }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            vm.deleteFarm(f.id, null)
                            vm.showMessage(tr(lang, "deleted"))
                            farmDelete = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(tr(lang, "deleteWithData"), fontSize = 14.sp, color = RefError) }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { farmDelete = null }) { Text(tr(lang, "cancel"), fontSize = 14.sp) }
            }
        )
    }
    if (showLangDialog) {
        AlertDialog(
            onDismissRequest = { showLangDialog = false },
            title = { FormTitle(tr(lang, "language")) },
            text = {
                Column {
                    listOf("sk" to "Saraiki", "pa" to "Punjabi", "ur" to "اردو", "ru" to "Roman Urdu").forEach { (code, label) ->
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                vm.updateSettings(s.copy(language = code))
                                showLangDialog = false
                            }.padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(label, fontSize = 16.sp, modifier = Modifier.weight(1f))
                            if (s.language == code) GreenCheckCircle()
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { showLangDialog = false }) { Text(tr(lang, "cancel"), fontSize = 14.sp) } }
        )
    }
    if (showPinDialog) {
        AlertDialog(
            onDismissRequest = { showPinDialog = false; pin = "" },
            title = { FormTitle(tr(lang, "setPin")) },
            text = {
                Field(tr(lang, "enterPin"), pin, { pin = it.filter { c -> c.isDigit() }.take(6) }, number = true)
            },
            confirmButton = {
                Button(onClick = {
                    if (pin.isNotEmpty()) {
                        try {
                            FarmViewModel.pinPrefs(context).edit().putString("pin", pin).apply()
                        } catch (_: Exception) { }
                        vm.updateSettings(s.copy(pin = pin))
                        pinStored = pin
                        pin = ""
                        showPinDialog = false
                    }
                }) { Text(tr(lang, "save"), fontSize = 14.sp) }
            },
            dismissButton = { TextButton(onClick = { showPinDialog = false; pin = "" }) { Text(tr(lang, "cancel"), fontSize = 14.sp) } }
        )
    }
    if (showRemovePin) {
        AlertDialog(
            onDismissRequest = { showRemovePin = false },
            title = { FormTitle(tr(lang, "removePin")) },
            confirmButton = {
                Button(onClick = {
                    try { FarmViewModel.pinPrefs(context).edit().remove("pin").apply() } catch (_: Exception) { }
                    vm.updateSettings(s.copy(pin = ""))
                    pinStored = ""
                    showRemovePin = false
                }) { Text(tr(lang, "delete"), fontSize = 14.sp) }
            },
            dismissButton = { TextButton(onClick = { showRemovePin = false }) { Text(tr(lang, "cancel"), fontSize = 14.sp) } }
        )
    }
    if (showImportConfirm) {
        AlertDialog(
            onDismissRequest = { showImportConfirm = false; pendingImportText = null },
            title = { FormTitle(tr(lang, "confirmImport")) },
            confirmButton = {
                Button(onClick = {
                    val text = pendingImportText ?: ""
                    showImportConfirm = false
                    pendingImportText = null
                    try {
                        vm.backupCurrentState()
                        importMsg = if (vm.importJson(text)) "Backup wapas aa gaya" else "Backup file theek nahi"
                    } catch (_: Exception) { importMsg = "Backup file theek nahi" }
                }) { Text(tr(lang, "backup"), fontSize = 14.sp) }
            },
            dismissButton = { TextButton(onClick = { showImportConfirm = false; pendingImportText = null }) { Text(tr(lang, "cancel"), fontSize = 14.sp) } }
        )
    }
    if (showClearDemo) {
        ConfirmDeleteDialog(
            lang,
            onConfirm = { vm.clearAllData(); vm.showMessage(tr(lang, "deleted")); showClearDemo = false },
            onDismiss = { showClearDemo = false }
        )
    }
}

/** Small green switch used on settings rows (dark mode, PIN, backup...). */
@Composable
private fun SettingsSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = RefHeaderGreen,
            uncheckedThumbColor = Color.White,
            uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant
        )
    )
}

/**
 * Profile edit page (own screen behind the Settings profile card): photo
 * pickers + name/farm/phone/village fields + save. Compact, 16sp fields.
 * Profile photo crops FREE by default (user drags the crop as they like).
 */
@Composable
private fun ProfileEditScreen(vm: FarmViewModel, lang: String, onBack: () -> Unit) {
    val state by vm.state.collectAsState()
    val s = state.settings
    var farmerName by remember(s.farmerName) { mutableStateOf(s.farmerName) }
    var farmName by remember(s.farmName) { mutableStateOf(s.farmName) }
    var phone by remember(s.phone) { mutableStateOf(s.phone) }
    var village by remember(s.village) { mutableStateOf(s.village) }
    var profilePhotoUri by remember(s.profilePhotoUri) { mutableStateOf(s.profilePhotoUri) }
    var farmPhotoUri by remember(s.farmPhotoUri) { mutableStateOf(s.farmPhotoUri) }
    var savedMsg by remember { mutableStateOf("") }
    // System Back on this page returns to the Settings list, not Home.
    BackHandler { onBack() }
    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
    ) {
        RefSubHeader(tr(lang, "profile"), theme = s.theme, onBack = onBack)
        LazyColumn(Modifier.weight(1f)) {
            item { Spacer(Modifier.height(8.dp)) }
            item {
                SettingsCard {
                    Text(tr(lang, "myPhoto"), fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(Modifier.height(4.dp))
                    // Compact profile (design v10): small circular avatar
                    // on top; FREE crop is the default here so the user can
                    // crop the photo exactly as they like (drag freely in
                    // the cropper) instead of being forced into square.
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        PhotoAvatar(farmerName, profilePhotoUri, size = 96.dp, fontSize = 28)
                    }
                    Spacer(Modifier.height(6.dp))
                    PhotoPickerRow(lang, profilePhotoUri, onPhotoChanged = { profilePhotoUri = it }, defaultSquare = false, hidePreview = true, customX = s.cropCustomX, customY = s.cropCustomY)
                    Spacer(Modifier.height(10.dp))
                    Text(tr(lang, "farmPhoto"), fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(Modifier.height(4.dp))
                    PhotoPickerRow(lang, farmPhotoUri, onPhotoChanged = { farmPhotoUri = it }, customX = s.cropCustomX, customY = s.cropCustomY)
                    Field(tr(lang, "farmerName"), farmerName, { farmerName = it })
                    Field(tr(lang, "farmName"), farmName, { farmName = it })
                    Field(tr(lang, "phone"), phone, { phone = it })
                    Field(tr(lang, "village"), village, { village = it })
                    Spacer(Modifier.height(4.dp))
                    GreenButton(tr(lang, "saveChanges")) {
                        vm.updateSettings(
                            s.copy(
                                farmerName = farmerName, farmName = farmName,
                                phone = phone, village = village,
                                profilePhotoUri = profilePhotoUri, farmPhotoUri = farmPhotoUri
                            )
                        )
                        savedMsg = tr(lang, "saved")
                    }
                    if (savedMsg.isNotEmpty()) {
                        Text(savedMsg, color = RefHeaderGreen, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

/** Small gray section header above a grouped settings card, WhatsApp style. */
@Composable
private fun SettingsSectionHeader(title: String) {
    Text(
        title.uppercase(), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = RefMuted,
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 6.dp)
    )
}

/** White grouped card for one settings section: 16dp side margins, 14dp radius, soft shadow. */
@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) { content() }
    }
}

/** Hairline divider between settings rows. */
@Composable
private fun SettingsDivider() {
    Box(
        Modifier.fillMaxWidth().height(1.dp).background(RefDivider)
    )
}

/** Compact − value + stepper row for the Size Settings section (14sp title/value, small 32dp buttons). */
@Composable
private fun SizeStepperRow(
    title: String,
    valueText: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    minusEnabled: Boolean = true,
    plusEnabled: Boolean = true
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
        IconButton(onClick = onMinus, enabled = minusEnabled, modifier = Modifier.size(32.dp)) {
            Icon(Icons.Filled.Remove, contentDescription = null, modifier = Modifier.size(16.dp))
        }
        Text(valueText, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center, modifier = Modifier.width(56.dp))
        IconButton(onClick = onPlus, enabled = plusEnabled, modifier = Modifier.size(32.dp)) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
        }
    }
}

/** App update state for the Settings row (in-app auto-update). */
private sealed interface UpdateUiState {
    object Idle : UpdateUiState
    object Checking : UpdateUiState
    object UpToDate : UpdateUiState
    object Failed : UpdateUiState
    data class Available(val result: UpdateCheckResult.Available) : UpdateUiState
    object Downloading : UpdateUiState
    object NeedsPermission : UpdateUiState
}

/**
 * App Update row (General settings): shows the installed version and a
 * "Check for Update" button. When a newer build exists, an "Update" button
 * downloads the APK; when the download finishes, the install prompt opens
 * automatically. Offline or failed checks never crash and never spam toasts
 * — the row just says the check failed.
 */
@Composable
private fun AppUpdateRow(lang: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var uiState by remember { mutableStateOf<UpdateUiState>(UpdateUiState.Idle) }
    var lastAvailable by remember { mutableStateOf<UpdateCheckResult.Available?>(null) }

    // Restore a download started earlier (e.g. from the launch dialog):
    // finished -> show the Update button again; failed -> forget it;
    // still running -> show Downloading. The install prompt itself is
    // opened by the app-level receiver in FarmApp.
    LaunchedEffect(Unit) {
        val pending = UpdateChecker.pendingDownload(context) ?: return@LaunchedEffect
        when (UpdateChecker.downloadStatus(context, pending.id)) {
            DownloadManager.STATUS_SUCCESSFUL -> {
                val restored = UpdateCheckResult.Available(
                    pending.versionCode, pending.tag, UpdateChecker.downloadUrlForTag(pending.tag)
                )
                lastAvailable = restored
                uiState = UpdateUiState.Available(restored)
            }
            DownloadManager.STATUS_FAILED -> UpdateChecker.clearPendingDownload(context)
            else -> uiState = UpdateUiState.Downloading
        }
    }

    val versionText = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"
    val subtitle = when (val st = uiState) {
        UpdateUiState.Idle -> versionText
        UpdateUiState.Checking -> tr(lang, "checkingUpdate")
        UpdateUiState.UpToDate -> tr(lang, "appUpToDate")
        UpdateUiState.Failed -> tr(lang, "updateCheckFailed")
        is UpdateUiState.Available -> "${tr(lang, "updateAvailable")} — ${st.result.tag}"
        UpdateUiState.Downloading -> tr(lang, "downloadingUpdate")
        UpdateUiState.NeedsPermission -> tr(lang, "allowInstallUnknown")
    }

    SettingsRow(
        icon = Icons.Filled.CloudDownload,
        title = tr(lang, "appUpdate"),
        subtitle = subtitle,
        trailing = {
            when (val st = uiState) {
                is UpdateUiState.Available -> {
                    OutlinedButton(onClick = {
                        // Install the file ONLY when it is the finished
                        // download of THIS version (same tag + successful
                        // status) — otherwise download the new version.
                        val pending = UpdateChecker.pendingDownload(context)
                        val ready = pending != null && pending.tag == st.result.tag &&
                            UpdateChecker.downloadedApkFile(context).exists() &&
                            UpdateChecker.downloadStatus(context, pending.id) == DownloadManager.STATUS_SUCCESSFUL
                        if (ready) {
                            if (UpdateChecker.installDownloadedApk(context)) {
                                UpdateChecker.clearPendingDownload(context)
                            } else {
                                uiState = UpdateUiState.NeedsPermission
                            }
                        } else {
                            UpdateChecker.startDownload(context, st.result.downloadUrl, st.result.tag, st.result.versionCode)
                            uiState = UpdateUiState.Downloading
                        }
                    }) {
                        Text(tr(lang, "updateNow"), fontSize = 12.sp)
                    }
                }
                UpdateUiState.Checking -> {
                    Text(tr(lang, "checkingUpdate"), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                UpdateUiState.Downloading -> {
                    // Download running — the install prompt opens by itself
                    // when it finishes. Tapping Install here only works
                    // once the file is fully downloaded (e.g. the user
                    // dismissed the prompt once).
                    OutlinedButton(onClick = {
                        val file = UpdateChecker.downloadedApkFile(context)
                        val pending = UpdateChecker.pendingDownload(context)
                        val finished = pending != null &&
                            UpdateChecker.downloadStatus(context, pending.id) == DownloadManager.STATUS_SUCCESSFUL
                        if (file.exists() && (pending == null || finished)) {
                            if (UpdateChecker.installDownloadedApk(context)) {
                                UpdateChecker.clearPendingDownload(context)
                                uiState = lastAvailable?.let { UpdateUiState.Available(it) } ?: UpdateUiState.Idle
                            } else {
                                uiState = UpdateUiState.NeedsPermission
                            }
                        }
                    }) {
                        Text(tr(lang, "updateNow"), fontSize = 12.sp)
                    }
                }
                else -> {
                    OutlinedButton(onClick = {
                        uiState = UpdateUiState.Checking
                        scope.launch {
                            when (val r = UpdateChecker.checkForUpdate()) {
                                UpdateCheckResult.NoUpdate -> uiState = UpdateUiState.UpToDate
                                UpdateCheckResult.CheckFailed -> uiState = UpdateUiState.Failed
                                is UpdateCheckResult.Available -> {
                                    // Drop a stale APK so Update can never
                                    // install an older downloaded file — but
                                    // keep it when it is already THIS
                                    // version's finished download (e.g. the
                                    // user just allowed install permission
                                    // and tapped Check again).
                                    val pending = UpdateChecker.pendingDownload(context)
                                    if (pending == null || pending.tag != r.tag) {
                                        try { UpdateChecker.downloadedApkFile(context).delete() } catch (_: Exception) { }
                                    }
                                    lastAvailable = r
                                    uiState = UpdateUiState.Available(r)
                                }
                            }
                        }
                    }) {
                        Text(tr(lang, "checkForUpdate"), fontSize = 12.sp)
                    }
                }
            }
        }
    )
}

/** One settings row: tinted icon circle, 16sp title, optional 12sp subtitle, chevron or trailing control. */
@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String = "",
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    iconTint: Color = RefHeaderGreen,
    onClick: (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = onClick != null) { onClick?.invoke() }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(36.dp).clip(CircleShape).background(RefProfitPillBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 16.sp, color = titleColor)
            if (subtitle.isNotEmpty()) Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (trailing != null) {
            trailing()
        } else if (onClick != null) {
            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = RefMuted, modifier = Modifier.size(20.dp))
        }
    }
}
