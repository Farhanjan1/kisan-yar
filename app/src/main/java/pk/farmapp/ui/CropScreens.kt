package pk.farmapp.ui

import android.app.Activity
import android.app.DatePickerDialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Grass
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Calendar
import pk.farmapp.data.Crop
import pk.farmapp.data.CropEntry
import pk.farmapp.data.FarmViewModel
import pk.farmapp.data.newId
import pk.farmapp.data.pkr
import pk.farmapp.data.todayStr
import pk.farmapp.data.tr
import pk.farmapp.data.waDate
import pk.farmapp.ui.theme.FarmGreen
import pk.farmapp.ui.theme.RefDarkText
import pk.farmapp.ui.theme.RefError
import pk.farmapp.ui.theme.RefHeaderGreen
import pk.farmapp.ui.theme.RefMuted
import pk.farmapp.ui.theme.RefPaleBg
import pk.farmapp.ui.theme.RefProfitPillBg
import pk.farmapp.ui.theme.RefProfitText

/**
 * Sabziyan list, WhatsApp-style (user's own screenshot): white header,
 * pill tabs, always-visible search pill + [All] / [This Month] chips,
 * flat rows with circular avatar, date top-right, profit below.
 */
@Composable
fun CropListScreen(
    vm: FarmViewModel,
    lang: String,
    pill: HomePill,
    onPill: (HomePill) -> Unit,
    onOpen: (String) -> Unit,
    onOpenUdhar: (String) -> Unit,
    onOpenTubewell: () -> Unit = {},
    autoOpenAdd: Boolean = false,
    // TEACHER FIX: the header menu icon used to be wired to an empty
    // lambda (a visible button that did nothing). It now opens the More
    // hub — the app's real menu destination.
    onMenu: (() -> Unit)? = null
) {
    val state by vm.state.collectAsState()
    var showAdd by remember(autoOpenAdd) { mutableStateOf(autoOpenAdd) }
    var editTarget by remember { mutableStateOf<Crop?>(null) }
    var monthOnly by remember { mutableStateOf(false) }
    LaunchedEffect(autoOpenAdd) {
        if (autoOpenAdd) { editTarget = null; showAdd = true }
    }
    var query by remember { mutableStateOf("") }
    var deleteId by remember { mutableStateOf<String?>(null) }

    Column(
        Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        // WhatsApp-style white header (user's own screenshot): bold black
        // title, menu on the right — no green header on list screens.
        WhatsAppListHeader(
            title = state.settings.farmName.ifBlank { tr(lang, "app") },
            onMenu = onMenu
        )
        HomePillTabs(pill, onPill, lang)
        if (pill != HomePill.SABZIYAN) {
            // Fields tab: the pills navigate to the real screens instead
            // of showing only a hint.
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (pill) {
                    HomePill.UDHAR -> OutlinedButton(onClick = {
                        // onOpenUdhar opens one contact by id; with no
                        // contacts yet, fall back to the Home Udhar view.
                        // #6: only the active farm's contacts count here.
                        val first = state.udhar.firstOrNull { it.farmId == state.settings.activeFarmId }
                        if (first != null) onOpenUdhar(first.id) else onPill(HomePill.UDHAR)
                    }) { Text(tr(lang, "udhar"), fontSize = 14.sp) }
                    HomePill.TUBEWELL -> OutlinedButton(onClick = onOpenTubewell) { Text(tr(lang, "tubewell"), fontSize = 14.sp) }
                    HomePill.CALENDAR -> OutlinedButton(onClick = { onPill(HomePill.CALENDAR) }) { Text(tr(lang, "calendar"), fontSize = 14.sp) }
                    else -> Unit
                }
            }
        }
        val monthCal = Calendar.getInstance()
        val thisMonthPrefix = "%04d-%02d".format(monthCal.get(Calendar.YEAR), monthCal.get(Calendar.MONTH) + 1)
        // #6: only the active farm's crops (migration guarantees farmId).
        val activeFarmId = state.settings.activeFarmId
        val filteredCrops = state.crops.filter {
            it.farmId == activeFarmId &&
                (it.name.contains(query, ignoreCase = true) || query.isBlank()) &&
                (!monthOnly || it.date.startsWith(thisMonthPrefix))
        }
        // WhatsApp-style: always-visible rounded grey search pill (wired
        // to the existing name search) + filter chips for the existing
        // filters only (All / This Month) — no new filter backend.
        SearchPill(lang, query) { query = it }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(tr(lang, "all"), selected = !monthOnly, onClick = { monthOnly = false })
            FilterChip(tr(lang, "thisMonth"), selected = monthOnly, onClick = { monthOnly = true })
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "${tr(lang, "crops")} • ${filteredCrops.size} items",
                fontWeight = FontWeight.Bold, fontSize = 16.sp, color = RefDarkText
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "+ ${tr(lang, "addEntry")}",
                    color = RefHeaderGreen, fontWeight = FontWeight.Bold, fontSize = 14.sp,
                    modifier = Modifier.clickable { editTarget = null; showAdd = true }
                )
            }
        }
        LazyColumn(Modifier.weight(1f)) {
            val list = filteredCrops
            if (list.isEmpty()) item { EmptyText(lang) }
            cardGridItems(list, perRow = state.settings.cardsPerRow, key = { it.id }) { c ->
                // Card size + cards per row (Settings): title/body/thumb/
                // padding follow the user's setting; at 4+ per row only
                // name + profit fit — Edit/Delete stay on the detail screen.
                val cs = LocalCardSizes.current
                if (cs.perRowSafe <= 1) {
                    // WhatsApp-style flat row (user's own screenshot):
                    // circular avatar, bold name + grey detail, date
                    // top-right with green profit below it (badge spot),
                    // no Edit/Delete, no divider. Tap opens the detail
                    // screen, where Edit/Delete live.
                    WhatsAppCropRow(c, lang, cs,
                        onOpen = { onOpen(c.id) })
                } else {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = cs.cardSideDp.dp, vertical = 4.dp)
                        .clickable { onOpen(c.id) },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    if (cs.compact) {
                        Column(Modifier.padding(cs.padDp.dp)) {
                            Text(c.name, fontWeight = FontWeight.Bold, fontSize = cs.titleSp.sp, color = RefDarkText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            // TEACHER FIX: the ProfitPill is ~90dp wide at
                            // fixed 14sp — it drew outside the ~30dp cell at
                            // 10 per row. Name only there; tap opens detail.
                            if (!cs.tiny) {
                                Spacer(Modifier.height(4.dp))
                                ProfitPill(c.profit, c.profitPct, lang)
                            }
                        }
                    } else {
                        Row(Modifier.padding(cs.padDp.dp), verticalAlignment = Alignment.CenterVertically) {
                            CropPhotoThumb(c, size = cs.thumbDp.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(c.name, fontWeight = FontWeight.Bold, fontSize = cs.titleSp.sp, color = RefDarkText)
                                Text(
                                    "${tr(lang, "harvested")}: ${c.date}" + if (c.quantity.isNotBlank()) " • ${c.quantity}" else "",
                                    color = RefMuted, fontSize = cs.bodySp.sp
                                )
                                Spacer(Modifier.height(6.dp))
                                ProfitPill(c.profit, c.profitPct, lang)
                                Spacer(Modifier.height(6.dp))
                                // Small icon-only actions, WhatsApp style — never big pills.
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    IconButton(onClick = { editTarget = c; showAdd = true }) { Icon(Icons.Filled.Edit, contentDescription = tr(lang, "edit"), modifier = Modifier.size(20.dp), tint = RefHeaderGreen) }
                                    IconButton(onClick = { deleteId = c.id }) { Icon(Icons.Filled.Delete, contentDescription = tr(lang, "delete"), modifier = Modifier.size(20.dp), tint = RefError) }
                                }
                            }
                        }
                    }
                }
                }
            }
            item { Spacer(Modifier.height(12.dp)) }
        }
    }
    if (showAdd) CropFormDialog(vm, lang, editTarget, onDismiss = { showAdd = false })
    deleteId?.let { id ->
        ConfirmDeleteDialog(lang, onConfirm = { vm.deleteCrop(id); vm.showMessage(tr(lang, "deleted")); deleteId = null }, onDismiss = { deleteId = null })
    }
}

