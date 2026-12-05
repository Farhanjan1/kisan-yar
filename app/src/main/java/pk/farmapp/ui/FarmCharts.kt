package pk.farmapp.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pk.farmapp.data.AppState
import pk.farmapp.data.pkr
import pk.farmapp.data.tr
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private val IncomeGreen = Color(0xFF17A74A)
private val ExpenseOrange = Color(0xFFE8821A)
private val LossRed = Color(0xFFD64545)
private val MonthNames = arrayOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

data class MonthTotal(val key: String, val income: Long, val expense: Long)

/** Income and expense per month for the last [months] months (all crops, sales, tractor, labour). */
fun monthlyTotals(state: AppState, months: Int = 6): List<MonthTotal> {
    val fmt = SimpleDateFormat("yyyy-MM", Locale.US)
    val cal = Calendar.getInstance()
    cal.set(Calendar.DAY_OF_MONTH, 1)
    cal.add(Calendar.MONTH, -(months - 1))
    val keys = ArrayList<String>()
    repeat(months) { keys.add(fmt.format(cal.time)); cal.add(Calendar.MONTH, 1) }

    val income = HashMap<String, Long>()
    val expense = HashMap<String, Long>()
    fun add(m: HashMap<String, Long>, date: String, amt: Long) {
        val k = date.take(7)
        m[k] = (m[k] ?: 0L) + amt
    }
    state.crops.forEach { c ->
        c.entries.forEach { e -> if (e.kind == "BIKRI") add(income, e.date, e.amount) else add(expense, e.date, e.amount) }
    }
    state.sales.forEach { add(income, it.date, it.amount) }
    state.tractor.forEach { add(expense, it.date, it.amount) }
    state.workers.forEach { add(expense, it.date, it.wage) }
    return keys.map { MonthTotal(it, income[it] ?: 0L, expense[it] ?: 0L) }
}

@Composable
private fun LegendDot(color: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(9.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(5.dp))
        Text(text, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Line chart: sales vs expense over the last 6 months. */
@Composable
fun MonthlyTrendCard(state: AppState, lang: String, modifier: Modifier = Modifier) {
    val data = remember(state.crops, state.sales, state.tractor, state.workers) { monthlyTotals(state) }
    val grid = MaterialTheme.colorScheme.outline
    val maxV = (data.maxOfOrNull { maxOf(it.income, it.expense) } ?: 0L).coerceAtLeast(1L).toFloat()

    Box(modifier) {
        VipCard {
            Text("📈 " + tr(lang, "totalSales") + " / " + tr(lang, "totalExpense"), fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                LegendDot(IncomeGreen, tr(lang, "totalSales"))
                LegendDot(ExpenseOrange, tr(lang, "totalExpense"))
            }
            Spacer(Modifier.height(8.dp))
            Canvas(Modifier.fillMaxWidth().height(150.dp)) {
                val w = size.width
                val h = size.height
                val pad = 8.dp.toPx()
                for (i in 0..3) {
                    val y = h * i / 3f
                    drawLine(grid, Offset(0f, y), Offset(w, y), strokeWidth = 1.dp.toPx())
                }
                fun xAt(i: Int): Float = if (data.size <= 1) w / 2f else pad + (w - 2 * pad) * i / (data.size - 1)
                fun yAt(v: Long): Float = h - (v / maxV) * h
                fun series(sel: (MonthTotal) -> Long, color: Color) {
                    val path = Path()
                    data.forEachIndexed { i, d ->
                        val x = xAt(i)
                        val y = yAt(sel(d))
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(path, color, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                    data.forEachIndexed { i, d -> drawCircle(color, 4.dp.toPx(), Offset(xAt(i), yAt(sel(d)))) }
                }
                series({ it.income }, IncomeGreen)
                series({ it.expense }, ExpenseOrange)
            }
            Spacer(Modifier.height(4.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                data.forEach { d ->
                    val m = d.key.takeLast(2).toIntOrNull() ?: 1
                    Text(MonthNames[(m - 1).coerceIn(0, 11)], fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

/** Donut: where the money goes (khad, pani, other expense, tractor, labour). */
@Composable
fun ExpenseDonutCard(state: AppState, lang: String, modifier: Modifier = Modifier) {
    val all = state.crops.flatMap { it.entries }
    val parts = listOf(
        Triple(tr(lang, "khad"), all.filter { it.kind == "KHAD" }.sumOf { it.amount }, Color(0xFF17A74A)),
        Triple(tr(lang, "pani"), all.filter { it.kind == "PANI" }.sumOf { it.amount }, Color(0xFF1E88E5)),
        Triple(tr(lang, "kharcha"), all.filter { it.kind != "KHAD" && it.kind != "PANI" && it.kind != "BIKRI" }.sumOf { it.amount }, Color(0xFFE8821A)),
        Triple(tr(lang, "tractor"), state.tractor.sumOf { it.amount }, Color(0xFF8D6E63)),
        Triple(tr(lang, "workers"), state.workers.sumOf { it.wage }, Color(0xFF7E57C2))
    ).filter { it.second > 0 }
    val total = parts.sumOf { it.second }
    if (total <= 0L) return

    Box(modifier) {
        VipCard {
            Text("🍩 " + tr(lang, "totalExpense"), fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Canvas(Modifier.size(120.dp)) {
                    val stroke = 22.dp.toPx()
                    var start = -90f
                    parts.forEach { p ->
                        val sweep = 360f * p.second / total
                        drawArc(
                            color = p.third,
                            startAngle = start,
                            sweepAngle = (sweep - 1.5f).coerceAtLeast(0.5f),
                            useCenter = false,
                            topLeft = Offset(stroke / 2, stroke / 2),
                            size = Size(size.width - stroke, size.height - stroke),
                            style = Stroke(width = stroke)
                        )
                        start += sweep
                    }
                }
                Spacer(Modifier.width(16.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    parts.forEach { p ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(9.dp).clip(CircleShape).background(p.third))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                p.first + "  " + pkr(p.second) + "  (" + (p.second * 100 / total) + "%)",
                                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Horizontal bars: profit (or loss) of each crop. */
@Composable
fun CropProfitBarsCard(state: AppState, lang: String, modifier: Modifier = Modifier) {
    val rows = state.crops.sortedByDescending { it.profit }
    if (rows.isEmpty()) return
    val maxAbs = rows.maxOf { kotlin.math.abs(it.profit) }.coerceAtLeast(1L).toFloat()

    Box(modifier) {
        VipCard {
            Text("🌾 " + tr(lang, "crops") + " • " + tr(lang, "profit"), fontWeight = FontWeight.Bold, fontSize = 15.sp)
            rows.forEach { c ->
                val color = if (c.profit >= 0) IncomeGreen else LossRed
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(c.name, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                    Text(pkr(c.profit), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = color)
                }
                Spacer(Modifier.height(4.dp))
                Box(
                    Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Box(
                        Modifier.fillMaxWidth((kotlin.math.abs(c.profit) / maxAbs).coerceIn(0.02f, 1f))
                            .height(10.dp).clip(RoundedCornerShape(5.dp)).background(color)
                    )
                }
            }
        }
    }
}

/** All charts together (Reports screen). */
@Composable
fun FarmChartsSection(state: AppState, lang: String) {
    Column {
        MonthlyTrendCard(state, lang)
        ExpenseDonutCard(state, lang)
        CropProfitBarsCard(state, lang)
    }
}
