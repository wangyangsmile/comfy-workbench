package com.mie.kreaworkbench.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.mie.kreaworkbench.KreaApp
import com.mie.kreaworkbench.R
import com.mie.kreaworkbench.ui.locale.str
import com.mie.kreaworkbench.data.db.ImageRow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import java.io.File

sealed class SaveOutcome {
    data object Already : SaveOutcome()
    data class Saved(val uri: String) : SaveOutcome()
    data class Failed(val message: String) : SaveOutcome()
}

fun albumUriExists(context: Context, uriString: String): Boolean {
    if (uriString.isBlank()) return false
    return try {
        val uri = Uri.parse(uriString)
        context.contentResolver.query(uri, arrayOf(MediaStore.Images.Media._ID), null, null, null)?.use {
            it.moveToFirst()
        } == true
    } catch (_: Exception) {
        false
    }
}

fun saveToAlbum(context: Context, file: File, displayName: String): String {
    // MIME 按文件真实扩展名给（bug 修复：以前 gif/webp 之外一律 image/png）
    val mime = mimeForImage(file.extension.ifBlank { "png" })
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
        put(MediaStore.Images.Media.MIME_TYPE, mime)
        if (Build.VERSION.SDK_INT >= 29) {
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Comfy直连")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
    }
    val resolver = context.contentResolver
    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        ?: error(context.str(R.string.err_album))
    resolver.openOutputStream(uri).use { out ->
        requireNotNull(out) { context.str(R.string.err_album) }
        file.inputStream().use { it.copyTo(out) }
    }
    if (Build.VERSION.SDK_INT >= 29) {
        values.clear()
        values.put(MediaStore.Images.Media.IS_PENDING, 0)
        resolver.update(uri, values, null, null)
    }
    return uri.toString()
}

/** 视频入相册：Movies/Comfy直连（MediaStore.Video）。 */
fun saveVideoToAlbum(context: Context, file: File, displayName: String): String {
    val mime = mimeForVideo(file.extension.ifBlank { "mp4" })
    val values = ContentValues().apply {
        put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
        put(MediaStore.Video.Media.MIME_TYPE, mime)
        if (Build.VERSION.SDK_INT >= 29) {
            put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/Comfy直连")
            put(MediaStore.Video.Media.IS_PENDING, 1)
        }
    }
    val resolver = context.contentResolver
    val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
        ?: error(context.str(R.string.err_album))
    resolver.openOutputStream(uri).use { out ->
        requireNotNull(out) { context.str(R.string.err_album) }
        file.inputStream().use { it.copyTo(out) }
    }
    if (Build.VERSION.SDK_INT >= 29) {
        values.clear()
        values.put(MediaStore.Video.Media.IS_PENDING, 0)
        resolver.update(uri, values, null, null)
    }
    return uri.toString()
}

fun saveImageIfNeeded(context: Context, row: ImageRow): SaveOutcome {
    if (row.savedToAlbum && albumUriExists(context, row.albumUri)) {
        return SaveOutcome.Already
    }
    val file = File(row.localPath)
    if (!file.exists()) return SaveOutcome.Failed(context.str(R.string.err_file_missing))
    return try {
        // 展示名带真实扩展名；gif 虽由视频节点产出，但本质是动图，按图片入 Pictures（MIME 才对）
        val ext = file.extension.ifBlank { if (row.kind == "video") "mp4" else "png" }.lowercase()
        val uri = if (row.kind == "video" && ext != "gif") {
            saveVideoToAlbum(context, file, "krea_${row.id}.$ext")
        } else {
            saveToAlbum(context, file, "krea_${row.id}.$ext")
        }
        SaveOutcome.Saved(uri)
    } catch (e: Exception) {
        SaveOutcome.Failed(e.message ?: context.str(R.string.err_save))
    }
}

/**
 * 删除一行的本地文件 + 数据库行（同事务写墓碑，防 needsWork 把删掉的产物当「没拿全」重下）。
 *
 * round19b：不再有「同时删除服务端文件」这个选项。直连 ComfyUI 之后手机端本来就没有删除远端
 * 资源的能力（`ComfyApi.deleteRemoteImage` 一直是个空实现），删除弹窗上的那个勾选框是历史遗留，
 * 已从图库与查看页一并下线；这里也不再有任何「服务端删除失败」的返回。
 *
 * [bumpRevision] = false 用于批量删除：整批删完由调用方统一 bump 一次（round19）。
 * round18 的做法是「删第 1 张就 bump」，结果是 bump 把两个观察者的全表读叫起来之后，
 * 第 2~5 张还在写库 —— 读游标与写事务在同一连接上并发，这正是那一版真机仍然闪退的时序。
 * 现在调用方（`GalleryScreen.delete`）传 false，循环结束、写操作全部落地后才 `revision.update`。
 */