/**
 * WhatsApp-style flat sabzi row (used when cards-per-row is 1), matching
 * the user's own WhatsApp screenshot exactly: full width, NO card /
 * elevation / rounded shape / divider — circular avatar left, bold name
 * + grey detail line, TOP-RIGHT small grey date (dd/MM/yyyy, as WhatsApp
 * shows "25/11/2026") with the green profit below it (the unread-badge
 * spot — profit must stay visible, it is farm data). NO Edit/Delete in
 * the row; tap opens the detail screen, where Edit/Delete live.
 */
@Composable
private fun WhatsAppCropRow(
    c: Crop,
    lang: String,
    cs: CardSizes,
    onOpen: () -> Unit
) {
    // Second line: quantity / variety / plot, else the "harvested" label.
    // The date moved to the top-right, so it is not repeated here.
    val second = listOfNotNull(
        c.quantity.takeIf { it.isNotBlank() },
        c.variety.takeIf { it.isNotBlank() },
        c.plot.takeIf { it.isNotBlank() }
    ).joinToString(" • ").ifBlank { tr(lang, "harvested") }
    Row(
        Modifier.fillMaxWidth().clickable { onOpen() }.padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CropAvatar(c, size = 48.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                c.name, fontWeight = FontWeight.Bold, fontSize = cs.titleSp.sp,
                color = RefDarkText, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text(
                second, color = RefMuted, fontSize = cs.bodySp.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                waDate(c.date), color = RefMuted, fontSize = cs.bodySp.sp, maxLines = 1
            )
            Spacer(Modifier.height(2.dp))
            Text(
                pkr(c.profit), color = RefHeaderGreen, fontWeight = FontWeight.Bold,
                fontSize = cs.accentSp.sp, maxLines = 1
            )
        }
    }
}

