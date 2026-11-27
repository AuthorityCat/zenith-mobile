package com.zenithmobile.app

import android.app.ProgressDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.zenithmobile.app.databinding.ActivityNotifyBinding
import java.util.concurrent.Executors

/**
 * 通知：把验证码 / 上下线 / 排队推到手机外面，外加 QQ 机器人。
 *
 * 这里原来和「插件」挤在同一页，还挂着 Discord 的独立卡片，一页三件事很难找东西。
 * 现在只管"消息往哪发"。
 */
class NotifyActivity : AppCompatActivity() {

    private lateinit var b: ActivityNotifyBinding
    private val io = Executors.newSingleThreadExecutor()
    private val ui = android.os.Handler(android.os.Looper.getMainLooper())

    /** 上一次渲染的渠道默认地址，用来判断"用户没改过，可以覆盖" */
    private var lastDefaultUrl = ""
    private var loaded = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityNotifyBinding.inflate(layoutInflater)
        setContentView(b.root)
        b.btnBack.setOnClickListener { finish() }

        b.spNotifyKind.adapter = ArrayAdapter(
            this, R.layout.item_spinner, Notify.CHANNELS.map { it.label }
        ).apply { setDropDownViewResource(R.layout.item_spinner_dropdown) }

        load()

        b.spNotifyKind.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                if (!loaded) return
                renderChannel(prefill = true)
            }

            override fun onNothingSelected(p: AdapterView<*>?) {}
        }

        b.btnSaveNotify.setOnClickListener { save() }
        b.btnNotifyTest.setOnClickListener { testNotify() }
        b.btnScanOneBot.setOnClickListener { scanLan() }
        b.btnLocalOneBot.setOnClickListener { checkLocalOneBot() }
        b.btnNapcatGuide.setOnClickListener { showNapcatGuide() }
        b.btnChannelHelp.setOnClickListener {
            val url = Notify.channelOf(currentKind()).helpUrl
            if (url.isEmpty()) return@setOnClickListener
            runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
        }
        renderChannel(prefill = false)
    }

    override fun onDestroy() {
        io.shutdown()
        super.onDestroy()
    }

    // ---------------- 读写 ----------------

    private fun currentKind(): String {
        val pos = b.spNotifyKind.selectedItemPosition
        return Notify.CHANNELS.getOrNull(pos)?.key ?: "ntfy"
    }

    private fun load() {
        b.swNotify.isChecked = Prefs.notifyEnabled
        b.swLogin.isChecked = Prefs.notifyLoginCode
        b.swConnect.isChecked = Prefs.notifyConnect
        b.swDisconnect.isChecked = Prefs.notifyDisconnect
        b.swQueue.isChecked = Prefs.notifyQueue
        b.etNotifyUrl.setText(Prefs.notifyUrl)
        b.etNotifyTarget.setText(Prefs.notifyTarget)
        b.etNotifyToken.setText(Prefs.notifyToken)

        val idx = Notify.CHANNELS.indexOfFirst { it.key == Prefs.notifyKind }
            .let { if (it >= 0) it else 0 }
        b.spNotifyKind.setSelection(idx)
        lastDefaultUrl = Notify.CHANNELS[idx].urlDefault
        loaded = true
    }

    /**
     * 一个渠道只显示它需要的格子。以前三个框永远都在，提示还又长又叠在一起，
     * 普通人根本不知道该填哪个。
     */
    private fun renderChannel(prefill: Boolean) {
        val ch = Notify.channelOf(currentKind())

        b.tvChannelGuide.text = ch.guide
        b.tilUrl.hint = ch.urlTitle
        b.tvUrlHint.text = ch.urlHint
        b.etNotifyUrl.hint = null

        if (ch.needTarget) {
            b.tilTarget.visibility = View.VISIBLE
            b.tvTargetHint.visibility = View.VISIBLE
            b.tilTarget.hint = ch.targetTitle
            b.tvTargetHint.text = ch.targetHint
            b.etNotifyTarget.hint = null
        } else {
            b.tilTarget.visibility = View.GONE
            b.tvTargetHint.visibility = View.GONE
        }

        if (ch.needToken) {
            b.tilToken.visibility = View.VISIBLE
            b.tvTokenHint.visibility = View.VISIBLE
            b.tilToken.hint = ch.tokenTitle
            b.tvTokenHint.text = ch.tokenHint
            b.etNotifyToken.hint = null
        } else {
            b.tilToken.visibility = View.GONE
            b.tvTokenHint.visibility = View.GONE
        }

        b.btnScanOneBot.visibility =
            if (ch.key.startsWith("onebot")) View.VISIBLE else View.GONE
        b.btnChannelHelp.visibility = if (ch.helpUrl.isNotEmpty()) View.VISIBLE else View.GONE

        if (prefill) {
            val cur = b.etNotifyUrl.text?.toString()?.trim().orEmpty()
            if (cur.isEmpty() || cur == lastDefaultUrl) {
                b.etNotifyUrl.setText(ch.urlDefault)
                b.etNotifyUrl.setSelection(ch.urlDefault.length)
            }
            // 切到"不需要目标"的渠道时，把目标框清掉，免得误填进下一次
            if (!ch.needTarget) b.etNotifyTarget.setText("")
            if (!ch.needToken) b.etNotifyToken.setText("")
        }
        lastDefaultUrl = ch.urlDefault
    }

    private fun save() {
        val ch = Notify.channelOf(currentKind())

        Prefs.notifyEnabled = b.swNotify.isChecked
        Prefs.notifyLoginCode = b.swLogin.isChecked
        Prefs.notifyConnect = b.swConnect.isChecked
        Prefs.notifyDisconnect = b.swDisconnect.isChecked
        Prefs.notifyQueue = b.swQueue.isChecked
        Prefs.notifyKind = ch.key
        Prefs.notifyUrl = b.etNotifyUrl.text?.toString().orEmpty()
        Prefs.notifyTarget = if (ch.needTarget) b.etNotifyTarget.text?.toString().orEmpty() else ""
        Prefs.notifyToken = if (ch.needToken) b.etNotifyToken.text?.toString().orEmpty() else ""

        if (Prefs.notifyEnabled) {
            if (Prefs.notifyUrl.isEmpty() && ch.urlDefault.isEmpty()) {
                return toast("还差${ch.urlTitle}")
            }
            if (ch.needTarget && Prefs.notifyTarget.isEmpty()) {
                return toast("还差${ch.targetTitle}")
            }
            // access_token 对 OneBot / 自定义 HTTP 是可空的，只有这几个渠道必须填
            if (ch.key in setOf("pushplus", "telegram", "bark") && Prefs.notifyToken.isEmpty()) {
                return toast("还差${ch.tokenTitle}")
            }
        }

        ConfigRepo.apply(this)
        b.tvNotifyMsg.text = "已保存：${ch.label}"
        toast("已保存")
    }

    // ---------------- 推送测试 ----------------

    private fun testNotify() {
        val ch = Notify.channelOf(currentKind())
        val url = b.etNotifyUrl.text?.toString()?.trim().orEmpty()
        val target = b.etNotifyTarget.text?.toString()?.trim().orEmpty()
        val token = b.etNotifyToken.text?.toString()?.trim().orEmpty()
        if (url.isEmpty() && ch.urlDefault.isEmpty()) return toast("先填${ch.urlTitle}")

        val dlg = ProgressDialog(this).apply {
            setMessage("发送中…")
            setCancelable(false)
            show()
        }
        io.execute {
            val msg = Notify.test(ch.key, url, token, target)
            runOnUiThread {
                dlg.dismiss()
                AlertDialog.Builder(this).setTitle("测试结果").setMessage(msg)
                    .setPositiveButton("知道了", null).show()
            }
        }
    }

    // ---------------- 自动搜索局域网里的 OneBot ----------------

    private fun scanLan() {
        val dlg = ProgressDialog(this).apply {
            setMessage("先看本机，再扫 ${NetInfo.describe()} …")
            setCancelable(true)
            show()
        }
        io.execute {
            val hits = NetInfo.scanOneBot { p -> runOnUiThread { dlg.setMessage(p) } }
            runOnUiThread {
                dlg.dismiss()
                when {
                    hits.isEmpty() -> AlertDialog.Builder(this)
                        .setTitle("没搜到 QQ 机器人")
                        .setMessage(
                            "按顺序排查：\n\n" +
                                "1. 协议端没启动，或者它的 HTTP 服务没开（NapCat 面板里要手动打开）\n" +
                                "2. 电脑上的 NapCat 只监听了 127.0.0.1（默认），手机连不上，要改成 0.0.0.0:3000\n" +
                                "3. 电脑防火墙拦了 3000 端口\n" +
                                "4. 手机和电脑不在同一个 WiFi\n\n" +
                                "不想用电脑？点下面「怎么安装」，在这台手机上跑就行。"
                        )
                        .setPositiveButton("知道了", null).show()

                    hits.size == 1 -> {
                        b.etNotifyUrl.setText(hits[0])
                        b.etNotifyUrl.setSelection(hits[0].length)
                        toast("已填入 ${hits[0]}")
                    }

                    else -> AlertDialog.Builder(this)
                        .setTitle("搜到 ${hits.size} 个，选一个")
                        .setItems(hits.toTypedArray()) { _, which ->
                            b.etNotifyUrl.setText(hits[which])
                            b.etNotifyUrl.setSelection(hits[which].length)
                        }
                        .setNegativeButton("取消", null).show()
                }
            }
        }
    }

    // ---------------- 本机 QQ 机器人（单设备） ----------------

    /**
     * 只想用一台手机：Termux 里跑 NapCat，协议端监听 127.0.0.1:3000。
     * 这里直接问回环地址，找到就把地址填好，并把登录的 QQ 昵称显示出来，
     * 用户不用理解"IP""端口""局域网"这些词。
     */
    private fun checkLocalOneBot() {
        b.tvLocalOneBot.text = "正在检查 127.0.0.1:3000 / 3001 / 5700 …"
        val token = b.etNotifyToken.text?.toString().orEmpty()
        io.execute {
            val hits = NetInfo.localOneBot()
            if (hits.isEmpty()) {
                runOnUiThread {
                    b.tvLocalOneBot.text =
                        "本机没找到 QQ 协议端。\n\n" +
                            "如果还没装：点右边「怎么安装」，一条命令的事。\n" +
                            "如果装好了还是找不到：NapCat 的 HTTP 服务默认可能没开，去它的面板里打开 HTTP 服务，端口 3000。"
                }
                return@execute
            }
            val info = NetInfo.oneBotInfo(hits[0], token)
            runOnUiThread {
                switchToOneBotIfNeeded()
                val url = hits[0]
                b.root.post {
                    b.etNotifyUrl.setText(url)
                    b.etNotifyUrl.setSelection(url.length)
                }
                b.tvLocalOneBot.text = buildString {
                    append("找到 $url\n")
                    append(
                        when {
                            info != null -> "已登录 QQ：$info"
                            else -> "服务在，但还没登录 —— 先去 Termux 里扫二维码"
                        }
                    )
                    append("\n地址已自动填好，填上要收消息的 QQ 号，点「发一条测试」。")
                }
            }
        }
    }

    /** 当前选的是别的渠道时，自动切到 QQ 私聊，避免地址填错地方 */
    private fun switchToOneBotIfNeeded() {
        if (currentKind().startsWith("onebot")) return
        val idx = Notify.CHANNELS.indexOfFirst { it.key == "onebot_private" }
        if (idx >= 0) b.spNotifyKind.setSelection(idx)
    }

    private val napcatCommand =
        "curl -o napcat.sh https://nclatest.znin.net/NapNeko/NapCat-Installer/main/script/install.termux.sh" +
            " && bash napcat.sh"

    private fun showNapcatGuide() {
        AlertDialog.Builder(this)
            .setTitle("在同一台手机上装 QQ 协议端")
            .setMessage(
                "QQ 官方没有「机器人给自己发消息」的接口，所以必须有一个协议端\n" +
                    "替你登录一个 QQ 号。它现在就跑在这台手机里，只是需要一个能跑 Linux 程序的容器。\n\n" +
                    "1. 点下面「直接在本机装」—— 会自动在 Termux 里执行安装脚本。\n" +
                    "   没装 Termux 会先带你去下载（F-Droid 版，几分钟）。\n\n" +
                    "2. 装完会显示登录二维码，用 QQ 小号扫（别用主号）。\n\n" +
                    "3. 二维码扫不了：浏览器打开 http://127.0.0.1:6099/webui ，\n" +
                    "   二维码显示在网页上，截图后用 QQ「扫一扫 → 相册」识别。\n\n" +
                    "4. 回来点「检查本机」，地址自动填 127.0.0.1:3000。\n\n" +
                    "注意：Termux 也要加电池白名单，否则锁屏后会被系统杀掉。\n\n" +
                    "不想折腾这条：选「微信推送（pushplus）」，扫码就能收提醒，不需要任何客户端。"
            )
            .setPositiveButton("直接在本机装") { _, _ -> launchTermuxInstall() }
            .setNeutralButton("只复制命令") { _, _ ->
                val cm = getSystemService(android.content.ClipboardManager::class.java)
                cm.setPrimaryClip(android.content.ClipData.newPlainText("napcat", napcatCommand))
                toast("命令已复制，去 Termux 粘贴")
            }
            .setNegativeButton("关闭", null)
            .show()
    }

    // ---------------- Termux 一键执行 ----------------

    private val termuxPkg = "com.termux"

    private fun isTermuxInstalled(): Boolean = runCatching {
        packageManager.getPackageInfo(termuxPkg, 0)
        true
    }.getOrDefault(false)

    /**
     * 用 Termux 的 RUN_COMMAND 直接跑安装脚本，省掉"复制 → 切应用 → 长按粘贴"。
     * 需要 Termux 开了 allow-external-apps；没开就退回复制 + 打开 Termux。
     */
    private fun launchTermuxInstall() {
        if (!isTermuxInstalled()) {
            AlertDialog.Builder(this)
                .setTitle("先装 Termux")
                .setMessage(
                    "Termux 是安卓上的终端环境，QQ 协议端要跑在里面。\n\n" +
                        "从 F-Droid 装（应用商店那个版本太旧，脚本跑不起来）。\n" +
                        "装好回来再点一次「直接在本机装」。"
                )
                .setPositiveButton("打开 F-Droid") { _, _ ->
                    runCatching {
                        startActivity(
                            Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("https://f-droid.org/packages/com.termux/")
                            )
                        )
                    }
                }
                .setNegativeButton("关闭", null)
                .show()
            return
        }

        val script = "$napcatCommand; echo; echo '装完用 QQ 扫码，然后回 ZenithMobile 点「检查本机」'"
        val intent = Intent("com.termux.RUN_COMMAND").apply {
            setPackage(termuxPkg)
            putExtra("com.termux.RUN_COMMAND_PATH", "/data/data/com.termux/files/usr/bin/bash")
            putExtra("com.termux.RUN_COMMAND_ARGUMENTS", arrayOf("-c", script))
            putExtra("com.termux.RUN_COMMAND_WORKDIR", "/data/data/com.termux/files/home")
            putExtra("com.termux.RUN_COMMAND_BACKGROUND", false)
        }
        val launched = runCatching { startActivity(intent); true }.getOrDefault(false)
        if (launched) {
            toast("已交给 Termux，看它的窗口")
            return
        }

        // Termux 没允许外部调用：退回"复制 + 打开"
        val cm = getSystemService(android.content.ClipboardManager::class.java)
        cm.setPrimaryClip(android.content.ClipData.newPlainText("napcat", napcatCommand))
        toast("命令已复制，到 Termux 里长按粘贴")
        runCatching {
            val i = packageManager.getLaunchIntentForPackage(termuxPkg)
            if (i != null) startActivity(i)
        }
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()
}
