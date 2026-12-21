package com.mie.kreaworkbench.data.workflows

/**
 * LoRA 文件目录树：给「添加 LoRA」的选择器用（逐级展开 + 搜索）。
 *
 * 数据源是 `/object_info/LoraLoader` 的 `lora_name` 枚举，形态是服务器本地路径，
 * 例：`Moss\style\真实系\风格-真实系-空気感写真.safetensors`。
 *
 * 两家节点对文件名的写法不同，这里统一归一化：
 * - AusBoss（AUSBOSS_NODES_LoraLoader）：用**原始**写法（含扩展名、Windows 反斜杠）
 * - LoraManager（Lora Loader (LoraManager)）：用 `Moss/style/真实系/名字`（正斜杠、**去扩展名**）
 *
 * 本文件全是纯函数，JVM 单测直接调用。
 */

private val LORA_EXTENSIONS = listOf(".safetensors", ".ckpt", ".pt", ".bin", ".sft")

/** 单个文件在树里的节点。 */
data class LoraFile(
    /** 服务器原始写法（含扩展名，可能是反斜杠）——AusBoss 用这个写回。 */
    val raw: String,
    /** 去扩展名的显示名。 */
    val displayName: String,
    /** 归一化路径（正斜杠、去扩展名），例 `Moss/style/真实系/xxx`——LoraManager 用这个。 */
    val managerName: String,
    /** 所在目录的归一化路径（根为空串）。 */
    val dirPath: String,
)

/** 目录节点（递归）。 */
data class LoraDir(
    val name: String,
    val path: String,
    val dirs: List<LoraDir>,
    val files: List<LoraFile>,
    /** 递归文件数，用于折叠时显示「N 个」。 */
    val totalFiles: Int,
)

/** 选择器里的一行（扁平化后的可见行）。 */
sealed interface LoraTreeRow {
    data class DirRow(
        val dir: LoraDir,
        val depth: Int,
        val expanded: Boolean,
    ) : LoraTreeRow

    data class FileRow(val file: LoraFile, val depth: Int) : LoraTreeRow
}

/** `Moss\style\x.safetensors` → `["Moss","style","x.safetensors"]`；正反斜杠都认。 */
fun loraPathParts(raw: String): List<String> =
    raw.replace('\\', '/').split('/').filter { it.isNotBlank() }

/** 去掉已知 LoRA 扩展名（大小写不敏感）。 */
fun stripLoraExtension(name: String): String {
    val lower = name.lowercase()
    for (ext in LORA_EXTENSIONS) {
        if (lower.endsWith(ext)) return name.dropLast(ext.length)
    }
    return name
}

/** 服务器写法 → LoraManager 用的名字：正斜杠、去扩展名、保留目录。 */
fun loraManagerName(raw: String): String {
    val parts = loraPathParts(raw)
    if (parts.isEmpty()) return ""
    val head = parts.dropLast(1)
    val file = stripLoraExtension(parts.last())
    return (head + file).joinToString("/")
}

/** 服务器写法 → 所在目录（归一化，正斜杠，去扩展名不影响目录）。 */
fun loraDirPath(raw: String): String = loraPathParts(raw).dropLast(1).joinToString("/")

/** 单个文件 → [LoraFile]。 */
fun loraFileOf(raw: String): LoraFile {
    val parts = loraPathParts(raw)
    val fileName = parts.lastOrNull().orEmpty()
    return LoraFile(
        raw = raw,
        displayName = stripLoraExtension(fileName),
        managerName = loraManagerName(raw),
        dirPath = parts.dropLast(1).joinToString("/"),
    )
}

/**
 * 文件列表 → 目录树。目录与文件都按名字排序（忽略大小写）；
 * 空名 / 重复项安全忽略。
 */
fun buildLoraTree(files: List<String>): LoraDir {
    fun build(path: String, items: List<Pair<List<String>, String>>): LoraDir {
        val dirGroups = items.filter { it.first.size > 1 }.groupBy { it.first.first() }
        val leaves = items.filter { it.first.size <= 1 }
        val dirs = dirGroups.entries
            .sortedBy { it.key.lowercase() }
            .map { (name, group) ->
                build(
                    path = if (path.isEmpty()) name else "$path/$name",
                    items = group.map { it.first.drop(1) to it.second },
                )
            }
        val fileNodes = leaves
            .map { it.second }
            .distinct()
            .sortedBy { stripLoraExtension(loraPathParts(it).last()).lowercase() }
            .map { loraFileOf(it) }
        val name = if (path.isEmpty()) "" else path.substringAfterLast('/')
        return LoraDir(
            name = name,
            path = path,
            dirs = dirs,
            files = fileNodes,
            totalFiles = fileNodes.size + dirs.sumOf { it.totalFiles },
        )
    }
    return build("", files.filter { it.isNotBlank() }.distinct().map { loraPathParts(it) to it })
}

/**
 * 展开状态 → 可见行。每层里**当前目录的文件在前、子目录在后**（少一层点击就够着文件）；
 * [expanded] 是目录 path 集合。
 */
fun flattenLoraTree(root: LoraDir, expanded: Set<String>): List<LoraTreeRow> = buildList {
    fun walk(dir: LoraDir, depth: Int) {
        for (file in dir.files) add(LoraTreeRow.FileRow(file, depth))
        for (child in dir.dirs) {
            val open = child.path in expanded
            add(LoraTreeRow.DirRow(child, depth, open))
            if (open) walk(child, depth + 1)
        }
    }
    walk(root, 0)
}

/**
 * 搜索：按文件名或目录路径匹配（忽略大小写）；空查询返回空列表（调用方此时走树）。
 * 结果按「目录路径 + 文件名」排序，最多 [limit] 条。
 */
fun searchLoraFiles(root: LoraDir, query: String, limit: Int = 200): List<LoraFile> {
    val q = query.trim()
    if (q.isEmpty()) return emptyList()
    val out = ArrayList<LoraFile>()
    fun walk(dir: LoraDir) {
        for (file in dir.files) {
            if (out.size >= limit) return
            val hit = file.displayName.contains(q, ignoreCase = true) ||
                file.dirPath.contains(q, ignoreCase = true)
            if (hit) out.add(file)
        }
        for (child in dir.dirs) walk(child)
    }
    walk(root)
    return out.sortedWith(
        compareBy({ it.dirPath.lowercase() }, { it.displayName.lowercase() }),
    ).take(limit)
}

/** 打开选择器时默认展开的目录（根下第一层的 path 集合）。 */
fun defaultExpandedDirs(root: LoraDir): Set<String> = root.dirs.map { it.path }.toSet()
