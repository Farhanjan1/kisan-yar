package pk.farmapp.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pk.farmapp.data.FarmViewModel
import pk.farmapp.data.Tubewell
import pk.farmapp.data.UdharContact
import pk.farmapp.data.UdharTx
import pk.farmapp.data.newId
import pk.farmapp.data.pkr
import pk.farmapp.data.todayStr
import pk.farmapp.data.tr

@Composable
fun UdharListScreen(vm: FarmViewModel, lang: String, onOpen: (String) -> Unit) {
    val state by vm.state.collectAsState()
    var showAdd by remember { mutableStateOf(false) }
    var editTarget by remember { mutableStateOf<UdharContact?>(null) }
    var query by remember { mutableStateOf("") }
    var deleteId by remember { mutableStateOf<String?>(null) }
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }

    Column(Modifier.fillMaxSize().padding(12.dp)) {
        VipHeader(tr(lang, "udhar"), "", state.settings.theme)
        Spacer(Modifier.height(10.dp))
        Field(tr(lang, "search"), query, { query = it })
        GreenButton(tr(lang, "addUdhar")) {
            editTarget = null; name = ""; phone = ""; showAdd = true
        }
        VipCard {
            RowLabelValue(tr(lang, "diya"), pkr(state.udharDena))
            RowLabelValue(tr(lang, "liya"), pkr(state.udharLena))
            RowLabelValue(tr(lang, "balance"), pkr(state.udharDena - state.udharLena))
        }
        LazyColumn(Modifier.weight(1f)) {
            val list = state.udhar.filter { it.name.contains(query, ignoreCase = true) || query.isBlank() }
            if (list.isEmpty()) item { EmptyText(lang) }
            items(list) { c ->
                VipCard(onClick = { onOpen(c.id) }) {
                    Text("📒 ${c.name}", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    RowLabelValue(c.phone, pkr(c.balance))
                    Text(
                        if (c.balance >= 0) tr(lang, "diya") + ": " + pkr(c.diya) else tr(lang, "liya") + ": " + pkr(c.liya),
                        color = Color.Gray, fontSize = 13.sp
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { editTarget = c; name = c.name; phone = c.phone; showAdd = true }) {
                            Text("✏️ " + tr(lang, "edit"))
                        }
                        OutlinedButton(onClick = { deleteId = c.id }) { Text("🗑️ " + tr(lang, "delete")) }
                    }
                }
            }
        }
    }
    if (showAdd) {
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text(tr(lang, "addUdhar")) },
            text = {
                Column {
                    Field(tr(lang, "name"), name, { name = it })
                    Field(tr(lang, "phone"), phone, { phone = it })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        val c = editTarget?.copy(name = name, phone = phone)
                            ?: UdharContact(name = name, phone = phone)
                        vm.upsertUdhar(c)
                    }
                    showAdd = false
                }) { Text(tr(lang, "save")) }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text(tr(lang, "cancel")) } }
        )
    }
    deleteId?.let { id ->
        ConfirmDeleteDialog(lang, onConfirm = { vm.deleteUdhar(id); deleteId = null }, onDismiss = { deleteId = null })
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
    var confirmDelete by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().padding(12.dp)) {
        VipHeader(live.name, live.phone, state.settings.theme)
        Spacer(Modifier.height(10.dp))
        VipCard {
            RowLabelValue(tr(lang, "diya"), pkr(live.diya))
            RowLabelValue(tr(lang, "liya"), pkr(live.liya))
            RowLabelValue(tr(lang, "balance"), pkr(live.balance))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { confirmDelete = true }, modifier = Modifier.weight(1f)) { Text("🗑️ " + tr(lang, "delete")) }
            OutlinedButton(onClick = onBack, modifier = Modifier.weight(1f)) { Text("←") }
        }
        GreenButton(tr(lang, "add")) { txType = "DIYA"; amount = ""; date = todayStr(); note = ""; showTx = true }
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
            items(live.tx.sortedByDescending { it.date }) { t ->
                VipCard {
                    RowLabelValue(
                        (if (t.type == "DIYA") tr(lang, "diya") else tr(lang, "liya")) + if (t.note.isNotBlank()) " — ${t.note}" else "",
                        pkr(t.amount)
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(t.date, color = Color.Gray, fontSize = 13.sp)
                        OutlinedButton(onClick = { deleteTxId = t.id }) { Text("🗑️") }
                    }
                }
            }
        }
    }
    if (showTx) {
        AlertDialog(
            onDismissRequest = { showTx = false },
            title = { Text(tr(lang, "add")) },
            text = {
                Column {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { txType = "DIYA" }, modifier = Modifier.weight(1f)) { Text(tr(lang, "diya")) }
                        OutlinedButton(onClick = { txType = "LIYA" }, modifier = Modifier.weight(1f)) { Text(tr(lang, "liya")) }
                    }
                    Field(tr(lang, "amount"), amount, { amount = it.filter { c -> c.isDigit() } }, number = true)
                    Field(tr(lang, "date"), date, { date = it })
                    Field(tr(lang, "note"), note, { note = it })
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amt = amount.toLongOrNull() ?: 0L
                    if (amt > 0) {
                        vm.upsertUdhar(live.copy(tx = live.tx + UdharTx(type = txType, amount = amt, date = date, note = note)))
                    }
                    showTx = false
                }) { Text(tr(lang, "save")) }
            },
            dismissButton = { TextButton(onClick = { showTx = false }) { Text(tr(lang, "cancel")) } }
        )
    }
    deleteTxId?.let { id ->
        ConfirmDeleteDialog(lang, onConfirm = {
            vm.upsertUdhar(live.copy(tx = live.tx.filter { it.id != id })); deleteTxId = null
        }, onDismiss = { deleteTxId = null })
    }
    if (confirmDelete) {
        ConfirmDeleteDialog(lang, onConfirm = { vm.deleteUdhar(live.id); confirmDelete = false; onBack() }, onDismiss = { confirmDelete = false })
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

    fun openForm(t: Tubewell?) {
        editTarget = t
        customer = t?.customer ?: ""
        rate = t?.ratePerHour?.toString() ?: ""
        startDate = t?.startDate ?: todayStr()
        startTime = t?.startTime ?: "10:00"
        endDate = t?.endDate ?: todayStr()
        endTime = t?.endTime ?: "11:00"
        showAdd = true
    }

    Column(Modifier.fillMaxSize().padding(12.dp)) {
        VipHeader(tr(lang, "tubewell"), "", state.settings.theme)
        Spacer(Modifier.height(10.dp))
        GreenButton(tr(lang, "addTubewell")) { openForm(null) }
        LazyColumn(Modifier.weight(1f)) {
            if (state.tubewells.isEmpty()) item { EmptyText(lang) }
            items(state.tubewells.sortedByDescending { it.startDate + it.startTime }) { t ->
                VipCard {
                    Text("💧 ${t.customer}", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    RowLabelValue(tr(lang, "ratePerHour"), pkr(t.ratePerHour))
                    RowLabelValue(tr(lang, "start"), "${t.startDate} ${t.startTime}")
                    RowLabelValue(tr(lang, "end"), "${t.endDate} ${t.endTime}")
                    RowLabelValue(tr(lang, "hours"), "%.1f".format(t.hours))
                    RowLabelValue(tr(lang, "totalBill"), pkr(t.bill))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { openForm(t) }) { Text("✏️") }
                        OutlinedButton(onClick = { deleteId = t.id }) { Text("🗑️") }
                        OutlinedButton(onClick = {
                            shareText(
                                "${t.customer}\n${tr(lang, "ratePerHour")}: ${pkr(t.ratePerHour)}\n" +
                                    "${tr(lang, "start")}: ${t.startDate} ${t.startTime}\n" +
                                    "${tr(lang, "end")}: ${t.endDate} ${t.endTime}\n" +
                                    "${tr(lang, "hours")}: ${"%.1f".format(t.hours)}\n" +
                                    "${tr(lang, "totalBill")}: ${pkr(t.bill)}"
                            )
                        }) { Text("📤 " + tr(lang, "share")) }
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
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text(tr(lang, "addTubewell")) },
            text = {
                Column {
                    Field(tr(lang, "customer"), customer, { customer = it })
                    Field(tr(lang, "ratePerHour"), rate, { rate = it.filter { c -> c.isDigit() } }, number = true)
                    Field(tr(lang, "start") + " — " + tr(lang, "date"), startDate, { startDate = it })
                    Field(tr(lang, "startTime"), startTime, { startTime = it })
                    Field(tr(lang, "end") + " — " + tr(lang, "date"), endDate, { endDate = it })
                    Field(tr(lang, "endTime"), endTime, { endTime = it })
                    Text(
                        "⏱ ${"%.1f".format(preview.hours)} ${tr(lang, "hours")}  •  ${tr(lang, "totalBill")}: ${pkr(preview.bill)}",
                        fontWeight = FontWeight.Bold, fontSize = 16.sp
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (customer.isNotBlank()) {
                        val t = editTarget?.copy(
                            customer = customer, ratePerHour = rate.toLongOrNull() ?: 0L,
                            startDate = startDate, startTime = startTime, endDate = endDate, endTime = endTime
                        ) ?: Tubewell(
                            customer = customer, ratePerHour = rate.toLongOrNull() ?: 0L,
                            startDate = startDate, startTime = startTime, endDate = endDate, endTime = endTime
                        )
                        vm.upsertTubewell(t)
                    }
                    showAdd = false
                }) { Text(tr(lang, "save")) }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text(tr(lang, "cancel")) } }
        )
    }
    deleteId?.let { id ->
        ConfirmDeleteDialog(lang, onConfirm = { vm.deleteTubewell(id); deleteId = null }, onDismiss = { deleteId = null })
    }
}
