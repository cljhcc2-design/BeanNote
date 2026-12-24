package com.beanowners.beannote.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.beanowners.beannote.data.BeanData
import com.beanowners.beannote.data.Quote
import com.beanowners.beannote.data.QuoteDef
import com.beanowners.beannote.data.Quotes
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Up = Color(0xFFD23B3B)    // 한국식: 오르면 빨강
private val Down = Color(0xFF2F62C9)  // 내리면 파랑

/** 커피 관련 시세·주가 화면. 열려 있는 동안 1분마다 새로 받아요. */
@Composable
fun QuotesScreen(data: BeanData, refreshKey: Int) {
    val defs = data.quotes.ifEmpty { Quotes.DEFAULTS }
    var quotes by remember { mutableStateOf<Map<String, Quote>>(emptyMap()) }
    var failed by remember { mutableStateOf<Set<String>>(emptySet()) }
    var loading by remember { mutableStateOf(true) }
    var lastAt by remember { mutableStateOf(0L) }

    suspend fun load() {
        loading = true
        val res = Quotes.fetchAll(defs)
        val ok = mutableMapOf<String, Quote>()
        val bad = mutableSetOf<String>()
        res.forEachIndexed { i, r ->
            r.onSuccess { ok[defs[i].symbol] = it }.onFailure { bad.add(defs[i].symbol) }
        }
        if (ok.isNotEmpty()) { quotes = quotes + ok; lastAt = System.currentTimeMillis() }
        failed = bad - ok.keys
        loading = false
    }

    LaunchedEffect(defs, refreshKey) {
        while (true) {
            load()
            delay(60_000)
        }
    }

    val fmt = remember { SimpleDateFormat("HH:mm:ss", Locale.KOREA) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
        item {
            InfoCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("커피 관련 시세", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            if (lastAt == 0L) "불러오는 중…" else "${fmt.format(Date(lastAt))} 기준 · 1분마다 자동 갱신",
                            fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (loading) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "전일 종가 대비 변동이에요. 선물·해외 주가는 10~15분 늦을 수 있어요. 출처: 야후 파이낸스",
                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        defs.groupBy { it.group.ifBlank { "기타" } }.forEach { (group, list) ->
            item(key = "g-$group") {
                Text(
                    group, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 20.dp, top = 14.dp, bottom = 2.dp),
                )
            }
            items(list, key = { it.symbol }) { d ->
                QuoteCard(d, quotes[d.symbol], d.symbol in failed)
            }
        }
    }
}

@Composable
private fun QuoteCard(d: QuoteDef, q: Quote?, failed: Boolean) {
    InfoCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(d.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                val sub = listOf(d.symbol, d.note).filter { it.isNotBlank() }.joinToString(" · ")
                Text(sub, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
            }
            if (q != null && q.points.size >= 2) {
                Sparkline(q.points, q.prevClose, if (q.change >= 0) Up else Down,
                    Modifier.width(72.dp).height(32.dp).padding(horizontal = 6.dp))
            }
            Column(horizontalAlignment = Alignment.End) {
                when {
                    q != null -> {
                        val c = when { q.change > 0 -> Up; q.change < 0 -> Down; else -> MaterialTheme.colorScheme.onSurface }
                        Text(num(q.price) + unitSuffix(d.unit), fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        val sign = if (q.change > 0) "▲" else if (q.change < 0) "▼" else ""
                        Text("$sign${num(kotlin.math.abs(q.change))} (${"%+.2f".format(q.changePct)}%)",
                            color = c, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                    failed -> Text("받지 못했어요", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    else -> Text("…", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

private fun unitSuffix(u: String) = when (u) {
    "", "$" -> ""
    else -> " $u"
}

private fun num(v: Double): String = when {
    v.isNaN() -> "-"
    kotlin.math.abs(v) >= 1000 -> "%,.0f".format(v)
    kotlin.math.abs(v) >= 100 -> "%,.2f".format(v)
    else -> "%,.3f".format(v).trimEnd('0').let { if (it.endsWith('.')) it + "0" else it }
}

@Composable
private fun Sparkline(points: List<Double>, base: Double, color: Color, modifier: Modifier) {
    val baseColor = MaterialTheme.colorScheme.outline
    Canvas(modifier) {
        val lo = minOf(points.min(), base)
        val hi = maxOf(points.max(), base)
        val span = (hi - lo).takeIf { it > 0 } ?: 1.0
        fun y(v: Double) = (size.height * (1 - (v - lo) / span)).toFloat()
        val by = y(base)
        drawLine(baseColor, Offset(0f, by), Offset(size.width, by), strokeWidth = 1f)
        val path = Path()
        points.forEachIndexed { i, v ->
            val x = size.width * i / (points.size - 1)
            if (i == 0) path.moveTo(x, y(v)) else path.lineTo(x, y(v))
        }
        drawPath(path, color, style = Stroke(width = 2.5f, cap = StrokeCap.Round))
    }
}
