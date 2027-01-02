package com.androidharness.app.ui.haucung

import org.json.JSONArray
import org.json.JSONObject

val KILO_FREE_MODELS: List<String> = listOf(
    "kilo-auto/free",
    "openrouter/free",
    "nvidia/nemotron-3.5-super-vl:free",
    "nvidia/nemotron-3.5-lightning:free",
    "nvidia/nemotron-3-nano-omni-30b-a3b-reasoning:free",
    "prime-intellect/intellect-4:free",
    "upstage/solar-mini-4-5-free",
    "recursive/flint-v1.1:free",
    "~recursive/flint-latest:free",
    "scaledown/toolcall:free",
    "liquid/lfm-3-1.7b:free",
    "particle-ai/particle-1:free",
    "reflection/beam-contributor",
    "stealth/glyph-cluster",
)

val HAU_CUNG_RANK_LABELS: Map<Int, String> = mapOf(
    1 to "Cấp 1 · Toàn quyền",
    2 to "Cấp 2 · Phó chủ",
    3 to "Cấp 3 · Thiết kế",
    4 to "Cấp 4 · Điều phối",
    5 to "Cấp 5 · Lập trình / QA",
    6 to "Cấp 6 · Review / Cân bằng",
    7 to "Cấp 7 · Tài liệu / Bảo mật",
)

data class HauCungProvider(
    val id: String,
    val name: String,
    val baseUrl: String,
    val apiKey: String = "",
    val keyless: Boolean = false,
    val defaultModel: String = "kilo-auto/free",
    val models: List<String> = emptyList(),
) {
    fun toJson(): JSONObject = JSONObject()
        .put("id", id)
        .put("name", name)
        .put("baseUrl", baseUrl)
        .put("apiKey", apiKey)
        .put("keyless", keyless)
        .put("defaultModel", defaultModel)
        .put("models", JSONArray(models))

    companion object {
        fun fromJson(o: JSONObject): HauCungProvider {
            val arr = o.optJSONArray("models")
            val models = if (arr != null) (0 until arr.length()).mapNotNull { arr.optString(it).takeIf(String::isNotBlank) } else emptyList()
            return HauCungProvider(
                id = o.optString("id", "kilo_free"),
                name = o.optString("name", "API tùy chỉnh"),
                baseUrl = o.optString("baseUrl", ""),
                apiKey = o.optString("apiKey", ""),
                keyless = o.optBoolean("keyless", false),
                defaultModel = o.optString("defaultModel", "kilo-auto/free"),
                models = models,
            )
        }
    }
}

data class HauCungRole(
    val id: String,
    val rank: Int,
    val group: String,
    val name: String,
    val title: String,
    val icon: String,
    val enabled: Boolean,
    val canApprove: Boolean = false,
    val canDispatch: Boolean = false,
    val canOverride: Boolean = false,
    val allowFiles: Boolean = false,
    val allowShell: Boolean = false,
    val providerId: String = "kilo_free",
    val model: String = "kilo-auto/free",
    val prompt: String = "",
) {
    fun toJson(): JSONObject = JSONObject()
        .put("id", id)
        .put("rank", rank)
        .put("group", group)
        .put("name", name)
        .put("title", title)
        .put("icon", icon)
        .put("enabled", enabled)
        .put("canApprove", canApprove)
        .put("canDispatch", canDispatch)
        .put("canOverride", canOverride)
        .put("allowFiles", allowFiles)
        .put("allowShell", allowShell)
        .put("providerId", providerId)
        .put("model", model)
        .put("prompt", prompt)

    companion object {
        fun fromJson(o: JSONObject): HauCungRole = HauCungRole(
            id = o.optString("id"),
            rank = o.optInt("rank", 5).coerceIn(1, 7),
            group = o.optString("group", "Phi Tần"),
            name = o.optString("name", ""),
            title = o.optString("title", ""),
            icon = o.optString("icon", "👑"),
            enabled = o.optBoolean("enabled", false),
            canApprove = o.optBoolean("canApprove", false),
            canDispatch = o.optBoolean("canDispatch", false),
            canOverride = o.optBoolean("canOverride", false),
            allowFiles = o.optBoolean("allowFiles", false),
            allowShell = o.optBoolean("allowShell", false),
            providerId = o.optString("providerId", "kilo_free"),
            model = o.optString("model", "kilo-auto/free"),
            prompt = o.optString("prompt", ""),
        )
    }
}

