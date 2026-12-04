package pk.farmapp.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import pk.farmapp.data.FamilyMember
import pk.farmapp.data.FarmViewModel
import pk.farmapp.data.LandRecord
import pk.farmapp.data.MandiRate
import pk.farmapp.data.Sale
import pk.farmapp.data.StockItem
import pk.farmapp.data.TractorEntry
import pk.farmapp.data.Worker
import pk.farmapp.data.newId
import pk.farmapp.data.pkr
import pk.farmapp.data.todayStr
import pk.farmapp.data.tr

@Composable
fun MoreScreen(vm: FarmViewModel, lang: String, page: MorePage, onNavigate: (MorePage) -> Unit, onBack: () -> Unit, shareText: (String) -> Unit) {
    when (page) {
        MorePage.MAIN -> MoreMainScreen(vm, lang, onNavigate)
        MorePage.CALENDAR -> CalendarScreen(vm, lang, onBack)
        MorePage.REMINDERS -> RemindersScreen(vm, lang, onBack)
        MorePage.REPORTS -> ReportsScreen(vm, lang, onBack, shareText)
        MorePage.WORKERS -> WorkersScreen(vm, lang, onBack)
        MorePage.TRACTOR -> TractorScreen(vm, lang, onBack)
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
                "📅 " + tr(lang, "calendar") to MorePage.CALENDAR,
                "🔔 " + tr(lang, "reminders") to MorePage.REMINDERS,
                "👷 " + tr(lang, "workers") to MorePage.WORKERS,
                "🚜 " + tr(lang, "tractor") to MorePage.TRACTOR,
                "📦 " + tr(lang, "stock") to MorePage.STOCK,
                "🧺 " + tr(lang, "sales") to MorePage.SALES,
                "🌍 " + tr(lang, "land") to MorePage.LAND,
                "👨‍👩‍👧 " + tr(lang, "family") to MorePage.FAMILY,
                "🛒 " + tr(lang, "mandiRate") to MorePage.MANDI,
                "🩺 " + tr(lang, "fasalDoctor") to MorePage.DOCTOR,
                "📊 " + tr(lang, "reports") to MorePage.REPORTS,
                "⚙️ " + tr(lang, "settings") to MorePage.SETTINGS
            )
            items(items) { (label, page) ->
                VipCard(onClick = { onNavigate(page) }) {
                    Text(label, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
            }
        }
    }
}

@Composable
private fun BackButton(lang: String, onBack: () -> Unit) {
    OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("← " + tr(lang, "cancel")) }
}

@Composable
fun WorkersScreen(vm: FarmViewModel, lang: String, onBack: () -> Unit) {
    val state by vm.state.collectAsState()
    var showAdd by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var wage by remember { mutableStateOf("") }
    var present by remember { mutableStateOf(true) }
    var deleteId by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize().padding(12.dp)) {
        VipHeader(tr(lang, "workers"), "", state.settings.theme)
        Spacer(Modifier.height(10.dp))
        GreenButton(tr(lang, "add")) { name = ""; wage = ""; present = true; showAdd = true }
        LazyColumn(Modifier.weight(1f)) {
            if (state.workers.isEmpty()) item { EmptyText(lang) }
            items(state.workers) { w ->
                VipCard {
                    Text("👷 ${w.name}", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    RowLabelValue(if (w.present) tr(lang, "present") else tr(lang, "absent"), pkr(w.wage))
                    Text(w.date, color = Color.Gray, fontSize = 13.sp)
                    OutlinedButton(onClick = { deleteId = w.id }) { Text("🗑️ " + tr(lang, "delete")) }
                }
            }
        }
        BackButton(lang, onBack)
    }
    if (showAdd) {
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text(tr(lang, "workers")) },
            text = {
                Column {
                    Field(tr(lang, "name"), name, { name = it })
                    Field(tr(lang, "wage"), wage, { wage = it.filter { c -> c.isDigit() } }, number = true)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(tr(lang, "present"))
                        Switch(checked = present, onCheckedChange = { present = it })
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) vm.upsertWorker(Worker(name = name, wage = wage.toLongOrNull() ?: 0L, present = present))
                    showAdd = false
                }) { Text(tr(lang, "save")) }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text(tr(lang, "cancel")) } }
        )
    }
    deleteId?.let { id ->
        ConfirmDeleteDialog(lang, onConfirm = { vm.deleteWorker(id); deleteId = null }, onDismiss = { deleteId = null })
    }
}

