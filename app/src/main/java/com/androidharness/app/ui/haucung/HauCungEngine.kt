package com.androidharness.app.ui.haucung

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

object HauCungEngine {
    private val toolRegex = Regex("""<tool>\s*(\{.*?\})\s*</tool>""", setOf(RegexOption.DOT_MATCHES_ALL))
    private val timeFmt = SimpleDateFormat("HH:mm:ss dd/MM", Locale.getDefault())

    private const val TOOL_GUIDE = """
Bạn có thể thao tác TRỰC TIẾP với tệp code game trong thư mục dự án trên điện thoại bằng cách xuất 1 hoặc nhiều khối:
<tool>{"name": "list_files", "path": "."}</tool>
<tool>{"name": "read_file", "path": "index.html"}</tool>
<tool>{"name": "write_file", "path": "index.html", "content": "toàn bộ nội dung tệp"}</tool>
<tool>{"name": "run_shell", "command": "ls -la"}</tool>
Chỉ dùng công cụ được cấp quyền. Sau khi hệ thống trả kết quả công cụ, tiếp tục hoàn thành nhiệm vụ.
"""

    fun nowLabel(): String = timeFmt.format(Date())

    private fun completionsUrl(baseUrl: String): String {
        val b = baseUrl.trim().trimEnd('/')
        return if (b.endsWith("/chat/completions")) b else "$b/chat/completions"
    }

    private fun modelsUrl(baseUrl: String): String {
        var b = baseUrl.trim().trimEnd('/')
        if (b.endsWith("/chat/completions")) b = b.removeSuffix("/chat/completions")
        return if (b.endsWith("/models")) b else "$b/models"
    }