/**
 * WhatsApp-style list header (user's own screenshot): WHITE background,
 * bold BLACK title, menu icon on the right. List screens only — the
 * rest of the app keeps its green headers. Title is 18sp: the standing
 * rule caps all text at 18sp, so the screenshot's larger title size is
 * deliberately not copied.
 */
@Composable
private fun WhatsAppListHeader(title: String, onMenu: (() -> Unit)?) {
    Row(
        Modifier.fillMaxWidth().background(Color.White).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            title, color = Color.Black, fontSize = 18.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis
        )
        if (onMenu != null) {
            IconButton(onClick = onMenu) {
                Icon(Icons.Filled.MoreVert, contentDescription = "Menu", tint = Color.Black)
            }
        }
    }
}

/**
 * WhatsApp-style rounded grey search pill, always visible. Wired to the
 * existing name search (the same `query` state the old toggleable field
 * used) — no new search backend.
 */
@Composable
private fun SearchPill(lang: String, query: String, onQuery: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
            .background(Color(0xFFF0F0F0), RoundedCornerShape(24.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.Search, contentDescription = null, tint = RefMuted, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        BasicTextField(
            value = query,
            onValueChange = onQuery,
            singleLine = true,
            textStyle = TextStyle(fontSize = 14.sp, color = RefDarkText),
            decorationBox = { inner ->
                Box {
                    if (query.isEmpty()) Text(tr(lang, "search"), color = RefMuted, fontSize = 14.sp)
                    inner()
                }
            },
            modifier = Modifier.weight(1f)
        )
        if (query.isNotEmpty()) {
            IconButton(onClick = { onQuery("") }, modifier = Modifier.size(24.dp)) {
                Icon(Icons.Filled.Close, contentDescription = null, tint = RefMuted, modifier = Modifier.size(18.dp))
            }
        }
    }
}

/**
 * WhatsApp-style filter chip: white pill with a grey border; the
 * selected chip gets a light-grey fill (as "All" does in the screenshot).
 * Maps to EXISTING filters only.
 */
@Composable
private fun FilterChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        label,
        fontSize = 14.sp,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
        color = RefDarkText,
        modifier = Modifier
            .background(if (selected) Color(0xFFE8E8E8) else Color.White, RoundedCornerShape(16.dp))
            .border(1.dp, Color(0xFFD0D0D0), RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 7.dp)
    )
}

