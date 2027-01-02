package com.androidharness.app.ui.haucung

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Api
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private val CrownGold = Color(0xFFF0B429)
private val JadeOk = Color(0xFF10B981)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HauCungScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val store = remember(context) { HauCungStore(context) }
    val scope = rememberCoroutineScope()

    var activeTab by remember { mutableIntStateOf(0) }
    var workspace by remember { mutableStateOf(store.workspacePath) }
    var maxReview by remember { mutableIntStateOf(store.maxReviewRounds) }
    var maxTools by remember { mutableIntStateOf(store.maxToolRounds) }
    var autoBackup by remember { mutableStateOf(store.autoBackup) }
    var providers by remember { mutableStateOf(store.loadProviders()) }
    var roles by remember { mutableStateOf(store.loadRoles()) }
    var tasks by remember { mutableStateOf(store.loadTasks()) }

    var running by remember { mutableStateOf(false) }
    var liveStep by remember { mutableStateOf("") }
    var liveLogs by remember { mutableStateOf<List<HauCungRoleLog>>(emptyList()) }
    var toast by remember { mutableStateOf<String?>(null) }

    fun notify(msg: String) {
        toast = msg
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
                    }
                },
                title = {
                    Column {
                        Text("👑 Hậu Cung Game Studio", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        Text(
                            "Dự án: ${workspace.substringAfterLast('/')}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    icon = { Icon(Icons.Outlined.SportsEsports, null) },
                    label = { Text("Lệnh game") },
                )
                NavigationBarItem(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    icon = { Icon(Icons.Outlined.Groups, null) },
                    label = { Text("Hậu cung") },
                )
                NavigationBarItem(
                    selected = activeTab == 2,
                    onClick = { activeTab = 2 },
                    icon = { Icon(Icons.Outlined.Api, null) },
                    label = { Text("API ngoài") },
                )
                NavigationBarItem(
                    selected = activeTab == 3,
                    onClick = { activeTab = 3 },
                    icon = { Icon(Icons.Outlined.FolderOpen, null) },
                    label = { Text("Tệp game") },
                )
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            toast?.let { msg ->
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(10.dp),
                    onClick = { toast = null },
                ) {
                    Text(msg, Modifier.padding(horizontal = 12.dp, vertical = 8.dp), fontSize = 12.sp)
                }
            }
            when (activeTab) {
                0 -> OrdersTab(
                    running = running,
                    liveStep = liveStep,
                    liveLogs = liveLogs,
                    tasks = tasks,
                    onLaunch = { orderText, mode ->
                        if (running || orderText.isBlank()) return@OrdersTab
                        running = true
                        liveStep = "Đang dâng thánh chỉ làm game…"
                        liveLogs = emptyList()
                        scope.launch {
                            val result = HauCungEngine.executeOrder(
                                orderText = orderText.trim(),
                                mode = mode,
                                roles = roles,
                                providers = providers,
                                workspace = workspace,
                                maxReviewRounds = maxReview,
                                maxToolRounds = maxTools,
                                autoBackup = autoBackup,
                                onProgress = { step, logs ->
                                    liveStep = step
                                    liveLogs = logs
                                },
                            )
                            val updated = listOf(result) + tasks
                            tasks = updated.take(40)
                            store.saveTasks(tasks)
                            running = false
                            liveStep = ""
                            liveLogs = emptyList()
                            notify(if (result.status == "done") "✅ Hoàng hậu đã nghiệm thu & tấu trình!" else "❌ ${result.error}")
                        }
                    },
                    onDeleteTask = { id ->
                        tasks = tasks.filterNot { it.id == id }
                        store.saveTasks(tasks)
                    },
                )
                1 -> RolesTab(
                    roles = roles,
                    providers = providers,
                    onUpdateRoles = { next ->
                        roles = next.sortedWith(compareBy<HauCungRole> { it.rank }.thenBy { it.name })
                        store.saveRoles(roles)
                    },
                    onQuickFour = {
                        val core = setOf("hoang_hau", "quy_phi", "thuc_phi", "hien_phi")
                        val next = roles.map { it.copy(enabled = it.id in core) }
                        roles = next
                        store.saveRoles(next)
                        notify("Đã bật 4 nàng cốt lõi (Hoàng hậu nắm quyền quyết)")
                    },
                )
                2 -> ProvidersTab(
                    workspace = workspace,
                    maxReview = maxReview,
                    maxTools = maxTools,
                    autoBackup = autoBackup,
                    providers = providers,
                    onSaveGeneral = { ws, rev, tl, bak ->
                        workspace = ws
                        maxReview = rev
                        maxTools = tl
                        autoBackup = bak
                        store.workspacePath = ws
                        store.maxReviewRounds = rev
                        store.maxToolRounds = tl
                        store.autoBackup = bak
                        notify("✅ Đã lưu cấu hình chung & thư mục dự án game")
                    },
                    onSaveProviders = { next ->
                        providers = next
                        store.saveProviders(next)
                        notify("✅ Đã lưu danh sách API")
                    },
                    onNotify = ::notify,
                )
                3 -> FilesTab(workspace = workspace, onNotify = ::notify)
            }
        }
    }
}