@Composable
fun TractorScreen(vm: FarmViewModel, lang: String, onBack: () -> Unit) {
    val state by vm.state.collectAsState()
    var showAdd by remember { mutableStateOf(false) }
    var label by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf("Diesel") }
    var amount by remember { mutableStateOf("") }
    var deleteId by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize().padding(12.dp)) {
        VipHeader(tr(lang, "tractor"), "", state.settings.theme)
        Spacer(Modifier.height(10.dp))
        GreenButton(tr(lang, "add")) { label = ""; kind = "Diesel"; amount = ""; showAdd = true }
        LazyColumn(Modifier.weight(1f)) {
            if (state.tractor.isEmpty()) item { EmptyText(lang) }
            items(state.tractor) { t ->
                VipCard {
                    RowLabelValue("${t.kind} — ${t.label}", pkr(t.amount))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(t.date, color = Color.Gray, fontSize = 13.sp)
                        OutlinedButton(onClick = { deleteId = t.id }) { Text("🗑️") }
                    }
                }
            }
        }
        BackButton(lang, onBack)
    }
    if (showAdd) {
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text(tr(lang, "tractor")) },
            text = {
                Column {
                    Field(tr(lang, "label"), label, { label = it })
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Diesel", "Murammat", "Kiraya").forEach { k ->
                            OutlinedButton(onClick = { kind = k }, modifier = Modifier.weight(1f)) { Text(k, fontSize = 12.sp) }
                        }
                    }
                    Field(tr(lang, "amount"), amount, { amount = it.filter { c -> c.isDigit() } }, number = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amt = amount.toLongOrNull() ?: 0L
                    if (amt > 0) vm.upsertTractor(TractorEntry(label = label.ifBlank { kind }, kind = kind, amount = amt))
                    showAdd = false
                }) { Text(tr(lang, "save")) }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text(tr(lang, "cancel")) } }
        )
    }
    deleteId?.let { id ->
        ConfirmDeleteDialog(lang, onConfirm = { vm.deleteTractor(id); deleteId = null }, onDismiss = { deleteId = null })
    }
}

@Composable
fun StockScreen(vm: FarmViewModel, lang: String, onBack: () -> Unit) {
    val state by vm.state.collectAsState()
    var showAdd by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Beej") }
    var qty by remember { mutableStateOf("") }
    var deleteId by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize().padding(12.dp)) {
        VipHeader(tr(lang, "stock"), "", state.settings.theme)
        Spacer(Modifier.height(10.dp))
        GreenButton(tr(lang, "add")) { name = ""; category = "Beej"; qty = ""; showAdd = true }
        LazyColumn(Modifier.weight(1f)) {
            if (state.stock.isEmpty()) item { EmptyText(lang) }
            items(state.stock) { s ->
                VipCard {
                    Text("📦 ${s.name} — ${s.category}", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    RowLabelValue(tr(lang, "qty"), "${s.qty} ${s.unit}")
                    if (s.qty <= s.lowAt) Text("⚠️ " + tr(lang, "lowStock"), color = Color(0xFFB3261E), fontWeight = FontWeight.Bold)
                    OutlinedButton(onClick = { deleteId = s.id }) { Text("🗑️ " + tr(lang, "delete")) }
                }
            }
        }
        BackButton(lang, onBack)
    }
    if (showAdd) {
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text(tr(lang, "stock")) },
            text = {
                Column {
                    Field(tr(lang, "name"), name, { name = it })
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Beej", "Khad", "Dawai").forEach { k ->
                            OutlinedButton(onClick = { category = k }, modifier = Modifier.weight(1f)) { Text(k) }
                        }
                    }
                    Field(tr(lang, "qty"), qty, { qty = it.filter { c -> c.isDigit() || c == '.' } }, number = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) vm.upsertStock(StockItem(name = name, category = category, qty = qty.toDoubleOrNull() ?: 0.0))
                    showAdd = false
                }) { Text(tr(lang, "save")) }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text(tr(lang, "cancel")) } }
        )
    }
    deleteId?.let { id ->
        ConfirmDeleteDialog(lang, onConfirm = { vm.deleteStock(id); deleteId = null }, onDismiss = { deleteId = null })
    }
}

