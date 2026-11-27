package com.zenithmobile.app

import android.content.Context
import org.json.JSONArray
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * 从 GitHub 拉取指定构建通道的最新 ZenithProxy.jar。
 * 手机上不跑官方 launcher，所以换版本 = 换通道 jar + 改 launch_config.json。
 */
object JarUpdater {

    private const val API = "https://api.github.com/repos/rfresh2/ZenithProxy/releases?per_page=60"

    data class Release(val tag: String, val channel: String)

    fun latestForChannel(channel: String): Release? {
        val body = httpGet(API) ?: return null
        val arr = JSONArray(body)
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val tag = o.optString("tag_name")
            if (tag.contains(".pre")) continue
            if (!tag.endsWith("+$channel")) continue
            if (o.optBoolean("draft")) continue
            return Release(tag, channel)
        }
        return null
    }

    fun download(ctx: Context, release: Release, onProgress: (Int) -> Unit): Result<File> {
        val url = "https://github.com/rfresh2/ZenithProxy/releases/download/" +
            java.net.URLEncoder.encode(release.tag, "UTF-8") + "/ZenithProxy.jar"
        val target = ConfigRepo.jarFile(ctx)
        val tmp = File(target.absolutePath + ".part")
        return try {
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 20000
                readTimeout = 30000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "ZenithMobile")
            }
            if (conn.responseCode !in 200..299) {
                return Result.failure(java.io.IOException("HTTP ${conn.responseCode}"))
            }
            val total = conn.contentLengthLong
            conn.inputStream.use { input ->
                tmp.outputStream().use { out ->
                    val buf = ByteArray(1 shl 16)
                    var done = 0L
                    var last = -1
                    while (true) {
                        val r = input.read(buf)
                        if (r < 0) break
                        out.write(buf, 0, r)
                        done += r
                        if (total > 0) {
                            val pct = (done * 100 / total).toInt()
                            if (pct != last) { last = pct; onProgress(pct) }
                        }
                    }
                }
            }
            if (tmp.length() < 5_000_000) {
                tmp.delete()
                return Result.failure(java.io.IOException("下载文件异常（${tmp.length()} 字节）"))
            }
            if (target.exists()) target.delete()
            tmp.renameTo(target)
            Prefs.channelVersion = release.tag
            Prefs.releaseChannel = release.channel
            ConfigRepo.writeLaunchConfig(ctx)
            Result.success(target)
        } catch (t: Throwable) {
            tmp.delete()
            Result.failure(t)
        }
    }

    private fun httpGet(url: String): String? = runCatching {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15000
            readTimeout = 20000
            setRequestProperty("User-Agent", "ZenithMobile")
            setRequestProperty("Accept", "application/vnd.github+json")
        }
        if (conn.responseCode !in 200..299) return null
        conn.inputStream.bufferedReader().readText()
    }.getOrNull()
}