suspend fun persistDelete(app: KreaApp, row: ImageRow, bumpRevision: Boolean = true) {
    withContext(Dispatchers.IO) {
        File(row.localPath).delete()
        // 视频的首帧缩略图缓存（<视频名>.jpg）一并清掉，不留孤儿
        if (row.kind == "video") {
            VideoThumb.thumbPath(row.localPath)?.delete()
        }
        app.container.db.tombstoneAndDelete(row)
    }
    if (bumpRevision) app.container.engine.revision.update { it + 1 }
}

fun shareImage(context: Context, file: File) {
    val uri = FileProvider.getUriForFile(context, context.packageName + ".files", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "image/*"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, context.str(R.string.action_share)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

fun shareVideo(context: Context, file: File) {
    val uri = FileProvider.getUriForFile(context, context.packageName + ".files", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = mimeForVideo(file.extension)
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, context.str(R.string.action_share)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

/** r1.2：服务器图库「下载到手机」的落盘目录：Pictures/ComfyWorkbench（无则自动创建）。 */
const val WORKBENCH_ALBUM_DIR = "ComfyWorkbench"
private const val WORKBENCH_RELATIVE_PATH = "Pictures/$WORKBENCH_ALBUM_DIR"

/** 按文件名扩展名给图片 MIME；未知扩展名按 png。 */
fun mimeForRemoteImage(filename: String): String = when (filename.substringAfterLast('.', "").lowercase()) {
    "jpg", "jpeg" -> "image/jpeg"
    "webp" -> "image/webp"
    "gif" -> "image/gif"
    "bmp" -> "image/bmp"
    "heic", "heif" -> "image/heic"
    else -> "image/png"
}

/** 同名文件已存在时依次加 -1、-2…，返回不与相册目录冲突的展示名。 */
fun uniqueWorkbenchName(context: Context, displayName: String): String {
    val safe = displayName.ifBlank { "image.png" }
    val ext = safe.substringAfterLast('.', "")
    val hasExt = ext.isNotEmpty() && ext != safe
    val base = if (hasExt) safe.substringBeforeLast('.') else safe
    val suffix = if (hasExt) ".$ext" else ""
    var candidate = safe
    var i = 1
    while (workbenchNameExists(context, candidate) && i <= 999) {
        candidate = "$base-$i$suffix"
        i++
    }
    return candidate
}

private fun workbenchNameExists(context: Context, name: String): Boolean = try {
    val resolver = context.contentResolver
    if (Build.VERSION.SDK_INT >= 29) {
        resolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            arrayOf(MediaStore.Images.Media._ID),
            "${MediaStore.Images.Media.DISPLAY_NAME}=? AND ${MediaStore.Images.Media.RELATIVE_PATH} LIKE ?",
            arrayOf(name, "$WORKBENCH_RELATIVE_PATH%"),
            null,
        )?.use { it.moveToFirst() } == true
    } else {
        val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), WORKBENCH_ALBUM_DIR)
        File(dir, name).exists()
    }
} catch (_: Exception) {
    false
}

/**
 * 把远程图库原图字节流存进手机相册 Pictures/ComfyWorkbench。
 * API 29+ 走 MediaStore（RELATIVE_PATH + IS_PENDING，失败回滚删除占位行）；
 * API 26–28 直接写公共 Pictures/ComfyWorkbench 并通知媒体扫描。返回写入后的 URI。
 */
fun saveRemoteImageToAlbum(context: Context, bytes: ByteArray, displayName: String): String {
    val mime = mimeForRemoteImage(displayName)
    val name = uniqueWorkbenchName(context, displayName)
    if (Build.VERSION.SDK_INT < 29) {
        val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), WORKBENCH_ALBUM_DIR)
        if (!dir.exists()) dir.mkdirs()
        val file = File(dir, name)
        file.writeBytes(bytes)
        MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), arrayOf(mime), null)
        return Uri.fromFile(file).toString()
    }
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, name)
        put(MediaStore.Images.Media.MIME_TYPE, mime)
        put(MediaStore.Images.Media.RELATIVE_PATH, WORKBENCH_RELATIVE_PATH)
        put(MediaStore.Images.Media.IS_PENDING, 1)
    }
    val resolver = context.contentResolver
    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        ?: error(context.str(R.string.err_album))
    try {
        resolver.openOutputStream(uri).use { out ->
            requireNotNull(out) { context.str(R.string.err_album) }
            out.write(bytes)
        }
        values.clear()
        values.put(MediaStore.Images.Media.IS_PENDING, 0)
        resolver.update(uri, values, null, null)
    } catch (e: Exception) {
        runCatching { resolver.delete(uri, null, null) }
        throw e
    }
    return uri.toString()
}
