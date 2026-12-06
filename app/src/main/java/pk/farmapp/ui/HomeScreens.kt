package pk.farmapp.ui

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Grass
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import pk.farmapp.data.AppState
import pk.farmapp.data.Crop
import pk.farmapp.data.DailyForecast
import pk.farmapp.data.DesiCalendar
import pk.farmapp.data.FarmViewModel
import pk.farmapp.data.Reminder
import pk.farmapp.data.ReminderScheduler
import pk.farmapp.data.newId
import pk.farmapp.data.pkr
import pk.farmapp.data.todayStr
import pk.farmapp.data.tr
import pk.farmapp.data.waDate
import pk.farmapp.ui.theme.RefBlue
import pk.farmapp.ui.theme.RefError
import pk.farmapp.ui.theme.RefHeaderGreen
import pk.farmapp.ui.theme.RefMuted
import pk.farmapp.ui.theme.RefOrange
import pk.farmapp.ui.theme.RefProfitPillBg
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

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

/** WMO weather code -> icon (M24 / minor 17: sunny, cloudy, rain, snow, fog, thunder — not cloud for everything). */
fun wmoIcon(code: Int): ImageVector = when (code) {
    0 -> Icons.Filled.WbSunny
    1, 2, 3 -> Icons.Filled.Cloud
    45, 48 -> Icons.Filled.Cloud
    51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 -> Icons.Filled.WaterDrop
    71, 73, 75, 77, 85, 86 -> Icons.Filled.AcUnit
    95, 96, 99 -> Icons.Filled.Thunderstorm
    else -> Icons.Filled.Cloud
}

fun wmoTint(code: Int): Color = when (code) {
    0 -> RefOrange
    71, 73, 75, 77, 85, 86, 95, 96, 99 -> RefBlue
    else -> RefBlue
}

/** "yyyy-MM-dd" date falls in the given year/month (month 1..12). */
private fun inMonth(dateStr: String, year: Int, month: Int): Boolean {
    return try {
        val p = dateStr.split("-")
        p.size >= 2 && p[0].toInt() == year && p[1].toInt() == month
    } catch (_: Exception) { false }
}

/**
 * Monthly totals for one month, using the same maths as AppState
 * (crop entries by date + tractor + workers for kharcha, BIKRI entries
 * + sales for bikri). Used by the chart (M4) and the report (M3).
 * Returns Triple(kharcha, bikri, profit).
 */
private fun monthTotals(state: AppState, year: Int, month: Int): Triple<Long, Long, Long> {
    var kharcha = 0L
    var bikri = 0L
    // #6: only the ACTIVE farm's crops count here — tractor/workers/sales
    // stay global by MVP scope (they have no farmId). This split is
    // deliberate, not an oversight: see the Stage 3 report.
    val activeFarmId = state.settings.activeFarmId
    state.crops.forEach { c ->
        if (c.farmId != activeFarmId) return@forEach
        c.entries.forEach { e ->
            if (inMonth(e.date, year, month)) {
                if (e.kind == "BIKRI") bikri += e.amount else kharcha += e.amount
            }
        }
    }
    state.tractor.forEach { if (inMonth(it.date, year, month)) kharcha += it.amount }
    state.workers.forEach { if (inMonth(it.date, year, month)) kharcha += it.wage }
    state.sales.forEach { if (inMonth(it.date, year, month)) bikri += it.amount }
    return Triple(kharcha, bikri, bikri - kharcha)
}

/** M24: 7-day forecast strip under the weather card (state.daily, added by another agent). */
@Composable
fun ForecastStrip(daily: List<DailyForecast>) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            daily.take(7).forEach { d ->
                val dayLabel = try {
                    val f = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                    val parsed = f.parse(d.date)
                    if (parsed != null) SimpleDateFormat("EEE", Locale.US).format(parsed) else d.date
                } catch (_: Exception) { d.date }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(dayLabel, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    Icon(
                        wmoIcon(d.code), contentDescription = null,
                        tint = wmoTint(d.code), modifier = Modifier.size(20.dp)
                    )
                    Text(
                        "${d.max.toInt()}°/${d.min.toInt()}°",
                        fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        "${d.precipProb}%",
                        fontSize = 12.sp, color = RefMuted
                    )
                }
            }
        }
    }
}

