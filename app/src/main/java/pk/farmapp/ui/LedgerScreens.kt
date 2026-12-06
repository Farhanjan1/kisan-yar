package pk.farmapp.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Calendar
import pk.farmapp.data.FarmViewModel
import pk.farmapp.data.Tubewell
import pk.farmapp.data.UdharContact
import pk.farmapp.data.UdharTx
import pk.farmapp.data.pkr
import pk.farmapp.data.todayStr
import pk.farmapp.data.tr
import pk.farmapp.ui.theme.RefError
import pk.farmapp.ui.theme.RefHeaderGreen

@Composable
fun UdharListScreen(vm: FarmViewModel, lang: String, onOpen: (String) -> Unit) {
    val state by vm.state.collectAsState()
    var showAdd by remember { mutableStateOf(false) }
    var editTarget by remember { mutableStateOf<UdharContact?>(null) }
    var query by remember { mutableStateOf("") }
    var deleteId by remember { mutableStateOf<String?>(null) }
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().padding(12.dp)) {
        VipHeader(tr(lang, "udhar"), "", state.settings.theme)
        Spacer(Modifier.height(10.dp))
        Field(tr(lang, "search"), query, { query = it })
        GreenButton(tr(lang, "addUdhar")) {
            editTarget = null; name = ""; phone = ""; error = false; showAdd = true
        }
        VipCard {
            listOf(
                tr(lang, "diya") to pkr(state.udharDena),
                tr(lang, "liya") to pkr(state.udharLena),
                tr(lang, "balance") to pkr(state.udharDena - state.udharLena)
            ).forEach { (label, amount) ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(label, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f), fontSize = 14.sp)
                    Text(amount, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
        LazyColumn(Modifier.weight(1f)) {
            // #6: only the active farm's contacts (totals above already
            // filter via AppState.udharDena/udharLena).
            val list = state.udhar.filter {
                it.farmId == state.settings.activeFarmId &&
                    (it.name.contains(query, ignoreCase = true) || query.isBlank())
            }
            if (list.isEmpty()) item { EmptyText(lang) }
            cardGridItems(list, perRow = state.settings.cardsPerRow, key = { it.id }) { c ->
                // Card size + cards per row (Settings): TEACHER FIX — this
                // list had NO compact branch, so at 4+ per row the full
                // layout + 48dp icon buttons drew outside the narrow card.
                val cs = LocalCardSizes.current
                DensityCard(
                    name = c.name,
                    keyLine = pkr(c.balance),
                    onOpen = { onOpen(c.id) },
                    onEdit = { editTarget = c; name = c.name; phone = c.phone; error = false; showAdd = true },
                    onDelete = { deleteId = c.id }
                ) {
                    Text(c.name, fontWeight = FontWeight.Bold, fontSize = cs.titleSp.sp)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(c.phone, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f), fontSize = cs.bodySp.sp, modifier = Modifier.weight(1f))
                        Text(pkr(c.balance), fontWeight = FontWeight.Bold, fontSize = cs.titleSp.sp, color = MaterialTheme.colorScheme.onSurface)
                    }
                    Text(
                        if (c.balance >= 0) tr(lang, "diya") + ": " + pkr(c.diya) else tr(lang, "liya") + ": " + pkr(c.liya),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f), fontSize = cs.bodySp.sp
                    )
                    // Small icon-only actions, WhatsApp style — never big pills.
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(onClick = { editTarget = c; name = c.name; phone = c.phone; error = false; showAdd = true }) {
                            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(20.dp), tint = RefHeaderGreen)
                        }
                        IconButton(onClick = { deleteId = c.id }) { Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(20.dp), tint = RefError) }
                    }
                }
            }
        }
    }
    if (showAdd) {
        CompactDialog(
            lang = lang,
            title = if (editTarget != null) tr(lang, "edit") else tr(lang, "addUdhar"),
            onDismiss = { showAdd = false },
            onSave = {
                if (name.isBlank()) { error = true; return@CompactDialog }
                error = false
                val c = editTarget?.copy(name = name, phone = phone)
                    ?: UdharContact(name = name, phone = phone)
                vm.upsertUdhar(c)
                vm.showMessage(tr(lang, "saved"))
                showAdd = false
            }
        ) {
            if (error) Text(tr(lang, "invalidInput"), color = RefError, fontSize = 12.sp)
            Field(tr(lang, "name"), name, { name = it })
            Field(tr(lang, "phone"), phone, { phone = it })
        }
    }
    deleteId?.let { id ->
        ConfirmDeleteDialog(lang, onConfirm = { vm.deleteUdhar(id); vm.showMessage(tr(lang, "deleted")); deleteId = null }, onDismiss = { deleteId = null })
    }
}

