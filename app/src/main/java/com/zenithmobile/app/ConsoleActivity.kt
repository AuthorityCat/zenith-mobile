package com.zenithmobile.app

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.chip.Chip
import com.zenithmobile.app.databinding.ActivityConsoleBinding

class ConsoleActivity : AppCompatActivity() {

    private lateinit var b: ActivityConsoleBinding
    private val ui = Handler(Looper.getMainLooper())
    private val listener: (String) -> Unit = { line ->
        ui.post {
            b.tvLog.append(line + "\n")
            val t = b.tvLog.text
            if (t.length > 120_000) b.tvLog.text = t.subSequence(t.length - 100_000, t.length)
            b.scrollLog.post { b.scrollLog.fullScroll(android.view.View.FOCUS_DOWN) }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityConsoleBinding.inflate(layoutInflater)
        setContentView(b.root)

        b.btnBack.setOnClickListener { finish() }
        b.tvLog.text = LogBus.snapshot().joinToString("\n")
        b.scrollLog.post { b.scrollLog.fullScroll(android.view.View.FOCUS_DOWN) }
        LogBus.addListener(listener)

        b.btnClear.setOnClickListener { b.tvLog.text = "" }
        b.btnSend.setOnClickListener { send() }

        listOf(
            "connect" to "登录账号",
            "status" to "状态",
            "via" to "版本",
            "reconnect" to "重连",
            "stop" to "下线",
            "help" to "帮助"
        ).forEach { (cmd, label) ->
            val chip = Chip(this).apply {
                text = label
                isCheckable = false
                setTextColor(getColor(R.color.text))
                chipBackgroundColor = android.content.res.ColorStateList.valueOf(
                    getColor(R.color.card_stroke)
                )
                setOnClickListener {
                    b.etCommand.setText(cmd)
                    b.etCommand.setSelection(cmd.length)
                }
            }
            b.chipQuick.addView(chip)
        }

        if (!ProxyRunner.isAlive) {
            Toast.makeText(this, "代理没在运行，命令发不出去", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroy() {
        LogBus.removeListener(listener)
        super.onDestroy()
    }

    private fun send() {
        val cmd = b.etCommand.text?.toString()?.trim().orEmpty()
        if (cmd.isEmpty()) return
        if (!ProxyRunner.isAlive) {
            Toast.makeText(this, "代理没在运行", Toast.LENGTH_SHORT).show()
            return
        }
        ProxyRunner.command(cmd)
        b.etCommand.setText("")
    }
}
