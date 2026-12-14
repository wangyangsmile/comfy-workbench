package com.mie.kreaworkbench.data.workflows

import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.round

/**
 * LoRA 栈：两家插件的「一个节点管多个 LoRA」能力，序列化方式不同但语义一致。
 *
 * 1) AusBoss：class_type = AUSBOSS_NODES_LoraLoader（Python 类名 AusBossLoraLoader）。
 *    整条栈序列化在 **STRING** 输入 `inputs.loras` 里（默认 "[]"），节点只有 model / clip 两条连线。
 * 2) LoraManager：class_type = "Lora Loader (LoraManager)"（cnr_id = comfyui-lora-manager）。
 *    `inputs.loras` 是对象 `{"__value__":[行…]}`，强度是字符串；另有派生显示字段 `inputs.text`。
 *
 * 两家都只需改数据、不插节点、不重连线。本文件同时负责两种方言的识别 / 解析 / 序列化 / 写回。
 *
 * AusBoss 行结构对齐上游 `js/shared/lora_stack.mjs::newRow()`：
 * `{id, name, strength, strength_clip, enabled, triggers}`；分组另带 `group` / `group_off`。
 *
 * AusBoss 上游运行期规则（`nodes/_lora_helpers.py::parse_lora_stack`）：
 * - `""` / `"[]"` / null → 空栈，合法；不是合法 JSON 数组 → 抛错，整批失败
 * - `name` 为空的行被跳过（不报错）
 * - `strength` 夹在 [-10, 10]；`strength_clip` 缺省时取 `strength`
 * - 文件找不到时：`on_missing="error"`（默认）在校验阶段直接失败并报出文件名
 *
 * LoraManager 上游规则（`py/nodes/lora_loader.py`）：
 * - 后端 `del text`，只读 `loras`；`active=false` 的行跳过
 * - `VALIDATE_INPUTS` 会在入队前校验**开着的行**都能在本机找到，找不到直接拒绝
 *
 * 本文件全是纯函数（只依赖 org.json），JVM 单测直接调用。
 */

/** 栈所在的输入字段名。 */
const val LORA_STACK_FIELD = "loras"

/** 强度上下限，与上游 STRENGTH_MIN / STRENGTH_MAX 一致。 */
const val LORA_STACK_STRENGTH_MIN = -10.0
const val LORA_STACK_STRENGTH_MAX = 10.0

/** 一行 LoRA。id 只给前端做行身份（行上连线名 strength_<id>），运行期不读。 */
data class LoraStackRow(
    val id: String,
    val name: String,
    val strength: Double,
    val strengthClip: Double,
    val enabled: Boolean,
    val triggers: String = "",
    val group: String = "",
    val groupOff: Boolean = false,
)

/** 工作流里识别到的一个栈节点。editable=false 表示 loras 被连线或原文不可解析，只读。 */
data class LoraStackNode(
    val nodeId: String,
    val classType: String,
    val nodeTitle: String,
    val rows: List<LoraStackRow>,
    val editable: Boolean,
    val dialect: LoraStackDialect = LoraStackDialect.AUSBOSS,
)

/**
 * 同一个「LoRA 栈」能力，两家插件的序列化方式不同：
 * - [AUSBOSS]：`inputs.loras` 是 **String**，内容为行数组的 JSON 文本
 * - [LORA_MANAGER]：`inputs.loras` 是 **对象** `{"__value__": [行…]}`，强度是字符串，
 *   另有一个派生字段 `inputs.text`（`<lora:名字:强度>` 标签，后端 `del text` 不读，只为前端显示一致）
 */
enum class LoraStackDialect { AUSBOSS, LORA_MANAGER }

/** 夹紧并保留两位小数（对齐上游 roundStrength）。 */
fun clampStackStrength(value: Double): Double =
    if (!value.isFinite()) 1.0 else round(value.coerceIn(LORA_STACK_STRENGTH_MIN, LORA_STACK_STRENGTH_MAX) * 100) / 100

