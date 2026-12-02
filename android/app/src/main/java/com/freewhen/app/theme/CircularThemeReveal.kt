package com.freewhen.app.theme

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.view.View
import android.view.ViewAnimationUtils
import android.view.ViewGroup
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.core.animation.doOnEnd
import kotlin.math.hypot

/**
 * Telegram-style circular reveal: snapshot old UI, switch theme under it,
 * shrink the overlay from [centerX]/[centerY] to reveal the new theme.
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
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP || root.width == 0 || root.height == 0) {
        changeTheme()
        return
    }

    val width = root.width
    val height = root.height
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    root.draw(canvas)

    val overlay = ImageView(this).apply {
        setImageBitmap(bitmap)
        layoutParams = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT,
        )
        elevation = 64f
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    }
    root.addView(overlay)

    changeTheme()

    val startRadius = hypot(width.toDouble(), height.toDouble()).toFloat()
    val cx = centerX.coerceIn(0, width)
    val cy = centerY.coerceIn(0, height)

    val animator = ViewAnimationUtils.createCircularReveal(
        overlay,
        cx,
        cy,
        startRadius,
        0f,
    )
    animator.duration = 480
    animator.interpolator = AccelerateDecelerateInterpolator()
    animator.doOnEnd {
        root.removeView(overlay)
        bitmap.recycle()
    }
    overlay.post { animator.start() }
}