/**
 * Dashboard, screenshot 04 (Muhammad Ali): rounded bright-green profile
 * card, 3 stat cards, pill tabs, Sabziyan recent activity with photo
 * thumbnails, profit + sold kg lines, "N / M entries".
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
    // #6: the pill lists below show ONLY the active farm's rows
    // (migration guarantees every record has a farmId).
    val activeFarmId = s.activeFarmId
    val farmCrops = state.crops.filter { it.farmId == activeFarmId }
    val farmUdhar = state.udhar.filter { it.farmId == activeFarmId }
    val farmTubewells = state.tubewells.filter { it.farmId == activeFarmId }
    // Card size + cards per row (Settings): the Home pill lists render in
    // a grid of s.cardsPerRow cards; the cards read their sizes from cs.
    val cs = LocalCardSizes.current
    // TEACHER NOTE: the header totals below (totalBikri/totalProfit) are
    // GLOBAL by MVP scope — the pill lists under them are farm-filtered
    // (#6). Same deliberate split as monthTotals, not an oversight.
    val margin = if (state.totalBikri > 0) (state.totalProfit * 100 / state.totalBikri).toInt() else 0
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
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
            // #6: farm switcher — only when there is more than one farm.
            if (s.farms.size > 1) {
                item { FarmSwitcherRow(vm, lang) }
            }
            item {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RefStatCard(
                        tr(lang, "totalProfit"), state.totalProfit,
                        "+$margin% " + tr(lang, "kulTotal"),
                        Icons.Filled.TrendingUp, RefHeaderGreen, RefHeaderGreen, Modifier.weight(1f)
                    )
                    RefStatCard(
                        tr(lang, "totalExpense"), state.totalKharcha,
                        tr(lang, "kulTotal"),
                        Icons.Filled.Download, RefOrange, RefOrange, Modifier.weight(1f)
                    )
                    RefStatCard(
                        tr(lang, "totalSales"), state.totalBikri,
                        tr(lang, "kulTotal"),
                        Icons.Filled.ShoppingCart, RefBlue, RefBlue, Modifier.weight(1f)
                    )
                }
            }
            // Live weather (Open-Meteo, free) + farm area, right under the stats so it is always visible.
            item {
                val area = state.areaName.ifEmpty { s.village }
                Card(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            wmoIcon(state.weatherCode),
                            contentDescription = null,
                            tint = wmoTint(state.weatherCode),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                tr(lang, "weatherToday") + if (area.isNotEmpty()) " • $area" else "",
                                fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                if (state.weather.isEmpty()) "—" else state.weather,
                                fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        }
                    }
                }
            }
            if (state.daily.isNotEmpty()) {
                item { ForecastStrip(state.daily) }
            }
            item { HomePillTabs(pill, onPill, lang) }
            when (pill) {
                HomePill.SABZIYAN -> {
                    item {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${tr(lang, "crops")} • ${tr(lang, "recentActivity")}",
                                fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "+ " + tr(lang, "addEntry"),
                                color = RefHeaderGreen, fontWeight = FontWeight.Bold, fontSize = 14.sp,
                                modifier = Modifier.clickable { onGoFields() }
                            )
                        }
                    }
                    if (farmCrops.isEmpty()) {
                        item { EmptyText(lang) }
                    } else {
                        cardGridItems(farmCrops, perRow = s.cardsPerRow, key = { it.id }) { c ->
                            RecentCropCard(c, lang) { onOpenCrop(c.id) }
                        }
                        item {
                            Text(
                                "${farmCrops.size} / ${farmCrops.size} " + tr(lang, "showingEntries"),
                                color = RefMuted, fontSize = 12.sp, textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                            )
                        }
                    }
                }
                HomePill.UDHAR -> {
                    item {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(tr(lang, "udhar"), fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
                            Text(pkr(state.udharDena - state.udharLena), fontWeight = FontWeight.Bold, fontSize = 14.sp, color = RefHeaderGreen)
                        }
                    }
                    if (farmUdhar.isEmpty()) {
                        item { EmptyText(lang) }
                    } else {
                        cardGridItems(farmUdhar, perRow = s.cardsPerRow, key = { it.id }) { u ->
                            Card(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = cs.cardSideDp.dp, vertical = 4.dp).clickable { onOpenUdhar(u.id) },
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                            ) {
                                if (cs.compact) {
                                    Column(Modifier.padding(cs.padDp.dp)) {
                                        Text(u.name, fontWeight = FontWeight.Bold, fontSize = cs.titleSp.sp, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        // TEACHER FIX: at 10 per row the
                                        // balance line cannot fit the ~30dp
                                        // cell — name only there.
                                        if (!cs.tiny) Text(pkr(u.balance), color = RefHeaderGreen, fontWeight = FontWeight.Bold, fontSize = cs.bodySp.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                } else {
                                    Column(Modifier.padding(cs.padDp.dp)) {
                                        Text(u.name, fontWeight = FontWeight.Bold, fontSize = cs.titleSp.sp, color = MaterialTheme.colorScheme.onSurface)
                                        RowLabelValue(u.phone, pkr(u.balance))
                                    }
                                }
                            }
                        }
                    }
                }
                HomePill.TUBEWELL -> {
                    item {
                        Text(
                            tr(lang, "tubewell"), fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                        )
                    }
                    if (farmTubewells.isEmpty()) {
                        item { EmptyText(lang) }
                    } else {
                        cardGridItems(farmTubewells, perRow = s.cardsPerRow, key = { it.id }) { t ->
                            Card(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = cs.cardSideDp.dp, vertical = 4.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                            ) {
                                if (cs.compact) {
                                    Column(Modifier.padding(cs.padDp.dp)) {
                                        Text(t.customer, fontWeight = FontWeight.Bold, fontSize = cs.titleSp.sp, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        // TEACHER FIX: at 10 per row the bill
                                        // line cannot fit the ~30dp cell.
                                        if (!cs.tiny) Text(pkr(t.bill), color = RefHeaderGreen, fontWeight = FontWeight.Bold, fontSize = cs.bodySp.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                } else {
                                    Column(Modifier.padding(cs.padDp.dp)) {
                                        Text(t.customer, fontWeight = FontWeight.Bold, fontSize = cs.titleSp.sp, color = MaterialTheme.colorScheme.onSurface)
                                        RowLabelValue(tr(lang, "totalBill"), pkr(t.bill))
                                        RowLabelValue("${t.startDate} ${t.startTime} → ${t.endTime}", "%.1f".format(t.hours) + " " + tr(lang, "hours"))
                                    }
                                }
                            }
                        }
                    }
                }
                HomePill.CALENDAR -> {
                    item {
                        Text(
                            tr(lang, "calendar") + " • " + DesiCalendar.todayDesi(),
                            fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                        )
                    }
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                DesiCalendar.monthNames.chunked(3).forEach { row ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        row.forEach { m ->
                                            Text(
                                                m, fontWeight = FontWeight.Bold, fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f).padding(vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (farmCrops.isEmpty()) {
                        item { EmptyText(lang) }
                    } else {
                        cardGridItems(farmCrops, perRow = s.cardsPerRow, key = { it.id }) { c ->
                            val (m, d) = DesiCalendar.desiMonthDay(c.date)
                            Card(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = cs.cardSideDp.dp, vertical = 4.dp).clickable { onOpenCrop(c.id) },
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                            ) {
                                if (cs.compact) {
                                    Column(Modifier.padding(cs.padDp.dp)) {
                                        Text(
                                            c.name,
                                            fontWeight = FontWeight.SemiBold, fontSize = cs.titleSp.sp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1, overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                } else {
                                    Row(Modifier.padding(cs.padDp.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.Check, contentDescription = null, tint = RefHeaderGreen, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            "${c.name} — $d $m (${c.date})",
                                            fontWeight = FontWeight.SemiBold, fontSize = cs.labelSp.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item {
                Text(
                    tr(lang, "quickActions"),
                    fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(start = 14.dp, top = 8.dp)
                )
            }
            item {
                val actions = listOf(
                    Triple(Icons.Filled.CalendarMonth, tr(lang, "calendar"), MorePage.CALENDAR),
                    Triple(Icons.Filled.Notifications, tr(lang, "reminders"), MorePage.REMINDERS),
                    Triple(Icons.Filled.Person, tr(lang, "workers"), MorePage.WORKERS),
                    Triple(Icons.Filled.Build, tr(lang, "tractor"), MorePage.TRACTOR),
                    Triple(Icons.Filled.Archive, tr(lang, "stock"), MorePage.STOCK),
                    Triple(Icons.Filled.ReceiptLong, tr(lang, "sales"), MorePage.SALES),
                    Triple(Icons.Filled.Map, tr(lang, "land"), MorePage.LAND),
                    Triple(Icons.Filled.Group, tr(lang, "family"), MorePage.FAMILY),
                    Triple(Icons.Filled.Store, tr(lang, "mandiRate"), MorePage.MANDI),
                    Triple(Icons.Filled.LocalHospital, tr(lang, "fasalDoctor"), MorePage.DOCTOR),
                    Triple(Icons.Filled.BarChart, tr(lang, "reports"), MorePage.REPORTS),
                    Triple(Icons.Filled.WaterDrop, tr(lang, "tubewell"), MorePage.TUBEWELL),
                    Triple(Icons.Filled.Settings, tr(lang, "settings"), MorePage.SETTINGS)
                )
                // TEACHER FIX: was hardcoded chunked(2) — the Home action
                // grid ignored the user's cards-per-row setting. At 4+ per
                // row the tiles are icon-only (a label cannot fit a
                // ~34-68dp tile); the last row is padded so tiles keep
                // equal width.
                Column(
                    Modifier.fillMaxWidth().padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    actions.chunked(s.cardsPerRow).forEach { rowActions ->
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowActions.forEach { (icon, label, page) ->
                                OutlinedButton(
                                    onClick = { onMore(page) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(icon, contentDescription = null, tint = RefHeaderGreen, modifier = Modifier.size(18.dp))
                                    if (!cs.compact) {
                                        Spacer(Modifier.width(6.dp))
                                        Text(label, fontSize = 14.sp)
                                    }
                                }
                            }
                            repeat(s.cardsPerRow - rowActions.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
            item {
                VipCard {
                    Text(tr(lang, "mandiToday"), fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
                    if (state.mandi.isEmpty()) Text("—", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                    state.mandi.take(5).forEach { m ->
                        RowLabelValue(m.crop, pkr(m.rate) + " / " + m.date)
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

/**
 * #6: farm switcher — Home header ke neeche, sirf jab 1 se zyada farms
 * hon. The active farm's name is bold in the menu; tapping another farm
 * switches every list, total and report to it (via setActiveFarm).
 */