private fun strengthOf(raw: Any?, fallback: Double): Double = when (raw) {
    is Number -> raw.toDouble().takeIf { it.isFinite() }
    is String -> raw.trim().toDoubleOrNull()?.takeIf { it.isFinite() }
    else -> null
}?.let { clampStackStrength(it) } ?: fallback

/** 连线引用 [字符串, 整数]（与 inferOne / LoraToggle 同形）。 */
private fun isLinkValue(value: Any?): Boolean =
    value is JSONArray && value.length() == 2 && value.opt(0) is String && value.opt(1) is Number

/** 单个行对象 → [LoraStackRow]。缺字段按上游默认值补齐。 */
fun stackRowOf(o: JSONObject): LoraStackRow {
    val strength = strengthOf(o.opt("strength"), 1.0)
    return LoraStackRow(
        id = o.optString("id"),
        name = o.optString("name"),
        strength = strength,
        strengthClip = strengthOf(o.opt("strength_clip"), strength),
        enabled = if (o.has("enabled")) o.optBoolean("enabled", true) else true,
        triggers = o.optString("triggers"),
        group = o.optString("group"),
        groupOff = o.optBoolean("group_off", false),
    )
}

/** 行对象数组 → 行列表。非对象元素直接跳过（上游会报错，这里宽容处理）。 */
fun stackRowsOf(arr: JSONArray): List<LoraStackRow> = buildList {
    for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { add(stackRowOf(it)) }
}

/**
 * 序列化后的栈字符串 → 行列表。
 * 合法 JSON 数组返回列表（空数组返回空列表）；非法 JSON / 不是数组返回 **null**，
 * 调用方据此降级为只读，不要当成「空栈」把用户原始数据冲掉。
 */
fun parseStackRows(raw: String?): List<LoraStackRow>? {
    val text = raw?.trim().orEmpty()
    if (text.isEmpty() || text == "[]") return emptyList()
    return try {
        stackRowsOf(JSONArray(text))
    } catch (_: Exception) {
        null
    }
}

/** 行 → JSON 对象（字段顺序与上游一致）。 */
fun stackRowJson(row: LoraStackRow): JSONObject = JSONObject().apply {
    put("id", row.id)
    put("name", row.name)
    putNumber("strength", row.strength)
    putNumber("strength_clip", row.strengthClip)
    put("enabled", row.enabled)
    put("triggers", row.triggers)
    if (row.group.isNotEmpty()) put("group", row.group)
    if (row.groupOff) put("group_off", true)
}

private fun JSONObject.putNumber(key: String, value: Double) {
    val v: Any = if (abs(value - floor(value)) < 1e-9 && abs(value) < 1e15) value.toLong() else value
    put(key, v)
}

/** 行列表 → 序列化字符串。 */
fun serializeStackRows(rows: List<LoraStackRow>): String {
    val arr = JSONArray()
    for (row in rows) arr.put(stackRowJson(row))
    return arr.toString()
}

/** 新建一行；[seq] 只用来让同一毫秒内连续添加的 id 不撞。 */
fun newStackRow(name: String, strength: Double = 1.0, seq: Int = 0): LoraStackRow {
    val id = "r" + System.currentTimeMillis().toString(36) + seq
    val s = clampStackStrength(strength)
    return LoraStackRow(id = id, name = name, strength = s, strengthClip = s, enabled = true)
}

/**
 * 全图识别栈节点。判定：类名（忽略大小写）含 lora，且 inputs 里有 [LORA_STACK_FIELD]。
 * - 值是 String 且能解析 → AusBoss 栈，editable=true
 * - 值是带 `__value__` 的对象 → LoraManager 栈，editable=true
 * - 值不能解析 / 是连线数组 → rows 空，editable=false（只读，不覆盖原文）
 */
