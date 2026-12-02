package com.freewhen.app.theme

import android.animation.ValueAnimator
import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.os.Build
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.animation.PathInterpolator
import android.widget.FrameLayout
import androidx.core.animation.doOnEnd
import kotlin.math.hypot

private var themeRevealRunning = false

/**
 * Telegram-style theme switch: snapshot the old UI, flip theme underneath,
 * then punch an expanding circular hole from the toggle so the new theme grows out.
 */
fun Activity.circularRevealThemeChange(
    centerX: Int,
    centerY: Int,
    changeTheme: () -> Unit,
) {
    val root = window.decorView as? ViewGroup ?: run {
        changeTheme()
        return
    }
    if (themeRevealRunning || root.width == 0 || root.height == 0) {
        if (!themeRevealRunning) changeTheme()
        return
    }
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP) {
        changeTheme()
        return
    }

    themeRevealRunning = true
    val width = root.width
    val height = root.height
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    root.draw(Canvas(bitmap))

    val cx = centerX.coerceIn(0, width).toFloat()
    val cy = centerY.coerceIn(0, height).toFloat()
    val endRadius = hypot(
        maxOf(cx, width - cx).toDouble(),
        maxOf(cy, height - cy).toDouble(),
    ).toFloat()

    val overlay = ThemeRevealOverlay(this).apply {
        setBitmap(bitmap)
        setCenter(cx, cy)
        setHoleRadius(0f)
        layoutParams = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT,
        )
        elevation = 64f
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        isClickable = true
        isFocusable = true
    }
    root.addView(overlay)
    changeTheme()

    val animator = ValueAnimator.ofFloat(0f, endRadius).apply {
        duration = 520L
        interpolator = PathInterpolator(0.4f, 0f, 0.2f, 1f)
        addUpdateListener { anim ->
            overlay.setHoleRadius(anim.animatedValue as Float)
        }
        doOnEnd {
            root.removeView(overlay)
            if (!bitmap.isRecycled) bitmap.recycle()
            themeRevealRunning = false
        }
    }
    overlay.post { animator.start() }
}

private class ThemeRevealOverlay(context: android.content.Context) : View(context) {
    private var snapshot: Bitmap? = null
    private var centerX = 0f
    private var centerY = 0f
    private var holeRadius = 0f

    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val clearPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
    }

    init {
        // Software layer so PorterDuff CLEAR punches a real hole in the snapshot.
        setLayerType(LAYER_TYPE_SOFTWARE, null)
    }

    fun setBitmap(bitmap: Bitmap) {
        snapshot = bitmap
    }

    fun setCenter(x: Float, y: Float) {
        centerX = x
        centerY = y
    }

    fun setHoleRadius(radius: Float) {
        holeRadius = radius
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val bmp = snapshot ?: return
        val checkpoint = canvas.saveLayer(0f, 0f, width.toFloat(), height.toFloat(), null)
        canvas.drawBitmap(bmp, 0f, 0f, bitmapPaint)
        if (holeRadius > 0f) {
            canvas.drawCircle(centerX, centerY, holeRadius, clearPaint)
        }
        canvas.restoreToCount(checkpoint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean = true
}