@Composable
private fun OrdersTab(
    running: Boolean,
    liveStep: String,
    liveLogs: List<HauCungRoleLog>,
    tasks: List<HauCungTask>,
    onLaunch: (String, String) -> Unit,
    onDeleteTask: (String) -> Unit,
) {
    var order by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf("fast") }
    val modes = listOf(
        "empress_only" to "👑 Chỉ Hoàng hậu",
        "fast" to "Nhanh (4 vai)",
        "custom" to "Vai đang bật",
        "all" to "Toàn hậu cung",
    )

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Card(shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("📜 Ban lệnh làm game", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    OutlinedTextField(
                        value = order,
                        onValueChange = { order = it },
                        placeholder = { Text("Ví dụ: Tạo game rắn săn mồi HTML5 Canvas có nút cảm ứng, lưu điểm cao vào index.html") },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        modes.take(2).forEach { (id, label) ->
                            FilterChip(
                                selected = mode == id,
                                onClick = { mode = id },
                                label = { Text(label, fontSize = 11.sp, maxLines = 1) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        modes.drop(2).forEach { (id, label) ->
                            FilterChip(
                                selected = mode == id,
                                onClick = { mode = id },
                                label = { Text(label, fontSize = 11.sp, maxLines = 1) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    Button(
                        onClick = {
                            val txt = order
                            order = ""
                            onLaunch(txt, mode)
                        },
                        enabled = !running && order.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        if (running) {
                            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("Đang thực thi…")
                        } else {
                            Icon(Icons.Outlined.AutoAwesome, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Ban chỉ làm game", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        if (running) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CrownGold),
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("⏳ $liveStep", color = CrownGold, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        liveLogs.forEach { log -> RoleLogCard(log) }
                    }
                }
            }
        }

        if (tasks.isEmpty() && !running) {
            item {
                Card(shape = RoundedCornerShape(14.dp)) {
                    Text(
                        "Chưa có lệnh làm game nào. Hãy nhập yêu cầu ở trên — Hoàng hậu sẽ xét duyệt rồi điều các phi tần code trực tiếp vào thư mục dự án game.",
                        Modifier.padding(14.dp),
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        items(tasks, key = { it.id }) { t ->
            Card(shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val badgeColor = if (t.status == "done") JadeOk else MaterialTheme.colorScheme.error
                        val badgeText = if (t.status == "done") "Hoàn tất" else "Lỗi"
                        Surface(color = badgeColor.copy(alpha = 0.16f), shape = RoundedCornerShape(8.dp)) {
                            Text(badgeText, Modifier.padding(horizontal = 8.dp, vertical = 2.dp), color = badgeColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(t.createdAt, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                        IconButton(onClick = { onDeleteTask(t.id) }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Outlined.Delete, "Xoá", Modifier.size(16.dp))
                        }
                    }
                    Text(t.order, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                    Text(t.currentStep, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (t.error.isNotBlank()) {
                        Text(t.error, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.error)
                    }
                    t.logs.forEach { log -> RoleLogCard(log) }
                }
            }
        }
    }
}

@Composable
private fun RoleLogCard(log: HauCungRoleLog) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${log.icon} ${log.roleName} · ${log.stage}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = if (log.rank == 1) CrownGold else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                Text(log.model, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
            if (log.content.isNotBlank()) {
                Text(log.content, fontSize = 12.sp)
            }
            log.tools.forEach { tl ->
                Surface(
                    color = MaterialTheme.colorScheme.background.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        "🔧 ${tl.tool} ${tl.arg}\n${tl.output}",
                        Modifier.padding(6.dp),
                        fontSize = 10.5.sp,
                        fontFamily = FontFamily.Monospace,
                    )
                }
            }
        }
    }
}

@Composable
private fun RolesTab(
    roles: List<HauCungRole>,
    providers: List<HauCungProvider>,
    onUpdateRoles: (List<HauCungRole>) -> Unit,
    onQuickFour: () -> Unit,
) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Card(shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("👑 Trật tự quyền lực Hậu Cung", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text(
                        "Cấp 1 (Hoàng hậu) đứng dưới mỗi Hoàng thượng: toàn quyền DUYET / BAC_BO / TRUC_TIEP, đọc/ghi tệp game, chạy shell và nghiệm thu cuối.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(onClick = onQuickFour, modifier = Modifier.fillMaxWidth()) {
                        Text("Chế độ nhẹ (4 nàng cốt lõi)")
                    }
                }
            }
        }

        itemsIndexed(roles, key = { _, r -> r.id }) { idx, role ->
            val isQueen = role.rank == 1
            val curProvider = providers.firstOrNull { it.id == role.providerId } ?: providers.first()
            val modelChoices = remember(curProvider, role.model) {
                buildList {
                    if (role.model.isNotBlank()) add(role.model)
                    addAll(curProvider.models)
                    if (curProvider.defaultModel.isNotBlank()) add(curProvider.defaultModel)
                }.distinct()
            }
            var rankMenu by remember { mutableStateOf(false) }
            var provMenu by remember { mutableStateOf(false) }
            var modelMenu by remember { mutableStateOf(false) }

            fun patch(updated: HauCungRole) {
                val list = roles.toMutableList()
                list[idx] = updated
                onUpdateRoles(list)
            }

            Card(
                shape = RoundedCornerShape(14.dp),
                border = if (isQueen) BorderStroke(1.5.dp, CrownGold) else null,
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("${role.icon} ${role.name} (${HAU_CUNG_RANK_LABELS[role.rank].orEmpty()})", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = if (isQueen) CrownGold else MaterialTheme.colorScheme.onSurface)
                            Text(role.title, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("Hầu", fontSize = 11.sp)
                        Spacer(Modifier.width(4.dp))
                        Switch(checked = role.enabled, onCheckedChange = { patch(role.copy(enabled = it)) })
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Box(Modifier.weight(1f)) {
                            OutlinedButton(onClick = { rankMenu = true }, modifier = Modifier.fillMaxWidth()) {
                                Text("Cấp ${role.rank}", fontSize = 12.sp, maxLines = 1)
                            }
                            DropdownMenu(expanded = rankMenu, onDismissRequest = { rankMenu = false }) {
                                (1..7).forEach { rk ->
                                    DropdownMenuItem(
                                        text = { Text(HAU_CUNG_RANK_LABELS[rk] ?: "Cấp $rk") },
                                        onClick = {
                                            rankMenu = false
                                            patch(role.copy(rank = rk, canApprove = rk == 1, canOverride = rk == 1))
                                        },
                                    )
                                }
                            }
                        }
                        Box(Modifier.weight(1.6f)) {
                            OutlinedButton(onClick = { provMenu = true }, modifier = Modifier.fillMaxWidth()) {
                                Text(curProvider.name, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            DropdownMenu(expanded = provMenu, onDismissRequest = { provMenu = false }) {
                                providers.forEach { p ->
                                    DropdownMenuItem(
                                        text = { Text(p.name) },
                                        onClick = {
                                            provMenu = false
                                            patch(role.copy(providerId = p.id, model = p.defaultModel.ifBlank { p.models.firstOrNull().orEmpty() }))
                                        },
                                    )
                                }
                            }
                        }
                    }

                    Box(Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { modelMenu = true }, modifier = Modifier.fillMaxWidth()) {
                            Text("Model: ${role.model} (${modelChoices.size})", fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        DropdownMenu(expanded = modelMenu, onDismissRequest = { modelMenu = false }) {
                            modelChoices.take(60).forEach { m ->
                                DropdownMenuItem(
                                    text = { Text(m, fontSize = 12.sp) },
                                    onClick = {
                                        modelMenu = false
                                        patch(role.copy(model = m))
                                    },
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = role.model,
                        onValueChange = { patch(role.copy(model = it)) },
                        label = { Text("Tự nhập ID model (tùy chọn)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Đọc/ghi tệp", fontSize = 11.5.sp)
                            Switch(checked = role.allowFiles || isQueen, onCheckedChange = { patch(role.copy(allowFiles = it)) })
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Shell", fontSize = 11.5.sp)
                            Switch(checked = role.allowShell || isQueen, onCheckedChange = { patch(role.copy(allowShell = it)) })
                        }
                    }

                    OutlinedTextField(
                        value = role.prompt,
                        onValueChange = { patch(role.copy(prompt = it)) },
                        label = { Text("System Prompt (để trống = trắng tinh)") },
                        minLines = 2,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    TextButton(onClick = { patch(role.copy(prompt = "")) }) {
                        Text("Xoá trắng prompt của ${role.name}", fontSize = 11.5.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun ProvidersTab(
    workspace: String,
    maxReview: Int,
    maxTools: Int,
    autoBackup: Boolean,
    providers: List<HauCungProvider>,
    onSaveGeneral: (String, Int, Int, Boolean) -> Unit,
    onSaveProviders: (List<HauCungProvider>) -> Unit,
    onNotify: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var wsDraft by remember(workspace) { mutableStateOf(workspace) }
    var revDraft by remember(maxReview) { mutableStateOf(maxReview.toString()) }
    var toolDraft by remember(maxTools) { mutableStateOf(maxTools.toString()) }
    var bakDraft by remember(autoBackup) { mutableStateOf(autoBackup) }

    var newName by remember { mutableStateOf("") }
    var newUrl by remember { mutableStateOf("") }
    var newKey by remember { mutableStateOf("") }
    var newModel by remember { mutableStateOf("") }
    var statusMap by remember { mutableStateOf<Map<String, String>>(emptyMap()) }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Card(shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("📂 Thư mục dự án game & Cài đặt", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    OutlinedTextField(
                        value = wsDraft,
                        onValueChange = { wsDraft = it },
                        label = { Text("Đường dẫn thư mục dự án trên máy") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = revDraft,
                            onValueChange = { revDraft = it },
                            label = { Text("Số vòng bác bỏ") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = toolDraft,
                            onValueChange = { toolDraft = it },
                            label = { Text("Số vòng tool/vai") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Tự sao lưu vào .haucung_backup", Modifier.weight(1f), fontSize = 12.5.sp)
                        Switch(checked = bakDraft, onCheckedChange = { bakDraft = it })
                    }
                    Button(
                        onClick = {
                            onSaveGeneral(
                                wsDraft.trim(),
                                revDraft.toIntOrNull() ?: 1,
                                toolDraft.toIntOrNull() ?: 4,
                                bakDraft,
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Lưu cài đặt chung")
                    }
                }
            }
        }

        item {
            Card(shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("➕ Thêm API ngoài (OpenAI-compatible)", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text("Hỗ trợ DeepSeek, meoai.top, OpenRouter, NVIDIA NIM… (Kilo Free 14 model đã gắn sẵn.)", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedTextField(value = newName, onValueChange = { newName = it }, label = { Text("Tên hiển thị") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = newUrl, onValueChange = { newUrl = it }, label = { Text("Base URL (vd: https://api.deepseek.com/v1)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = newKey, onValueChange = { newKey = it }, label = { Text("API Key (trống nếu không cần)") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = newModel, onValueChange = { newModel = it }, label = { Text("Model mặc định") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            val p = HauCungProvider(
                                id = "p_${System.currentTimeMillis()}",
                                name = newName.trim(),
                                baseUrl = newUrl.trim().trimEnd('/'),
                                apiKey = newKey.trim(),
                                keyless = newKey.isBlank(),
                                defaultModel = newModel.trim().ifBlank { "gpt-4o-mini" },
                                models = listOfNotNull(newModel.trim().takeIf(String::isNotBlank)),
                            )
                            onSaveProviders(providers + p)
                            newName = ""; newUrl = ""; newKey = ""; newModel = ""
                        },
                        enabled = newName.isNotBlank() && newUrl.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Thêm nhà cung cấp")
                    }
                }
            }
        }

        itemsIndexed(providers, key = { _, p -> p.id }) { idx, p ->
            Card(shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("🔌 ${p.name}", fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.weight(1f))
                        if (p.id != "kilo_free") {
                            TextButton(onClick = { onSaveProviders(providers.filterNot { it.id == p.id }) }) {
                                Text("Xoá", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                            }
                        }
                    }
                    Text("${p.baseUrl} · ${p.models.size} model", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                statusMap = statusMap + (p.id to "Đang kiểm tra…")
                                scope.launch {
                                    val msg = runCatching {
                                        val r = HauCungEngine.callLlm(p, p.defaultModel, listOf("user" to "Trả lời ngắn: OK"), 32)
                                        "✅ Kết nối OK: $r"
                                    }.getOrElse { "❌ ${it.message}" }
                                    statusMap = statusMap + (p.id to msg)
                                }
                            },
                            modifier = Modifier.weight(1f),
                        ) { Text("Test kết nối", fontSize = 11.5.sp) }
                        OutlinedButton(
                            onClick = {
                                statusMap = statusMap + (p.id to "Đang tải danh sách model…")
                                scope.launch {
                                    val msg = runCatching {
                                        val fetched = HauCungEngine.fetchModels(p)
                                        val list = providers.toMutableList()
                                        list[idx] = p.copy(models = fetched)
                                        onSaveProviders(list)
                                        "✅ Đã tải ${fetched.size} model"
                                    }.getOrElse { "❌ ${it.message}" }
                                    statusMap = statusMap + (p.id to msg)
                                }
                            },
                            modifier = Modifier.weight(1f),
                        ) { Text("Lấy DS model", fontSize = 11.5.sp) }
                    }
                    statusMap[p.id]?.let { Text(it, fontSize = 11.5.sp) }
                }
            }
        }
    }
}

@Composable
private fun FilesTab(workspace: String, onNotify: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    var files by remember { mutableStateOf<List<File>>(emptyList()) }
    var editing by remember { mutableStateOf<File?>(null) }
    var draft by remember { mutableStateOf("") }

    fun refresh() {
        scope.launch(Dispatchers.IO) {
            val root = File(workspace).apply { mkdirs() }
            val list = root.walkTopDown()
                .filter { ".haucung_backup" !in it.path.split(File.separatorChar) }
                .filter { it.isFile }
                .take(100)
                .toList()
                .sortedBy { it.path }
            withContext(Dispatchers.Main) { files = list }
        }
    }

    LaunchedEffect(workspace) { refresh() }

    Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("📁 Tệp trong dự án (${files.size})", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            OutlinedButton(onClick = {
                scope.launch(Dispatchers.IO) {
                    val f = File(workspace, "index.html").apply { parentFile?.mkdirs() }
                    if (!f.exists()) {
                        f.writeText("<!DOCTYPE html><html lang=\"vi\"><head><meta charset=\"UTF-8\"><meta name=\"viewport\" content=\"width=device-width,initial-scale=1\"><title>Game Mới</title></head><body style=\"margin:0;background:#111;color:#fff;display:flex;align-items:center;justify-content:center;height:100vh;\"><h2>Dự án game mới — hãy ban lệnh cho Hậu Cung!</h2></body></html>")
                    }
                    withContext(Dispatchers.Main) { refresh(); onNotify("✅ Đã tạo mẫu index.html") }
                }
            }) { Text("+ Mẫu HTML5", fontSize = 11.5.sp) }
            TextButton(onClick = ::refresh) { Text("Làm mới") }
        }

        editing?.let { f ->
            Card(shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("📝 ${f.relativeTo(File(workspace)).path}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        minLines = 8,
                        maxLines = 16,
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { editing = null }, modifier = Modifier.weight(1f)) { Text("Đóng") }
                        Button(onClick = {
                            scope.launch(Dispatchers.IO) {
                                HauCungEngine.backupIfNeeded(workspace, f)
                                f.writeText(draft, Charsets.UTF_8)
                                withContext(Dispatchers.Main) { onNotify("✅ Đã lưu ${f.name}"); refresh() }
                            }
                        }, modifier = Modifier.weight(1f)) { Text("Lưu tệp") }
                    }
                }
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (files.isEmpty()) {
                item {
                    Card(shape = RoundedCornerShape(12.dp)) {
                        Text("Thư mục game đang trống. Nhấn '+ Mẫu HTML5' hoặc qua tab 'Lệnh game' bảo Hoàng hậu tạo game mới.", Modifier.padding(14.dp), fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            items(files, key = { it.absolutePath }) { f ->
                val rel = runCatching { f.relativeTo(File(workspace)).path }.getOrDefault(f.name)
                Card(
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().clickable {
                        scope.launch(Dispatchers.IO) {
                            val txt = runCatching { f.readText(Charsets.UTF_8) }.getOrDefault("")
                            withContext(Dispatchers.Main) { editing = f; draft = txt }
                        }
                    },
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("📄 $rel", Modifier.weight(1f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${f.length()} B", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