@Composable
fun UdharDetailScreen(vm: FarmViewModel, lang: String, contact: UdharContact, shareText: (String) -> Unit, onBack: () -> Unit) {
    val state by vm.state.collectAsState()
    val live = state.udhar.firstOrNull { it.id == contact.id } ?: contact
    var showTx by remember { mutableStateOf(false) }
    var txType by remember { mutableStateOf("DIYA") }
    var amount by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(todayStr()) }
    var note by remember { mutableStateOf("") }
    var deleteTxId by remember { mutableStateOf<String?>(null) }
    var editTx by remember { mutableStateOf<UdharTx?>(null) }
    var txError by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().padding(12.dp)) {
        VipHeader(live.name, live.phone, state.settings.theme)
        Spacer(Modifier.height(10.dp))
        VipCard {
            listOf(
                tr(lang, "diya") to pkr(live.diya),
                tr(lang, "liya") to pkr(live.liya),
                tr(lang, "balance") to pkr(live.balance)
            ).forEach { (label, amount) ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(label, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f), fontSize = 14.sp)
                    Text(amount, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
        // Small icon-only actions, WhatsApp style — never big pills.
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Filled.Delete, contentDescription = tr(lang, "delete"), modifier = Modifier.size(20.dp), tint = RefError) }
            IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, contentDescription = tr(lang, "cancel"), modifier = Modifier.size(20.dp)) }
        }
        GreenButton(tr(lang, "add")) { editTx = null; txType = "DIYA"; amount = ""; date = todayStr(); note = ""; txError = false; showTx = true }
        GoldButton(tr(lang, "share")) {
            val receipt = StringBuilder()
            receipt.append(live.name).append(" (").append(live.phone).append(")\n")
            receipt.append(tr(lang, "diya")).append(": ").append(pkr(live.diya)).append("\n")
            receipt.append(tr(lang, "liya")).append(": ").append(pkr(live.liya)).append("\n")
            receipt.append(tr(lang, "balance")).append(": ").append(pkr(live.balance)).append("\n")
            live.tx.forEach { t ->
                receipt.append(t.date).append(" — ")
                    .append(if (t.type == "DIYA") tr(lang, "diya") else tr(lang, "liya"))
                    .append(": ").append(pkr(t.amount)).append("\n")
            }
            shareText(receipt.toString())
        }
        LazyColumn(Modifier.weight(1f)) {
            if (live.tx.isEmpty()) item { EmptyText(lang) }
            cardGridItems(live.tx.sortedByDescending { it.date }, perRow = state.settings.cardsPerRow, key = { it.id }) { t ->
                val cs = LocalCardSizes.current
                DensityCard(
                    name = (if (t.type == "DIYA") tr(lang, "diya") else tr(lang, "liya")) + if (t.note.isNotBlank()) " — ${t.note}" else "",
                    keyLine = "${t.date} • ${pkr(t.amount)}",
                    onOpen = { editTx = t; txType = t.type; amount = t.amount.toString(); date = t.date; note = t.note; txError = false; showTx = true },
                    onDelete = { deleteTxId = t.id }
                ) {
                    RowLabelValue(
                        (if (t.type == "DIYA") tr(lang, "diya") else tr(lang, "liya")) + if (t.note.isNotBlank()) " — ${t.note}" else "",
                        pkr(t.amount)
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(t.date, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f), fontSize = cs.bodySp.sp)
                        Row {
                            IconButton(onClick = { editTx = t; txType = t.type; amount = t.amount.toString(); date = t.date; note = t.note; txError = false; showTx = true }) { Icon(Icons.Filled.Edit, contentDescription = tr(lang, "edit"), modifier = Modifier.size(20.dp), tint = RefHeaderGreen) }
                            IconButton(onClick = { deleteTxId = t.id }) { Icon(Icons.Filled.Delete, contentDescription = tr(lang, "delete"), modifier = Modifier.size(20.dp), tint = RefError) }
                        }
                    }
                }
            }
        }
    }
    if (showTx) {
        CompactDialog(
            lang = lang,
            title = if (editTx != null) tr(lang, "edit") else tr(lang, "add"),
            onDismiss = { showTx = false },
            onSave = {
                val amt = amount.toLongOrNull() ?: 0L
                if (amt <= 0) { txError = true; return@CompactDialog }
                txError = false
                // No update function for a single tx: edit replaces the
                // tx with the same id inside the contact's list.
                val updated = if (editTx != null) {
                    live.tx.map { if (it.id == editTx!!.id) UdharTx(id = editTx!!.id, type = txType, amount = amt, date = date, note = note) else it }
                } else {
                    live.tx + UdharTx(type = txType, amount = amt, date = date, note = note)
                }
                vm.upsertUdhar(live.copy(tx = updated))
                vm.showMessage(tr(lang, "saved"))
                editTx = null
                showTx = false
            }
        ) {
            if (txError) Text(tr(lang, "invalidInput"), color = RefError, fontSize = 12.sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { txType = "DIYA" },
                    modifier = Modifier.weight(1f),
                    colors = if (txType == "DIYA") ButtonDefaults.outlinedButtonColors(
                        containerColor = RefHeaderGreen, contentColor = MaterialTheme.colorScheme.onPrimary
                    ) else ButtonDefaults.outlinedButtonColors()
                ) { Text(tr(lang, "diya"), fontWeight = if (txType == "DIYA") FontWeight.Bold else FontWeight.Normal) }
                OutlinedButton(
                    onClick = { txType = "LIYA" },
                    modifier = Modifier.weight(1f),
                    colors = if (txType == "LIYA") ButtonDefaults.outlinedButtonColors(
                        containerColor = RefHeaderGreen, contentColor = MaterialTheme.colorScheme.onPrimary
                    ) else ButtonDefaults.outlinedButtonColors()
                ) { Text(tr(lang, "liya"), fontWeight = if (txType == "LIYA") FontWeight.Bold else FontWeight.Normal) }
            }
            Field(tr(lang, "amount"), amount, { amount = normalizeDigits(it).filter { c -> c.isDigit() } }, number = true)
            DatePickerField(lang, tr(lang, "date"), date) { date = it }
            Field(tr(lang, "note"), note, { note = it })
        }
    }
    deleteTxId?.let { id ->
        ConfirmDeleteDialog(lang, onConfirm = {
            vm.upsertUdhar(live.copy(tx = live.tx.filter { it.id != id })); vm.showMessage(tr(lang, "deleted")); deleteTxId = null
        }, onDismiss = { deleteTxId = null })
    }
    if (confirmDelete) {
        ConfirmDeleteDialog(lang, onConfirm = { vm.deleteUdhar(live.id); vm.showMessage(tr(lang, "deleted")); confirmDelete = false; onBack() }, onDismiss = { confirmDelete = false })
    }
}

