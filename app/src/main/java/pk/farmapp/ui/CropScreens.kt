package pk.farmapp.ui

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pk.farmapp.data.Crop
import pk.farmapp.data.CropEntry
import pk.farmapp.data.DesiCalendar
import pk.farmapp.data.FarmViewModel
import pk.farmapp.data.newId
import pk.farmapp.data.pkr
import pk.farmapp.data.todayStr
import pk.farmapp.data.tr
import pk.farmapp.ui.theme.RefDarkText
import pk.farmapp.ui.theme.RefHeaderGreen
import pk.farmapp.ui.theme.RefMuted
import pk.farmapp.ui.theme.RefPaleBg
import pk.farmapp.ui.theme.RefProfitPillBg
import pk.farmapp.ui.theme.RefProfitText

/**
 * Sabziyan list, screenshot 01 (Ch. Ahmed Farm): solid green profile
 * header, pill tabs, "Sabziyan • N items" + "This Month" chip, photo
 * cards with harvested line + green profit pill.
 */
@Composable
fun CropListScreen(
    vm: FarmViewModel,
    lang: String,
    pill: HomePill,
    onPill: (HomePill) -> Unit,
    onOpen: (String) -> Unit,
    onOpenUdhar: (String) -> Unit
) {
    val state by vm.state.collectAsState()
    var showAdd by remember { mutableStateOf(false) }
    var editTarget by remember { mutableStateOf<Crop?>(null) }
    var query by remember { mutableStateOf("") }
    var deleteId by remember { mutableStateOf<String?>(null) }
    var searchOpen by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .background(RefPaleBg)
    ) {
        RefProfileHeader(
            farmName = state.settings.farmName.ifBlank { tr(lang, "app") },
            subtitle = "${state.settings.village.ifBlank { "Punjab, Pakistan" }} • ${tr(lang, "activeToday")}",
            theme = state.settings.theme,
            photoUri = state.settings.profilePhotoUri,
            onSearch = { searchOpen = !searchOpen },
            onMenu = { }
        )
        HomePillTabs(pill, onPill, lang)
        if (pill != HomePill.SABZIYAN) {
            // Pill tabs switch the Home content; on the Fields screen a tap
            // on another pill just shows that section's empty state hint.
            Text(
                tr(lang, "tapToView"),
                color = RefMuted, fontSize = 14.sp,
                modifier = Modifier.padding(16.dp)
            )
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "${tr(lang, "crops")} • ${state.crops.size} items",
                fontWeight = FontWeight.Bold, fontSize = 22.sp, color = RefDarkText
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "☰ ${tr(lang, "thisMonth")}",
                    color = RefHeaderGreen, fontWeight = FontWeight.Bold, fontSize = 14.sp,
                    modifier = Modifier
                        .background(RefProfitPillBg, RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "+ ${tr(lang, "addEntry")}",
                    color = RefHeaderGreen, fontWeight = FontWeight.Bold, fontSize = 14.sp,
                    modifier = Modifier.clickable { editTarget = null; showAdd = true }
                )
            }
        }
        if (searchOpen) {
            Field(tr(lang, "search"), query, { query = it }, )
        }
        LazyColumn(Modifier.weight(1f)) {
            val list = state.crops.filter { it.name.contains(query, ignoreCase = true) || query.isBlank() }
            if (list.isEmpty()) item { EmptyText(lang) }
            items(list) { c ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                        .clickable { onOpen(c.id) },
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        CropPhotoThumb(c, size = 108.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(c.name, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = RefDarkText)
                            Text(
                                "${tr(lang, "harvested")}: ${c.date}" + if (c.quantity.isNotBlank()) " • ${c.quantity}" else "",
                                color = RefMuted, fontSize = 13.sp
                            )
                            Spacer(Modifier.height(6.dp))
                            ProfitPill(c.profit, c.profitPct)
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { editTarget = c; showAdd = true }) { Text("✏️", fontSize = 13.sp) }
                                OutlinedButton(onClick = { deleteId = c.id }) { Text("🗑️", fontSize = 13.sp) }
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
        ConfirmDeleteDialog(lang, onConfirm = { vm.deleteCrop(id); deleteId = null }, onDismiss = { deleteId = null })
    }
}

