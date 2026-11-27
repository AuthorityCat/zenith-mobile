package com.zenithmobile.app

import android.content.Intent
import android.os.Bundle
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.graphics.Typeface
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.zenithmobile.app.databinding.ActivityEventsBinding

/**
 * 角色日记：掉血、死亡、上下线。
 *
 * 只展示，不做编辑 —— 数据是代理跑着的时候自动记下来的，
 * 用户想看的是"刚才那一下是谁打的、掉了多少"。
 */
class EventsActivity : AppCompatActivity() {

    private lateinit var b: ActivityEventsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityEventsBinding.inflate(layoutInflater)
        setContentView(b.root)

        b.btnBack.setOnClickListener { finish() }

        b.btnClearEvents.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("清空日记？")
                .setMessage("只清掉这份记录，不影响代理运行。")
                .setPositiveButton("清空") { _, _ ->
                    Events.clear(this)
                    render()
                }
                .setNegativeButton("取消", null)
                .show()
        }

        b.swAlertDamage.setOnCheckedChangeListener { _, on ->
            Prefs.alertDamage = on
            if (on) LocalNotify.ensureChannel(this)
        }
        b.swAlertNear.setOnCheckedChangeListener { _, on ->
            Prefs.alertNear = on
            if (on) LocalNotify.ensureChannel(this)
        }
        b.btnRadius.setOnClickListener { pickRadius() }
        b.btnWhitelist.setOnClickListener { editWhitelist() }
        b.tvNotifyBlocked.setOnClickListener { openNotificationSettings() }
    }

    override fun onResume() {
        super.onResume()
        bindAlerts()
        render()
    }

    // ---------------- 本地通知设置 ----------------

    private fun bindAlerts() {
        b.swAlertDamage.isChecked = Prefs.alertDamage
        b.swAlertNear.isChecked = Prefs.alertNear
        b.btnRadius.text = "半径 ${Prefs.nearRadius} 格"
        val n = Watcher.whitelist().size
        b.btnWhitelist.text = if (n == 0) "白名单 0 人" else "白名单 $n 人"

        val ok = LocalNotify.enabled(this)
        b.tvNotifyBlocked.visibility = if (ok) android.view.View.GONE else android.view.View.VISIBLE
        b.tvAlertHint.text = if (ok) {
            "白名单里的人靠近不提醒。同一个玩家 5 分钟内只提醒一次。"
        } else {
            "系统把这个应用的通知关掉了，下面的开关不会生效。"
        }
    }

    private fun pickRadius() {
        val values = arrayOf(16, 24, 32, 48, 64, 96, 128)
        val labels = values.map { "$it 格" }.toTypedArray()
        val idx = values.indexOf(Prefs.nearRadius).coerceAtLeast(0)
        AlertDialog.Builder(this)
            .setTitle("多远算「靠近」")
            .setSingleChoiceItems(labels, idx) { d, which ->
                Prefs.nearRadius = values[which]
                b.btnRadius.text = "半径 ${values[which]} 格"
                d.dismiss()
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun editWhitelist(addName: String? = null) {
        val pad = dp(16)
        val et = android.widget.EditText(this).apply {
            setText(
                if (addName.isNullOrBlank()) Prefs.nearWhitelist
                else (Prefs.nearWhitelist.trim().trimEnd(',') + (if (Prefs.nearWhitelist.isBlank()) "" else "\n") + addName)
            )
            hint = "每行一个玩家名，逗号也行\n例如：\nSteve\nAlex"
            setTextColor(ContextCompat.getColor(this@EventsActivity, R.color.text))
            setHintTextColor(ContextCompat.getColor(this@EventsActivity, R.color.text_dim))
            textSize = 13f
            minLines = 4
            gravity = Gravity.TOP
            setPadding(pad, pad, pad, pad)
            background = ContextCompat.getDrawable(this@EventsActivity, R.drawable.bg_input)
        }
        val wrap = android.widget.FrameLayout(this).apply {
            setPadding(pad, dp(8), pad, 0)
            addView(et)
        }

        AlertDialog.Builder(this)
            .setTitle("靠近白名单")
            .setMessage("这些玩家进入半径时不提醒（大小写不敏感）。")
            .setView(wrap)
            .setPositiveButton("保存") { _, _ ->
                Prefs.nearWhitelist = et.text?.toString().orEmpty()
                bindAlerts()
                render()
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun openNotificationSettings() {
        runCatching {
            val i = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, packageName)
            } else {
                Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                    .setData(android.net.Uri.parse("package:$packageName"))
            }
            startActivity(i)
        }
    }

    private fun render() {
        val list = Events.all(this)
        b.llEvents.removeAllViews()

        if (list.isEmpty()) {
            b.tvEventsSummary.text = "还没有记录。代理跑起来、进服之后就会自动记。"
            b.llEvents.addView(
                TextView(this).apply {
                    text = "掉血、死亡、被谁打死、上下线\n都会记在这里。"
                    setTextColor(ContextCompat.getColor(this@EventsActivity, R.color.text_dim))
                    textSize = 12.5f
                    setLineSpacing(0f, 1.4f)
                }
            )
            return
        }

        val dead = list.count { it.kind == Events.Kind.DEATH }
        b.tvEventsSummary.text = "共 ${list.size} 条 · 死亡 $dead 次 · 最新在 ${list.first().time}"

        list.forEach { e ->
            b.llEvents.addView(buildRow(e))
        }
    }

    private fun buildRow(e: Events.Entry): TextView {
        val color = ContextCompat.getColor(
            this,
            when (e.kind) {
                Events.Kind.DEATH -> R.color.err
                Events.Kind.DAMAGE -> R.color.warn
                Events.Kind.JOIN -> R.color.ok
                Events.Kind.LEAVE -> R.color.text_dim
                Events.Kind.NEAR -> R.color.accent
                Events.Kind.WARN -> R.color.warn
                Events.Kind.INFO -> R.color.accent
            }
        )
        val dim = ContextCompat.getColor(this, R.color.text_dim)

        val ssb = SpannableStringBuilder()
        val head = "${e.time}  ${e.kind.label}  ${e.title}\n"
        ssb.append(head)
        ssb.setSpan(ForegroundColorSpan(color), 0, head.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        ssb.setSpan(
            StyleSpan(Typeface.BOLD), 0, head.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        )
        val detailStart = ssb.length
        ssb.append(e.detail)
        ssb.setSpan(
            ForegroundColorSpan(dim), detailStart, ssb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        )

        return TextView(this).apply {
            text = ssb
            textSize = 12.5f
            setLineSpacing(0f, 1.35f)
            gravity = Gravity.START
            setPadding(0, 0, 0, dp(14))

            // 点"发现 xxx"这条 → 直接把他加进白名单
            if (e.kind == Events.Kind.NEAR) {
                val name = e.title.removePrefix("发现 ").trim()
                if (name.isNotEmpty() && name != "未知玩家") {
                    setOnClickListener {
                        AlertDialog.Builder(this@EventsActivity)
                            .setTitle("把 $name 加进白名单？")
                            .setMessage("加进去之后，他再靠近就不会提醒了。")
                            .setPositiveButton("加进去") { _, _ -> editWhitelist(name) }
                            .setNegativeButton("不用", null)
                            .show()
                    }
                }
            }
        }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}
