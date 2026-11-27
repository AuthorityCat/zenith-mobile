package com.zenithmobile.app

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import android.view.animation.DecelerateInterpolator
import androidx.core.content.ContextCompat

/**
 * 三条杠图标，自己画。
 *
 * 为什么不用 "☰" 这个字符：字体里的横杠没法做形状变化，点开抽屉时只能硬换一个 "✕"，
 * 看起来像两张图在闪。这里三条线一起做几何变换 —— 上下两条往中间收并转 ±45°，
 * 中间那条淡出 —— 就成了一个叉，是连续的一条动作。
 *
 * progress: 0 = 三条杠，1 = 叉。由抽屉的滑动进度驱动，跟手。
 */
class MenuIconView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private var progress = 0f
    private var running: ValueAnimator? = null

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        color = ContextCompat.getColor(context, R.color.text)
    }

    private val density = resources.displayMetrics.density

    /** 线长和线间距，按控件尺寸算，换字体、换大小都不会歪 */
    private val strokeW get() = 2.1f * density
    private val lineLen get() = minOf(width, height) * 0.46f
    private val gap get() = minOf(width, height) * 0.155f

    init {
        setWillNotDraw(false)
    }

    /** 抽屉拖动时实时设置，0..1 */
    fun setProgress(p: Float) {
        running?.cancel()
        running = null
        progress = p.coerceIn(0f, 1f)
        invalidate()
    }

    /** 点按钮时用动画切换（抽屉自己会滑，这个是给没有滑动过程的情况兜底） */
    fun animateTo(open: Boolean) {
        running?.cancel()
        val target = if (open) 1f else 0f
        running = ValueAnimator.ofFloat(progress, target).apply {
            duration = 220
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                progress = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width == 0 || height == 0) return

        val cx = width / 2f
        val cy = height / 2f
        val half = lineLen / 2f
        val p = progress

        // 先合拢、再旋开。两个动作错开一点，中间态才是"三条线拧在一起"，
        // 如果一开始就转，会先张成一个很怪的 "<"。
        val pos = easeOutCubic((p / 0.45f).coerceAtMost(1f))
        val rot = easeInOutCubic((p / 0.65f).coerceAtMost(1f))

        paint.strokeWidth = strokeW
        paint.color = ContextCompat.getColor(context, R.color.text)

        // 上线：往中间收，并逆时针转 45°
        canvas.save()
        canvas.translate(cx, cy - gap * (1f - pos))
        canvas.rotate(-45f * rot)
        canvas.drawLine(-half, 0f, half, 0f, paint)
        canvas.restore()

        // 下线：往中间收，顺时针转 45°
        canvas.save()
        canvas.translate(cx, cy + gap * (1f - pos))
        canvas.rotate(45f * rot)
        canvas.drawLine(-half, 0f, half, 0f, paint)
        canvas.restore()

        // 中线：很快就淡掉，否则会和叉叠在一起显得脏
        val midAlpha = 1f - (p / 0.32f).coerceAtMost(1f)
        if (midAlpha > 0.02f) {
            paint.alpha = (midAlpha * 255).toInt().coerceIn(0, 255)
            val shrink = half * (1f - p * 0.75f)
            canvas.drawLine(cx - shrink, cy, cx + shrink, cy, paint)
            paint.alpha = 255
        }
    }

    private fun easeOutCubic(x: Float): Float {
        val k = 1f - x
        return 1f - k * k * k
    }

    private fun easeInOutCubic(x: Float): Float =
        if (x < 0.5f) 4f * x * x * x
        else 1f - Math.pow((-2f * x + 2f).toDouble(), 3.0).toFloat() / 2f
}
