package com.mie.kreaworkbench.data.workflows

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.round

/**
 * AusBoss LoRA 栈：class_type = AUSBOSS_NODES_LoraLoader（Python 类名 AusBossLoraLoader）。
 *
 * 这类节点把**整条 LoRA 栈序列化在一个 STRING 输入** `inputs.loras` 里（默认 "[]"），
 * 节点本身只有 model / clip 两条连线。所以「新增 / 删除 / 调强度 / 调顺序」全部是改这串 JSON——
 * 不插节点、不重连线、不动图拓扑。
 *
 * 行结构对齐上游 `js/shared/lora_stack.mjs::newRow()`：
 * `{id, name, strength, strength_clip, enabled, triggers}`；分组另带 `group` / `group_off`。
 *
 * 上游运行期规则（`nodes/_lora_helpers.py::parse_lora_stack`）：
 * - `""` / `"[]"` / null → 空栈，合法；不是合法 JSON 数组 → 抛错，整批失败
 * - `name` 为空的行被跳过（不报错），所以「空行」是合法中间态
 * - `strength` 夹在 [-10, 10]；`strength_clip` 缺省时取 `strength`
 * - 文件找不到时：`on_missing="error"`（默认）在校验阶段直接失败并报出文件名
 * - 应用顺序 = 数组顺序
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
)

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
 * - 值是 String 且能解析 → rows 有值，editable=true
 * - 值是 String 但不能解析 → rows 空，editable=false（只读，不覆盖原文）
 * - 值是连线数组 → rows 空，editable=false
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
        val parsed = (raw as? String)?.let { parseStackRows(it) }
        val title = node.optJSONObject("_meta")?.optString("title").orEmpty().ifBlank { classType }
        add(
            LoraStackNode(
                nodeId = nid,
                classType = classType,
                nodeTitle = title,
                rows = parsed.orEmpty(),
                editable = raw is String && parsed != null,
            ),
        )
    }
}

/**
 * 提交前把栈写回工作流（就地修改 wf）。
 * [stacks] 形状：`{"<nodeId>": [行对象…]}`，整栈替换。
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
        if (isLinkValue(inputs.opt(LORA_STACK_FIELD))) continue
        val arr = stacks.optJSONArray(nid) ?: continue
        inputs.put(LORA_STACK_FIELD, serializeStackRows(stackRowsOf(arr)))
        written++
    }
    return written
}

/** 开着的行数（界面「2/2 on」计数）。 */
fun enabledCount(rows: List<LoraStackRow>): Int = rows.count { it.enabled }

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
