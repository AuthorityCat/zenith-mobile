package com.zenithmobile.app

import android.content.Context
import java.io.File

/**
 * 首次使用的"一键安装运行环境"：拷贝 jar + 解压 JRE + 生成配置。
 */
object Bootstrap {

    fun needsInstall(ctx: Context): Boolean {
        val jarOk = ConfigRepo.jarFile(ctx).let { it.exists() && it.length() > 1_000_000 }
        return !jarOk || !RuntimeManager.isInstalled(ctx)
    }

    fun install(ctx: Context, onProgress: (Int, String) -> Unit): Result<String> {
        return try {
            onProgress(0, "检查 ZenithProxy.jar…")
            copyJarIfNeeded(ctx)

            val r = RuntimeManager.install(ctx, onProgress)
            r.getOrThrow()

            onProgress(97, "写入配置…")
            ConfigRepo.apply(ctx)
            ensureBundledPlugins(ctx)
            LogBus.append("[系统] 运行环境安装完成：${r.getOrNull()?.lineSequence()?.firstOrNull() ?: ""}")
            Result.success(r.getOrNull() ?: "")
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    /**
     * 内置插件（zn-state-bridge.jar）：把血量/饱食度/坐标/附近玩家写出来给 App 读。
     * 用户手动删了会补回来；BUNDLED_REV 变了（插件升级）就强制覆盖旧版本，
     * 否则老用户装的还是 1.0.0，读不到 near 字段。
     */
    private const val BUNDLED_REV = 4

    fun ensureBundledPlugins(ctx: Context) {
        runCatching {
            val dir = Plugins.dir(ctx)
            dir.mkdirs()
            val force = Prefs.bundledPluginRev < BUNDLED_REV
            val names = ctx.assets.list("plugins").orEmpty()
            names.filter { it.endsWith(".jar") }.forEach { name ->
                val target = File(dir, name)
                if (!force) {
                    if (target.exists() && target.length() > 0) return@forEach
                    if (File(dir, "$name.disabled").exists()) return@forEach
                }
                // 被用户禁用过的不强行启用，只替换文件内容
                val disabled = File(dir, "$name.disabled")
                val out = if (disabled.exists()) disabled else target
                ctx.assets.open("plugins/$name").use { input ->
                    out.outputStream().use { o -> input.copyTo(o) }
                }
                if (out != target) target.delete()
                LogBus.append(
                    if (force) "[系统] 内置插件已更新 $name" else "[系统] 已安装内置插件 $name"
                )
            }
            if (force) Prefs.bundledPluginRev = BUNDLED_REV
        }
    }

    private fun copyJarIfNeeded(ctx: Context) {
        val target = ConfigRepo.jarFile(ctx)
        target.parentFile?.mkdirs()
        if (target.exists() && target.length() > 1_000_000) return
        ctx.assets.open("ZenithProxy.jar").use { input ->
            target.outputStream().use { out -> input.copyTo(out, 1 shl 16) }
        }
        LogBus.append("[系统] 已安装 ZenithProxy.jar (${File(target.path).length() / 1048576} MB)")
    }

    /** 把内置 jar 重新覆盖回去（换通道失败/文件损坏时用） */
    fun restoreBundledJar(ctx: Context): Boolean = runCatching {
        val target = ConfigRepo.jarFile(ctx)
        target.delete()
        copyJarIfNeeded(ctx)
        target.exists()
    }.getOrDefault(false)
}
