package com.scrollup.app

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.content.SharedPreferences
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowInsets
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import kotlin.math.abs

/**
 * Puts an invisible touch strip over the status bar. A tap on it scrolls the
 * foreground app to the top; a swipe down from it opens the notification
 * shade, so the status bar keeps working as normal.
 */
class ScrollTopService : AccessibilityService(), SharedPreferences.OnSharedPreferenceChangeListener {

    private lateinit var windowManager: WindowManager
    private lateinit var prefs: SharedPreferences
    private lateinit var scroller: ScrollToTop
    private var strip: View? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        prefs = Prefs.get(this)
        prefs.registerOnSharedPreferenceChangeListener(this)
        scroller = ScrollToTop(this)
        addStrip()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() {
        if (::scroller.isInitialized) scroller.cancel()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        // Status bar height can change with rotation.
        updateStrip()
    }

    override fun onSharedPreferenceChanged(p: SharedPreferences?, key: String?) = updateStrip()

    override fun onDestroy() {
        if (::prefs.isInitialized) prefs.unregisterOnSharedPreferenceChangeListener(this)
        if (::scroller.isInitialized) scroller.cancel()
        removeStrip()
        super.onDestroy()
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun addStrip() {
        if (strip != null) return
        val view = View(this)
        val slop = ViewConfiguration.get(this).scaledTouchSlop
        var downX = 0f
        var downY = 0f
        var handled = false
        view.setOnTouchListener { v, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = e.rawX
                    downY = e.rawY
                    handled = false
                }
                MotionEvent.ACTION_MOVE -> {
                    if (!handled && e.rawY - downY > slop * 2) {
                        handled = true
                        performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)
                    }
                }
                MotionEvent.ACTION_UP -> {
                    val moved = abs(e.rawX - downX) > slop || abs(e.rawY - downY) > slop
                    if (!handled && !moved) onTap(v)
                }
            }
            true
        }
        windowManager.addView(view, layoutParams())
        strip = view
        applyLook(view)
    }

    private fun onTap(v: View) {
        val found = scroller.run()
        if (found && Prefs.haptics(prefs)) {
            v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
        }
    }

    private fun updateStrip() {
        val view = strip ?: return
        windowManager.updateViewLayout(view, layoutParams())
        applyLook(view)
    }

    private fun removeStrip() {
        strip?.let { runCatching { windowManager.removeView(it) } }
        strip = null
    }

    private fun applyLook(view: View) {
        view.setBackgroundColor(if (Prefs.showArea(prefs)) 0x553D5AFE else Color.TRANSPARENT)
    }

    private fun layoutParams(): WindowManager.LayoutParams {
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            stripHeightPx(),
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        )
        lp.gravity = Gravity.TOP or Gravity.START
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            lp.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            lp.fitInsetsTypes = 0
            lp.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        }
        return lp
    }

    private fun stripHeightPx(): Int {
        val density = resources.displayMetrics.density
        val statusBar = statusBarHeightPx().takeIf { it > 0 } ?: (24 * density).toInt()
        return statusBar + (Prefs.extraHeightDp(prefs) * density).toInt()
    }

    @SuppressLint("DiscouragedApi", "InternalInsetResource")
    private fun statusBarHeightPx(): Int {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val insets = windowManager.currentWindowMetrics.windowInsets
                .getInsetsIgnoringVisibility(WindowInsets.Type.statusBars())
            if (insets.top > 0) return insets.top
        }
        val id = resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (id > 0) resources.getDimensionPixelSize(id) else 0
    }
}
