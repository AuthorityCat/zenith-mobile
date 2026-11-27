package com.zenithmobile.app

import android.app.Activity
import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import android.os.Bundle

class App : Application() {

    override fun onCreate() {
        super.onCreate()
        instance = this
        Prefs.init(this)
        // 每个页面起来时统一刷一次系统栏颜色，不靠 theme（部分 ROM 不认 theme 里的 statusBarColor）
        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
                SystemBars.apply(activity)
            }
            override fun onActivityStarted(activity: Activity) = Unit
            override fun onActivityResumed(activity: Activity) = Unit
            override fun onActivityPaused(activity: Activity) = Unit
            override fun onActivityStopped(activity: Activity) = Unit
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
            override fun onActivityDestroyed(activity: Activity) = Unit
        })
        Bootstrap.ensureBundledPlugins(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            val ch = NotificationChannel(
                CHANNEL_PROXY, "代理运行状态", NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "ZenithProxy 运行状态与快速停止"
                setShowBadge(false)
            }
            nm.createNotificationChannel(ch)
        }
        Alerts.ensureChannel(this)
        LocalNotify.ensureChannel(this)
        // 抓到登录验证码后，顺手推一份到 QQ / Discord
        Alerts.addListener { dc -> Notify.onDeviceCode(this, dc) }
        // 角色日记：从死亡播报里捞凶手
        LogBus.addListener { line -> runCatching { Events.onLog(this, line) } }
    }

    companion object {
        const val CHANNEL_PROXY = "proxy_status"
        lateinit var instance: App
            private set
    }
}
