package com.zenithmobile.app

import android.animation.ValueAnimator
import android.view.MotionEvent
import android.view.View
import android.view.animation.OvershootInterpolator

/**
 * 界面上的几个小动效。都是"微动"，不做花活：
 * 数字变了轻轻跳一下、按钮按下去轻微内缩，目的是让操作有反馈。
 */

/** 数值/文字更新时轻轻跳一下（先放大再回弹），比直接换字更有"刷新感" */
fun View.pulse(scale: Float = 1.09f, dur: Long = 260L) {
    (tag as? ValueAnimator)?.cancel()
    val target = this
    val anim = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = dur
        addUpdateListener {
            val p = it.animatedValue as Float
            // 0 ~ 0.4 抬到最大，0.4 ~ 1 弹回原尺寸
            val k = if (p < 0.4f) p / 0.4f else 1f - (p - 0.4f) / 0.6f
            val v = 1f + (scale - 1f) * k
            target.scaleX = v
            target.scaleY = v
        }
        start()
    }
    tag = anim
}

/** 按下时轻微内缩、松开回弹。给主按钮用，比单靠水波纹更有实体感 */
fun View.pressFeedback() {
    val target = this
    setOnTouchListener { _, e ->
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN ->
                target.animate().scaleX(0.97f).scaleY(0.97f).setDuration(90).start()
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                target.animate().scaleX(1f).scaleY(1f)
                    .setDuration(220).setInterpolator(OvershootInterpolator(2.2f)).start()
        }
        false // 不拦截，点击照常
    }
}