@Composable
fun CropFormDialog(vm: FarmViewModel, lang: String, existing: Crop?, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var variety by remember { mutableStateOf(existing?.variety ?: "") }
    var date by remember { mutableStateOf(existing?.date ?: todayStr()) }
    var plot by remember { mutableStateOf(existing?.plot ?: "") }
    var quantity by remember { mutableStateOf(existing?.quantity ?: "") }
    var profitPct by remember { mutableStateOf(existing?.profitPct?.toString() ?: "") }
    var photoUri by remember { mutableStateOf(existing?.photoUri ?: "") }
    var partnerName by remember { mutableStateOf(existing?.partnerName ?: "") }
    var partnerPhone by remember { mutableStateOf(existing?.partnerPhone ?: "") }
    var partnerPct by remember { mutableStateOf(existing?.partnerPct ?: 0) }
    val voiceLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val list = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            if (!list.isNullOrEmpty()) name = list[0]
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr(lang, "addCrop")) },
        text = {
            LazyColumn {
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(Modifier.weight(1f)) { Field(tr(lang, "cropName"), name, { name = it }) }
                        OutlinedButton(onClick = {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ur-PK")
                            }
                            voiceLauncher.launch(intent)
                        }) { Text("🎤") }
                    }
                    Field(tr(lang, "variety"), variety, { variety = it })
                    Field(tr(lang, "sowingDate"), date, { date = it })
                    Field(tr(lang, "plot"), plot, { plot = it })
                    Field(tr(lang, "quantity"), quantity, { quantity = it })
                    Text(tr(lang, "photo"), fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    // Gallery + camera: the photo is copied into private
                    // storage so it stays saved after a restart.
                    PhotoPickerRow(lang, photoUri, onPhotoChanged = { photoUri = it })
                    Spacer(Modifier.height(8.dp))
                    Text(tr(lang, "partner"), fontWeight = FontWeight.Bold)
                    Field(tr(lang, "name"), partnerName, { partnerName = it })
                    Field(tr(lang, "phone"), partnerPhone, { partnerPhone = it })
                    Text(tr(lang, "partnerPct"), fontWeight = FontWeight.Bold)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0, 25, 50, 75, 100).forEach { pct ->
                            OutlinedButton(
                                onClick = { partnerPct = pct },
                                modifier = Modifier.weight(1f)
                            ) { Text(if (pct == 0) "—" else "$pct%") }
                        }
                    }
                    if (partnerPct > 0) Text("✅ $partnerPct% — " + tr(lang, "partner"), color = Color(0xFF0B6B3A))
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (name.isNotBlank()) {
                    val crop = existing?.copy(
                        name = name, variety = variety, date = date, plot = plot,
                        quantity = quantity, profitPct = profitPct.toIntOrNull() ?: existing.profitPct,
                        photoUri = photoUri,
                        partnerName = partnerName, partnerPhone = partnerPhone, partnerPct = partnerPct
                    ) ?: Crop(
                        name = name, variety = variety, date = date, plot = plot,
                        quantity = quantity, profitPct = profitPct.toIntOrNull() ?: 0,
                        photoUri = photoUri, partnerName = partnerName,
                        partnerPhone = partnerPhone, partnerPct = partnerPct
                    )
                    vm.upsertCrop(crop)
                }
                onDismiss()
            }) { Text(tr(lang, "save")) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr(lang, "cancel")) } }
    )
}