@Composable
fun TubewellScreen(vm: FarmViewModel, lang: String, shareText: (String) -> Unit) {
    val state by vm.state.collectAsState()
    var showAdd by remember { mutableStateOf(false) }
    var editTarget by remember { mutableStateOf<Tubewell?>(null) }
    var customer by remember { mutableStateOf("") }
    var rate by remember { mutableStateOf("") }
    var startDate by remember { mutableStateOf(todayStr()) }
    var startTime by remember { mutableStateOf("10:00") }
    var endDate by remember { mutableStateOf(todayStr()) }
    var endTime by remember { mutableStateOf("11:00") }
    var deleteId by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf(false) }

    fun openForm(t: Tubewell?) {
        editTarget = t
        customer = t?.customer ?: ""
        rate = t?.ratePerHour?.toString() ?: ""
        startDate = t?.startDate ?: todayStr()
        startTime = t?.startTime ?: "10:00"
        endDate = t?.endDate ?: todayStr()
        endTime = t?.endTime ?: "11:00"
        error = false
        showAdd = true
    }

    Column(Modifier.fillMaxSize().padding(12.dp)) {
        VipHeader(tr(lang, "tubewell"), "", state.settings.theme)
        Spacer(Modifier.height(10.dp))
        GreenButton(tr(lang, "addTubewell")) { openForm(null) }
        // #6: only the active farm's entries.
        val farmTubewells = state.tubewells.filter { it.farmId == state.settings.activeFarmId }
        LazyColumn(Modifier.weight(1f)) {
            if (farmTubewells.isEmpty()) item { EmptyText(lang) }
            cardGridItems(farmTubewells.sortedByDescending { it.startDate + it.startTime }, perRow = state.settings.cardsPerRow, key = { it.id }) { t ->
                val cs = LocalCardSizes.current
                // TEACHER FIX: no compact branch before — 5 RowLabelValues +
                // 3 icon buttons overflowed every dense cell. Share stays
                // only at 2-3 per row (full layout); Edit/Delete stay at all
                // densities (tap = edit, small delete icon on the card).
                DensityCard(
                    name = t.customer,
                    keyLine = "${tr(lang, "totalBill")}: ${pkr(t.bill)}",
                    onOpen = { openForm(t) },
                    onDelete = { deleteId = t.id }
                ) {
                    Text(t.customer, fontWeight = FontWeight.Bold, fontSize = cs.titleSp.sp)
                    RowLabelValue(tr(lang, "ratePerHour"), pkr(t.ratePerHour))
                    RowLabelValue(tr(lang, "start"), "${t.startDate} ${t.startTime}")
                    RowLabelValue(tr(lang, "end"), "${t.endDate} ${t.endTime}")
                    RowLabelValue(tr(lang, "hours"), "%.1f".format(t.hours))
                    RowLabelValue(tr(lang, "totalBill"), pkr(t.bill))
                    // Small icon-only actions, WhatsApp style — never big pills.
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(onClick = { openForm(t) }) { Icon(Icons.Filled.Edit, contentDescription = tr(lang, "edit"), modifier = Modifier.size(20.dp), tint = RefHeaderGreen) }
                        IconButton(onClick = { deleteId = t.id }) { Icon(Icons.Filled.Delete, contentDescription = tr(lang, "delete"), modifier = Modifier.size(20.dp), tint = RefError) }
                        IconButton(onClick = {
                            shareText(
                                "${t.customer}\n${tr(lang, "ratePerHour")}: ${pkr(t.ratePerHour)}\n" +
                                    "${tr(lang, "start")}: ${t.startDate} ${t.startTime}\n" +
                                    "${tr(lang, "end")}: ${t.endDate} ${t.endTime}\n" +
                                    "${tr(lang, "hours")}: ${"%.1f".format(t.hours)}\n" +
                                    "${tr(lang, "totalBill")}: ${pkr(t.bill)}"
                            )
                        }) { Icon(Icons.Filled.Share, contentDescription = tr(lang, "share"), modifier = Modifier.size(20.dp), tint = RefHeaderGreen) }
                    }
                }
            }
        }
    }
    if (showAdd) {
        val preview = Tubewell(
            customer = customer, ratePerHour = rate.toLongOrNull() ?: 0L,
            startDate = startDate, startTime = startTime, endDate = endDate, endTime = endTime
        )
        CompactDialog(
            lang = lang,
            title = if (editTarget != null) tr(lang, "edit") else tr(lang, "addTubewell"),
            onDismiss = { showAdd = false },
            onSave = {
                if (customer.isBlank() || (rate.toLongOrNull() ?: 0L) <= 0L) { error = true; return@CompactDialog }
                error = false
                val t = editTarget?.copy(
                    customer = customer, ratePerHour = rate.toLongOrNull() ?: 0L,
                    startDate = startDate, startTime = startTime, endDate = endDate, endTime = endTime
                ) ?: Tubewell(
                    customer = customer, ratePerHour = rate.toLongOrNull() ?: 0L,
                    startDate = startDate, startTime = startTime, endDate = endDate, endTime = endTime
                )
                vm.upsertTubewell(t)
                vm.showMessage(tr(lang, "saved"))
                showAdd = false
            }
        ) {
            if (error) Text(tr(lang, "invalidInput"), color = RefError, fontSize = 12.sp)
            Field(tr(lang, "customer"), customer, { customer = it })
            Field(tr(lang, "ratePerHour"), rate, { rate = normalizeDigits(it).filter { c -> c.isDigit() } }, number = true)
            // Start date+time and end date+time side by side (design v10).
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) { DatePickerField(lang, tr(lang, "start") + " — " + tr(lang, "date"), startDate, compact = true) { startDate = it } }
                Column(Modifier.weight(1f)) { TimePickerField(lang, tr(lang, "startTime"), startTime, compact = true) { startTime = it } }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) { DatePickerField(lang, tr(lang, "end") + " — " + tr(lang, "date"), endDate, compact = true) { endDate = it } }
                Column(Modifier.weight(1f)) { TimePickerField(lang, tr(lang, "endTime"), endTime, compact = true) { endTime = it } }
            }
            Text(
                "${"%.1f".format(preview.hours)} ${tr(lang, "hours")}  •  ${tr(lang, "totalBill")}: ${pkr(preview.bill)}",
                fontWeight = FontWeight.Bold, fontSize = 14.sp
            )
        }
    }
    deleteId?.let { id ->
        ConfirmDeleteDialog(lang, onConfirm = { vm.deleteTubewell(id); vm.showMessage(tr(lang, "deleted")); deleteId = null }, onDismiss = { deleteId = null })
    }
}

