package com.zenithmobile.app

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity

/**
 * 所有页面的基类：先按当前皮肤选主题再 super.onCreate。
 * 在 onResume 检测「偏好」或「跟随系统」的实际解析结果是否变化 —— 变了就 recreate，
 * 这样设置页切换 UI、或系统深浅色变化后返回，都不会还停在旧皮肤。
 */
open class BaseActivity : AppCompatActivity() {

    private var appliedStyle: String? = null
    private var appliedCard: Boolean? = null

    /** 子类可覆盖（启动页要用 Splash 变体主题） */
    protected open fun themeResForSkin(): Int = UiStyle.themeRes(this)

    override fun onCreate(savedInstanceState: Bundle?) {
        appliedStyle = Prefs.uiStyle
        appliedCard = UiStyle.isCard(this)
        setTheme(themeResForSkin())
        super.onCreate(savedInstanceState)
        SystemBars.apply(this)
    }

    override fun onResume() {
        super.onResume()
        if (appliedStyle != Prefs.uiStyle || appliedCard != UiStyle.isCard(this)) {
            recreate()
        }
    }
}