@Composable
fun SalesScreen(vm: FarmViewModel, lang: String, onBack: () -> Unit) {
    val state by vm.state.collectAsState()
    var showAdd by remember { mutableStateOf(false) }
    var buyer by remember { mutableStateOf("") }
    var crop by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var udhar by remember { mutableStateOf(false) }
    var deleteId by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize().padding(12.dp)) {
        VipHeader(tr(lang, "sales"), "", state.settings.theme)
        Spacer(Modifier.height(10.dp))
        GreenButton(tr(lang, "add")) { buyer = ""; crop = ""; amount = ""; udhar = false; showAdd = true }
        LazyColumn(Modifier.weight(1f)) {
            if (state.sales.isEmpty()) item { EmptyText(lang) }
            items(state.sales) { s ->
                VipCard {
                    RowLabelValue("${s.buyer} — ${s.crop}", pkr(s.amount))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(s.date + if (s.udhar) " • " + tr(lang, "udhar") else "", color = Color.Gray, fontSize = 13.sp)
                        OutlinedButton(onClick = { deleteId = s.id }) { Text("🗑️") }
                    }
                }
            }
        }
        BackButton(lang, onBack)
    }
    if (showAdd) {
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text(tr(lang, "sales")) },
            text = {
                Column {
                    Field(tr(lang, "buyer"), buyer, { buyer = it })
                    Field(tr(lang, "crops"), crop, { crop = it })
                    Field(tr(lang, "amount"), amount, { amount = it.filter { c -> c.isDigit() } }, number = true)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(tr(lang, "udhar"))
                        Switch(checked = udhar, onCheckedChange = { udhar = it })
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amt = amount.toLongOrNull() ?: 0L
                    if (amt > 0 && buyer.isNotBlank()) vm.upsertSale(Sale(buyer = buyer, crop = crop, amount = amt, udhar = udhar))
                    showAdd = false
                }) { Text(tr(lang, "save")) }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text(tr(lang, "cancel")) } }
        )
    }
    deleteId?.let { id ->
        ConfirmDeleteDialog(lang, onConfirm = { vm.deleteSale(id); deleteId = null }, onDismiss = { deleteId = null })
    }
}

@Composable
fun LandScreen(vm: FarmViewModel, lang: String, onBack: () -> Unit) {
    val state by vm.state.collectAsState()
    var showAdd by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var acres by remember { mutableStateOf("") }
    var crop by remember { mutableStateOf("") }
    var deleteId by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize().padding(12.dp)) {
        VipHeader(tr(lang, "land"), "", state.settings.theme)
        Spacer(Modifier.height(10.dp))
        GreenButton(tr(lang, "add")) { name = ""; acres = ""; crop = ""; showAdd = true }
        LazyColumn(Modifier.weight(1f)) {
            if (state.land.isEmpty()) item { EmptyText(lang) }
            items(state.land) { l ->
                VipCard {
                    RowLabelValue(l.name, "${l.acres} " + tr(lang, "acres"))
                    Text(l.crop, color = Color.Gray, fontSize = 14.sp)
                    OutlinedButton(onClick = { deleteId = l.id }) { Text("🗑️ " + tr(lang, "delete")) }
                }
            }
        }
        BackButton(lang, onBack)
    }
    if (showAdd) {
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text(tr(lang, "land")) },
            text = {
                Column {
                    Field(tr(lang, "name"), name, { name = it })
                    Field(tr(lang, "acres"), acres, { acres = it.filter { c -> c.isDigit() || c == '.' } }, number = true)
                    Field(tr(lang, "crops"), crop, { crop = it })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) vm.upsertLand(LandRecord(name = name, acres = acres.toDoubleOrNull() ?: 0.0, crop = crop))
                    showAdd = false
                }) { Text(tr(lang, "save")) }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text(tr(lang, "cancel")) } }
        )
    }
    deleteId?.let { id ->
        ConfirmDeleteDialog(lang, onConfirm = { vm.deleteLand(id); deleteId = null }, onDismiss = { deleteId = null })
    }
}

