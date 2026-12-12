package com.msgguard.bubble

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.os.Build
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import androidx.annotation.DrawableRes
import com.msgguard.R

/**
 * Translucent round bubble drawn over all apps. Drag to move, release snaps to the nearest
 * side edge, fades after [BubbleMath.IDLE_DELAY_MS] idle. Red while warnings are unhandled
 * ([alertCount], also shown in a badge; no fading then), else green when protecting, grey when not.
 */
@SuppressLint("ViewConstructor")
class BubbleView(
    context: Context,
    private val onTap: () -> Unit,
    private val onMoved: (x: Int, y: Int) -> Unit,
) : View(context) {

    private val windowManager = context.getSystemService(WindowManager::class.java)
    private val sizePx = (56 * resources.displayMetrics.density).toInt()
    private val slop = ViewConfiguration.get(context).scaledTouchSlop.toFloat()

    private val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.WHITE
        strokeWidth = 2.5f * resources.displayMetrics.density
    }

    private val safeIcon = amulet(R.drawable.ic_amulet_safe)
    private val alertIcon = amulet(R.drawable.ic_amulet_alert)
    private val offIcon = amulet(R.drawable.ic_amulet_off)

    private val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    private val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = RED
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
        textSize = sizePx * 0.22f
    }

    private val params = WindowManager.LayoutParams(
        sizePx,
        sizePx,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
        PixelFormat.TRANSLUCENT,
    ).apply { gravity = Gravity.TOP or Gravity.START }

    private var downRawX = 0f
    private var downRawY = 0f
    private var downX = 0
    private var downY = 0
    private var dragging = false
    private var snapAnimator: ValueAnimator? = null
    private val fadeRunnable = Runnable { if (alertCount == 0) animate().alpha(BubbleMath.IDLE_ALPHA).setDuration(400).start() }

    var protecting: Boolean = false
        set(value) {
            field = value
            updateDescription()
            invalidate()
        }

    var alertCount: Int = 0
        set(value) {
            if (field == value) return
            field = value
            updateDescription()
            invalidate()
            animate().cancel()
            alpha = if (value > 0) 1f else BubbleMath.ACTIVE_ALPHA
            scheduleFade()
        }

    init {
        alpha = BubbleMath.ACTIVE_ALPHA
        protecting = false
    }

    fun attach(x: Int, y: Int) {
        val (w, h) = screenSize()
        params.x = BubbleMath.snapX(x, sizePx, w)
        params.y = BubbleMath.clamp(y, sizePx, h)
        windowManager.addView(this, params)
        scheduleFade()
    }

    fun detach() {
        snapAnimator?.cancel()
        removeCallbacks(fadeRunnable)
        if (isAttachedToWindow) windowManager.removeView(this)
    }

    /** Re-fit after rotation or screen-size change. */
    fun refit() {
        if (!isAttachedToWindow) return
        val (w, h) = screenSize()
        params.x = BubbleMath.snapX(params.x, sizePx, w)
        params.y = BubbleMath.clamp(params.y, sizePx, h)
        windowManager.updateViewLayout(this, params)
    }

    override fun onDraw(canvas: Canvas) {
        val r = sizePx / 2f
        val (color, icon) = when {
            alertCount > 0 -> RED to alertIcon
            protecting -> GREEN to safeIcon
            else -> GREY to offIcon
        }
        circlePaint.color = color
        canvas.drawCircle(r, r, r, circlePaint)
        canvas.drawCircle(r, r, r - ringPaint.strokeWidth, ringPaint)
        icon.draw(canvas)
        drawBadge(canvas)
    }

    /** Loads an amulet (48 x 56 artwork) sized and centered inside the ring. */
    private fun amulet(@DrawableRes id: Int): Drawable = checkNotNull(context.getDrawable(id)).apply {
        val h = (sizePx * 0.6f).toInt()
        val w = h * 48 / 56
        val left = (sizePx - w) / 2
        val top = (sizePx * 0.18f).toInt()
        setBounds(left, top, left + w, top + h)
    }

    private fun drawBadge(canvas: Canvas) {
        val text = BubbleMath.badgeText(alertCount) ?: return
        // Top-right corner sits outside the circle, so the badge stays inside the view bounds.
        val br = sizePx * 0.2f
        val cx = sizePx - br
        val cy = br
        canvas.drawCircle(cx, cy, br, badgePaint)
        val baseline = cy - (badgeTextPaint.descent() + badgeTextPaint.ascent()) / 2
        canvas.drawText(text, cx, baseline, badgeTextPaint)
    }

    private fun updateDescription() {
        val status = context.getString(if (protecting) R.string.bubble_desc_on else R.string.bubble_desc_off)
        contentDescription = if (alertCount > 0) {
            status + "，" + context.getString(R.string.bubble_desc_count, alertCount)
        } else {
            status
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                snapAnimator?.cancel()
                removeCallbacks(fadeRunnable)
                animate().cancel()
                alpha = BubbleMath.ACTIVE_ALPHA
                downRawX = event.rawX
                downRawY = event.rawY
                downX = params.x
                downY = params.y
                dragging = false
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = event.rawX - downRawX
                val dy = event.rawY - downRawY
                if (!dragging && !BubbleMath.isTap(dx, dy, slop)) dragging = true
                if (dragging) {
                    val (w, h) = screenSize()
                    params.x = BubbleMath.clamp(downX + dx.toInt(), sizePx, w)
                    params.y = BubbleMath.clamp(downY + dy.toInt(), sizePx, h)
                    windowManager.updateViewLayout(this, params)
                }
            }
            MotionEvent.ACTION_UP -> {
                if (dragging) snapToEdge() else performClick()
                scheduleFade()
            }
            MotionEvent.ACTION_CANCEL -> {
                if (dragging) snapToEdge()
                scheduleFade()
            }
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        onTap()
        return true
    }

    private fun snapToEdge() {
        val (w, _) = screenSize()
        val target = BubbleMath.snapX(params.x, sizePx, w)
        snapAnimator = ValueAnimator.ofInt(params.x, target).apply {
            duration = 200
            addUpdateListener {
                if (!isAttachedToWindow) return@addUpdateListener
                params.x = it.animatedValue as Int
                windowManager.updateViewLayout(this@BubbleView, params)
            }
            start()
        }
        onMoved(target, params.y)
    }

    private fun scheduleFade() {
        removeCallbacks(fadeRunnable)
        postDelayed(fadeRunnable, BubbleMath.IDLE_DELAY_MS)
    }

    private fun screenSize(): Pair<Int, Int> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = windowManager.currentWindowMetrics.bounds
            bounds.width() to bounds.height()
        } else {
            val metrics = resources.displayMetrics
            metrics.widthPixels to metrics.heightPixels
        }

    private companion object {
        val GREEN = Color.rgb(0x0B, 0x5D, 0x4B)
        val GREY = Color.rgb(0x9E, 0x9E, 0x9E)
        val RED = Color.rgb(0xC4, 0x23, 0x1C)
    }
}