    suspend fun callLlm(
        provider: HauCungProvider,
        model: String,
        messages: List<Pair<String, String>>,
        maxTokens: Int = 3072,
    ): String = withContext(Dispatchers.IO) {
        val url = completionsUrl(provider.baseUrl)
        val isKilo = url.contains("api.kilo.ai", ignoreCase = true)
        val key = provider.apiKey.trim()
        val msgArr = JSONArray()
        messages.forEach { (role, content) ->
            msgArr.put(JSONObject().put("role", role).put("content", content))
        }
        val body = JSONObject()
            .put("model", model.ifBlank { provider.defaultModel.ifBlank { "kilo-auto/free" } })
            .put("messages", msgArr)
            .put("max_tokens", maxTokens)
            .put("stream", false)
            .toString()

        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 20_000
            readTimeout = 90_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "HauCungGameStudio/1.0")
            // IMPORTANT: omit Authorization header for api.kilo.ai keyless gateway to avoid HTTP 401
            if (key.isNotBlank() && !isKilo) {
                setRequestProperty("Authorization", "Bearer $key")
            }
        }
        try {
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val raw = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                error("HTTP $code từ $url: ${raw.take(400)}")
            }
            val json = JSONObject(raw)
            json.optJSONObject("error")?.let { err ->
                error("API báo lỗi: ${err.optString("message", err.toString())}")
            }
            val choices = json.optJSONArray("choices")
                ?: error("API không trả về kết quả: ${raw.take(250)}")
            val msg = choices.optJSONObject(0)?.optJSONObject("message")
            msg?.optString("content")?.trim().orEmpty()
        } finally {
            conn.disconnect()
        }
    }

    suspend fun fetchModels(provider: HauCungProvider): List<String> = withContext(Dispatchers.IO) {
        val url = modelsUrl(provider.baseUrl)
        val isKilo = url.contains("api.kilo.ai", ignoreCase = true)
        val key = provider.apiKey.trim()
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 20_000
            setRequestProperty("Accept", "application/json")
            if (key.isNotBlank() && !isKilo) {
                setRequestProperty("Authorization", "Bearer $key")
            }
        }
        try {
            val code = conn.responseCode
            val raw = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) error("HTTP $code: ${raw.take(300)}")
            val arr = if (raw.trim().startsWith("[")) JSONArray(raw) else JSONObject(raw).optJSONArray("data") ?: JSONArray()
            buildList {
                for (i in 0 until arr.length()) {
                    when (val it = arr.opt(i)) {
                        is String -> add(it)
                        is JSONObject -> {
                            val id = it.optString("id").ifBlank { it.optString("name") }
                            if (id.isNotBlank()) add(id)
                        }
                    }
                }
            }.distinct().sorted()
        } finally {
            conn.disconnect()
        }
    }

    fun safeResolve(workspace: String, relPath: String): File {
        val root = File(workspace).apply { mkdirs() }.canonicalFile
        val clean = relPath.trim().trimStart('/')
        val target = File(root, clean.ifBlank { "." }).canonicalFile
        if (target != root && !target.path.startsWith(root.path + File.separator)) {
            error("Đường dẫn nằm ngoài thư mục dự án game: $relPath")
        }
        return target
    }

    fun backupIfNeeded(workspace: String, target: File): String? {
        if (!target.isFile) return null
        val root = File(workspace).canonicalFile
        val bdir = File(root, ".haucung_backup").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val rel = target.relativeTo(root).path.replace(File.separatorChar, '_')
        val dst = File(bdir, "${stamp}_$rel")
        target.copyTo(dst, overwrite = true)
        return ".haucung_backup/${dst.name}"
    }

    private fun execTool(
        workspace: String,
        call: JSONObject,
        allowFiles: Boolean,
        allowShell: Boolean,
        autoBackup: Boolean,
    ): String {
        val name = call.optString("name").trim()
        if (name in setOf("list_files", "read_file", "write_file") && !allowFiles) {
            return "TỪ CHỐI: Cấp bậc này chưa được cấp quyền thao tác tệp."
        }
        if (name == "run_shell" && !allowShell) {
            return "TỪ CHỐI: Cấp bậc này chưa được cấp quyền chạy lệnh shell."
        }
        return runCatching {
            when (name) {
                "list_files" -> {
                    val root = File(workspace).apply { mkdirs() }.canonicalFile
                    val target = safeResolve(workspace, call.optString("path", "."))
                    if (!target.exists()) return "Thư mục không tồn tại."
                    val items = target.walkTopDown()
                        .filter { ".haucung_backup" !in it.path.split(File.separatorChar) }
                        .filter { it != target }
                        .take(100)
                        .map { (if (it.isDirectory) "📁 " else "📄 ") + it.relativeTo(root).path }
                        .toList()
                    if (items.isEmpty()) "(Thư mục trống)" else items.joinToString("\n")
                }
                "read_file" -> {
                    val rel = call.optString("path")
                    val target = safeResolve(workspace, rel)
                    if (!target.isFile) return "Không tìm thấy tệp: $rel"
                    val txt = target.readText(Charsets.UTF_8)
                    if (txt.length > 16_000) txt.take(16_000) + "\n... [đã cắt bớt]" else txt
                }
                "write_file" -> {
                    val rel = call.optString("path")
                    val content = call.optString("content")
                    val target = safeResolve(workspace, rel)
                    target.parentFile?.mkdirs()
                    val backed = if (autoBackup) backupIfNeeded(workspace, target) else null
                    target.writeText(content, Charsets.UTF_8)
                    buildString {
                        append("Đã ghi tệp game: $rel (${content.length} ký tự)")
                        if (backed != null) append(" · Sao lưu: $backed")
                    }
                }
                "run_shell" -> {
                    val cmd = call.optString("command").trim()
                    if (cmd.isBlank()) return "Thiếu lệnh shell."
                    val blocked = listOf("rm -rf /", "mkfs", "dd if=", "reboot", "shutdown")
                    if (blocked.any { it in cmd }) return "TỪ CHỐI: Lệnh bị chặn vì lý do an toàn."
                    val proc = ProcessBuilder("sh", "-c", cmd)
                        .directory(File(workspace).apply { mkdirs() })
                        .redirectErrorStream(true)
                        .start()
                    val finished = proc.waitFor(25, TimeUnit.SECONDS)
                    if (!finished) {
                        proc.destroyForcibly()
                        return "LỖI: Lệnh quá thời gian chờ (25 giây)."
                    }
                    val out = proc.inputStream.bufferedReader().use { it.readText() }.take(8_000)
                    "exit=${proc.exitValue()}\n$out"
                }
                else -> "Công cụ không hỗ trợ: $name"
            }
        }.getOrElse { "LỖI công cụ $name: ${it.message}" }
    }

    suspend fun runRole(
        role: HauCungRole,
        providers: List<HauCungProvider>,
        workspace: String,
        maxToolRounds: Int,
        autoBackup: Boolean,
        contextText: String,
        stageLabel: String,
    ): HauCungRoleLog {
        val provider = providers.firstOrNull { it.id == role.providerId } ?: providers.first()
        val model = role.model.ifBlank { provider.defaultModel.ifBlank { "kilo-auto/free" } }
        val allowFiles = role.allowFiles || role.rank == 1
        val allowShell = role.allowShell || role.rank == 1
        val sys = buildString {
            if (role.prompt.isNotBlank()) appendLine(role.prompt.trim())
            appendLine()
            append("[TRẬT TỰ QUYỀN LỰC HẬU CUNG]: Cấp bậc của bạn là Cấp ${role.rank} (${HAU_CUNG_RANK_LABELS[role.rank].orEmpty()}). ")
            if (role.rank == 1) {
                appendLine("Trừ Hoàng thượng ra, bạn có quyền quyết định tối cao toàn Hậu Cung.")
            } else {
                appendLine("Mọi ý chỉ của Hoàng hậu (Cấp 1) là mệnh lệnh bắt buộc, KHÔNG được bác bỏ hay làm trái.")
            }
            if (allowFiles || allowShell) {
                appendLine()
                appendLine(TOOL_GUIDE.trim())
                appendLine("Thư mục dự án game: $workspace")
                val perms = buildList {
                    if (allowFiles) add("list_files, read_file, write_file")
                    if (allowShell) add("run_shell")
                }
                append("Quyền được cấp: ${perms.joinToString(", ")}.")
            }
        }
        val history = mutableListOf(
            "system" to sys,
            "user" to contextText,
        )
        val toolLogs = mutableListOf<HauCungToolLog>()
        var lastReply = ""
        repeat(maxToolRounds.coerceIn(1, 10)) {
            val reply = callLlm(provider, model, history)
            lastReply = reply
            val matches = toolRegex.findAll(reply).toList()
            if (matches.isEmpty() || (!allowFiles && !allowShell)) return@repeat
            val results = mutableListOf<String>()
            for (m in matches) {
                val obj = runCatching { JSONObject(m.groupValues[1]) }.getOrNull()
                if (obj == null) {
                    results += "LỖI JSON công cụ không hợp lệ."
                    continue
                }
                val out = execTool(workspace, obj, allowFiles, allowShell, autoBackup)
                toolLogs += HauCungToolLog(
                    tool = obj.optString("name"),
                    arg = obj.optString("path").ifBlank { obj.optString("command") },
                    output = out.take(700),
                )
                results += "[Kết quả ${obj.optString("name")}]:\n$out"
            }
            history += "assistant" to reply
            history += "user" to (results.joinToString("\n\n") + "\n\nHãy tiếp tục hoàn thành nhiệm vụ.")
        }
        return HauCungRoleLog(
            time = nowLabel(),
            roleId = role.id,
            roleName = role.name,
            rank = role.rank,
            icon = role.icon,
            stage = stageLabel,
            providerName = provider.name,
            model = model,
            content = lastReply,
            tools = toolLogs,
        )
    }

    suspend fun executeOrder(
        orderText: String,
        mode: String,
        roles: List<HauCungRole>,
        providers: List<HauCungProvider>,
        workspace: String,
        maxReviewRounds: Int,
        maxToolRounds: Int,
        autoBackup: Boolean,
        onProgress: (step: String, logs: List<HauCungRoleLog>) -> Unit,
    ): HauCungTask {
        val sorted = roles.sortedWith(compareBy<HauCungRole> { it.rank }.thenBy { it.name })
        val byId = sorted.associateBy { it.id }
        val empress = byId["hoang_hau"] ?: sorted.firstOrNull { it.rank == 1 } ?: sorted.first()
        val active = when (mode) {
            "empress_only" -> listOf(empress)
            "fast" -> listOfNotNull(byId["thuc_phi"], byId["quy_phi"], empress, byId["hien_phi"]).distinctBy { it.id }
            "all" -> sorted
            else -> sorted.filter { it.enabled }.ifEmpty { listOf(empress) }
        }
        val approver = active.firstOrNull { it.canOverride || it.rank == 1 }
            ?: active.firstOrNull { it.canApprove }
        val logs = mutableListOf<HauCungRoleLog>()
        var acc = "THÁNH CHỈ LÀM GAME CỦA HOÀNG THƯỢNG:\n$orderText\n"

        suspend fun runStep(role: HauCungRole, stage: String, msg: String): HauCungRoleLog {
            onProgress(msg, logs.toList())
            val log = runRole(role, providers, workspace, maxToolRounds, autoBackup, acc, stage)
            logs += log
            onProgress(msg, logs.toList())
            return log
        }

        return try {
            if (mode == "empress_only") {
                val res = runStep(empress, "Toàn quyền · Cấp 1", "${empress.name} đang toàn quyền code game…")
                return HauCungTask(
                    id = System.currentTimeMillis().toString(),
                    order = orderText,
                    mode = mode,
                    status = "done",
                    currentStep = "Hoàn tất · ${empress.name} đã tấu trình",
                    createdAt = nowLabel(),
                    result = res.content,
                    logs = logs,
                )
            }

            // 1. Triage
            byId["thuc_phi"]?.takeIf { it in active }?.let { r ->
                val res = runStep(r, "Phân loại · Cấp ${r.rank}", "${r.name} đang phân loại yêu cầu làm game…")
                acc += "\n\n--- BẨM BÁO ${r.name.uppercase()} ---\n${res.content}"
            }

            // 2. Design/Architecture -> Hoàng hậu review loop
            val planners = active.filter { it.id in setOf("quy_phi", "hoang_quy_phi") }
            var directOverride = false
            var lastVerdict = ""
            if (planners.isNotEmpty() && approver != null) {
                val maxRev = maxReviewRounds.coerceIn(0, 3)
                for (round in 0..maxRev) {
                    for (pl in planners) {
                        val res = runStep(pl, "Thiết kế #${round + 1} · Cấp ${pl.rank}", "${pl.name} đang thiết kế game…")
                        acc += "\n\n--- THIẾT KẾ ${pl.name.uppercase()} (lần ${round + 1}) ---\n${res.content}"
                    }
                    val v = runStep(approver, "Phê duyệt #${round + 1} · Cấp ${approver.rank}", "${approver.name} đang xét duyệt…")
                    lastVerdict = v.content
                    acc += "\n\n--- Ý CHỈ BẮT BUỘC CỦA ${approver.name.uppercase()} ---\n${v.content}"
                    val first = v.content.trim().lineSequence().firstOrNull().orEmpty().uppercase()
                    if ("TRUC_TIEP" in first) {
                        directOverride = true
                        break
                    }
                    if ("BAC_BO" !in first || round == maxRev) break
                }
            } else if (approver != null) {
                val v = runStep(approver, "Quyết định · Cấp ${approver.rank}", "${approver.name} đang ra quyết định…")
                lastVerdict = v.content
                acc += "\n\n--- Ý CHỈ BẮT BUỘC CỦA ${approver.name.uppercase()} ---\n${v.content}"
                if ("TRUC_TIEP" in v.content.trim().lineSequence().firstOrNull().orEmpty().uppercase()) {
                    directOverride = true
                }
            }

            var finalSummary = lastVerdict
            if (!directOverride) {
                byId["duc_phi"]?.takeIf { it in active }?.let { r ->
                    val res = runStep(r, "Phân công · Cấp ${r.rank}", "${r.name} đang phân công theo lệnh Hoàng hậu…")
                    acc += "\n\n--- PHÂN CÔNG ${r.name.uppercase()} ---\n${res.content}"
                }
                val skipIds = setOfNotNull("thuc_phi", "quy_phi", "hoang_quy_phi", "duc_phi", approver?.id)
                val executors = active.filter { it.id !in skipIds }.sortedBy { it.rank }
                for (ex in executors) {
                    val res = runStep(ex, "Thực thi · Cấp ${ex.rank}", "${ex.name} (Cấp ${ex.rank}) đang làm việc…")
                    acc += "\n\n--- BÁO CÁO ${ex.name.uppercase()} ---\n${res.content}"
                    finalSummary = res.content
                }
                if (approver != null && executors.isNotEmpty()) {
                    val signOffPrompt = acc + "\n\n[NGHIỆM THU CUỐI]: Các phi tần đã thực thi xong. Hãy tổng kết ngắn gọn tệp game đã tạo/sửa và trạng thái để tấu trình Hoàng thượng."
                    onProgress("${approver.name} đang nghiệm thu & tấu trình…", logs.toList())
                    val fin = runRole(approver, providers, workspace, maxToolRounds, autoBackup, signOffPrompt, "Nghiệm thu · Cấp ${approver.rank}")
                    logs += fin
                    finalSummary = fin.content
                }
            }

            HauCungTask(
                id = System.currentTimeMillis().toString(),
                order = orderText,
                mode = mode,
                status = "done",
                currentStep = "Hoàn tất · ${(approver ?: empress).name} đã tấu trình",
                createdAt = nowLabel(),
                result = finalSummary,
                logs = logs,
            )
        } catch (e: Exception) {
            HauCungTask(
                id = System.currentTimeMillis().toString(),
                order = orderText,
                mode = mode,
                status = "failed",
                currentStep = "Lỗi: ${e.message ?: "Không xác định"}",
                createdAt = nowLabel(),
                error = e.message ?: "Lỗi không xác định",
                logs = logs,
            )
        }
    }
}
