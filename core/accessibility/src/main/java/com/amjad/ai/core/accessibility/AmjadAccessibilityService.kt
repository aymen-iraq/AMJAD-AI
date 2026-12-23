package com.amjad.ai.core.accessibility

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.Rect
import android.os.Bundle
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.amjad.ai.core.common.PrivacyGuard
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class UiNodeSnapshot(
    val text: String,
    val contentDescription: String,
    val className: String,
    val isClickable: Boolean,
    val isEditable: Boolean,
    val bounds: Rect,
    val isPassword: Boolean
)

data class ScreenSnapshot(
    val packageName: String,
    val capturedAtMillis: Long,
    val nodes: List<UiNodeSnapshot>,
    val isBlockedSensitiveScreen: Boolean
)

object AccessibilityStateHolder {
    private val _serviceConnected = MutableStateFlow(false)
    val serviceConnected: StateFlow<Boolean> = _serviceConnected.asStateFlow()

    private val _lastSnapshot = MutableStateFlow<ScreenSnapshot?>(null)
    val lastSnapshot: StateFlow<ScreenSnapshot?> = _lastSnapshot.asStateFlow()

    @Volatile
    var instance: AmjadAccessibilityService? = null
        internal set

    internal fun setConnected(connected: Boolean) {
        _serviceConnected.value = connected
    }

    internal fun updateSnapshot(snapshot: ScreenSnapshot?) {
        _lastSnapshot.value = snapshot
    }
}

/**
 * Permitted Android AccessibilityService.
 * Strictly blocks password fields and sensitive banking/auth apps.
 */
class AmjadAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        AccessibilityStateHolder.instance = this
        AccessibilityStateHolder.setConnected(true)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Lightweight passive tracking: only update package name without scraping text unless requested.
        val pkg = event?.packageName?.toString() ?: return
        if (PrivacyGuard.isSensitivePackage(pkg)) {
            AccessibilityStateHolder.updateSnapshot(
                ScreenSnapshot(
                    packageName = pkg,
                    capturedAtMillis = System.currentTimeMillis(),
                    nodes = emptyList(),
                    isBlockedSensitiveScreen = true
                )
            )
        }
    }

    override fun onInterrupt() {
        // Nothing persistent held.
    }

    override fun onDestroy() {
        super.onDestroy()
        if (AccessibilityStateHolder.instance === this) {
            AccessibilityStateHolder.instance = null
        }
        AccessibilityStateHolder.setConnected(false)
    }

    fun captureScreenTree(): ScreenSnapshot? {
        val root = rootInActiveWindow ?: return null
        val pkg = root.packageName?.toString().orEmpty()
        if (PrivacyGuard.isSensitivePackage(pkg)) {
            return ScreenSnapshot(
                packageName = pkg,
                capturedAtMillis = System.currentTimeMillis(),
                nodes = emptyList(),
                isBlockedSensitiveScreen = true
            ).also { AccessibilityStateHolder.updateSnapshot(it) }
        }

        val nodes = mutableListOf<UiNodeSnapshot>()
        traverse(root, nodes, maxNodes = 250)
        return ScreenSnapshot(
            packageName = pkg,
            capturedAtMillis = System.currentTimeMillis(),
            nodes = nodes,
            isBlockedSensitiveScreen = false
        ).also { AccessibilityStateHolder.updateSnapshot(it) }
    }

    private fun traverse(node: AccessibilityNodeInfo?, out: MutableList<UiNodeSnapshot>, maxNodes: Int) {
        if (node == null || out.size >= maxNodes) return
        val rect = Rect()
        node.getBoundsInScreen(rect)
        val text = if (node.isPassword) "" else node.text?.toString().orEmpty()
        val desc = if (node.isPassword) "" else node.contentDescription?.toString().orEmpty()
        if (!node.isPassword && (text.isNotBlank() || desc.isNotBlank() || node.isClickable || node.isEditable)) {
            out += UiNodeSnapshot(
                text = text,
                contentDescription = desc,
                className = node.className?.toString().orEmpty(),
                isClickable = node.isClickable,
                isEditable = node.isEditable,
                bounds = rect,
                isPassword = false
            )
        }
        for (i in 0 until node.childCount) {
            traverse(node.getChild(i), out, maxNodes)
        }
    }

    fun clickNodeByText(targetText: String): Boolean {
        val root = rootInActiveWindow ?: return false
        val pkg = root.packageName?.toString().orEmpty()
        if (PrivacyGuard.isSensitivePackage(pkg)) return false
        val matches = root.findAccessibilityNodeInfosByText(targetText)
        for (node in matches) {
            if (node.isPassword) continue
            if (node.isClickable && node.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                return true
            }
            var parent = node.parent
            while (parent != null) {
                if (parent.isClickable && parent.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                    return true
                }
                parent = parent.parent
            }
        }
        return false
    }

    fun inputTextIntoFocusedField(text: String): Boolean {
        val root = rootInActiveWindow ?: return false
        val pkg = root.packageName?.toString().orEmpty()
        if (PrivacyGuard.isSensitivePackage(pkg)) return false
        val focused = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT) ?: return false
        if (focused.isPassword || !focused.isEditable) return false
        val hint = focused.hintText?.toString().orEmpty()
        if (PrivacyGuard.isSensitiveInputHint(hint)) return false
        val args = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        }
        return focused.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
    }

    fun performTap(x: Float, y: Float): Boolean {
        val path = Path().apply { moveTo(x, y) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0L, 60L))
            .build()
        return dispatchGesture(gesture, null, null)
    }

    fun goBack(): Boolean = performGlobalAction(GLOBAL_ACTION_BACK)
    fun goHome(): Boolean = performGlobalAction(GLOBAL_ACTION_HOME)
}