fun loraStackNodes(wf: JSONObject): List<LoraStackNode> = buildList {
    val ids = wf.keys().asSequence().toList().sortedBy { it.toIntOrNull() ?: Int.MAX_VALUE }
    for (nid in ids) {
        val node = wf.optJSONObject(nid) ?: continue
        val classType = node.optString("class_type")
        if (!baseClass(classType).contains("lora", ignoreCase = true)) continue
        val inputs = node.optJSONObject("inputs") ?: continue
        if (!inputs.has(LORA_STACK_FIELD)) continue
        val raw = inputs.opt(LORA_STACK_FIELD)
        val title = node.optJSONObject("_meta")?.optString("title").orEmpty().ifBlank { classType }

        val dialect: LoraStackDialect
        val parsed: List<LoraStackRow>?
        when {
            raw is String -> {
                dialect = LoraStackDialect.AUSBOSS
                parsed = parseStackRows(raw)
            }
            raw is JSONObject && raw.has(LORA_MANAGER_VALUE_KEY) -> {
                dialect = LoraStackDialect.LORA_MANAGER
                parsed = parseLoraManagerRows(raw)
            }
            else -> {
                // 连线数组或未知格式：给一个只读节点，别把它当空栈覆盖掉
                add(
                    LoraStackNode(
                        nodeId = nid,
                        classType = classType,
                        nodeTitle = title,
                        rows = emptyList(),
                        editable = false,
                        dialect = LoraStackDialect.AUSBOSS,
                    ),
                )
                continue
            }
        }
        add(
            LoraStackNode(
                nodeId = nid,
                classType = classType,
                nodeTitle = title,
                rows = parsed.orEmpty(),
                editable = parsed != null,
                dialect = dialect,
            ),
        )
    }
}

/**
 * 提交前把栈写回工作流（就地修改 wf）。
 * [stacks] 形状：`{"<nodeId>": [行对象…]}`，整栈替换。
 * 按节点现有值的形态判定方言：String → AusBoss；`{"__value__":…}` → LoraManager。
 * 跳过：节点不存在、没有 loras 字段、loras 被连线。返回实际写入的节点数。
 */
fun applyLoraStacks(wf: JSONObject, stacks: JSONObject?): Int {
    if (stacks == null || stacks.length() == 0) return 0
    var written = 0
    val keys = stacks.keys()
    while (keys.hasNext()) {
        val nid = keys.next()
        val inputs = wf.optJSONObject(nid)?.optJSONObject("inputs") ?: continue
        if (!inputs.has(LORA_STACK_FIELD)) continue
        val existing = inputs.opt(LORA_STACK_FIELD)
        if (isLinkValue(existing)) continue
        val arr = stacks.optJSONArray(nid) ?: continue
        val rows = stackRowsOf(arr)
        when {
            existing is String -> inputs.put(LORA_STACK_FIELD, serializeStackRows(rows))
            existing is JSONObject && existing.has(LORA_MANAGER_VALUE_KEY) -> {
                inputs.put(LORA_STACK_FIELD, serializeLoraManagerValue(rows))
                // text 是派生显示字段（后端 del text 不读）；被连线时不碰
                if (inputs.has(LORA_MANAGER_TEXT_FIELD) &&
                    !isLinkValue(inputs.opt(LORA_MANAGER_TEXT_FIELD))
                ) {
                    inputs.put(LORA_MANAGER_TEXT_FIELD, loraManagerSyntaxText(rows))
                }
            }
            else -> continue
        }
        written++
    }
    return written
}

/** 开着的行数（界面「2/2 on」计数）。 */
fun enabledCount(rows: List<LoraStackRow>): Int = rows.count { it.enabled }

// ---------------------------------------------------------------------------
// LoraManager（class_type = "Lora Loader (LoraManager)"，cnr_id = comfyui-lora-manager）
// ---------------------------------------------------------------------------