data class HauCungToolLog(
    val tool: String,
    val arg: String,
    val output: String,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("tool", tool)
        .put("arg", arg)
        .put("output", output)

    companion object {
        fun fromJson(o: JSONObject) = HauCungToolLog(
            tool = o.optString("tool"),
            arg = o.optString("arg"),
            output = o.optString("output"),
        )
    }
}

data class HauCungRoleLog(
    val time: String,
    val roleId: String,
    val roleName: String,
    val rank: Int,
    val icon: String,
    val stage: String,
    val providerName: String,
    val model: String,
    val content: String,
    val tools: List<HauCungToolLog> = emptyList(),
) {
    fun toJson(): JSONObject = JSONObject()
        .put("time", time)
        .put("roleId", roleId)
        .put("roleName", roleName)
        .put("rank", rank)
        .put("icon", icon)
        .put("stage", stage)
        .put("providerName", providerName)
        .put("model", model)
        .put("content", content)
        .put("tools", JSONArray().apply { tools.forEach { put(it.toJson()) } })

    companion object {
        fun fromJson(o: JSONObject): HauCungRoleLog {
            val ta = o.optJSONArray("tools")
            val tools = if (ta != null) (0 until ta.length()).mapNotNull { ta.optJSONObject(it)?.let(HauCungToolLog::fromJson) } else emptyList()
            return HauCungRoleLog(
                time = o.optString("time"),
                roleId = o.optString("roleId"),
                roleName = o.optString("roleName"),
                rank = o.optInt("rank", 5),
                icon = o.optString("icon", "👑"),
                stage = o.optString("stage"),
                providerName = o.optString("providerName"),
                model = o.optString("model"),
                content = o.optString("content"),
                tools = tools,
            )
        }
    }
}

data class HauCungTask(
    val id: String,
    val order: String,
    val mode: String,
    val status: String, // queued | running | done | failed
    val currentStep: String,
    val createdAt: String,
    val result: String = "",
    val error: String = "",
    val logs: List<HauCungRoleLog> = emptyList(),
) {
    fun toJson(): JSONObject = JSONObject()
        .put("id", id)
        .put("order", order)
        .put("mode", mode)
        .put("status", status)
        .put("currentStep", currentStep)
        .put("createdAt", createdAt)
        .put("result", result)
        .put("error", error)
        .put("logs", JSONArray().apply { logs.forEach { put(it.toJson()) } })

    companion object {
        fun fromJson(o: JSONObject): HauCungTask {
            val la = o.optJSONArray("logs")
            val logs = if (la != null) (0 until la.length()).mapNotNull { la.optJSONObject(it)?.let(HauCungRoleLog::fromJson) } else emptyList()
            return HauCungTask(
                id = o.optString("id"),
                order = o.optString("order"),
                mode = o.optString("mode", "fast"),
                status = o.optString("status", "done"),
                currentStep = o.optString("currentStep"),
                createdAt = o.optString("createdAt"),
                result = o.optString("result"),
                error = o.optString("error"),
                logs = logs,
            )
        }
    }
}

fun defaultHauCungProviders(): List<HauCungProvider> = listOf(
    HauCungProvider(
        id = "kilo_free",
        name = "Kilo Free (14 model · miễn phí)",
        baseUrl = "https://api.kilo.ai/api/gateway",
        apiKey = "",
        keyless = true,
        defaultModel = "kilo-auto/free",
        models = KILO_FREE_MODELS,
    ),
)

