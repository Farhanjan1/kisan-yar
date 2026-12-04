package pk.farmapp.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Grass
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pk.farmapp.data.Crop
import pk.farmapp.data.DesiCalendar
import pk.farmapp.data.FarmViewModel
import pk.farmapp.data.Reminder
import pk.farmapp.data.newId
import pk.farmapp.data.pkr
import pk.farmapp.data.todayStr
import pk.farmapp.data.tr
import pk.farmapp.ui.theme.RefBlue
import pk.farmapp.ui.theme.RefDarkText
import pk.farmapp.ui.theme.RefHeaderGreen
import pk.farmapp.ui.theme.RefMuted
import pk.farmapp.ui.theme.RefOrange
import pk.farmapp.ui.theme.RefPaleBg

/** Pill tabs shared by Home + Fields, screenshots 01 + 04. */
enum class HomePill { SABZIYAN, UDHAR, TUBEWELL, CALENDAR }

@Composable
fun HomePillTabs(selected: HomePill, onSelect: (HomePill) -> Unit, lang: String) {
    PillTabs(
        tabs = listOf(
            tr(lang, "crops") to Icons.Filled.Grass,
            tr(lang, "udhar") to Icons.Filled.ReceiptLong,
            tr(lang, "tubewell") to Icons.Filled.WaterDrop,
            tr(lang, "calendar") to Icons.Filled.CalendarMonth
        ),
        selected = selected.ordinal,
        onSelect = { onSelect(HomePill.values()[it]) }
    )
}

/**
 * Dashboard, screenshot 04 (Muhammad Ali): rounded bright-green profile
 * card, 3 stat cards, pill tabs, Sabziyan recent activity with photo
 * thumbnails, profit + sold kg lines, "Showing N of M entries".
 */