/** 它的 loras 值是 `{"__value__": [行…]}`（前端 widget 的序列化外壳）。 */
const val LORA_MANAGER_VALUE_KEY = "__value__"

/** 派生显示字段：`<lora:名字:强度>` 标签串。后端 `load_loras` 里 `del text`，不参与出图。 */
const val LORA_MANAGER_TEXT_FIELD = "text"

/** 强度统一写成两位小数字符串（与插件前端一致：`"1.00"` / `"-5.00"`）。 */
fun loraManagerStrengthText(value: Double): String = String.format(Locale.US, "%.2f", value)

private fun rawStrengthOf(raw: Any?): Double? = when (raw) {
    is Number -> raw.toDouble().takeIf { it.isFinite() }
    is String -> raw.trim().toDoubleOrNull()?.takeIf { it.isFinite() }
    else -> null
}

/**
 * LoraManager 的 loras 对象 → 行列表。
 * 与 AusBoss 的差别：强度允许任意值（插件不做 ±10 夹紧，示例里就有 -5.00），所以这里**不夹**。
 * 行 id 由插件不提供，这里按序号生成（只用于界面内定位）。
 */
fun parseLoraManagerRows(value: JSONObject): List<LoraStackRow>? {
    val arr = value.optJSONArray(LORA_MANAGER_VALUE_KEY) ?: return null
    return buildList {
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val strength = rawStrengthOf(o.opt("strength")) ?: 1.0
            add(
                LoraStackRow(
                    id = "lm$i",
                    name = o.optString("name"),
                    strength = strength,
                    strengthClip = rawStrengthOf(o.opt("clipStrength")) ?: strength,
                    enabled = o.optBoolean("active", true),
                ),
            )
        }
    }
}

/**
 * 行列表 → LoraManager 的 loras 对象。
 * 保真插件自己的字段集：name / strength / clipStrength / active / expanded / selected / locked。
 */
fun serializeLoraManagerValue(rows: List<LoraStackRow>): JSONObject {
    val arr = JSONArray()
    for (row in rows) {
        arr.put(
            JSONObject().apply {
                put("name", row.name)
                put("strength", loraManagerStrengthText(row.strength))
                put("clipStrength", loraManagerStrengthText(row.strengthClip))
                put("active", row.enabled)
                put("expanded", false)
                put("selected", false)
                put("locked", false)
            },
        )
    }
    return JSONObject().put(LORA_MANAGER_VALUE_KEY, arr)
}

/**
 * 行列表 → 插件的 text 标签串：`<lora:名字:1.00> <lora:名字2:-5.00>`。
 * 只收开着的行（插件运行时同样跳过 active=false），名字为空的不写。
 * 后端不读这个字段，写它只为在 ComfyUI 网页端打开时显示一致。
 */
fun loraManagerSyntaxText(rows: List<LoraStackRow>): String =
    rows.filter { it.enabled && it.name.isNotBlank() }
        .joinToString(" ") { "<lora:${it.name}:${loraManagerStrengthText(it.strength)}>" }

/** 换掉某一行（按 id 定位，删行后索引会变，用 id 更稳）。 */
fun List<LoraStackRow>.withRow(row: LoraStackRow): List<LoraStackRow> =
    map { if (it.id == row.id) row else it }

/** 删掉某一行。 */
fun List<LoraStackRow>.withoutRow(id: String): List<LoraStackRow> = filterNot { it.id == id }

/** 上移 / 下移；到边界不动。 */
fun List<LoraStackRow>.movedRow(id: String, delta: Int): List<LoraStackRow> {
    val from = indexOfFirst { it.id == id }
    if (from < 0) return this
    val to = from + delta
    if (to !in indices) return this
    val out = toMutableList()
    val row = out.removeAt(from)
    out.add(to, row)
    return out
}

/** 整体开关：全部置为 [on]。 */
fun List<LoraStackRow>.allEnabled(on: Boolean): List<LoraStackRow> = map { it.copy(enabled = on) }
