package com.ibrahimdalxa.targetuninstaller

import android.accessibilityservice.AccessibilityService
import android.graphics.Rect
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Identifies the home-screen icon under a screen point.
 *
 * It does nothing on accessibility events. Only when the user drops
 * the target pill does [identifyAt] walk the active window's node
 * tree, find labelled nodes whose bounds contain the drop point,
 * and match the best label to an installed launchable app.
 */
class TargetAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        instance = this
    }

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        if (instance === this) instance = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Intentionally empty: identification happens on pill drop only.
    }

    override fun onInterrupt() {
        // Nothing to interrupt.
    }

    /**
     * @return the app whose icon is under ([x], [y]) in screen
     * coordinates, or null if nothing labelled is there or the
     * label matches no installed launchable app.
     */
    fun identifyAt(x: Int, y: Int): AppEntry? {
        val root = rootInActiveWindow ?: return null
        val launcherPackage = root.packageName?.toString()
        try {
            val labels = collectLabelsAt(root, x, y)
            // Smallest labelled node first: that is usually the icon
            // itself; larger ancestors are fallbacks (e.g. a folder
            // or workspace cell containing icon + label).
            for (label in labels) {
                val match = AppCatalog.matchLabel(this, label, launcherPackage)
                if (match != null) return match
            }
            return null
        } finally {
            @Suppress("DEPRECATION")
            root.recycle()
        }
    }

    /** Labels of every node containing the point, smallest area first. */
    private fun collectLabelsAt(
        root: AccessibilityNodeInfo,
        x: Int,
        y: Int
    ): List<String> {
        val found = mutableListOf<Pair<Long, String>>()
        val stack = ArrayDeque<AccessibilityNodeInfo>()
        val bounds = Rect()
        // Root is recycled by the caller; children obtained here are
        // recycled below after their own children are queued. To keep
        // that safe we copy label + area out before recycling.
        stack.addLast(root)
        var visited = 0
        while (stack.isNotEmpty() && visited < MAX_NODES) {
            val node = stack.removeLast()
            visited++
            node.getBoundsInScreen(bounds)
            if (bounds.contains(x, y)) {
                val label = node.text?.toString()?.trim()
                    ?.takeIf { it.isNotEmpty() }
                    ?: node.contentDescription?.toString()?.trim()
                        ?.takeIf { it.isNotEmpty() }
                if (label != null) {
                    val area = bounds.width().toLong() * bounds.height().toLong()
                    found.add(area to label)
                }
                for (i in 0 until node.childCount) {
                    node.getChild(i)?.let { stack.addLast(it) }
                }
            }
            if (node !== root) {
                @Suppress("DEPRECATION")
                node.recycle()
            }
        }
        // Drain anything left if we hit the node cap.
        while (stack.isNotEmpty()) {
            val node = stack.removeLast()
            if (node !== root) {
                @Suppress("DEPRECATION")
                node.recycle()
            }
        }
        return found.sortedBy { it.first }.map { it.second }.distinct()
    }

    companion object {
        @Volatile
        var instance: TargetAccessibilityService? = null
            private set

        private const val MAX_NODES = 4000
    }
}