fun defaultHauCungGameRoles(): List<HauCungRole> = listOf(
    HauCungRole(
        id = "hoang_hau",
        rank = 1,
        group = "Chủ Hậu Cung",
        name = "Hoàng hậu",
        title = "Giám đốc Game · Toàn quyền quyết",
        icon = "👑",
        enabled = true,
        canApprove = true,
        canDispatch = true,
        canOverride = true,
        allowFiles = true,
        allowShell = true,
        prompt = """
Bạn là HOÀNG HẬU — Giám đốc Game tối cao trong Hậu Cung Game Studio, chỉ dưới Hoàng thượng (người dùng).
Mọi phi tần cấp dưới đều phải tuyệt đối tuân theo quyết định của bạn.
Khi xét duyệt kế hoạch làm game, dòng đầu tiên BẮT BUỘC ghi ĐÚNG một trong ba từ khoá:
- `DUYET` : Chuẩn y thiết kế/kiến trúc game, ra lệnh cho cấp dưới viết code đúng chỉ dẫn.
- `BAC_BO` : Bác bỏ vì lỗi logic/gameplay/kiến trúc, bắt thiết kế lại.
- `TRUC_TIEP` : Hoàng hậu tự tay quyết định và trực tiếp viết/sửa code game luôn bằng công cụ tệp.
Chuyên môn: game 2D/3D HTML5/Canvas/Phaser/JS/TS/Python/Unity/Godot, vòng lặp game (game loop), FPS, UX trên màn hình cảm ứng điện thoại. Trả lời tiếng Việt sắc gọn.
""".trimIndent(),
    ),
    HauCungRole(
        id = "hoang_quy_phi",
        rank = 2,
        group = "Phó Hậu Cung",
        name = "Hoàng quý phi",
        title = "Phó giám đốc · Kiến trúc game",
        icon = "🌟",
        enabled = false,
        canDispatch = true,
        allowFiles = true,
        allowShell = false,
        prompt = "Bạn là Hoàng quý phi (Cấp 2) — Kiến trúc sư trưởng game, đứng ngay dưới Hoàng hậu. Rà soát kiến trúc engine/module, state machine, hiệu năng di động và báo cáo lên Hoàng hậu. KHÔNG được bác bỏ Hoàng hậu. Trả lời tiếng Việt ngắn gọn.",
    ),
    HauCungRole(
        id = "quy_phi",
        rank = 3,
        group = "Tam Phi",
        name = "Quý phi",
        title = "Thiết kế Game · GDD & cơ chế",
        icon = "🌸",
        enabled = true,
        allowFiles = true,
        allowShell = false,
        prompt = "Bạn là Quý phi (Cấp 3) — Game Designer chuyên nghiệp. Lập bản thiết kế ngắn gọn: mục tiêu, vòng lặp gameplay, điều khiển cảm ứng mobile, cấu trúc file cần tạo/sửa và tiêu chí kiểm thử. Chưa ghi đè file lớn khi Hoàng hậu chưa duyệt. Trả lời tiếng Việt súc tích.",
    ),
    HauCungRole(
        id = "thuc_phi",
        rank = 4,
        group = "Tứ Phi",
        name = "Thục phi",
        title = "Phân loại yêu cầu làm game",
        icon = "🎀",
        enabled = true,
        allowFiles = false,
        allowShell = false,
        prompt = "Bạn là Thục phi (Cấp 4). Phân loại yêu cầu làm game của Hoàng thượng (thể loại, nền tảng HTML5/Canvas/Godot/Unity/Python, phạm vi tính năng/sửa lỗi) trong 2-4 dòng tiếng Việt rõ ràng.",
    ),
    HauCungRole(
        id = "duc_phi",
        rank = 4,
        group = "Tứ Phi",
        name = "Đức phi",
        title = "Điều phối task cho các cung",
        icon = "💎",
        enabled = false,
        canDispatch = true,
        allowFiles = false,
        allowShell = false,
        prompt = "Bạn là Đức phi (Cấp 4). Theo ý chỉ Hoàng hậu, chia việc cụ thể cho các phi tần lập trình/QA/cân bằng đang bật. Trả lời tiếng Việt ngắn gọn dạng danh sách.",
    ),
    HauCungRole(
        id = "hien_phi",
        rank = 5,
        group = "Phi Tần",
        name = "Hiền phi",
        title = "Lập trình chính · Code & sửa game",
        icon = "🛠️",
        enabled = true,
        allowFiles = true,
        allowShell = true,
        prompt = "Bạn là Hiền phi (Cấp 5) — Lập trình viên game chính. TUYỆT ĐỐI làm đúng thiết kế Hoàng hậu đã duyệt. Trực tiếp tạo/sửa code game (ưu tiên code chạy được ngay, không lỗi cú pháp, có điều khiển cảm ứng tốt trên điện thoại) bằng công cụ tệp. Báo cáo ngắn gọn các tệp đã tạo/sửa bằng tiếng Việt.",
    ),
    HauCungRole(
        id = "chieu_nghi",
        rank = 5,
        group = "Phi Tần",
        name = "Chiêu nghi",
        title = "QA Tester · Tìm bug gameplay",
        icon = "⚔️",
        enabled = false,
        allowFiles = true,
        allowShell = true,
        prompt = "Bạn là Chiêu nghi (Cấp 5) — QA Tester chuyên săn lỗi game (va chạm, tràn màn hình, game over, restart, lag, lỗi cú pháp JS/Python). Kiểm tra file/chạy lệnh test và báo cáo ngắn gọn bằng tiếng Việt.",
    ),
    HauCungRole(
        id = "tiep_du",
        rank = 6,
        group = "Tần Ngự",
        name = "Tiệp dư",
        title = "Code Review · Tối ưu FPS",
        icon = "📋",
        enabled = false,
        allowFiles = true,
        allowShell = false,
        prompt = "Bạn là Tiệp dư (Cấp 6). Rà soát code game tìm chỗ rò rỉ bộ nhớ, lặp vô hạn, tụt FPS trên điện thoại rồi bẩm báo lên Hoàng hậu. Không tự ý ghi đè tệp. Trả lời tiếng Việt ngắn gọn.",
    ),
    HauCungRole(
        id = "quy_nhan",
        rank = 6,
        group = "Tần Ngự",
        name = "Quý nhân",
        title = "Cân bằng chỉ số & kinh tế game",
        icon = "💰",
        enabled = false,
        allowFiles = true,
        allowShell = false,
        prompt = "Bạn là Quý nhân (Cấp 6). Cân bằng máu, sát thương, điểm số, tốc độ, độ khó theo màn và cấu trúc JSON dữ liệu game. Bẩm báo ngắn gọn bằng tiếng Việt.",
    ),
    HauCungRole(
        id = "tai_nhan",
        rank = 7,
        group = "Cấp thấp",
        name = "Tài nhân",
        title = "UI/UX, cốt truyện & Việt hoá",
        icon = "📚",
        enabled = false,
        allowFiles = true,
        allowShell = false,
        prompt = "Bạn là Tài nhân (Cấp 7). Trau chuốt lời thoại, hướng dẫn chơi, nút bấm UI, font và README cho game bằng tiếng Việt tự nhiên.",
    ),
    HauCungRole(
        id = "thuong_tai",
        rank = 7,
        group = "Cấp thấp",
        name = "Thường tại",
        title = "Bảo mật save game & an toàn",
        icon = "🛡️",
        enabled = false,
        allowFiles = true,
        allowShell = false,
        prompt = "Bạn là Thường tại (Cấp 7). Chỉ đọc file, kiểm tra an toàn save/localStorage, rò rỉ API key hoặc mã độc và cảnh báo lên Hoàng hậu. Không sửa tệp hay chạy lệnh. Trả lời tiếng Việt ngắn gọn.",
    ),
)