/**
 * Date field backed by a DatePickerDialog. The stored format stays
 * "yyyy-MM-dd", exactly as Models.todayStr() produces.
 */
@Composable
private fun DatePickerField(lang: String, label: String, value: String, compact: Boolean = false, onChange: (String) -> Unit) {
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
        ) { Text(if (compact) value else tr(lang, "pickDate") + ": " + value, fontSize = 14.sp) }
    }
}

/**
 * Time field backed by a TimePickerDialog. The stored format stays
 * "HH:mm" (24-hour), exactly as Models.nowTimeStr() produces.
 */
@Composable
private fun TimePickerField(lang: String, label: String, value: String, compact: Boolean = false, onChange: (String) -> Unit) {
    val context = LocalContext.current
    Column(Modifier.fillMaxWidth()) {
        Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
        OutlinedButton(
            onClick = {
                val parts = value.split(":")
                val h = parts.getOrNull(0)?.toIntOrNull() ?: 10
                val min = parts.getOrNull(1)?.toIntOrNull() ?: 0
                TimePickerDialog(context, { _, hh, mm ->
                    onChange("%02d:%02d".format(hh, mm))
                }, h.coerceIn(0, 23), min.coerceIn(0, 59), true).show()
            },
            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
        ) { Text(if (compact) value else tr(lang, "pickTime") + ": " + value, fontSize = 14.sp) }
    }
}
