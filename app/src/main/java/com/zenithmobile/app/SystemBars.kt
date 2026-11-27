package com.zenithmobile.app

import android.app.Activity
import android.graphics.Color
import android.os.Build
import android.view.View
import android.view.WindowManager
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

/**
 * 系统栏（状态栏 / 导航栏）配色。
 *
 * 之前只在 theme 里写了 statusBarColor，有些 ROM（vivo OriginOS 之类）不认账，
 * 结果时间、电量那一栏还是系统默认的色，和深色界面割裂。这里在 Activity 起来之后再显式设一遍，
 * 并补上 FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS —— 少了这个 flag，部分 ROM 会直接忽略 statusBarColor。
 */
object SystemBars {

    /** 所有页面统一：状态栏 / 导航栏都刷成界面底色，图标强制浅色 */
    fun apply(activity: Activity) {
        val w = activity.window
        val bg = ContextCompat.getColor(activity, R.color.bg)

        w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
        w.clearFlags(
            WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS or
                WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION
        )

        // 主界面让 Aurora 透到状态栏里（内容自己用 inset 让位），其余页面直接刷成底色。
        // 注意 Application 的 onActivityCreated 比 Activity.onCreate 晚一步，
        // 所以这里必须按页面类型判断，否则会把主界面的透明状态栏又刷回实色。
        w.statusBarColor = if (activity is MainActivity) Color.TRANSPARENT else bg
        w.navigationBarColor = bg
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            // 有些 ROM 会在导航栏上画一条浅色分隔线，一并抹掉
            w.navigationBarDividerColor = bg
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            // 系统在浅色内容上会强制给导航栏加半透明遮罩，这里关掉才和底色一致
            w.isStatusBarContrastEnforced = false
            w.isNavigationBarContrastEnforced = false
        }

        // 深色底 → 图标必须是浅色，否则就是白底白字
        val c = WindowInsetsControllerCompat(w, w.decorView)
        c.isAppearanceLightStatusBars = false
        c.isAppearanceLightNavigationBars = false
    }

    /**
     * 主界面专用：状态栏透明，让底下的 Aurora 光晕铺到状态栏里。
     * 这样时间 / 电量是直接浮在应用背景上的，不存在"另一块颜色"。
     */
    fun applyFused(activity: Activity) {
        apply(activity)
        activity.window.statusBarColor = Color.TRANSPARENT
    }

    /**
     * 把系统栏高度交给调用方处理。
     *
     * 状态栏透明之后内容会跑到状态栏底下，必须自己补 padding，否则标题会被时间和电量压住。
     * 这里不直接改 View 的 padding，是因为有的面板本来就有 16dp / 28dp 的内边距，
     * 直接覆盖会把原来的值抹掉。
     */
    fun padForBars(root: View, onBars: (top: Int, bottom: Int) -> Unit) {
        ViewCompat.setOnApplyWindowInsetsListener(root) { _, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            onBars(bars.top, bars.bottom)
            insets
        }
        ViewCompat.requestApplyInsets(root)
    }
}
