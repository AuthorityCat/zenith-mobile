package com.zenithmobile.app

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/**
 * 启动动画。
 *
 * 全部自己画，没有引入 Lottie —— 一个 20KB 的 jar 换一段 1.6 秒的动画不划算。
 * 一条时间轴驱动所有元素（飞入 / 展开 / 悬浮 / 上飞），所以不会出现多个动画器
 * 各自用不同插值、视觉上互相打架的问题。
 *
 * 时间轴（毫秒）：
 *   100 → 640   箭头从下往上飞入，从小放大，带拖尾
 *   560 → 880   两条推进线从中间向两侧展开
 *   720 → 1040  标题淡入并上浮
 *   880 → 1240  悬浮呼吸 + 两圈脉冲向外扩散
 *   1240 → 1660 整体加速上飞、放大、淡出（主界面这时候淡入盖上来）
 *   1280        通知外部"可以进主界面了"
 */
class SplashLogoView @JvmOverloads constructor(
    ctx: Context, attrs: AttributeSet? = null
) : View(ctx, attrs) {

    /** 到点该进主界面了，只回调一次 */
    var onLaunch: (() -> Unit)? = null

    private val cAccentHi = Color.parseColor("#9CF9EF")
    private val cAccent = Color.parseColor("#25D0C0")
    private val cAccentLo = Color.parseColor("#0E8F82")
    private val cText = Color.parseColor("#E6EDF3")
    private val cDim = Color.parseColor("#7F8C99")

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = cAccent
    }
    private val starPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        isSubpixelText = true
    }

    // ---- 图形（全部按"箭头宽 = 1000"的单位坐标定义，绘制时统一缩放）----
    // 启动页用完整箭头（不带图标里那道横缝）：放大到 300px 时，那道缝看起来像箭头断成两截
    private val arrow = Path().apply {
        moveTo(0f, -475f)
        lineTo(500f, -25f)
        lineTo(250f, -25f)
        lineTo(250f, 475f)
        lineTo(-250f, 475f)
        lineTo(-250f, -25f)
        lineTo(-500f, -25f)
        close()
    }

    private val bars = Path().apply {
        val r = RectF()
        r.set(-475f, 640f, 475f, 715f)
        addRoundRect(r, 37f, 37f, Path.Direction.CW)
        r.set(-360f, 815f, 360f, 890f)
        addRoundRect(r, 37f, 37f, Path.Direction.CW)
    }

    /** 图形组的垂直中心：箭头 -475 ~ 最下一条线 890，中点是 207 */
    private val groupCenterY = 207f

    private class Star(var x: Float, var y: Float, var r: Float, var spd: Float, var a: Float)

    private val stars = ArrayList<Star>(40)
    private var elapsed = 0f
    private var animator: ValueAnimator? = null
    private var launched = false

    init {
        fill.shader = LinearGradient(
            -520f, -520f, 520f, 640f,
            intArrayOf(cAccentHi, cAccent, cAccentLo),
            null, Shader.TileMode.CLAMP
        )
        glowPaint.shader = RadialGradient(
            0f, 0f, 1500f,
            intArrayOf(0x3A25D0C0, 0x0025D0C0),
            null, Shader.TileMode.CLAMP
        )
        txt.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        stars.clear()
        if (w <= 0 || h <= 0) return
        val rnd = java.util.Random(20261126L)
        repeat(34) {
            stars.add(
                Star(
                    x = rnd.nextFloat() * w,
                    y = rnd.nextFloat() * h,
                    r = (0.6f + rnd.nextFloat() * 1.4f) * resources.displayMetrics.density,
                    spd = (10f + rnd.nextFloat() * 34f) * resources.displayMetrics.density / 1000f,
                    a = 0.10f + rnd.nextFloat() * 0.35f
                )
            )
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (animator != null) return
        animator = ValueAnimator.ofFloat(0f, TOTAL).apply {
            duration = TOTAL.toLong()
            interpolator = LinearInterpolator()
            addUpdateListener {
                elapsed = it.animatedValue as Float
                if (!launched && elapsed >= T_LAUNCH) {
                    launched = true
                    onLaunch?.invoke()
                }
                invalidate()
            }
            start()
        }
    }

    override fun onDetachedFromWindow() {
        animator?.cancel()
        animator = null
        super.onDetachedFromWindow()
    }

    // ---------------- 绘制 ----------------

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val t = elapsed

        // 背景 + 满屏极淡的径向光，避免纯黑死板。
        // shader 是"单位空间"里建好的一个，这里只靠画布变换定位，不每帧重建（重建很贵）。
        canvas.drawColor(Color.rgb(11, 15, 20))
        canvas.save()
        canvas.translate(w / 2f, h * 0.44f)
        val bgUnit = min(w, h) / 1000f
        canvas.scale(bgUnit, bgUnit)
        glowPaint.alpha = (190 * seg(t, 80f, 620f)).toInt()
        canvas.drawCircle(0f, 0f, 1500f, glowPaint)
        canvas.restore()

        drawStars(canvas, h, t)

        val W = min(w * 0.34f, h * 0.15f)
        val cx = w / 2f
        val cy = h * 0.44f
        val unit = W / 1000f

        val fly = easeOutCubic(seg(t, T_FLY_A, T_FLY_B))
        val bob = sin(maxOf(0f, t - T_HOLD_A) / 420f * PI.toFloat()) * 0.018f
        val out = easeInQuad(seg(t, T_OUT_A, T_OUT_B))

        val dy = (1f - fly) * h * 0.40f + bob * W - h * 0.60f * out
        val scale = (0.40f + 0.60f * fly) * (1f + 0.72f * out)
        val alpha = seg(t, T_FLY_A, T_FLY_A + 200f) * (1f - seg(t, T_OUT_A + 80f, T_OUT_B))

        canvas.save()
        canvas.translate(cx, cy + dy)
        canvas.scale(scale, scale)
        canvas.scale(unit, unit)
        canvas.translate(0f, -groupCenterY)

        // 光晕
        val glowA = (alpha * (0.55f + 0.45f * (1f - fly) + 0.4f * out)).coerceIn(0f, 1f)
        glowPaint.alpha = (255 * glowA).toInt()
        canvas.drawCircle(0f, 60f, 1350f, glowPaint)

        // 脉冲环（悬浮阶段的"心跳"）
        drawRings(canvas, t, alpha)

        // 拖尾：飞入时箭头后面跟三个渐隐的影子
        if (fly < 0.995f) {
            for (k in 1..3) {
                val a = alpha * (1f - fly) * (0.26f / k)
                if (a < 0.004f) continue
                canvas.save()
                canvas.translate(0f, k * (1f - fly) * 780f)
                fill.alpha = (255 * a).toInt()
                canvas.drawPath(arrow, fill)
                canvas.restore()
            }
        }

        // 箭头
        fill.alpha = (255 * alpha).toInt()
        canvas.drawPath(arrow, fill)

        // 两条推进线：从中间向两侧展开
        val bp = easeOutCubic(seg(t, T_BAR_A, T_BAR_B))
        if (bp > 0f) {
            canvas.save()
            canvas.scale(bp, 1f)
            fill.alpha = (255 * alpha * bp).toInt()
            canvas.drawPath(bars, fill)
            canvas.restore()
        }

        // 文字
        val tp = seg(t, T_TXT_A, T_TXT_B).let { easeOutCubic(it) } *
            (1f - seg(t, T_OUT_A + 40f, T_OUT_B))
        if (tp > 0f) {
            canvas.save()
            canvas.translate(0f, (1f - tp) * 70f)
            txt.color = cText
            txt.textSize = 136f
            txt.letterSpacing = 0.24f
            txt.alpha = (255 * tp).toInt()
            canvas.drawText("ZENITH MOBILE", 0f, 1120f, txt)

            txt.color = cDim
            txt.textSize = 66f
            txt.letterSpacing = 0.32f
            txt.alpha = (255 * tp * 0.9f).toInt()
            canvas.drawText("MC PROXY · ON ANDROID", 0f, 1250f, txt)
            canvas.restore()
        }

        canvas.restore()
    }

    private fun drawStars(canvas: Canvas, h: Float, t: Float) {
        // 慢速上升的细点，给"往上升"这件事一个环境感
        val vis = seg(t, 0f, 500f) * (1f - seg(t, T_OUT_A, T_OUT_B))
        if (vis <= 0f) return
        val span = h + 120f
        for (s in stars) {
            var y = (s.y - t * s.spd) % span
            if (y < 0f) y += span
            val yy = y - 60f
            starPaint.color = Color.WHITE
            starPaint.alpha = (s.a * vis * 160).toInt()
            canvas.drawCircle(s.x, yy, s.r, starPaint)
        }
    }

    private fun drawRings(canvas: Canvas, t: Float, alpha: Float) {
        val start = T_HOLD_A
        if (t < start) return
        for (k in 0..1) {
            val rt = (t - start - k * 250f) / 950f
            if (rt <= 0f || rt >= 1f) continue
            ringPaint.strokeWidth = 16f * (1f - rt * 0.4f)
            ringPaint.alpha = ((1f - rt) * (1f - rt) * 0.42f * alpha * 255).toInt()
            canvas.drawCircle(0f, 40f, 640f + 1000f * rt, ringPaint)
        }
    }

    // ---------------- 时间轴工具 ----------------

    private fun seg(t: Float, a: Float, b: Float): Float =
        ((t - a) / (b - a)).coerceIn(0f, 1f)

    private fun easeOutCubic(x: Float): Float = 1f - (1f - x).pow(3)

    private fun easeInQuad(x: Float): Float = x * x

    companion object {
        const val T_FLY_A = 90f
        const val T_FLY_B = 620f
        const val T_BAR_A = 540f
        const val T_BAR_B = 860f
        const val T_TXT_A = 700f
        const val T_TXT_B = 1010f
        const val T_HOLD_A = 860f
        const val T_OUT_A = 1180f
        const val T_OUT_B = 1560f

        /** 这个点通知 Activity 起主界面：此时箭头已经在往上飞、alpha 降到 0.6 左右，
         *  主页的 420ms 淡入刚好和它错开，看起来是"箭头飞走、界面浮现" */
        const val T_LAUNCH = 1380f
        const val TOTAL = 1560f
    }
}
