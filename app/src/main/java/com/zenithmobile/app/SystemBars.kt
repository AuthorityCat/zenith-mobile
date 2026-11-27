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
 * 系统栏（状态栏 / 导航栏）配色与黑边修复。
 *
 * 黑边来自两处：
 *  1) 部分厂商在长屏上对未声明宽高比的应用做 letterbox，上下留黑；
 *     靠 manifest 的 maxAspectRatio + resizeableActivity 解决（见 AndroidManifest）。
 *  2) 状态栏 / 导航栏颜色与内容底色不一致，视觉上像一条黑边；
 *     这里按当前皮肤把两根栏都刷成皮肤底色，图标明暗也跟随皮肤。
 */
object SystemBars {

    /** 所有页面统一：状态栏 / 导航栏刷成界面底色，图标明暗跟随皮肤 */
    fun apply(activity: Activity) {
        val w = activity.window
        val card = UiStyle.isCard(activity)
        val bg = ContextCompat.getColor(activity, if (card) R.color.ui_bg else R.color.bg)

        w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
        w.clearFlags(
            WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS or
                WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION
        )

        // 主界面让 Aurora 透到状态栏里（内容自己用 inset 让位），其余页面直接刷成底色。
        w.statusBarColor = if (activity is MainActivity) Color.TRANSPARENT else bg
        w.navigationBarColor = bg
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            w.navigationBarDividerColor = bg
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            w.isStatusBarContrastEnforced = false
            w.isNavigationBarContrastEnforced = false
        }

        // 浅色皮肤 → 深色图标；深色皮肤 → 浅色图标
        val c = WindowInsetsControllerCompat(w, w.decorView)
        c.isAppearanceLightStatusBars = card
        c.isAppearanceLightNavigationBars = card
    }

    /** 主界面专用：状态栏透明，让底下的 Aurora 光晕铺到状态栏里 */
    fun applyFused(activity: Activity) {
        apply(activity)
        activity.window.statusBarColor = Color.TRANSPARENT
    }

    /** 把系统栏高度交给调用方处理 */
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
