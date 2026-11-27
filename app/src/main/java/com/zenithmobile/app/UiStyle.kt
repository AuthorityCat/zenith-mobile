package com.zenithmobile.app

import android.content.Context
import android.content.res.Configuration
import android.util.TypedValue
import androidx.core.content.ContextCompat

/**
 * 皮肤：card = 卡片风格（浅色、大标题、分组卡片、底部导航）；
 * classic = 原版深色；system = 跟随系统深浅色。
 * 布局只有一份，靠主题属性（attrs.xml 里的 zXxx）在两套主题间切换取值。
 */
object UiStyle {

    const val CLASSIC = "classic"
    const val CARD = "card"
    const val SYSTEM = "system"

    fun isSystemDark(ctx: Context): Boolean {
        val night = ctx.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        return night == Configuration.UI_MODE_NIGHT_YES
    }

    /** 最终是否用浅色卡片皮肤（system 模式按系统深浅色折算） */
    fun isCard(ctx: Context): Boolean = when (Prefs.uiStyle) {
        CARD -> true
        SYSTEM -> !isSystemDark(ctx)
        else -> false
    }

    fun themeRes(ctx: Context): Int =
        if (isCard(ctx)) R.style.Theme_Zenith_Card else R.style.Theme_Zenith

    /** 布局里写 ?attr/zXxx，代码里要同一个颜色时走这里 */
    fun color(ctx: Context, attr: Int): Int {
        val tv = TypedValue()
        return if (ctx.theme.resolveAttribute(attr, tv, true)) {
            if (tv.resourceId != 0) ContextCompat.getColor(ctx, tv.resourceId) else tv.data
        } else {
            0xFF000000.toInt()
        }
    }
}
