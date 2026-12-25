package nomi.android.traffic.api.walkpath

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo

/**
 * Host for [WalkPathGuide]. On live Naver guidance, taps `도보길안내` once per
 * walk leg. Tries node ACTION_CLICK across interactive windows first; if the
 * FAB has no a11y label (field: painted text only), falls back to a gesture
 * tap at the usual map-left FAB spot.
 */
object WalkPathGuideShadow {

    private val clickedKeys = linkedSetOf<String>()

    @Synchronized
    fun tick(service: AccessibilityService, blobs: List<String>, nowMs: Long) {
        if (!WalkPathGuide.walkLegVisible(blobs) && WalkPathGuide.legKey(blobs) == null) {
            return
        }
        val key = WalkPathGuide.legKey(blobs)
            ?: WalkPathGuide.fallbackLegKey(blobs)
        if (!clickedKeys.add(key)) return

        val roots = windowRoots(service)
        val how = try {
            when {
                roots.any { clickDobogil(it) } -> "node"
                roots.any { clickFabByBounds(it, service) } -> "bounds"
                tapFabGesture(service) -> "gesture"
                else -> null
            }
        } finally {
            roots.forEach { runCatching { it.recycle() } }
        }
        if (how != null) {
            WalkPathGuideDebug.emit("clicked key=$key how=$how now=$nowMs")
        } else {
            clickedKeys.remove(key)
            WalkPathGuideDebug.emit("miss key=$key now=$nowMs")
        }
    }

    @Synchronized
    fun reset() {
        clickedKeys.clear()
    }

    private fun windowRoots(service: AccessibilityService): List<AccessibilityNodeInfo> {
        val out = ArrayList<AccessibilityNodeInfo>()
        val windows: List<AccessibilityWindowInfo>? = try {
            service.windows
        } catch (_: Throwable) {
            null
        }
        if (!windows.isNullOrEmpty()) {
            for (window in windows) {
                val root = try {
                    window.root
                } catch (_: Throwable) {
                    null
                } ?: continue
                out.add(root)
            }
        }
        if (out.isEmpty()) {
            try {
                service.rootInActiveWindow?.let { out.add(it) }
            } catch (_: Throwable) {
            }
        }
        return out
    }

    /**
     * Label-less FAB: smallest clickable in the lower-left map band
     * (left 22% × mid height 28~48%).
     */
    private fun clickFabByBounds(
        root: AccessibilityNodeInfo,
        service: AccessibilityService,
    ): Boolean {
        val metrics = service.resources.displayMetrics
        val maxX = metrics.widthPixels * 0.22f
        val minY = metrics.heightPixels * 0.28f
        val maxY = metrics.heightPixels * 0.48f
        val borrowed = ArrayList<AccessibilityNodeInfo>()
        var best: AccessibilityNodeInfo? = null
        var bestArea = Int.MAX_VALUE
        val stack = ArrayDeque<AccessibilityNodeInfo>()
        stack.add(root)
        try {
            while (stack.isNotEmpty()) {
                val node = stack.removeLast()
                if (node.isClickable) {
                    val r = android.graphics.Rect()
                    node.getBoundsInScreen(r)
                    if (r.width() in 48..280 && r.height() in 48..280 &&
                        r.centerX() <= maxX && r.centerY() in minY.toInt()..maxY.toInt()
                    ) {
                        val area = r.width() * r.height()
                        if (area < bestArea) {
                            bestArea = area
                            best = node
                        }
                    }
                }
                for (i in 0 until node.childCount) {
                    val child = node.getChild(i) ?: continue
                    borrowed.add(child)
                    stack.add(child)
                }
            }
            return best?.performAction(AccessibilityNodeInfo.ACTION_CLICK) == true
        } finally {
            borrowed.forEach { runCatching { it.recycle() } }
        }
    }

    /**
     * Blue FAB sits on the lower-left of the map pane (above the sheet).
     * ~10% width, ~40% height on the phones we field-tested.
     */
    private fun tapFabGesture(service: AccessibilityService): Boolean {
        return try {
            val metrics = service.resources.displayMetrics
            val x = metrics.widthPixels * 0.10f
            val y = metrics.heightPixels * 0.40f
            val path = Path().apply { moveTo(x, y) }
            val stroke = GestureDescription.StrokeDescription(path, 0L, 60L)
            val gesture = GestureDescription.Builder().addStroke(stroke).build()
            service.dispatchGesture(gesture, null, null)
        } catch (_: Throwable) {
            false
        }
    }

    internal fun clickDobogil(root: AccessibilityNodeInfo): Boolean {
        val borrowed = ArrayList<AccessibilityNodeInfo>()
        val match = findLabel(root, borrowed)
        return try {
            if (match == null) false
            else clickNodeOrAncestor(match)
        } finally {
            borrowed.forEach { runCatching { it.recycle() } }
        }
    }

    private fun findLabel(
        root: AccessibilityNodeInfo,
        borrowed: MutableList<AccessibilityNodeInfo>,
    ): AccessibilityNodeInfo? {
        val stack = ArrayDeque<AccessibilityNodeInfo>()
        stack.add(root)
        while (stack.isNotEmpty()) {
            val node = stack.removeLast()
            if (WalkPathGuide.isButtonLabel(
                    node.text?.toString(),
                    node.contentDescription?.toString(),
                )
            ) {
                return node
            }
            for (i in 0 until node.childCount) {
                val child = node.getChild(i) ?: continue
                borrowed.add(child)
                stack.add(child)
            }
        }
        return null
    }

    private fun clickNodeOrAncestor(node: AccessibilityNodeInfo): Boolean {
        var cur: AccessibilityNodeInfo? = node
        val parents = ArrayList<AccessibilityNodeInfo>()
        try {
            while (cur != null) {
                if (cur.isClickable) {
                    return cur.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                }
                val parent = cur.parent ?: break
                parents.add(parent)
                cur = parent
            }
            return node.performAction(AccessibilityNodeInfo.ACTION_CLICK)
        } finally {
            parents.forEach { runCatching { it.recycle() } }
        }
    }
}