@Composable
fun HomeScreen(
    vm: FarmViewModel,
    lang: String,
    pill: HomePill,
    onPill: (HomePill) -> Unit,
    onMore: (MorePage) -> Unit,
    onOpenCrop: (String) -> Unit,
    onOpenUdhar: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onGoFields: () -> Unit
) {
    val state by vm.state.collectAsState()
    val s = state.settings
    val margin = if (state.totalBikri > 0) (state.totalProfit * 100 / state.totalBikri).toInt() else 0
    Column(
        Modifier
            .fillMaxSize()
            .background(RefPaleBg)
    ) {
        LazyColumn(Modifier.fillMaxSize()) {
            item {
                DashboardHeaderCard(
                    farmerName = s.farmerName,
                    farmLine = "${s.farmName} • ${s.village}, Pakistan",
                    theme = s.theme,
                    photoUri = s.profilePhotoUri,
                    onSettings = onOpenSettings
                )
            }
            item {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RefStatCard(
                        tr(lang, "totalProfit"), state.totalProfit,
                        "+$margin% " + tr(lang, "thisMonth"),
                        Icons.Filled.TrendingUp, Color(0xFF0B7A2E), RefHeaderGreen, Modifier.weight(1f)
                    )
                    RefStatCard(
                        tr(lang, "totalExpense"), state.totalKharcha,
                        pkr(state.tractor.sumOf { it.amount } + state.workers.sumOf { it.wage }) + " " + tr(lang, "thisWeek"),
                        Icons.Filled.Download, RefOrange, RefOrange, Modifier.weight(1f)
                    )
                    RefStatCard(
                        tr(lang, "totalSales"), state.totalBikri,
                        "${state.sales.size + state.crops.size} " + tr(lang, "addEntry"),
                        Icons.Filled.ShoppingCart, RefBlue, RefBlue, Modifier.weight(1f)
                    )
                }
            }
            item { HomePillTabs(pill, onPill, lang) }
            when (pill) {
                HomePill.SABZIYAN -> {
                    item {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${tr(lang, "crops")} • ${tr(lang, "recentActivity")}",
                                fontWeight = FontWeight.Bold, fontSize = 19.sp, color = RefDarkText
                            )
                            Text(
                                "+ ${tr(lang, "addEntry")} +",
                                color = RefHeaderGreen, fontWeight = FontWeight.Bold, fontSize = 14.sp,
                                modifier = Modifier.clickable { onGoFields() }
                            )
                        }
                    }
                    if (state.crops.isEmpty()) {
                        item { EmptyText(lang) }
                    } else {
                        items(state.crops) { c ->
                            RecentCropCard(c, lang) { onOpenCrop(c.id) }
                        }
                        item {
                            Text(
                                "Showing ${state.crops.size} of ${state.crops.size} entries",
                                color = RefMuted, fontSize = 13.sp, textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                            )
                        }
                    }
                }
                HomePill.UDHAR -> {
                    item {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(tr(lang, "udhar"), fontWeight = FontWeight.Bold, fontSize = 19.sp, color = RefDarkText)
                            Text(pkr(state.udharDena - state.udharLena), fontWeight = FontWeight.Bold, fontSize = 15.sp, color = RefHeaderGreen)
                        }
                    }
                    if (state.udhar.isEmpty()) {
                        item { EmptyText(lang) }
                    } else {
                        items(state.udhar) { u ->
                            Card(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp).clickable { onOpenUdhar(u.id) },
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                            ) {
                                Column(Modifier.padding(14.dp)) {
                                    Text("📒 ${u.name}", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                                    RowLabelValue(u.phone, pkr(u.balance))
                                }
                            }
                        }
                    }
                }
                HomePill.TUBEWELL -> {
                    item {
                        Text(
                            tr(lang, "tubewell"), fontWeight = FontWeight.Bold, fontSize = 19.sp, color = RefDarkText,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                        )
                    }
                    if (state.tubewells.isEmpty()) {
                        item { EmptyText(lang) }
                    } else {
                        items(state.tubewells) { t ->
                            Card(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                            ) {
                                Column(Modifier.padding(14.dp)) {
                                    Text("💧 ${t.customer}", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                                    RowLabelValue(tr(lang, "totalBill"), pkr(t.bill))
                                    RowLabelValue("${t.startDate} ${t.startTime} → ${t.endTime}", "%.1f".format(t.hours) + " " + tr(lang, "hours"))
                                }
                            }
                        }
                    }
                }
                HomePill.CALENDAR -> {
                    item {
                        Text(
                            tr(lang, "calendar") + " • " + DesiCalendar.todayDesi(),
                            fontWeight = FontWeight.Bold, fontSize = 19.sp, color = RefDarkText,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                        )
                    }
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                        ) {
                            Column(Modifier.padding(14.dp)) {
                                DesiCalendar.monthNames.chunked(3).forEach { row ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        row.forEach { m ->
                                            Text(
                                                m, fontWeight = FontWeight.Bold, fontSize = 13.sp,
                                                modifier = Modifier.weight(1f).padding(vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (state.crops.isEmpty()) {
                        item { EmptyText(lang) }
                    } else {
                        items(state.crops) { c ->
                            val (m, d) = DesiCalendar.desiMonthDay(c.date)
                            Card(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp).clickable { onOpenCrop(c.id) },
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                            ) {
                                Text(
                                    "✅ ${c.name} — $d $m (${c.date})",
                                    fontWeight = FontWeight.SemiBold, fontSize = 15.sp,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    }
                }
            }
            item {
                Text(
                    "⚡ " + tr(lang, "quickActions"),
                    fontWeight = FontWeight.Bold, fontSize = 19.sp, color = RefDarkText,
                    modifier = Modifier.padding(start = 14.dp, top = 8.dp)
                )
            }
            item {
                val actions = listOf(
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
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.fillMaxWidth().height(420.dp).padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(actions) { (label, page) ->
                        OutlinedButton(onClick = { onMore(page) }, modifier = Modifier.fillMaxWidth()) {
                            Text(label, fontSize = 15.sp)
                        }
                    }
                }
            }
            item {
                VipCard {
                    Text("🌤️ " + tr(lang, "weatherToday"), fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Text(if (state.weather.isEmpty()) "—" else state.weather, fontSize = 15.sp)
                    Spacer(Modifier.height(6.dp))
                    Text("🛒 " + tr(lang, "mandiToday"), fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    if (state.mandi.isEmpty()) Text("—", color = Color.Gray)
                    state.mandi.take(5).forEach { m ->
                        RowLabelValue(m.crop, pkr(m.rate) + " / " + m.date)
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

/** Recent-activity crop row, screenshot 04: photo thumb, name, date, profit, sold kg, chevron. */
@Composable
fun RecentCropCard(crop: Crop, lang: String, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .clickable { onClick() },
        shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            CropPhotoThumb(crop, size = 96.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(crop.name, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = RefDarkText)
                Text("${crop.date} • ${tr(lang, "harvested")}", color = RefMuted, fontSize = 13.sp)
                Text(
                    "${tr(lang, "profit")}: ${pkr(crop.profit)} ↑",
                    color = RefHeaderGreen, fontWeight = FontWeight.Bold, fontSize = 15.sp
                )
                if (crop.soldKg > 0 && crop.ratePerKg > 0) {
                    Text(
                        "${tr(lang, "sold")} ${crop.soldKg.toInt()} kg @ ${pkr(crop.ratePerKg)}/kg",
                        color = RefMuted, fontSize = 13.sp
                    )
                }
            }
            Text("›", fontSize = 26.sp, color = RefMuted)
        }
    }
}

@Composable
fun CalendarScreen(vm: FarmViewModel, lang: String, onBack: () -> Unit) {
    val state by vm.state.collectAsState()
    Column(Modifier.fillMaxSize().padding(12.dp)) {
        VipHeader(tr(lang, "calendar"), tr(lang, "desiToday") + ": " + DesiCalendar.todayDesi(), state.settings.theme)
        Spacer(Modifier.height(10.dp))
        Text("📅 " + tr(lang, "calendar"), fontWeight = FontWeight.Bold, fontSize = 20.sp)
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.fillMaxWidth().height(260.dp).padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(DesiCalendar.monthNames) { m ->
                VipCard { Text(m, fontWeight = FontWeight.Bold) }
            }
        }
        Text("🌾 " + tr(lang, "planted"), fontWeight = FontWeight.Bold, fontSize = 19.sp)
        LazyColumn(Modifier.weight(1f)) {
            if (state.crops.isEmpty()) item { EmptyText(lang) }
            items(state.crops) { c ->
                val (m, d) = DesiCalendar.desiMonthDay(c.date)
                VipCard {
                    Text("✅ ${c.name} — $d $m (${c.date})", fontWeight = FontWeight.SemiBold)
                    Text(tr(lang, "tapToView"), color = Color.Gray, fontSize = 13.sp)
                }
            }
        }
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("← " + tr(lang, "cancel")) }
    }
}

@Composable
fun RemindersScreen(vm: FarmViewModel, lang: String, onBack: () -> Unit) {
    val state by vm.state.collectAsState()
    var showAdd by remember { mutableStateOf(false) }
    var editTarget by remember { mutableStateOf<Reminder?>(null) }
    var title by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(todayStr()) }
    var time by remember { mutableStateOf("08:00") }
    var deleteId by remember { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxSize().padding(12.dp)) {
        VipHeader(tr(lang, "reminders"), "", state.settings.theme)
        Spacer(Modifier.height(10.dp))
        GreenButton(tr(lang, "addReminder")) {
            title = ""; date = todayStr(); time = "08:00"; editTarget = null; showAdd = true
        }
        LazyColumn(Modifier.weight(1f)) {
            if (state.reminders.isEmpty()) item { EmptyText(lang) }
            items(state.reminders.sortedBy { it.date + it.time }) { r ->
                VipCard {
                    Text((if (r.done) "✅ " else "🔔 ") + r.title, fontWeight = FontWeight.Bold)
                    RowLabelValue(r.date, r.time)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { vm.toggleReminder(r.id) }) {
                            Text(if (r.done) tr(lang, "done") else "✔️")
                        }
                        OutlinedButton(onClick = {
                            editTarget = r; title = r.title; date = r.date; time = r.time; showAdd = true
                        }) { Text("✏️") }
                        OutlinedButton(onClick = { deleteId = r.id }) { Text("🗑️") }
                    }
                }
            }
        }
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("← " + tr(lang, "cancel")) }
    }
    if (showAdd) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text(tr(lang, "addReminder")) },
            text = {
                Column {
                    Field(tr(lang, "title"), title, { title = it })
                    Field(tr(lang, "date"), date, { date = it })
                    Field(tr(lang, "time"), time, { time = it })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) {
                        val r = editTarget?.copy(title = title, date = date, time = time)
                            ?: Reminder(id = newId(), title = title, date = date, time = time)
                        vm.upsertReminder(r)
                    }
                    showAdd = false
                }) { Text(tr(lang, "save")) }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text(tr(lang, "cancel")) } }
        )
    }
    deleteId?.let { id ->
        ConfirmDeleteDialog(lang, onConfirm = { vm.deleteReminder(id); deleteId = null }, onDismiss = { deleteId = null })
    }
}

