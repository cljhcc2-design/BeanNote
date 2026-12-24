package com.beanowners.beannote
import androidx.compose.runtime.saveable.rememberSaveable

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.beanowners.beannote.data.BeanData
import com.beanowners.beannote.data.Origin
import com.beanowners.beannote.data.Repository
import com.beanowners.beannote.data.Term
import com.beanowners.beannote.ui.*
import com.beanowners.beannote.update.Release
import com.beanowners.beannote.update.Updater
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { BeanTheme { App() } }
    }
}

private sealed interface Detail {
    data class OfTerm(val term: Term) : Detail
    data class OfOrigin(val origin: Origin) : Detail
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun App() {
    val context = LocalContext.current
    val repo = remember { Repository(context.applicationContext) }
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    var data by remember { mutableStateOf<BeanData?>(null) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val stack = remember { mutableStateListOf<Detail>() }
    var release by remember { mutableStateOf<Release?>(null) }
    var showInfo by remember { mutableStateOf(false) }
    var quoteRefresh by remember { mutableIntStateOf(0) }

    suspend fun checkData(silent: Boolean) {
        val cur = data ?: return
        runCatching { repo.fetchLatest(cur.dataVersion) }
            .onSuccess { new ->
                if (new != null) {
                    data = new
                    snackbar.showSnackbar("새 학습 내용을 받았어요 (${new.label})")
                } else if (!silent) snackbar.showSnackbar("학습 내용이 최신이에요")
            }
            .onFailure { if (!silent) snackbar.showSnackbar("인터넷 연결을 확인해 주세요") }
    }

    suspend fun checkApp(silent: Boolean) {
        runCatching { Updater.check() }
            .onSuccess { r ->
                if (r != null) release = r
                else if (!silent) snackbar.showSnackbar("앱이 최신 버전이에요 (v${BuildConfig.VERSION_NAME})")
            }
            .onFailure { if (!silent) snackbar.showSnackbar("업데이트를 확인하지 못했어요") }
    }

    LaunchedEffect(Unit) {
        data = repo.load()
        checkData(silent = true)
        checkApp(silent = true)
    }

    BackHandler(enabled = stack.isNotEmpty()) { stack.removeAt(stack.lastIndex) }

    val current = stack.lastOrNull()
    val title = when (current) {
        is Detail.OfTerm -> current.term.name
        is Detail.OfOrigin -> current.origin.name
        null -> listOf("산지별 정보", "품종·가공 사전", "커피 시세·주가", "뉴스")[tab]
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(title, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    if (current != null) IconButton(onClick = { stack.removeAt(stack.lastIndex) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "뒤로")
                    }
                },
                actions = {
                    if (current == null) {
                        IconButton(onClick = { if (tab == 2) quoteRefresh++ else scope.launch { checkData(false) } }) {
                            Icon(Icons.Filled.Refresh, contentDescription = "새로고침")
                        }
                        IconButton(onClick = { showInfo = true }) {
                            Icon(Icons.Filled.Info, contentDescription = "앱 정보")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        bottomBar = {
            if (current == null) NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                listOf(
                    Triple("산지", Icons.Filled.Place, 0),
                    Triple("사전", Icons.Filled.Search, 1),
                    Triple("시세", TrendIcon, 2),
                    Triple("뉴스", Icons.Filled.Notifications, 3),
                ).forEach { (label, icon, i) ->
                    NavigationBarItem(
                        selected = tab == i, onClick = { tab = i },
                        icon = { Icon(icon, contentDescription = null) }, label = { Text(label) },
                    )
                }
            }
        },
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            val d = data
            if (d == null) {
                CircularProgressIndicator(Modifier.align(Alignment.Center))
            } else when (current) {
                is Detail.OfTerm -> TermDetail(current.term, d,
                    onTerm = { stack.add(Detail.OfTerm(it)) }, onOrigin = { stack.add(Detail.OfOrigin(it)) })
                is Detail.OfOrigin -> OriginDetail(current.origin)
                null -> when (tab) {
                    0 -> OriginScreen(d) { stack.add(Detail.OfOrigin(it)) }
                    1 -> DictionaryScreen(d) { stack.add(Detail.OfTerm(it)) }
                    2 -> QuotesScreen(d, quoteRefresh)
                    else -> NewsScreen(d)
                }
            }
        }
    }

    release?.let { r -> UpdateDialog(r, onDismiss = { release = null }) }

    if (showInfo) AlertDialog(
        onDismissRequest = { showInfo = false },
        title = { Text("생두노트") },
        text = {
            Column {
                Text("앱 버전 v${BuildConfig.VERSION_NAME}")
                data?.let { Text("학습 데이터: ${it.label} (${it.updatedAt})") }
                Spacer(Modifier.height(8.dp))
                Text("빈오너스 생두 학습 노트를 바탕으로 만든 앱이에요. 새 학습 내용은 새로고침 버튼으로 바로 받을 수 있어요.")
            }
        },
        confirmButton = {
            TextButton(onClick = { showInfo = false; scope.launch { checkApp(false) } }) { Text("앱 업데이트 확인") }
        },
        dismissButton = { TextButton(onClick = { showInfo = false }) { Text("닫기") } },
    )
}

@Composable
private fun UpdateDialog(r: Release, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var progress by remember { mutableStateOf<Float?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = { if (progress == null) onDismiss() },
        title = { Text("새 버전이 있어요 (v${r.version})") },
        text = {
            Column {
                if (r.notes.isNotBlank()) Text(r.notes)
                progress?.let {
                    Spacer(Modifier.height(12.dp))
                    LinearProgressIndicator(progress = { it }, modifier = Modifier.fillMaxWidth())
                    Text("받는 중… ${(it * 100).toInt()}%")
                }
                error?.let { Spacer(Modifier.height(8.dp)); Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(enabled = progress == null, onClick = {
                if (!Updater.canInstall(context)) {
                    error = "설치 권한을 켠 뒤 다시 눌러 주세요."
                    Updater.openInstallPermission(context)
                    return@TextButton
                }
                progress = 0f
                scope.launch {
                    runCatching { Updater.download(context, r) { p -> progress = p } }
                        .onSuccess { Updater.install(context, it); onDismiss() }
                        .onFailure { progress = null; error = "받지 못했어요. 다시 시도해 주세요." }
                }
            }) { Text("업데이트") }
        },
        dismissButton = { TextButton(enabled = progress == null, onClick = onDismiss) { Text("나중에") } },
    )
}