@Composable
private fun FarmSwitcherRow(vm: FarmViewModel, lang: String) {
    val state by vm.state.collectAsState()
    val s = state.settings
    var expanded by remember { mutableStateOf(false) }
    val active = s.farms.firstOrNull { it.id == s.activeFarmId } ?: s.farms.firstOrNull()
    if (active == null) return
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            active.name.ifBlank { tr(lang, "farm") },
            fontWeight = FontWeight.Bold, fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Box {
            OutlinedButton(onClick = { expanded = true }) {
                Text(tr(lang, "switchFarm"), fontSize = 12.sp)
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                s.farms.forEach { f ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                f.name.ifBlank { tr(lang, "farm") },
                                fontWeight = if (f.id == s.activeFarmId) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        onClick = { vm.setActiveFarm(f.id); expanded = false }
                    )
                }
            }
        }
    }
}

/** Recent-activity crop row, WhatsApp-style: circular avatar, bold name + grey detail, date top-right with profit below, no divider. */
@Composable
fun RecentCropCard(crop: Crop, lang: String, onClick: () -> Unit) {
    // Card size + cards per row (Settings): title/body/thumb/padding follow
    // the user's setting; at 4+ cards per row only name + profit fit.
    val cs = LocalCardSizes.current
    if (cs.perRowSafe <= 1) {
        // WhatsApp-style flat row (user's own screenshot): circular
        // avatar, bold name + grey detail, TOP-RIGHT small grey date
        // with green profit below it (badge spot), no divider.
        // Second line: sold info first, else quantity/variety/plot.
        val second = if (crop.soldKg > 0 && crop.ratePerKg > 0) {
            "${tr(lang, "sold")} ${crop.soldKg.toInt()} kg @ ${pkr(crop.ratePerKg)}/kg"
        } else {
            listOfNotNull(
                crop.quantity.takeIf { it.isNotBlank() },
                crop.variety.takeIf { it.isNotBlank() },
                crop.plot.takeIf { it.isNotBlank() }
            ).joinToString(" • ").ifBlank { tr(lang, "harvested") }
        }
        Row(
            Modifier.fillMaxWidth().clickable { onClick() }.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CropAvatar(crop, size = 48.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(crop.name, fontWeight = FontWeight.Bold, fontSize = cs.titleSp.sp, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(second, color = RefMuted, fontSize = cs.bodySp.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    waDate(crop.date), color = RefMuted, fontSize = cs.bodySp.sp, maxLines = 1
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    pkr(crop.profit),
                    color = RefHeaderGreen, fontWeight = FontWeight.Bold, fontSize = cs.accentSp.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
        }
    } else {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = cs.cardSideDp.dp, vertical = 4.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        if (cs.compact) {
            Column(Modifier.padding(cs.padDp.dp)) {
                Text(crop.name, fontWeight = FontWeight.Bold, fontSize = cs.titleSp.sp, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${tr(lang, "profit")}: ${pkr(crop.profit)} ↑",
                    color = RefHeaderGreen, fontWeight = FontWeight.Bold, fontSize = cs.bodySp.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
        } else {
            Row(Modifier.padding(cs.padDp.dp), verticalAlignment = Alignment.CenterVertically) {
                CropPhotoThumb(crop, size = cs.thumbDp.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(crop.name, fontWeight = FontWeight.Bold, fontSize = cs.titleSp.sp, color = MaterialTheme.colorScheme.onSurface)
                    Text("${crop.date} • ${tr(lang, "harvested")}", color = RefMuted, fontSize = cs.bodySp.sp)
                    Text(
                        "${tr(lang, "profit")}: ${pkr(crop.profit)} ↑",
                        color = RefHeaderGreen, fontWeight = FontWeight.Bold, fontSize = cs.accentSp.sp
                    )
                    if (crop.soldKg > 0 && crop.ratePerKg > 0) {
                        Text(
                            "${tr(lang, "sold")} ${crop.soldKg.toInt()} kg @ ${pkr(crop.ratePerKg)}/kg",
                            color = RefMuted, fontSize = cs.bodySp.sp
                        )
                    }
                }
                Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = RefMuted, modifier = Modifier.size(24.dp))
            }
        }
    }
    }
}

/**
 * M25: month grid for the current desi month (days from the existing
 * DesiCalendar helpers), a dot on days a crop was planted, and tapping
 * a day with a crop opens that crop's detail via [onOpenCrop].
 * Desi months are ~30 days, so the grid shows 30 days.
 */
@Composable
fun CalendarScreen(vm: FarmViewModel, lang: String, onBack: () -> Unit, onOpenCrop: (String) -> Unit = {}) {
    val state by vm.state.collectAsState()
    val (desiMonth, _) = DesiCalendar.desiMonthDay(Calendar.getInstance())
    var selectedDay by remember { mutableStateOf<Int?>(null) }
    // #6: the calendar shows only the active farm's crops.
    val farmCrops = state.crops.filter { it.farmId == state.settings.activeFarmId }
    // Day of the current desi month -> first crop planted that day.
    val cropsByDay: Map<Int, Crop> = remember(farmCrops, desiMonth) {
        val map = mutableMapOf<Int, Crop>()
        farmCrops.forEach { c ->
            val (m, d) = DesiCalendar.desiMonthDay(c.date)
            if (m == desiMonth && !map.containsKey(d)) map[d] = c
        }
        map
    }
    Column(Modifier.fillMaxSize().padding(12.dp)) {
        VipHeader(tr(lang, "calendar"), tr(lang, "desiToday") + ": " + DesiCalendar.todayDesi(), state.settings.theme)
        Spacer(Modifier.height(10.dp))
        Text(
            desiMonth,
            fontWeight = FontWeight.Bold, fontSize = 16.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(8.dp))
        // Day grid: 7 columns, 30 days of the desi month (non-lazy, measures naturally).
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            (1..30).chunked(7).forEach { week ->
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    week.forEach { day ->
                        val crop = cropsByDay[day]
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .background(
                                    if (selectedDay == day) RefProfitPillBg else MaterialTheme.colorScheme.surface,
                                    RoundedCornerShape(8.dp)
                                )
                                .then(
                                    if (crop != null) Modifier.clickable {
                                        selectedDay = day
                                        onOpenCrop(crop.id)
                                    } else Modifier
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    day.toString(),
                                    fontWeight = if (crop != null) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                // Dot / tick on days a crop was planted.
                                Box(
                                    Modifier.size(6.dp).background(
                                        if (crop != null) RefHeaderGreen else Color.Transparent,
                                        CircleShape
                                    )
                                )
                            }
                        }
                    }
                    // Pad a short final week so cells keep equal width.
                    repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(tr(lang, "planted"), fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
        LazyColumn(Modifier.weight(1f)) {
            if (farmCrops.isEmpty()) item { EmptyText(lang) }
            cardGridItems(farmCrops, perRow = state.settings.cardsPerRow, key = { it.id }) { c ->
                val (m, d) = DesiCalendar.desiMonthDay(c.date)
                // TEACHER FIX: the icon + long-text Row overflowed dense
                // cells; DensityCard shows the name only at 4+ per row.
                DensityCard(
                    name = "${c.name} — $d $m (${c.date})",
                    onOpen = { onOpenCrop(c.id) }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Check, contentDescription = null, tint = RefHeaderGreen, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "${c.name} — $d $m (${c.date})",
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(tr(lang, "tapToView"), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f), fontSize = 12.sp)
                }
            }
        }
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(tr(lang, "cancel"), fontSize = 14.sp) }
    }
}

@Composable
fun RemindersScreen(vm: FarmViewModel, lang: String, onBack: () -> Unit) {
    val state by vm.state.collectAsState()
    val context = LocalContext.current
    var showAdd by remember { mutableStateOf(false) }
    var editTarget by remember { mutableStateOf<Reminder?>(null) }
    var title by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(todayStr()) }
    var time by remember { mutableStateOf("08:00") }
    // TEACHER FIX: the edit dialog needs its own done state — at 4+ cards
    // per row the card's done-toggle button is gone (dense layout), so
    // marking done must be possible from the dialog instead.
    var done by remember { mutableStateOf(false) }
    var deleteId by remember { mutableStateOf<String?>(null) }
    // M5: reminder saved while the permission dialog is up — schedule it once the result arrives.
    var pendingReminder by remember { mutableStateOf<Reminder?>(null) }
    val notifPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        pendingReminder?.let { ReminderScheduler.schedule(context, it) }
        pendingReminder = null
        vm.showMessage(tr(lang, "reminderSet"))
    }

    /** M5: persist the reminder, then (re-)schedule its alert. */
    fun saveReminderAndSchedule(r: Reminder) {
        vm.upsertReminder(r)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            pendingReminder = r
            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            ReminderScheduler.schedule(context, r)
            vm.showMessage(tr(lang, "reminderSet"))
        }
    }

    Column(Modifier.fillMaxSize().padding(12.dp)) {
        VipHeader(tr(lang, "reminders"), "", state.settings.theme)
        Spacer(Modifier.height(10.dp))
        GreenButton(tr(lang, "addReminder")) {
            title = ""; date = todayStr(); time = "08:00"; done = false; editTarget = null; showAdd = true
        }
        LazyColumn(Modifier.weight(1f)) {
            if (state.reminders.isEmpty()) item { EmptyText(lang) }
            cardGridItems(state.reminders.sortedBy { it.date + it.time }, perRow = state.settings.cardsPerRow, key = { it.id }) { r ->
                // TEACHER FIX: 3 full OutlinedButtons overflowed dense
                // cells. Tap = edit; the edit dialog now has the done
                // switch, so marking done stays reachable at every density.
                DensityCard(
                    name = r.title,
                    keyLine = "${r.date} ${r.time}",
                    onOpen = { editTarget = r; title = r.title; date = r.date; time = r.time; done = r.done; showAdd = true },
                    onDelete = { deleteId = r.id }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(if (r.done) Icons.Filled.Check else Icons.Filled.Notifications, contentDescription = null, tint = RefHeaderGreen, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(r.title, fontWeight = FontWeight.Bold, fontSize = LocalCardSizes.current.titleSp.sp, color = MaterialTheme.colorScheme.onSurface)
                    }
                    RowLabelValue(r.date, r.time)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            // M5: marking done cancels the alert; un-marking re-schedules it.
                            if (!r.done) ReminderScheduler.cancel(context, r.id)
                            else ReminderScheduler.schedule(context, r)
                            vm.toggleReminder(r.id)
                        }) {
                            Icon(Icons.Filled.Check, contentDescription = tr(lang, "done"), modifier = Modifier.size(18.dp))
                        }
                        OutlinedButton(onClick = {
                            editTarget = r; title = r.title; date = r.date; time = r.time; showAdd = true
                        }) { Icon(Icons.Filled.Edit, contentDescription = tr(lang, "edit"), modifier = Modifier.size(18.dp), tint = RefHeaderGreen) }
                        OutlinedButton(onClick = { deleteId = r.id }) { Icon(Icons.Filled.Delete, contentDescription = tr(lang, "delete"), modifier = Modifier.size(18.dp), tint = RefError) }
                    }
                }
            }
        }
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(tr(lang, "cancel"), fontSize = 14.sp) }
    }
    if (showAdd) {
        CompactDialog(
            lang = lang,
            title = tr(lang, "addReminder"),
            onDismiss = { showAdd = false },
            onSave = {
                if (title.isNotBlank()) {
                    val r = editTarget?.copy(title = title, date = date, time = time, done = done)
                        ?: Reminder(id = newId(), title = title, date = date, time = time, done = done)
                    // A reminder saved as done must not get an alert
                    // scheduled for it (the old toggle cancelled it).
                    if (r.done) {
                        ReminderScheduler.cancel(context, r.id)
                        vm.upsertReminder(r)
                        vm.showMessage(tr(lang, "reminderSet"))
                    } else {
                        saveReminderAndSchedule(r)
                    }
                }
                showAdd = false
            }
        ) {
            Field(tr(lang, "title"), title, { title = it })
            // M9: real pickers — stored format stays exactly "yyyy-MM-dd" / "HH:mm".
            // Date + time side by side (design v10).
            // Date + time side by side (design v10). Each half has its own
            // small label above a value-only button — the long "pickDate:
            // value" text wrapped to two lines in the narrow half-columns.
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(tr(lang, "date"), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                    OutlinedButton(
                        onClick = {
                            val parts = date.split("-")
                            val cal = Calendar.getInstance()
                            val y = parts.getOrNull(0)?.toIntOrNull() ?: cal.get(Calendar.YEAR)
                            val m = (parts.getOrNull(1)?.toIntOrNull() ?: (cal.get(Calendar.MONTH) + 1)) - 1
                            val d = parts.getOrNull(2)?.toIntOrNull() ?: cal.get(Calendar.DAY_OF_MONTH)
                            DatePickerDialog(
                                context,
                                { _, yy, mm, dd -> date = "%04d-%02d-%02d".format(yy, mm + 1, dd) },
                                y, m, d
                            ).show()
                        },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                    ) { Text(date, fontSize = 14.sp) }
                }
                Column(Modifier.weight(1f)) {
                    Text(tr(lang, "time"), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                    OutlinedButton(
                        onClick = {
                            val parts = time.split(":")
                            val h = parts.getOrNull(0)?.toIntOrNull() ?: 8
                            val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
                            TimePickerDialog(
                                context,
                                { _, hh, mm -> time = "%02d:%02d".format(hh, mm) },
                                h, m, true
                            ).show()
                        },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                    ) { Text(time, fontSize = 14.sp) }
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(tr(lang, "done"))
                Spacer(Modifier.width(8.dp))
                Switch(checked = done, onCheckedChange = { done = it })
            }
        }
    }
    deleteId?.let { id ->
        ConfirmDeleteDialog(lang, onConfirm = {
            ReminderScheduler.cancel(context, id)
            vm.deleteReminder(id)
            deleteId = null
        }, onDismiss = { deleteId = null })
    }
}

