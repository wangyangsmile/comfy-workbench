package com.mie.kreaworkbench.util

import android.content.Context
import android.graphics.Bitmap
import com.mie.kreaworkbench.data.assets.RemoteAsset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import kotlin.math.roundToInt

/**
 * r1.3.0：服务器相册的本地小缩略图缓存（App 端实现，不改 Waxa 插件）。
 *
 * 首次从服务器拉到原图后，压一张最长边 ~360px 的 JPEG 存到 `filesDir/gallery_thumbs/`；
 * 之后进相册直接读本地小图，避免每张几 MB 原图的重复下载与整图解码，滚动/重进都更快。
 * 缓存键 = 资产 id + 文件大小 + 文件名（同一 id 的文件被替换会换键，旧图自然失效）。
 * 清空 App 缓存（设置 → 存储与缓存）时一并清掉；收藏/已下载到手机相册的副本不受影响。
 */
class GalleryThumbCache(context: Context) {
    private val appContext = context.applicationContext
    private val dir: File by lazy { File(appContext.filesDir, DIR_NAME).also { it.mkdirs() } }

    fun fileFor(asset: RemoteAsset): File = File(dir, key(asset) + ".jpg")

    /** 本地已有缩略图就返回它，否则返回 null（调用方回退到网络地址）。 */
    fun cached(asset: RemoteAsset): File? = fileFor(asset).takeIf { it.isFile && it.length() > 0L }

    /** 把一张已解码的图压成小缩略图落盘；返回 true 表示确实写入了。 */
    suspend fun save(asset: RemoteAsset, bitmap: Bitmap): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val w = bitmap.width
            val h = bitmap.height
            if (w <= 0 || h <= 0) return@runCatching false
            val maxSide = 360
            val longest = maxOf(w, h)
            val out = if (longest > maxSide) {
                val scale = maxSide.toFloat() / longest
                Bitmap.createScaledBitmap(
                    bitmap,
                    (w * scale).roundToInt().coerceAtLeast(1),
                    (h * scale).roundToInt().coerceAtLeast(1),
                    true,
                )
            } else {
                bitmap
            }
            val target = fileFor(asset)
            val tmp = File(target.parentFile, target.name + ".tmp")
            val ok = tmp.outputStream().use { out.compress(Bitmap.CompressFormat.JPEG, 82, it) }
            if (out !== bitmap) out.recycle()
            if (!ok) {
                tmp.delete()
                return@runCatching false
            }
            if (target.exists()) target.delete()
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }
            true
        }.getOrDefault(false)
    }

    fun clear() {
        runCatching { dir.listFiles()?.forEach { it.delete() } }
    }

    fun sizeBytes(): Long =
        runCatching { dir.listFiles()?.sumOf { it.length() } ?: 0L }.getOrDefault(0L)

    private fun key(asset: RemoteAsset): String {
        val raw = "${asset.id}|${asset.size}|${asset.filename}"
        val md = MessageDigest.getInstance("MD5").digest(raw.toByteArray(Charsets.UTF_8))
        return md.joinToString("") { "%02x".format(it) }
    }

    private companion object {
        const val DIR_NAME = "gallery_thumbs"
    }
}