@Composable
fun ReportsScreen(vm: FarmViewModel, lang: String, onBack: () -> Unit, shareText: (String) -> Unit) {
    val state by vm.state.collectAsState()
    Column(Modifier.fillMaxSize().padding(12.dp)) {
        VipHeader(tr(lang, "reports"), "", state.settings.theme)
        Spacer(Modifier.height(10.dp))
        VipCard {
            RowLabelValue(tr(lang, "totalProfit"), pkr(state.totalProfit))
            RowLabelValue(tr(lang, "totalExpense"), pkr(state.totalKharcha))
            RowLabelValue(tr(lang, "totalSales"), pkr(state.totalBikri))
            RowLabelValue(tr(lang, "udhar"), pkr(state.udharDena - state.udharLena))
        }
        GoldButton(tr(lang, "exportCsv")) { shareText(vm.exportCsv()) }
        Spacer(Modifier.height(8.dp))
        Text("🌾 " + tr(lang, "crops"), fontWeight = FontWeight.Bold, fontSize = 19.sp)
        LazyColumn(Modifier.weight(1f)) {
            items(state.crops) { c ->
                VipCard {
                    RowLabelValue(c.name, pkr(c.profit))
                    RowLabelValue(tr(lang, "kharcha"), pkr(c.kharcha))
                    RowLabelValue(tr(lang, "bikri"), pkr(c.bikri))
                }
            }
        }
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("← " + tr(lang, "cancel")) }
    }
}