@Composable
fun CropFormDialog(vm: FarmViewModel, lang: String, existing: Crop?, onDismiss: () -> Unit) {
    val state by vm.state.collectAsState()
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var variety by remember { mutableStateOf(existing?.variety ?: "") }
    var date by remember { mutableStateOf(existing?.date ?: todayStr()) }
    // #7: katai ki tareekh ("" = none — no harvest reminder).
    var harvestDate by remember { mutableStateOf(existing?.harvestDate ?: "") }
    var plot by remember { mutableStateOf(existing?.plot ?: "") }
    var quantity by remember { mutableStateOf(existing?.quantity ?: "") }
    var profitPct by remember { mutableStateOf(existing?.profitPct?.toString() ?: "") }
    var photoUri by remember { mutableStateOf(existing?.photoUri ?: "") }
    var partnerName by remember { mutableStateOf(existing?.partnerName ?: "") }
    var partnerPhone by remember { mutableStateOf(existing?.partnerPhone ?: "") }
    var partnerPct by remember { mutableStateOf(existing?.partnerPct ?: 0) }
    var error by remember { mutableStateOf(false) }
    var voiceTarget by remember { mutableStateOf("name") }
    val voiceLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val list = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            if (!list.isNullOrEmpty()) {
                if (voiceTarget == "quantity") quantity = list[0] else name = list[0]
            }
        }
    }
    fun launchVoice(target: String) {
        voiceTarget = target
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ur-PK")
        }
        try {
            voiceLauncher.launch(intent)
        } catch (_: ActivityNotFoundException) {
            vm.showMessage(tr(lang, "voiceNotAvailable"))
        }
    }
    CompactDialog(
        lang = lang,
        title = if (existing != null) tr(lang, "edit") else tr(lang, "addCrop"),
        onDismiss = onDismiss,
        onSave = {
            if (name.isBlank() || (profitPct.isNotBlank() && profitPct.toIntOrNull() == null)) { error = true; return@CompactDialog }
            error = false
            val crop = existing?.copy(
                name = name, variety = variety, date = date, plot = plot,
                quantity = quantity, profitPct = profitPct.toIntOrNull() ?: existing.profitPct,
                photoUri = photoUri,
                partnerName = partnerName, partnerPhone = partnerPhone, partnerPct = partnerPct,
                harvestDate = harvestDate
            ) ?: Crop(
                name = name, variety = variety, date = date, plot = plot,
                quantity = quantity, profitPct = profitPct.toIntOrNull() ?: 0,
                photoUri = photoUri, partnerName = partnerName,
                partnerPhone = partnerPhone, partnerPct = partnerPct,
                harvestDate = harvestDate
            )
            vm.upsertCrop(crop)
            vm.showMessage(tr(lang, "saved"))
            onDismiss()
        }
    ) {
        if (error) Text(tr(lang, "invalidInput"), color = RefError, fontSize = 12.sp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { Field(tr(lang, "cropName"), name, { name = it }) }
            CompactIconButton(Icons.Filled.Mic, RefHeaderGreen) { launchVoice("name") }
        }
        Field(tr(lang, "variety"), variety, { variety = it })
        DatePickerField(lang, tr(lang, "sowingDate"), date) { date = it }
        // #7: katai ki tareekh (optional) — date set karne par us din subah
        // 08:00 reminder khud ban jata hai (upsertCrop sync karta hai);
        // khaali chhoda to koi reminder nahi. Blank shows "pickDate: "
        // with nothing after — honest, nothing is set yet.
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { DatePickerField(lang, tr(lang, "harvestDate"), harvestDate) { harvestDate = it } }
            if (harvestDate.isNotBlank()) {
                Text(
                    tr(lang, "clear"),
                    color = RefError, fontSize = 12.sp,
                    modifier = Modifier.clickable { harvestDate = "" }.padding(8.dp)
                )
            }
        }
        // Plot + Quantity side by side (design v10); mic button kept.
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { Field(tr(lang, "plot"), plot, { plot = it }) }
            Column(Modifier.weight(1f)) { Field(tr(lang, "quantity"), quantity, { quantity = it }) }
            CompactIconButton(Icons.Filled.Mic, RefHeaderGreen) { launchVoice("quantity") }
        }
        FormSectionLabel(tr(lang, "photo"))
        Spacer(Modifier.height(4.dp))
        // Gallery + camera: the photo is copied into private
        // storage so it stays saved after a restart.
        PhotoPickerRow(lang, photoUri, onPhotoChanged = { photoUri = it }, customX = state.settings.cropCustomX, customY = state.settings.cropCustomY)
        Spacer(Modifier.height(6.dp))
        FormSectionLabel(tr(lang, "partner"))
        Field(tr(lang, "name"), partnerName, { partnerName = it })
        Field(tr(lang, "phone"), partnerPhone, { partnerPhone = it })
        FormSectionLabel(tr(lang, "partnerPct"))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(0, 25, 50, 75, 100).forEach { pct ->
                val sel = partnerPct == pct
                OutlinedButton(
                    onClick = { partnerPct = pct },
                    modifier = Modifier.weight(1f),
                    colors = if (sel) ButtonDefaults.outlinedButtonColors(
                        containerColor = RefHeaderGreen, contentColor = MaterialTheme.colorScheme.onPrimary
                    ) else ButtonDefaults.outlinedButtonColors()
                ) { Text(if (pct == 0) "—" else "$pct%", fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal) }
            }
        }
        if (partnerPct > 0) Text("$partnerPct% — " + tr(lang, "partner"), color = FarmGreen)
    }
}