/** M3: filtered CSV text for one month (same columns as FarmViewModel.exportCsv()). */
private fun filteredCsv(state: AppState, year: Int, month: Int): String {
    val (kharcha, bikri, profit) = monthTotals(state, year, month)
    val b = StringBuilder()
    b.append("Farm App Report $year-${"%02d".format(month)}\n")
    b.append("Kul Munafa,").append(profit).append("\n")
    b.append("Kul Kharcha,").append(kharcha).append("\n")
    b.append("Kul Farokht,").append(bikri).append("\n\n")
    b.append("Sabzi,Tareekh,Kharcha,Bikri,Munafa,Hissedar,Hissa %\n")
    // #6: only the active farm's rows (same split as monthTotals).
    val activeFarmId = state.settings.activeFarmId
    state.crops.filter { it.farmId == activeFarmId && inMonth(it.date, year, month) }.forEach { c ->
        b.append("${c.name},${c.date},${c.kharcha},${c.bikri},${c.profit},${c.partnerName},${c.partnerPct}\n")
    }
    b.append("\nUdhar,Phone,Diya,Liya,Balance\n")
    state.udhar.filter { u -> u.farmId == activeFarmId && u.tx.any { inMonth(it.date, year, month) } }.forEach { u ->
        b.append("${u.name},${u.phone},${u.diya},${u.liya},${u.balance}\n")
    }
    b.append("\nTubewell,Customer,Rate,Ghante,Bill\n")
    state.tubewells.filter { it.farmId == activeFarmId && inMonth(it.startDate, year, month) }.forEach { t ->
        b.append("${t.customer},${t.ratePerHour},${"%.1f".format(t.hours)},${t.bill}\n")
    }
    return b.toString()
}