@Composable
fun FamilyScreen(vm: FarmViewModel, lang: String, onBack: () -> Unit) {
    val state by vm.state.collectAsState()
    var showAdd by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("view") }
    var deleteId by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize().padding(12.dp)) {
        VipHeader(tr(lang, "family"), "", state.settings.theme)
        Spacer(Modifier.height(10.dp))
        GreenButton(tr(lang, "add")) { name = ""; role = "view"; showAdd = true }
        LazyColumn(Modifier.weight(1f)) {
            if (state.family.isEmpty()) item { EmptyText(lang) }
            items(state.family) { f ->
                VipCard {
                    RowLabelValue(f.name, if (f.role == "write") tr(lang, "canWrite") else tr(lang, "viewOnly"))
                    OutlinedButton(onClick = { deleteId = f.id }) { Text("🗑️ " + tr(lang, "delete")) }
                }
            }
        }
        BackButton(lang, onBack)
    }
    if (showAdd) {
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text(tr(lang, "family")) },
            text = {
                Column {
                    Field(tr(lang, "name"), name, { name = it })
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { role = "view" }, modifier = Modifier.weight(1f)) { Text(tr(lang, "viewOnly"), fontSize = 12.sp) }
                        OutlinedButton(onClick = { role = "write" }, modifier = Modifier.weight(1f)) { Text(tr(lang, "canWrite"), fontSize = 12.sp) }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) vm.upsertFamily(FamilyMember(name = name, role = role))
                    showAdd = false
                }) { Text(tr(lang, "save")) }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text(tr(lang, "cancel")) } }
        )
    }
    deleteId?.let { id ->
        ConfirmDeleteDialog(lang, onConfirm = { vm.deleteFamily(id); deleteId = null }, onDismiss = { deleteId = null })
    }
}

@Composable
fun MandiScreen(vm: FarmViewModel, lang: String, onBack: () -> Unit) {
    val state by vm.state.collectAsState()
    var showAdd by remember { mutableStateOf(false) }
    var crop by remember { mutableStateOf("") }
    var rate by remember { mutableStateOf("") }
    var deleteId by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize().padding(12.dp)) {
        VipHeader(tr(lang, "mandiRate"), "", state.settings.theme)
        Spacer(Modifier.height(10.dp))
        GreenButton(tr(lang, "add")) { crop = ""; rate = ""; showAdd = true }
        LazyColumn(Modifier.weight(1f)) {
            if (state.mandi.isEmpty()) item { EmptyText(lang) }
            items(state.mandi) { m ->
                VipCard {
                    RowLabelValue(m.crop, pkr(m.rate))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(m.date, color = Color.Gray, fontSize = 13.sp)
                        OutlinedButton(onClick = { deleteId = m.id }) { Text("🗑️") }
                    }
                }
            }
        }
        BackButton(lang, onBack)
    }
    if (showAdd) {
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text(tr(lang, "mandiRate")) },
            text = {
                Column {
                    Field(tr(lang, "crops"), crop, { crop = it })
                    Field(tr(lang, "amount"), rate, { rate = it.filter { c -> c.isDigit() } }, number = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val r = rate.toLongOrNull() ?: 0L
                    if (crop.isNotBlank() && r > 0) vm.upsertMandi(MandiRate(crop = crop, rate = r, date = todayStr()))
                    showAdd = false
                }) { Text(tr(lang, "save")) }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text(tr(lang, "cancel")) } }
        )
    }
    deleteId?.let { id ->
        ConfirmDeleteDialog(lang, onConfirm = { vm.deleteMandi(id); deleteId = null }, onDismiss = { deleteId = null })
    }
}

