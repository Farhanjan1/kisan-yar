package pk.farmapp.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pk.farmapp.data.CropEntry
import pk.farmapp.data.FarmViewModel
import pk.farmapp.data.pkr
import pk.farmapp.data.todayStr
import pk.farmapp.data.tr

private fun q(lang: String, k: String): String {
    val ru = lang == "ru"
    return when (k) {
        "title" -> if (ru) "Foran entry" else "فوری اندراج"
        "noCrop" -> if (ru) "Pehle koi sabzi add karein" else "پہلے کوئی سبزی شامل کریں"
        else -> k
    }
}

@Composable
private fun PickChip(text: String, selected: Boolean, onClick: () -> Unit) {
    val pad = PaddingValues(horizontal = 14.dp)
    if (selected) Button(onClick = onClick, contentPadding = pad) { Text(text, maxLines = 1) }
    else OutlinedButton(onClick = onClick, contentPadding = pad) { Text(text, maxLines = 1) }
}

/** Bottom sheet with a number keypad: pick crop + type, type the amount, save in seconds. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickEntrySheet(vm: FarmViewModel, lang: String, onDismiss: () -> Unit) {
    val state by vm.state.collectAsState()
    val haptic = LocalHapticFeedback.current
    var cropId by remember { mutableStateOf(state.crops.firstOrNull()?.id ?: "") }
    var kind by remember { mutableStateOf("KHARCHA") }
    var amount by remember { mutableStateOf("") }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val kinds = listOf("KHAD" to "khad", "PANI" to "pani", "KHARCHA" to "kharcha", "BIKRI" to "bikri")
    val keys = listOf(
        listOf("1", "2", "3"), listOf("4", "5", "6"),
        listOf("7", "8", "9"), listOf("00", "0", "⌫")
    )

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(q(lang, "title"), fontWeight = FontWeight.Bold, fontSize = 18.sp)
            if (state.crops.isEmpty()) {
                Text(q(lang, "noCrop"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                return@Column
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                state.crops.forEach { c -> PickChip(c.name, c.id == cropId) { cropId = c.id } }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                kinds.forEach { (k, key) -> PickChip(tr(lang, key), k == kind) { kind = k } }
            }
            Text(
                if (amount.isEmpty()) "Rs 0" else pkr(amount.toLongOrNull() ?: 0L),
                fontSize = 32.sp, fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center
            )
            keys.forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { k ->
                        OutlinedButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                amount = when {
                                    k == "⌫" -> amount.dropLast(1)
                                    amount.isEmpty() && k.startsWith("0") -> amount
                                    amount.length + k.length <= 9 -> amount + k
                                    else -> amount
                                }
                            },
                            modifier = Modifier.weight(1f).height(52.dp)
                        ) { Text(k, fontSize = 20.sp) }
                    }
                }
            }
            GreenButton(tr(lang, "save"), onClick = {
                val a = amount.toLongOrNull() ?: 0L
                if (a > 0L && cropId.isNotEmpty()) {
                    val key = kinds.first { it.first == kind }.second
                    vm.addCropEntry(cropId, CropEntry(kind = kind, label = tr(lang, key), amount = a, date = todayStr()))
                    onDismiss()
                }
            })
        }
    }
}