/**
 * Vegetable & Partner Details, screenshot 02: big photo banner, Edit /
 * Delete outline buttons, sowing date + crop age + plot, Ledger (PKR)
 * icon rows, Partner card with 25/50/75/100% pills, Automatic Split
 * two boxes, auto-calculation footnote.
 */
@Composable
fun CropDetailScreen(vm: FarmViewModel, lang: String, crop: Crop, onBack: () -> Unit) {
    val state by vm.state.collectAsState()
    val live = state.crops.firstOrNull { it.id == crop.id } ?: crop
    var showEntry by remember { mutableStateOf(false) }
    var kind by remember { mutableStateOf("KHAD") }
    var label by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var entryDate by remember { mutableStateOf(todayStr()) }
    var deleteEntryId by remember { mutableStateOf<String?>(null) }
    var editEntry by remember { mutableStateOf<CropEntry?>(null) }
    var entryError by remember { mutableStateOf(false) }
    var showEdit by remember { mutableStateOf(false) }
    var confirmDeleteCrop by remember { mutableStateOf(false) }
    var partnerPct by remember { mutableStateOf(live.partnerPct) }

    val khad = live.entries.filter { it.kind == "KHAD" }.sumOf { it.amount }
    val pani = live.entries.filter { it.kind == "PANI" }.sumOf { it.amount }
    val kharcha = live.entries.filter { it.kind == "KHARCHA" }.sumOf { it.amount }
    val spray = live.entries.filter { it.kind == "SPRAY" }.sumOf { it.amount }
    val profit = live.profit
    val myShare = if (partnerPct == 0) profit else profit * (100 - partnerPct) / 100
    val partnerShare = if (partnerPct == 0) 0L else profit * partnerPct / 100

    Column(
        Modifier
            .fillMaxSize()
            .background(RefPaleBg)
    ) {
        RefSubHeader(tr(lang, "crops") + " & " + tr(lang, "partner"), theme = state.settings.theme, onBack = onBack)
        LazyColumn(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            item {
                Spacer(Modifier.height(10.dp))
                CropPhotoBanner(live)
            }
            item {
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f)) {
                        Text(live.name, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = RefDarkText)
                        if (live.variety.isNotBlank()) {
                            Text(live.variety, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = RefDarkText)
                        }
                    }
                    // Small icon-only actions, WhatsApp style — never big pills.
                    IconButton(onClick = { showEdit = true }) { Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(20.dp), tint = RefHeaderGreen) }
                    IconButton(
                        onClick = { confirmDeleteCrop = true }
                    ) { Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(20.dp), tint = RefError) }
                }
                Text(
                    "${tr(lang, "sowingDate")}: ${live.date} • ${tr(lang, "cropAge")}: ${live.ageDays} ${tr(lang, "days")}" +
                        if (live.plot.isNotBlank()) " • ${tr(lang, "plot")}: ${live.plot}" else "",
                    color = RefMuted, fontSize = 12.sp
                )
                if (live.quantity.isNotBlank()) {
                    Text("${tr(lang, "quantity")}: ${live.quantity}", color = RefMuted, fontSize = 12.sp)
                }
            }
            item {
                Spacer(Modifier.height(10.dp))
                Text(tr(lang, "ledger") + " (PKR)", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = RefDarkText)
                Spacer(Modifier.height(6.dp))
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(Modifier.padding(8.dp)) {
                        LedgerRow(Icons.Filled.Grass, tr(lang, "khad"), khad, Color(0xFFFFE8C7))
                        LedgerRow(Icons.Filled.WaterDrop, tr(lang, "pani"), pani, Color(0xFFE3F2FD))
                        if (spray > 0) LedgerRow(Icons.Filled.Eco, tr(lang, "spray"), spray, Color(0xFFF3E5F5))
                        LedgerRow(Icons.Filled.ReceiptLong, tr(lang, "kharcha"), kharcha, Color(0xFFEEEEEE))
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .background(RefProfitPillBg, RoundedCornerShape(10.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Filled.TrendingUp, contentDescription = null, tint = RefProfitText, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(tr(lang, "profit"), fontWeight = FontWeight.Bold, fontSize = 16.sp, color = RefDarkText) }
                            Text("+ " + pkr(profit), fontWeight = FontWeight.Bold, fontSize = 16.sp, color = RefProfitText)
                        }
                    }
                }
            }
            item {
                Spacer(Modifier.height(12.dp))
                Text(tr(lang, "partner"), fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = RefDarkText)
                Spacer(Modifier.height(6.dp))
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(Modifier.padding(12.dp)) {
                        if (live.partnerName.isNotBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Phone, contentDescription = null, tint = RefDarkText, modifier = Modifier.size(18.dp))
                                Column {
                                    Text(live.partnerName, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = RefDarkText)
                                    Text(live.partnerPhone, color = RefMuted, fontSize = 12.sp)
                                }
                            }
                        } else {
                            Text(tr(lang, "noPartner"), color = RefMuted, fontSize = 14.sp)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(tr(lang, "profitShare"), fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = RefDarkText)
                        Spacer(Modifier.height(6.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(25, 50, 75, 100).forEach { pct ->
                                val sel = partnerPct == pct
                                OutlinedButton(
                                    onClick = {
                                        partnerPct = pct
                                        vm.upsertCrop(live.copy(partnerPct = pct))
                                    },
                                    modifier = Modifier.weight(1f),
                                    colors = if (sel) ButtonDefaults.outlinedButtonColors(
                                        containerColor = RefHeaderGreen, contentColor = MaterialTheme.colorScheme.onPrimary
                                    ) else ButtonDefaults.outlinedButtonColors()
                                ) { Text("$pct%", fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal) }
                            }
                        }
                    }
                }
            }
            item {
                Spacer(Modifier.height(12.dp))
                Text(tr(lang, "automaticSplit"), fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = RefDarkText)
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Card(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = RefProfitPillBg),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${tr(lang, "myShare")} (${100 - partnerPct}%)", fontSize = 12.sp, color = RefMuted)
                            Text(pkr(myShare), fontWeight = FontWeight.Bold, fontSize = 16.sp, color = RefDarkText, maxLines = 1)
                        }
                    }
                    Card(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = RefProfitPillBg),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${tr(lang, "partnerShare")} ($partnerPct%)", fontSize = 12.sp, color = RefMuted)
                            Text(pkr(partnerShare), fontWeight = FontWeight.Bold, fontSize = 16.sp, color = RefDarkText, maxLines = 1)
                        }
                    }
                }
                Text(
                    tr(lang, "profitAutoCalc"),
                    color = RefMuted, fontSize = 12.sp,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
            item {
                GreenButton(tr(lang, "add")) { editEntry = null; kind = "KHAD"; label = ""; amount = ""; entryDate = todayStr(); entryError = false; showEntry = true }
            }
            if (live.entries.isEmpty()) {
                item { EmptyText(lang) }
            } else {
                cardGridItems(live.entries, perRow = state.settings.cardsPerRow, key = { it.id }) { e ->
                    val kindLabel = when (e.kind) {
                        "KHAD" -> tr(lang, "khad"); "PANI" -> tr(lang, "pani")
                        "BIKRI" -> tr(lang, "bikri"); "SPRAY" -> tr(lang, "spray")
                        else -> tr(lang, "kharcha")
                    }
                    // TEACHER FIX: this card also had no compact branch —
                    // RowLabelValue + 2×48dp icon buttons overflowed dense
                    // cells. (Note: the old VipCard wrapper is dropped here
                    // because DensityCard already renders the VipCard.)
                    DensityCard(
                        name = "$kindLabel — ${e.label}",
                        keyLine = pkr(e.amount),
                        onOpen = { editEntry = e; kind = e.kind; label = e.label; amount = e.amount.toString(); entryDate = e.date; entryError = false; showEntry = true },
                        onDelete = { deleteEntryId = e.id }
                    ) {
                        RowLabelValue("$kindLabel — ${e.label}", pkr(e.amount))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(e.date, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f), fontSize = 12.sp)
                            Row {
                                IconButton(onClick = { editEntry = e; kind = e.kind; label = e.label; amount = e.amount.toString(); entryDate = e.date; entryError = false; showEntry = true }) { Icon(Icons.Filled.Edit, contentDescription = tr(lang, "edit"), modifier = Modifier.size(20.dp), tint = RefHeaderGreen) }
                                IconButton(onClick = { deleteEntryId = e.id }) { Icon(Icons.Filled.Delete, contentDescription = tr(lang, "delete"), modifier = Modifier.size(20.dp), tint = RefError) }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(12.dp)) }
        }
    }
    if (showEntry) {
        CompactDialog(
            lang = lang,
            title = if (editEntry != null) tr(lang, "edit") else tr(lang, "add"),
            onDismiss = { showEntry = false },
            onSave = {
                val amt = amount.toLongOrNull() ?: 0L
                if (amt <= 0) { entryError = true; return@CompactDialog }
                entryError = false
                // No updateCropEntry exists: edit = delete old + add new with the same id.
                val entry = CropEntry(id = editEntry?.id ?: newId(), kind = kind, label = label.ifBlank { kind }, amount = amt, date = entryDate)
                if (editEntry != null) vm.deleteCropEntry(live.id, editEntry!!.id)
                vm.addCropEntry(live.id, entry)
                vm.showMessage(tr(lang, "saved"))
                editEntry = null
                showEntry = false
            }
        ) {
            if (entryError) Text(tr(lang, "invalidInput"), color = RefError, fontSize = 12.sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("KHAD" to tr(lang, "khad"), "PANI" to tr(lang, "pani"), "KHARCHA" to tr(lang, "kharcha"), "BIKRI" to tr(lang, "bikri"), "SPRAY" to tr(lang, "spray")).forEach { (k, l) ->
                    val sel = kind == k
                    OutlinedButton(
                        onClick = { kind = k },
                        modifier = Modifier.weight(1f),
                        colors = if (sel) ButtonDefaults.outlinedButtonColors(
                            containerColor = RefHeaderGreen, contentColor = MaterialTheme.colorScheme.onPrimary
                        ) else ButtonDefaults.outlinedButtonColors()
                    ) { Text(l, fontSize = 12.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal) }
                }
            }
            Field(tr(lang, "label"), label, { label = it })
            Field(tr(lang, "amount"), amount, { amount = normalizeDigits(it).filter { c -> c.isDigit() } }, number = true)
            DatePickerField(lang, tr(lang, "date"), entryDate) { entryDate = it }
        }
    }
    if (showEdit) CropFormDialog(vm, lang, live, onDismiss = { showEdit = false })
    deleteEntryId?.let { id ->
        ConfirmDeleteDialog(lang, onConfirm = { vm.deleteCropEntry(live.id, id); vm.showMessage(tr(lang, "deleted")); deleteEntryId = null }, onDismiss = { deleteEntryId = null })
    }
    if (confirmDeleteCrop) {
        ConfirmDeleteDialog(lang, onConfirm = { vm.deleteCrop(live.id); vm.showMessage(tr(lang, "deleted")); confirmDeleteCrop = false; onBack() }, onDismiss = { confirmDeleteCrop = false })
    }
}