/** Share a file from cacheDir via the existing FileProvider (file_paths.xml already has cache-path). */
private fun shareReportFile(context: Context, file: File, mime: String): Boolean {
    return try {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, file.name))
        true
    } catch (_: Exception) { false }
}

private fun exportCsvFile(context: Context, state: AppState, year: Int, month: Int): Boolean {
    return try {
        val file = File(context.cacheDir, "kisan-yar-report-%04d-%02d.csv".format(year, month))
        file.writeText(filteredCsv(state, year, month))
        shareReportFile(context, file, "text/csv")
    } catch (_: Exception) { false }
}

/** M3: real PDF report via android.graphics.pdf.PdfDocument, same summary lines as the screen. */
private fun exportPdfFile(context: Context, state: AppState, year: Int, month: Int): Boolean {
    return try {
        val (kharcha, bikri, profit) = monthTotals(state, year, month)
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas
        val paint = Paint().apply {
            color = android.graphics.Color.BLACK
            textSize = 14f
        }
        var y = 60f
        fun line(text: String, bold: Boolean = false, size: Float = 14f) {
            paint.typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            paint.textSize = size
            canvas.drawText(text, 40f, y, paint)
            y += 26f
            if (y > 800f) return
        }
        line("Kisan Yar — Report $year-${"%02d".format(month)}", bold = true, size = 18f)
        y += 8f
        line("Kul Munafa: ${pkr(profit)}")
        line("Kul Kharcha: ${pkr(kharcha)}")
        line("Kul Farokht: ${pkr(bikri)}")
        y += 8f
        line("Sabziyan", bold = true)
        // #6: only the active farm's rows (same split as monthTotals).
        val activeFarmId = state.settings.activeFarmId
        state.crops.filter { it.farmId == activeFarmId && inMonth(it.date, year, month) }.forEach { c ->
            line("${c.name} (${c.date}) — Kharcha ${pkr(c.kharcha)}, Bikri ${pkr(c.bikri)}, Munafa ${pkr(c.profit)}")
        }
        y += 8f
        line("Udhar", bold = true)
        state.udhar.filter { u -> u.farmId == activeFarmId && u.tx.any { inMonth(it.date, year, month) } }.forEach { u ->
            line("${u.name} (${u.phone}) — Balance ${pkr(u.balance)}")
        }
        y += 8f
        line("Tubewell", bold = true)
        state.tubewells.filter { it.farmId == activeFarmId && inMonth(it.startDate, year, month) }.forEach { t ->
            line("${t.customer} — ${"%.1f".format(t.hours)} ghante, Bill ${pkr(t.bill)}")
        }
        doc.finishPage(page)
        val file = File(context.cacheDir, "kisan-yar-report-%04d-%02d.pdf".format(year, month))
        FileOutputStream(file).use { out -> doc.writeTo(out) }
        doc.close()
        shareReportFile(context, file, "application/pdf")
    } catch (_: Exception) { false }
}

