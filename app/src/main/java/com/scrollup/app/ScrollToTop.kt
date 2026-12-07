package com.scrollup.app

import android.accessibilityservice.AccessibilityService
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction
import android.view.accessibility.AccessibilityWindowInfo

/**
 * Finds the main vertically scrollable view in the foreground app and
 * scrolls it back to the top, one "page" at a time, until it can't go further.
 */
class ScrollToTop(private val service: AccessibilityService) {

    private val handler = Handler(Looper.getMainLooper())
    private var job: Runnable? = null

    /** Returns true if something was found to scroll. */
    fun run(): Boolean {
        cancel()
        val target = findTarget() ?: return false
        var steps = 0
        val step = object : Runnable {
            override fun run() {
                // refresh() returns false once the view is gone from the screen.
                if (steps >= MAX_STEPS || !target.refresh()) {
                    job = null
                    return
                }
                val action = backwardAction(target)
                if (action == null || !target.performAction(action)) {
                    job = null
                    return
                }
                steps++
                handler.postDelayed(this, STEP_DELAY_MS)
            }
        }
        job = step
        handler.post(step)
        return true
    }

    fun cancel() {
        job?.let { handler.removeCallbacks(it) }
        job = null
    }

    private fun findTarget(): AccessibilityNodeInfo? {
        val ownPackage = service.packageName
        val roots = mutableListOf<AccessibilityNodeInfo>()

        // Prefer the active/focused app window; fall back to any app window.
        val appWindows = service.windows
            .filter { it.type == AccessibilityWindowInfo.TYPE_APPLICATION }
            .sortedByDescending { (if (it.isActive) 2 else 0) + (if (it.isFocused) 1 else 0) }
        for (w in appWindows) {
            val root = w.root ?: continue
            if (root.packageName?.toString() == ownPackage) continue
            roots += root
        }
        if (roots.isEmpty()) {
            service.rootInActiveWindow?.let {
                if (it.packageName?.toString() != ownPackage) roots += it
            }
        }

        // Search each window in priority order; take the biggest candidate
        // in the first window that has one.
        for (root in roots) {
            val best = largestScrollableIn(root)
            if (best != null) return best
        }
        return null
    }

    private fun largestScrollableIn(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        var best: AccessibilityNodeInfo? = null
        var bestArea = 0L
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        var visited = 0
        val rect = Rect()
        while (queue.isNotEmpty() && visited < MAX_NODES) {
            val node = queue.removeFirst()
            visited++
            if (!node.isVisibleToUser) continue
            if (node.isScrollable && isVertical(node) && backwardAction(node) != null) {
                node.getBoundsInScreen(rect)
                val area = rect.width().toLong() * rect.height().toLong()
                if (area > bestArea) {
                    best = node
                    bestArea = area
                }
            }
            for (i in 0 until node.childCount) {
                node.getChild(i)?.let { queue.add(it) }
            }
        }
        return best
    }

    private fun isVertical(node: AccessibilityNodeInfo): Boolean {
        val cls = node.className?.toString().orEmpty()
        if (cls.contains("HorizontalScrollView") || cls.contains("ViewPager")) return false
        val actions = node.actionList
        // Views that advertise directional actions tell us their axis directly.
        if (actions.contains(AccessibilityAction.ACTION_SCROLL_UP)) return true
        if (actions.contains(AccessibilityAction.ACTION_SCROLL_LEFT) &&
            !actions.contains(AccessibilityAction.ACTION_SCROLL_DOWN)
        ) return false
        // A single-row grid is a horizontal carousel.
        val info = node.collectionInfo
        if (info != null && info.rowCount == 1 && info.columnCount > 1) return false
        return true
    }

    /** Prefer "scroll up" when the view supports it, else generic "backward". */
    private fun backwardAction(node: AccessibilityNodeInfo): Int? {
        val actions = node.actionList
        return when {
            actions.contains(AccessibilityAction.ACTION_SCROLL_UP) ->
                AccessibilityAction.ACTION_SCROLL_UP.id
            actions.contains(AccessibilityAction.ACTION_SCROLL_BACKWARD) ->
                AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD
            else -> null
        }
    }

    private companion object {
        const val MAX_STEPS = 200
        const val MAX_NODES = 3000
        const val STEP_DELAY_MS = 16L
    }
}