@Composable
private fun LedgerRow(icon: ImageVector, label: String, amount: Long, iconBg: Color = Color(0xFFF1F8E9)) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) { Icon(icon, contentDescription = null, tint = RefDarkText, modifier = Modifier.size(18.dp)) }
            Spacer(Modifier.width(10.dp))
            Text(label, fontSize = 16.sp, color = RefDarkText)
        }
        Text("- " + pkr(amount), fontSize = 16.sp, color = RefDarkText)
    }
}

/**
 * Date field backed by a DatePickerDialog. The stored format stays
 * "yyyy-MM-dd", exactly as Models.todayStr() produces.
 */
@Composable
private fun DatePickerField(lang: String, label: String, value: String, onChange: (String) -> Unit) {
    val context = LocalContext.current
    Column(Modifier.fillMaxWidth()) {
        Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
        OutlinedButton(
            onClick = {
                val parts = value.split("-")
                val cal = Calendar.getInstance()
                val y = parts.getOrNull(0)?.toIntOrNull() ?: cal.get(Calendar.YEAR)
                val m = (parts.getOrNull(1)?.toIntOrNull() ?: (cal.get(Calendar.MONTH) + 1)) - 1
                val d = parts.getOrNull(2)?.toIntOrNull() ?: cal.get(Calendar.DAY_OF_MONTH)
                DatePickerDialog(context, { _, yy, mm, dd ->
                    onChange("%04d-%02d-%02d".format(yy, mm + 1, dd))
                }, y, m.coerceIn(0, 11), d.coerceIn(1, 31)).show()
            },
            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
        ) { Text(tr(lang, "pickDate") + ": " + value, fontSize = 14.sp) }
    }
}