@Composable
fun ReportsScreen(vm: FarmViewModel, lang: String, onBack: () -> Unit, shareText: (String) -> Unit) {
    val state by vm.state.collectAsState()
    val context = LocalContext.current
    val now = Calendar.getInstance()
    val currentYear = now.get(Calendar.YEAR)
    var selMonth by remember { mutableStateOf(now.get(Calendar.MONTH) + 1) }
    var selYear by remember { mutableStateOf(currentYear) }
    var monthMenu by remember { mutableStateOf(false) }
    var yearMenu by remember { mutableStateOf(false) }
    val monthNames = remember { java.text.DateFormatSymbols(Locale.US).shortMonths.take(12) }
    val years = remember { (currentYear - 4..currentYear).toList().reversed() }
    val (mKharcha, mBikri, mProfit) = monthTotals(state, selYear, selMonth)
    // #6: the report lists show only the active farm's rows (monthTotals
    // already filters its crop part the same way).
    val activeFarmId = state.settings.activeFarmId
    val filteredCrops = state.crops.filter { it.farmId == activeFarmId && inMonth(it.date, selYear, selMonth) }
    val mUdhar = state.udhar.filter { it.farmId == activeFarmId }.sumOf { u ->
        u.tx.filter { inMonth(it.date, selYear, selMonth) }
            .sumOf { if (it.type == "DIYA") it.amount else -it.amount }
    }
    Column(Modifier.fillMaxSize().padding(12.dp)) {
        VipHeader(tr(lang, "reports"), "", state.settings.theme)
        Spacer(Modifier.height(10.dp))
        // Month + year pickers.
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f)) {
                OutlinedButton(onClick = { monthMenu = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(tr(lang, "selectMonth") + ": " + monthNames[selMonth - 1], fontSize = 14.sp)
                }
                DropdownMenu(expanded = monthMenu, onDismissRequest = { monthMenu = false }) {
                    monthNames.forEachIndexed { i, name ->
                        DropdownMenuItem(
                            text = { Text(name) },
                            onClick = { selMonth = i + 1; monthMenu = false }
                        )
                    }
                }
            }
            Box(Modifier.weight(1f)) {
                OutlinedButton(onClick = { yearMenu = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(tr(lang, "selectYear") + ": $selYear", fontSize = 14.sp)
                }
                DropdownMenu(expanded = yearMenu, onDismissRequest = { yearMenu = false }) {
                    years.forEach { y ->
                        DropdownMenuItem(
                            text = { Text(y.toString()) },
                            onClick = { selYear = y; yearMenu = false }
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        VipCard {
            RowLabelValue(tr(lang, "totalProfit"), pkr(mProfit))
            RowLabelValue(tr(lang, "totalExpense"), pkr(mKharcha))
            RowLabelValue(tr(lang, "totalSales"), pkr(mBikri))
            RowLabelValue(tr(lang, "udhar"), pkr(mUdhar))
        }
        GoldButton(tr(lang, "exportCsvFile")) {
            if (exportCsvFile(context, state, selYear, selMonth)) vm.showMessage(tr(lang, "reportSaved"))
        }
        GoldButton(tr(lang, "exportPdf")) {
            if (exportPdfFile(context, state, selYear, selMonth)) vm.showMessage(tr(lang, "reportSaved"))
        }
        Spacer(Modifier.height(8.dp))
        Text(tr(lang, "crops"), fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
        LazyColumn(Modifier.weight(1f)) {
            if (filteredCrops.isEmpty()) item { EmptyText(lang) }
            // Charts (v6): monthly trend, expense donut, per-crop profit bars.
            // #6: charts get a farm-filtered copy of the state (crops only —
            // tractor/workers/sales stay global, same as monthTotals). NOT
            // the month-filtered list: the trend chart needs all months.
            item { FarmChartsSection(state.copy(crops = state.crops.filter { it.farmId == activeFarmId }), lang); Spacer(Modifier.height(8.dp)) }
            cardGridItems(filteredCrops, perRow = state.settings.cardsPerRow, key = { it.id }) { c ->
                // TEACHER FIX: 3 RowLabelValues overflowed dense cells
                // (no weights/ellipsis); DensityCard keeps name + profit.
                DensityCard(
                    name = c.name,
                    keyLine = "${tr(lang, "profit")}: ${pkr(c.profit)}"
                ) {
                    RowLabelValue(c.name, pkr(c.profit))
                    RowLabelValue(tr(lang, "kharcha"), pkr(c.kharcha))
                    RowLabelValue(tr(lang, "bikri"), pkr(c.bikri))
                }
            }
        }
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(tr(lang, "cancel"), fontSize = 14.sp) }
    }
}