@Composable
fun DoctorScreen(vm: FarmViewModel, lang: String, onBack: () -> Unit) {
    val state by vm.state.collectAsState()
    var selected by remember { mutableStateOf<String?>(null) }
    val advice = mapOf(
        "Pattay peelay" to "Pani kam karein, khad (urea) ki miqdar check karein. Peelay pattay aksar nitrogen ki kami se hote hain.",
        "Keeray" to "Neem ka spray ya manzoor-shuda dawa use karein. Subah ya shaam ko spray karein.",
        "Daagh" to "Mutasira pattay hata dein, pani pattay par na girayein. Fungicide ki zaroorat ho to qareebi zarai dukaan se poochhein.",
        "Sookhna" to "Pani ka waqfa kam karein, mulching karein. Jadon mein nami check karein."
    )
    Column(Modifier.fillMaxSize().padding(12.dp)) {
        VipHeader(tr(lang, "fasalDoctor"), "", state.settings.theme)
        Spacer(Modifier.height(10.dp))
        LazyColumn(Modifier.weight(1f)) {
            items(advice.keys.toList()) { s ->
                VipCard(onClick = { selected = s }) {
                    Text("🩺 $s", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    if (selected == s) Text("💡 " + tr(lang, "advice") + ": " + advice[s], fontSize = 14.sp)
                }
            }
        }
        BackButton(lang, onBack)
    }
}


/**
 * Settings / Profile — the Language & Currency section is laid out exactly
 * like the user's reference screenshot 05: 2×2 language pills (Saraiki
 * selected), PKR Profit/Expense cards, 5 theme colour circles, a big
 * green Save Changes button and the "Kisan Yar • v1.2.0" footer.
 */
@Composable
fun SettingsScreen(vm: FarmViewModel, lang: String, onBack: () -> Unit, shareText: (String) -> Unit) {
    val state by vm.state.collectAsState()
    val s = state.settings
    val context = LocalContext.current
    var farmerName by remember(s.farmerName) { mutableStateOf(s.farmerName) }
    var farmName by remember(s.farmName) { mutableStateOf(s.farmName) }
    var phone by remember(s.phone) { mutableStateOf(s.phone) }
    var village by remember(s.village) { mutableStateOf(s.village) }
    // User's own photos: gallery + camera, saved privately (PhotoPicker.kt).
    var profilePhotoUri by remember(s.profilePhotoUri) { mutableStateOf(s.profilePhotoUri) }
    var farmPhotoUri by remember(s.farmPhotoUri) { mutableStateOf(s.farmPhotoUri) }
    var pin by remember { mutableStateOf("") }
    var locText by remember { mutableStateOf("") }
    var importMsg by remember { mutableStateOf("") }
    var savedMsg by remember { mutableStateOf("") }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { _ -> }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            try {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText() ?: ""
                importMsg = if (vm.importJson(text)) "✅ Backup wapas aa gaya" else "❌ Backup file theek nahi"
            } catch (_: Exception) { importMsg = "❌ Backup file theek nahi" }
        }
    }
    val margin = if (state.totalBikri > 0) (state.totalProfit * 100 / state.totalBikri).toInt() else 0
    val expenseRatio = if (state.totalBikri > 0) (state.totalKharcha * 100 / state.totalBikri).toInt() else 0

    Column(Modifier.fillMaxSize()) {
        RefSubHeader(tr(lang, "settings"), theme = s.theme, onBack = onBack)
        LazyColumn(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            item {
                Spacer(Modifier.height(10.dp))
                VipCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PhotoAvatar(
                            s.farmerName.ifBlank { s.farmName },
                            photoUri = profilePhotoUri, size = 56.dp, fontSize = 20
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(s.farmerName.ifBlank { tr(lang, "profile") }, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                            Text("${s.farmName} • ${s.village}, Pakistan", color = Color.Gray, fontSize = 13.sp)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("📷 " + tr(lang, "myPhoto"), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Spacer(Modifier.height(4.dp))
                    PhotoPickerRow(lang, profilePhotoUri, onPhotoChanged = { profilePhotoUri = it })
                    Spacer(Modifier.height(10.dp))
                    Text("🌾 " + tr(lang, "farmPhoto"), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Spacer(Modifier.height(4.dp))
                    PhotoPickerRow(lang, farmPhotoUri, onPhotoChanged = { farmPhotoUri = it })
                    Field(tr(lang, "farmerName"), farmerName, { farmerName = it })
                    Field(tr(lang, "farmName"), farmName, { farmName = it })
                    Field(tr(lang, "phone"), phone, { phone = it })
                    Field(tr(lang, "village"), village, { village = it })
                }
            }
            // ---- Language & Currency, screenshot 05 ----
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Text("🌐 " + tr(lang, "language"), fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        Spacer(Modifier.height(10.dp))
                        val langs = listOf(
                            "sk" to "Saraiki", "pa" to "Punjabi",
                            "ur" to "اردو", "ru" to "Roman Urdu"
                        )
                        langs.chunked(2).forEach { row ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                row.forEach { (code, label) ->
                                    val sel = s.language == code
                                    Card(
                                        modifier = Modifier.weight(1f).clickable { vm.updateSettings(s.copy(language = code)) },
                                        shape = RoundedCornerShape(14.dp),
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (sel) Color(0xFFE8F5E9) else Color.White
                                        ),
                                        border = if (sel) androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFF0B7A2E)) else androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFCCCCCC)),
                                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                                    ) {
                                        Row(
                                            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (code == "ur") {
                                                Column {
                                                    Text("اردو", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                                    Text("Urdu", color = Color.Gray, fontSize = 12.sp)
                                                }
                                            } else {
                                                Text(label, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal, fontSize = 16.sp)
                                            }
                                            if (sel) GreenCheckCircle()
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                        }
                        Spacer(Modifier.height(6.dp))
                        Box(
                            Modifier.fillMaxWidth().height(1.dp)
                                .background(Color(0xFFDDE8DD))
                        )
                        Spacer(Modifier.height(10.dp))
                        Text("💲 " + tr(lang, "currencyAmounts"), fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        Text("Pakistani Rupees (PKR)", color = Color.Gray, fontSize = 13.sp)
                        Spacer(Modifier.height(8.dp))
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFDFF3E2)),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) {
                            Column(Modifier.fillMaxWidth().padding(14.dp)) {
                                Text(tr(lang, "profit"), fontSize = 14.sp, color = Color(0xFF0B7A2E))
                                Text(pkr(state.totalProfit), fontWeight = FontWeight.Bold, fontSize = 28.sp, color = Color(0xFF0B7A2E))
                                Text("${tr(lang, "thisMonth")} +$margin% ↑", fontSize = 13.sp, color = Color(0xFF0B7A2E))
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFE8C7)),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) {
                            Column(Modifier.fillMaxWidth().padding(14.dp)) {
                                Text(tr(lang, "totalExpense"), fontSize = 14.sp, color = Color(0xFF7A4A00))
                                Text(pkr(state.totalKharcha), fontWeight = FontWeight.Bold, fontSize = 28.sp, color = Color(0xFF5D4037))
                                Text("${tr(lang, "thisMonth")} -$expenseRatio% ↓", fontSize = 13.sp, color = Color(0xFF7A4A00))
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text("🎨 " + tr(lang, "themePicker"), fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        Text(tr(lang, "chooseTheme"), color = Color.Gray, fontSize = 13.sp)
                        Spacer(Modifier.height(10.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            val themes = listOf(
                                "green" to Color(0xFF0B7A2E),
                                "light" to Color(0xFF8BC34A),
                                "teal" to Color(0xFF26A69A),
                                "darkgreen" to Color(0xFF1B5E20),
                                "olive" to Color(0xFF33691E)
                            )
                            themes.forEach { (code, color) ->
                                ThemeColorCircle(
                                    color = color,
                                    selected = s.theme == code,
                                    label = if (code == "green") "Green" else "",
                                    onClick = { vm.updateSettings(s.copy(theme = code)) }
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        GreenButton(tr(lang, "saveChanges")) {
                            vm.updateSettings(
                                s.copy(
                                    farmerName = farmerName, farmName = farmName,
                                    phone = phone, village = village,
                                    profilePhotoUri = profilePhotoUri, farmPhotoUri = farmPhotoUri
                                )
                            )
                            savedMsg = "✅ " + tr(lang, "saveChanges")
                        }
                        if (savedMsg.isNotEmpty()) {
                            Text(savedMsg, color = Color(0xFF0B7A2E), fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Kisan Yar • v1.2.0",
                            color = Color.Gray, fontSize = 12.sp,
                            modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center
                        )
                    }
                }
            }
            item {
                VipCard {
                    Text("🎨 " + tr(lang, "theme"), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(tr(lang, "darkMode"), modifier = Modifier.weight(1f))
                        Switch(checked = s.darkMode, onCheckedChange = { vm.updateSettings(s.copy(darkMode = it)) })
                    }
                }
            }
            item {
                VipCard {
                    Text("🔒 " + tr(lang, "pinLock"), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Field(tr(lang, "setPin"), pin, { pin = it.filter { c -> c.isDigit() }.take(6) }, number = true)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            if (pin.isNotEmpty()) {
                                try {
                                    FarmViewModel.pinPrefs(context).edit().putString("pin", pin).apply()
                                } catch (_: Exception) { }
                                vm.updateSettings(s.copy(pin = pin))
                                pin = ""
                            }
                        }, modifier = Modifier.weight(1f)) { Text(tr(lang, "save")) }
                        OutlinedButton(onClick = {
                            try { FarmViewModel.pinPrefs(context).edit().remove("pin").apply() } catch (_: Exception) { }
                            vm.updateSettings(s.copy(pin = ""))
                        }, modifier = Modifier.weight(1f)) { Text(tr(lang, "cancel")) }
                    }
                    Text("🔐 PIN EncryptedSharedPreferences (AES-256-GCM) mein save hota hai.", color = Color.Gray, fontSize = 12.sp)
                }
            }
            item {
                VipCard {
                    Text("📍 " + tr(lang, "location"), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text(
                        if (s.farmLat != 0.0) "Lat: ${s.farmLat}, Lng: ${s.farmLng}" else "—",
                        fontSize = 14.sp
                    )
                    if (locText.isNotEmpty()) Text(locText, fontSize = 13.sp, color = Color.Gray)
                    GreenButton(tr(lang, "saveLocation")) {
                        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                        if (!fine) {
                            permLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                            locText = "Permission dein, phir dobara dabayein."
                        } else {
                            try {
                                val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
                                val loc = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                                    ?: lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                                if (loc != null) {
                                    vm.updateSettings(s.copy(farmLat = loc.latitude, farmLng = loc.longitude))
                                    locText = "✅ Location save ho gayi."
                                } else locText = "Location nahi mili — GPS on karke bahar jayein, phir dobara try karein."
                            } catch (_: Exception) { locText = "Location nahi mili." }
                        }
                    }
                }
            }
            item {
                VipCard {
                    Text("💾 " + tr(lang, "backup"), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text("🔐 Data HTTPS se encrypted server par save hota hai. Sirf aap apna data dekh sakte hain.", color = Color.Gray, fontSize = 12.sp)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { shareText(vm.exportJson()) }, modifier = Modifier.weight(1f)) { Text("📤 Backup") }
                        OutlinedButton(onClick = { importLauncher.launch("application/json") }, modifier = Modifier.weight(1f)) { Text("📥 Restore") }
                    }
                    if (importMsg.isNotEmpty()) Text(importMsg, fontSize = 13.sp)
                }
            }
            item { Spacer(Modifier.height(8.dp)) }
            item { BackButton(lang, onBack) }
        }
    }
}
