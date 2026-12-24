package com.beanowners.beannote.ui
import androidx.compose.runtime.saveable.rememberSaveable

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.beanowners.beannote.data.BeanData
import com.beanowners.beannote.data.GreenBean
import androidx.compose.ui.graphics.Color
import com.beanowners.beannote.data.NewsItem
import com.beanowners.beannote.data.Origin
import com.beanowners.beannote.data.Term

private fun matches(q: String, vararg fields: String): Boolean {
    if (q.isBlank()) return true
    val k = q.trim().lowercase()
    return fields.any { it.lowercase().contains(k) }
}

// ── 품종·가공 사전 ─────────────────────────────
@Composable
fun DictionaryScreen(data: BeanData, onOpen: (Term) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var cat by rememberSaveable { mutableStateOf("전체") }
    val cats = listOf("전체") + data.terms.map { it.category }.distinct()
    val list = data.terms.filter {
        (cat == "전체" || it.category == cat) &&
            matches(query, it.name, it.en, it.summary, it.details.joinToString(" "))
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
        item { SearchField(query, { query = it }, "게이샤, 무산소, 수분활성도…") }
        item { ChipRow(cats, cat) { cat = it } }
        item { Spacer(Modifier.height(6.dp)) }
        if (list.isEmpty()) item { EmptyState("찾는 용어가 없어요") }
        items(list, key = { it.id }) { term ->
            InfoCard(onClick = { onOpen(term) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(term.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f))
                    Badge(term.category, categoryColor(term.category))
                }
                if (term.en.isNotBlank()) Text(term.en, fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Text(term.summary, style = MaterialTheme.typography.bodyMedium, maxLines = 2)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TermDetail(term: Term, data: BeanData, onTerm: (Term) -> Unit, onOrigin: (Origin) -> Unit) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = 8.dp)) {
        item {
            InfoCard {
                Badge(term.category, categoryColor(term.category))
                Spacer(Modifier.height(8.dp))
                Text(term.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                if (term.en.isNotBlank()) Text(term.en, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                Text(term.summary, style = MaterialTheme.typography.bodyLarge, lineHeight = 24.sp)
            }
        }
        if (term.details.isNotEmpty()) item {
            InfoCard {
                SectionTitle("자세히")
                term.details.forEach { Bullet(it) }
            }
        }
        val rel = term.related.mapNotNull { id ->
            data.termById(id)?.let { it.name to { onTerm(it) } }
                ?: data.originById(id)?.let { it.name to { onOrigin(it) } }
        }
        if (rel.isNotEmpty()) item {
            InfoCard {
                SectionTitle("같이 보기")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    rel.forEach { (name, go) -> AssistChip(onClick = go, label = { Text(name) }) }
                }
            }
        }
    }
}

// ── 산지별 정보 ─────────────────────────────
@Composable
fun OriginScreen(data: BeanData, onOpen: (Origin) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var cont by rememberSaveable { mutableStateOf("전체") }
    val conts = listOf("전체") + data.origins.map { it.continent }.distinct()
    val list = data.origins.filter {
        (cont == "전체" || it.continent == cont) &&
            matches(query, it.name, it.summary, it.varieties, it.processes, it.notes.joinToString(" "),
                it.beans.joinToString(" ") { b -> b.name + " " + b.en + " " + b.region + " " + b.flavor })
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
        item { SearchField(query, { query = it }, "나라, 지역, 품종, 생두 이름으로 찾기") }
        item { ChipRow(conts, cont) { cont = it } }
        item { Spacer(Modifier.height(6.dp)) }
        if (list.isEmpty()) item { EmptyState("찾는 산지가 없어요") }
        items(list, key = { it.id }) { o ->
            InfoCard(onClick = { onOpen(o) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(o.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f))
                    Text(o.continent, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(6.dp))
                Text(o.summary, style = MaterialTheme.typography.bodyMedium, maxLines = 2)
                if (o.harvest.isNotBlank() || o.beans.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Row {
                        if (o.beans.isNotEmpty()) {
                            Badge("생두 ${o.beans.map { it.base }.distinct().size}종", Coffee)
                            Spacer(Modifier.width(6.dp))
                        }
                        if (o.harvest.isNotBlank()) Badge("수확 " + o.harvest, Leaf)
                    }
                }
            }
        }
    }
}

@Composable
fun OriginDetail(o: Origin) {
    var type by rememberSaveable(o.id) { mutableStateOf("전체") }
    val types = listOf("전체") + o.beans.map { it.type }.distinct()
    val beans = o.beans.filter { type == "전체" || it.type == type }
    val groups = beans.groupBy { it.base }.toList()
    val groupCount = o.beans.map { it.base }.distinct().size
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = 8.dp)) {
        item {
            InfoCard {
                Text(o.continent, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                Text(o.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                Text(o.summary, style = MaterialTheme.typography.bodyLarge, lineHeight = 24.sp)
            }
        }
        if (o.beans.isNotEmpty()) {
            item {
                Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 2.dp)) {
                    Text("이 나라 생두 ${groupCount}종 · 등급별 ${o.beans.size}개", style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text("눌러서 등급별로 보기 · 향미는 일반적인 경향이고 로트마다 달라요",
                        fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (types.size > 2) item { ChipRow(types, type) { type = it } }
            items(groups, key = { "bean-" + it.first }) { (_, list) -> BeanGroupCard(list) }
        }
        item {
            InfoCard {
                SectionTitle("한눈에 보기")
                InfoRow("수확 시기", o.harvest)
                InfoRow("가공", o.processes)
                InfoRow("주요 품종", o.varieties)
                InfoRow("등급", o.grades)
            }
        }
        if (o.notes.isNotEmpty()) item {
            InfoCard {
                SectionTitle("알아 둘 것")
                o.notes.forEach { Bullet(it) }
            }
        }
    }
}

fun beanTypeColor(t: String): Color = when (t) {
    "커머셜" -> Color(0xFF7A6A58)
    "스페셜티" -> Color(0xFF4E7D4A)
    "마이크로랏" -> Color(0xFF8A4FA3)
    "로부스타" -> Color(0xFF9A6B1F)
    "디카페인" -> Color(0xFF5B6B7A)
    else -> Coffee
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BeanGroupCard(list: List<GreenBean>) {
    val first = list.first()
    var open by rememberSaveable(first.base) { mutableStateOf(false) }
    var sel by rememberSaveable(first.base + "-sel") { mutableStateOf(0) }
    val b = list[sel.coerceIn(0, list.size - 1)]
    val types = list.map { it.type }.distinct()
    InfoCard(onClick = { open = !open }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(first.base, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (first.baseEn.isNotBlank()) Text(first.baseEn, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            types.forEach { Spacer(Modifier.width(4.dp)); Badge(it, beanTypeColor(it)) }
        }
        Spacer(Modifier.height(6.dp))
        val grades = list.map { it.grade }.filter { it.isNotBlank() && it != first.base }
        if (grades.size > 1) {
            Text("등급 " + grades.joinToString(" · "), fontSize = 13.sp, fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.primary)
        } else {
            Text(first.flavor, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Medium)
        }
        Text(listOf(first.process, first.region).filter { it.isNotBlank() }.joinToString(" · "),
            fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (open) {
            if (first.lineNote.isNotBlank() && list.size > 1) {
                Spacer(Modifier.height(6.dp))
                Text(first.lineNote, style = MaterialTheme.typography.bodyMedium, lineHeight = 21.sp)
            }
            if (list.size > 1) {
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    list.forEachIndexed { i, g ->
                        FilterChip(selected = i == sel, onClick = { sel = i },
                            label = { Text(g.grade.ifBlank { g.name }) })
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(b.name, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Badge(b.type, beanTypeColor(b.type))
                    }
                    Spacer(Modifier.height(6.dp))
                    InfoRow("향미", b.flavor)
                    InfoRow("등급", b.grade)
                    InfoRow("고도", b.altitude)
                    InfoRow("가공", b.process)
                    InfoRow("품종", b.varieties)
                    InfoRow("지역", b.region)
                    if (b.note.isNotBlank() && !(list.size > 1 && b.note == first.lineNote)) {
                        Spacer(Modifier.height(6.dp))
                        Text(b.note, style = MaterialTheme.typography.bodyMedium, lineHeight = 21.sp)
                    }
                }
            }
        } else {
            Text(if (list.size > 1) "눌러서 등급별로 보기 ▾" else "자세히 ▾", fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

// ── 시세·뉴스 ─────────────────────────────
@Composable
fun NewsScreen(data: BeanData) {
    var cat by rememberSaveable { mutableStateOf("전체") }
    val cats = listOf("전체") + data.news.map { it.category }.distinct()
    val list = data.news.filter { cat == "전체" || it.category == cat }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
        item {
            InfoCard {
                Text("학습 데이터", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(data.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("마지막 업데이트 ${data.updatedAt}", fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item { ChipRow(cats, cat) { cat = it } }
        item { Spacer(Modifier.height(6.dp)) }
        items(list, key = { it.date + it.title }) { NewsCard(it) }
    }
}

@Composable
private fun NewsCard(n: NewsItem) {
    InfoCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Badge(n.category, categoryColor(n.category))
            Spacer(Modifier.width(8.dp))
            Text(n.date, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(8.dp))
        Text(n.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(n.body, style = MaterialTheme.typography.bodyMedium, lineHeight = 21.sp)
        if (n.source.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text("출처 · " + n.source, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