/**
 * Vegetable & Partner Details, screenshot 02: big photo banner, Save /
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
                        Text(live.name, fontWeight = FontWeight.Bold, fontSize = 26.sp, color = RefDarkText)
                        if (live.variety.isNotBlank()) {
                            Text(live.variety, fontWeight = FontWeight.Bold, fontSize = 24.sp, color = RefDarkText)
                        }
                    }
                    OutlinedButton(onClick = { showEdit = true }) { Text("💾 " + tr(lang, "save"), fontSize = 15.sp) }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = { confirmDeleteCrop = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFB3261E))
                    ) { Text("🗑️ " + tr(lang, "delete"), fontSize = 15.sp) }
                }
                Text(
                    "${tr(lang, "sowingDate")}: ${live.date} • ${tr(lang, "cropAge")}: ${live.ageDays} ${tr(lang, "days")}" +
                        if (live.plot.isNotBlank()) " • ${tr(lang, "plot")}: ${live.plot}" else "",
                    color = RefMuted, fontSize = 13.sp
                )
                if (live.quantity.isNotBlank()) {
                    Text("${tr(lang, "quantity")}: ${live.quantity}", color = RefMuted, fontSize = 13.sp)
                }
            }
            item {
                Spacer(Modifier.height(10.dp))
                Text("🧾 " + tr(lang, "ledger") + " (PKR)", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = RefDarkText)
                Spacer(Modifier.height(6.dp))
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Column(Modifier.padding(8.dp)) {
                        LedgerRow("🟠", tr(lang, "khad"), khad, Color(0xFFFFE8C7))
                        LedgerRow("💧", tr(lang, "pani"), pani, Color(0xFFE3F2FD))
                        if (spray > 0) LedgerRow("🧴", tr(lang, "spray"), spray, Color(0xFFF3E5F5))
                        LedgerRow("🧾", tr(lang, "kharcha"), kharcha, Color(0xFFEEEEEE))
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .background(RefProfitPillBg, RoundedCornerShape(10.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("📈 " + tr(lang, "profit"), fontWeight = FontWeight.Bold, fontSize = 18.sp, color = RefDarkText)
                            Text("+ " + pkr(profit), fontWeight = FontWeight.Bold, fontSize = 18.sp, color = RefProfitText)
                        }
                    }
                }
            }
            item {
                Spacer(Modifier.height(12.dp))
                Text("👥 " + tr(lang, "partner"), fontWeight = FontWeight.Bold, fontSize = 20.sp, color = RefDarkText)
                Spacer(Modifier.height(6.dp))
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Column(Modifier.padding(14.dp)) {
                        if (live.partnerName.isNotBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("📞 ", fontSize = 20.sp)
                                Column {
                                    Text(live.partnerName + " ✅", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = RefDarkText)
                                    Text(live.partnerPhone, color = RefMuted, fontSize = 14.sp)
                                }
                            }
                        } else {
                            Text(tr(lang, "noPartner"), color = RefMuted, fontSize = 14.sp)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(tr(lang, "profitShare"), fontWeight = FontWeight.Bold, fontSize = 17.sp, color = RefDarkText)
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
                                        containerColor = RefHeaderGreen, contentColor = Color.White
                                    ) else ButtonDefaults.outlinedButtonColors()
                                ) { Text("$pct%", fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal) }
                            }
                        }
                    }
                }
            }
            item {
                Spacer(Modifier.height(12.dp))
                Text("⚖️ " + tr(lang, "automaticSplit"), fontWeight = FontWeight.Bold, fontSize = 20.sp, color = RefDarkText)
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Card(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = RefProfitPillBg),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                    ) {
                        Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${tr(lang, "myShare")} (${100 - partnerPct}%)", fontSize = 13.sp, color = RefMuted)
                            Text(pkr(myShare), fontWeight = FontWeight.Bold, fontSize = 24.sp, color = RefDarkText)
                        }
                    }
                    Card(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = RefProfitPillBg),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                    ) {
                        Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${tr(lang, "partnerShare")} ($partnerPct%)", fontSize = 13.sp, color = RefMuted)
                            Text(pkr(partnerShare), fontWeight = FontWeight.Bold, fontSize = 24.sp, color = RefDarkText)
                        }
                    }
                }
                Text(
                    "ⓘ Profit auto-calculated based on selected share. Updates when ledger changes.",
                    color = RefMuted, fontSize = 12.sp,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
            item {
                GreenButton(tr(lang, "add")) { kind = "KHAD"; label = ""; amount = ""; entryDate = todayStr(); showEntry = true }
            }
            if (live.entries.isEmpty()) {
                item { EmptyText(lang) }
            } else {
                items(live.entries) { e ->
                    val kindLabel = when (e.kind) {
                        "KHAD" -> tr(lang, "khad"); "PANI" -> tr(lang, "pani")
                        "BIKRI" -> tr(lang, "bikri"); "SPRAY" -> tr(lang, "spray")
                        else -> tr(lang, "kharcha")
                    }
                    VipCard {
                        RowLabelValue("$kindLabel — ${e.label}", pkr(e.amount))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(e.date, color = Color.Gray, fontSize = 13.sp)
                            OutlinedButton(onClick = { deleteEntryId = e.id }) { Text("🗑️") }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(12.dp)) }
        }
    }
    if (showEntry) {
        AlertDialog(
            onDismissRequest = { showEntry = false },
            title = { Text(tr(lang, "add")) },
            text = {
                Column {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("KHAD" to tr(lang, "khad"), "PANI" to tr(lang, "pani"), "KHARCHA" to tr(lang, "kharcha"), "BIKRI" to tr(lang, "bikri"), "SPRAY" to tr(lang, "spray")).forEach { (k, l) ->
                            OutlinedButton(onClick = { kind = k }, modifier = Modifier.weight(1f)) { Text(l, fontSize = 11.sp) }
                        }
                    }
                    Field(tr(lang, "label"), label, { label = it })
                    Field(tr(lang, "amount"), amount, { amount = it.filter { c -> c.isDigit() } }, number = true)
                    Field(tr(lang, "date"), entryDate, { entryDate = it })
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amt = amount.toLongOrNull() ?: 0L
                    if (amt > 0) vm.addCropEntry(live.id, CropEntry(kind = kind, label = label.ifBlank { kind }, amount = amt, date = entryDate))
                    showEntry = false
                }) { Text(tr(lang, "save")) }
            },
            dismissButton = { TextButton(onClick = { showEntry = false }) { Text(tr(lang, "cancel")) } }
        )
    }
    if (showEdit) CropFormDialog(vm, lang, live, onDismiss = { showEdit = false })
    deleteEntryId?.let { id ->
        ConfirmDeleteDialog(lang, onConfirm = { vm.deleteCropEntry(live.id, id); deleteEntryId = null }, onDismiss = { deleteEntryId = null })
    }
    if (confirmDeleteCrop) {
        ConfirmDeleteDialog(lang, onConfirm = { vm.deleteCrop(live.id); confirmDeleteCrop = false; onBack() }, onDismiss = { confirmDeleteCrop = false })
    }
}

@Composable
private fun LedgerRow(icon: String, label: String, amount: Long, iconBg: Color = Color(0xFFF1F8E9)) {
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
            ) { Text(icon, fontSize = 17.sp) }
            Spacer(Modifier.width(10.dp))
            Text(label, fontSize = 17.sp, color = RefDarkText)
        }
        Text("- " + pkr(amount), fontSize = 17.sp, color = RefDarkText)
    }
}
