package com.zenithmobile.app

import android.app.ProgressDialog
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.zenithmobile.app.databinding.ActivityPluginsBinding
import com.zenithmobile.app.databinding.ItemPluginBinding
import java.util.concurrent.Executors

/**
 * 插件：装 / 开关 / 删。
 *
 * 以前是"点一段文字 → 弹一层选择 → 再弹一层操作"，两层弹窗叠在一起，
 * 用户根本分不清自己点的是哪一步。现在每个插件就是一张卡：
 * 开关直接摆在右上角，详情和删除是两个明确的按钮，不用再猜。
 */
class PluginsActivity : AppCompatActivity() {

    private lateinit var b: ActivityPluginsBinding
    private val io = Executors.newSingleThreadExecutor()
    private val ui = android.os.Handler(android.os.Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityPluginsBinding.inflate(layoutInflater)
        setContentView(b.root)
        b.btnBack.setOnClickListener { finish() }

        b.swPlugins.isChecked = Prefs.pluginsEnabled
        b.swPlugins.setOnCheckedChangeListener { _, v ->
            Prefs.pluginsEnabled = v
            ConfigRepo.apply(this)
            toast(if (v) "已开启，重启代理后生效" else "已关闭，重启代理后生效")
        }

        b.btnPluginRefresh.setOnClickListener { refresh() }
        b.btnPluginInstall.setOnClickListener { askInstall() }
        b.tvPluginPath.text = "插件目录：" + Plugins.dir(this).absolutePath
        refresh()
    }

    override fun onDestroy() {
        io.shutdown()
        super.onDestroy()
    }

    // ---------------- 列表 ----------------

    private fun refresh() {
        b.tvPluginCount.text = "读取中…"
        io.execute {
            val list = Plugins.list(this)
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                render(list)
            }
        }
    }

    private fun render(list: List<Plugins.Info>) {
        b.pluginListBox.removeAllViews()
        b.tvPluginCount.text = "${list.size} 个"
        b.tvPluginEmpty.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
        b.tvPluginPath.text = "插件目录：" + Plugins.dir(this).absolutePath

        list.forEach { info ->
            val row = ItemPluginBinding.inflate(layoutInflater, b.pluginListBox, false)
            val builtin = info.id == "zenithmobile-state"

            row.tvPluginName.text = info.name.ifEmpty { info.id }
            row.tvPluginMeta.text = buildString {
                append("v").append(info.version.ifEmpty { "-" })
                append(" · ").append(info.jar.length() / 1024).append(" KB")
                append(" · ").append(info.id)
            }
            row.tvPluginBadge.visibility = if (builtin) View.VISIBLE else View.GONE

            row.swPlugin.isChecked = info.enabled
            row.swPlugin.setOnCheckedChangeListener { _, on ->
                if (on == info.enabled) return@setOnCheckedChangeListener
                val r = Plugins.setEnabled(info, on)
                if (r.isSuccess) {
                    toast(
                        when {
                            builtin && !on -> "已停用 —— 角色状态和日记会跟着停，重启代理后生效"
                            on -> "已启用，重启代理后生效"
                            else -> "已停用（文件保留），重启代理后生效"
                        }
                    )
                    refresh()
                } else {
                    // 失败就把开关拨回去，否则界面在骗人
                    toast("操作失败：${r.exceptionOrNull()?.message}")
                    row.swPlugin.isChecked = info.enabled
                }
            }

            row.btnPluginInfo.setOnClickListener { showInfo(info, builtin) }
            row.btnPluginDelete.setOnClickListener {
                if (builtin) {
                    toast("内置插件删掉后角色状态就没了，不提供删除")
                    return@setOnClickListener
                }
                confirmDelete(info)
            }

            b.pluginListBox.addView(row.root)
        }
    }

    private fun showInfo(info: Plugins.Info, builtin: Boolean) {
        AlertDialog.Builder(this)
            .setTitle(info.name.ifEmpty { info.id })
            .setMessage(
                buildString {
                    append("ID：").append(info.id).append('\n')
                    append("版本：").append(info.version.ifEmpty { "-" }).append('\n')
                    append("状态：").append(if (info.enabled) "启用中" else "已停用").append('\n')
                    append("大小：").append(info.jar.length() / 1024).append(" KB\n\n")
                    append("文件：\n").append(info.jar.absolutePath)
                    if (builtin) {
                        append("\n\n内置插件：负责把血量 / 饱食度 / 坐标 / CPU 写给 App，建议一直开着。")
                    }
                }
            )
            .setPositiveButton("知道了", null)
            .show()
    }

    private fun confirmDelete(info: Plugins.Info) {
        AlertDialog.Builder(this)
            .setTitle("删除 ${info.name.ifEmpty { info.id }}？")
            .setMessage("文件会被彻底删掉，要恢复得重新下载安装。")
            .setPositiveButton("删除") { _, _ ->
                toast(if (Plugins.remove(info)) "已删除" else "删除失败（文件可能被代理占用，先停代理）")
                refresh()
            }
            .setNegativeButton("取消", null)
            .show()
    }

    // ---------------- 安装 ----------------

    private fun askInstall() {
        val input = EditText(this).apply {
            hint = "https://…/plugin.jar 或 owner/repo"
            setTextColor(getColor(R.color.text))
            setPadding(48, 32, 48, 32)
        }
        AlertDialog.Builder(this)
            .setTitle("安装插件")
            .setMessage("支持 jar 直链，或 GitHub 仓库（自动取最新 release 里的 jar）")
            .setView(input)
            .setPositiveButton("下载并安装") { _, _ ->
                val s = input.text?.toString()?.trim().orEmpty()
                if (s.isEmpty()) return@setPositiveButton
                doInstall(s)
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun doInstall(input: String) {
        val dlg = ProgressDialog(this).apply {
            setMessage("准备中…")
            setCancelable(false)
            show()
        }
        io.execute {
            val r = Plugins.install(this, input) { msg ->
                runOnUiThread { dlg.setMessage(msg) }
            }
            runOnUiThread {
                dlg.dismiss()
                if (r.isSuccess) {
                    val info = r.getOrNull()!!
                    AlertDialog.Builder(this)
                        .setTitle("装好了")
                        .setMessage("${info.name.ifEmpty { info.id }} v${info.version}\n\n重启代理后生效。现在重启吗？")
                        .setPositiveButton("重启") { _, _ ->
                            if (ProxyRunner.isAlive) {
                                ProxyRunner.stop()
                                ui.postDelayed({ ProxyService.start(this) }, 2500)
                            } else {
                                toast("代理没在跑，下次启动就会加载")
                            }
                        }
                        .setNegativeButton("稍后", null)
                        .show()
                    refresh()
                } else {
                    AlertDialog.Builder(this)
                        .setTitle("安装失败")
                        .setMessage(r.exceptionOrNull()?.message ?: "未知错误")
                        .setPositiveButton("知道了", null)
                        .show()
                }
            }
        }
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()
}
