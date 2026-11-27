package com.zenithmobile.app

import java.text.SimpleDateFormat
import java.util.ArrayDeque
import java.util.Date
import java.util.Locale

/** 进程输出环形缓冲 + 监听器，UI 与 Service 解耦 */
object LogBus {

    private const val MAX = 1500
    private val buffer = ArrayDeque<String>()
    private val listeners = mutableListOf<(String) -> Unit>()
    private val fmt = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    @Synchronized
    fun append(line: String) {
        val t = fmt.format(Date())
        val item = "[$t] $line"
        buffer.addLast(item)
        while (buffer.size > MAX) buffer.removeFirst()
        listeners.toList().forEach { runCatching { it(item) } }
    }

    @Synchronized
    fun snapshot(): List<String> = buffer.toList()

    @Synchronized
    fun clear() = buffer.clear()

    @Synchronized
    fun addListener(l: (String) -> Unit) {
        listeners.add(l)
    }

    @Synchronized
    fun removeListener(l: (String) -> Unit) {
        listeners.remove(l)
    }
}
