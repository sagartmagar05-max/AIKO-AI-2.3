package com.example.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.pm.PackageManager
import android.graphics.Path
import android.graphics.Rect
import android.os.Bundle
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.example.AikoApplication
import com.example.data.db.AppActivityLogEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class ScreenMonitorSnapshot(
    val serviceConnected: Boolean = false,
    val currentPackage: String = "",
    val currentAppLabel: String = "No active window",
    val visibleTexts: List<String> = emptyList(),
    val lastActionNote: String = "",
    val lastUpdatedAt: Long = 0L
)

class AikoAccessibilityService : AccessibilityService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var lastLoggedKey: String = ""
    private var lastLoggedTimeMs: Long = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        _screenSnapshot.value = _screenSnapshot.value.copy(
            serviceConnected = true,
            lastActionNote = "AIKO Screen & Social Assistant connected"
        )
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString()?.takeIf { it.isNotBlank() } ?: return
        val appLabel = resolveAppLabel(pkg)

        val root = try {
            rootInActiveWindow
        } catch (_: Throwable) {
            null
        }
        val texts = if (root != null) collectSafeVisibleTexts(root, limit = 18) else emptyList()
        val now = System.currentTimeMillis()
        val screenTitle = texts.firstOrNull().orEmpty().ifBlank { appLabel }

        _screenSnapshot.value = ScreenMonitorSnapshot(
            serviceConnected = true,
            currentPackage = pkg,
            currentAppLabel = appLabel,
            visibleTexts = texts,
            lastActionNote = when (event.eventType) {
                AccessibilityEvent.TYPE_VIEW_CLICKED -> "Tapped in $appLabel"
                AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> "Opened $appLabel"
                else -> _screenSnapshot.value.lastActionNote
            },
            lastUpdatedAt = now
        )

        val actionType = when (event.eventType) {
            AccessibilityEvent.TYPE_VIEW_CLICKED -> "CLICK"
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> "SCREEN"
            else -> return
        }

        // Skip logging AIKO's own activity monitor refreshes continuously
        if (pkg == packageName && actionType == "SCREEN" && lastLoggedKey.startsWith(pkg)) return

        val clickedLabel = event.text.joinToString(" ").take(80)
        val summary = when {
            actionType == "CLICK" && clickedLabel.isNotBlank() && !event.isPassword -> "Tapped: $clickedLabel"
            texts.isNotEmpty() -> texts.take(3).joinToString(" • ").take(160)
            else -> "Active in $appLabel"
        }

        val dedupKey = "$pkg|$actionType|$summary"
        if (dedupKey == lastLoggedKey && (now - lastLoggedTimeMs) < 1800L) return
        lastLoggedKey = dedupKey
        lastLoggedTimeMs = now

        scope.launch {
            try {
                val app = application as? AikoApplication ?: return@launch
                val settings = app.container.preferencesRepository.settingsFlow.first()
                if (!settings.screenMonitorEnabled) return@launch
                app.container.appActivityLogDao.insertLog(
                    AppActivityLogEntity(
                        packageName = pkg,
                        appLabel = appLabel,
                        screenTitle = screenTitle.take(80),
                        summaryText = summary,
                        actionType = actionType,
                        timestamp = now
                    )
                )
            } catch (_: Throwable) {
            }
        }
    }

    override fun onInterrupt() {
        _screenSnapshot.value = _screenSnapshot.value.copy(
            lastActionNote = "Accessibility service interrupted"
        )
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        _screenSnapshot.value = _screenSnapshot.value.copy(serviceConnected = false)
        scope.cancel()
        super.onDestroy()
    }

    private fun resolveAppLabel(pkg: String): String {
        return try {
            val ai = packageManager.getApplicationInfo(pkg, 0)
            packageManager.getApplicationLabel(ai).toString()
        } catch (_: PackageManager.NameNotFoundException) {
            pkg.substringAfterLast('.')
        } catch (_: Throwable) {
            pkg
        }
    }

    private fun collectSafeVisibleTexts(root: AccessibilityNodeInfo, limit: Int): List<String> {
        val result = ArrayList<String>(limit)
        fun walk(node: AccessibilityNodeInfo?) {
            if (node == null || result.size >= limit) return
            if (node.isPassword) {
                return
            }
            val txt = node.text?.toString()?.trim()
            val desc = node.contentDescription?.toString()?.trim()
            val chosen = when {
                !txt.isNullOrBlank() && txt.length >= 2 -> txt
                !desc.isNullOrBlank() && desc.length >= 2 -> desc
                else -> null
            }
            if (chosen != null && !result.contains(chosen)) {
                result.add(chosen.take(100))
            }
            for (i in 0 until node.childCount) {
                if (result.size >= limit) break
                walk(node.getChild(i))
            }
        }
        walk(root)
        return result
    }

    fun performScroll(forward: Boolean): Boolean {
        val metrics = resources.displayMetrics
        val width = metrics.widthPixels.toFloat().coerceAtLeast(300f)
        val height = metrics.heightPixels.toFloat().coerceAtLeast(600f)
        val x = width * 0.5f
        val startY = if (forward) height * 0.74f else height * 0.28f
        val endY = if (forward) height * 0.24f else height * 0.76f

        val path = Path().apply {
            moveTo(x, startY)
            lineTo(x, endY)
        }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0L, 280L))
            .build()
        val ok = dispatchGesture(gesture, null, null)
        if (ok) {
            logLocalAction("SOCIAL", if (forward) "Scrolled / Next short" else "Scrolled up")
        }
        return ok
    }

    fun performLike(): Boolean {
        val root = rootInActiveWindow
        if (root != null) {
            val likeNode = findNodeMatching(root) { node ->
                val text = (node.text?.toString() ?: "") + " " + (node.contentDescription?.toString() ?: "")
                val lower = text.lowercase()
                (node.isClickable || node.parent?.isClickable == true) &&
                    (lower.contains("like") || lower.contains("heart") || lower.contains("love") || lower.contains("react") || lower.contains("मन")) &&
                    !lower.contains("unlike") && !lower.contains("dislike")
            }
            if (likeNode != null) {
                val clicked = clickNodeOrParent(likeNode)
                if (clicked) {
                    logLocalAction("SOCIAL", "Liked post/video")
                    return true
                }
            }
        }

        // Fallback: double-tap gesture (works smoothly on TikTok & Reels shorts)
        val pkg = _screenSnapshot.value.currentPackage
        if (pkg.contains("musically") || pkg.contains("trill") || pkg.contains("facebook") || pkg.contains("instagram")) {
            val metrics = resources.displayMetrics
            val x = metrics.widthPixels * 0.5f
            val y = metrics.heightPixels * 0.48f
            val tap1 = Path().apply { moveTo(x, y) }
            val tap2 = Path().apply { moveTo(x, y) }
            val gesture = GestureDescription.Builder()
                .addStroke(GestureDescription.StrokeDescription(tap1, 0L, 40L))
                .addStroke(GestureDescription.StrokeDescription(tap2, 110L, 40L))
                .build()
            val ok = dispatchGesture(gesture, null, null)
            if (ok) logLocalAction("SOCIAL", "Double-tapped Like on video/post")
            return ok
        }
        return false
    }

    fun performCommentOrReply(message: String, openBoxKeywords: List<String>): Pair<Boolean, String> {
        val cleanMsg = message.trim()
        if (cleanMsg.isBlank()) return false to "Please specify the reply or comment message text."
        val root = rootInActiveWindow ?: return false to "Could not read active screen window."

        var inputNode = findEditableNode(root)
        if (inputNode == null) {
            // Try opening Comment / Reply bar first
            val trigger = findNodeMatching(root) { node ->
                val text = ((node.text?.toString() ?: "") + " " + (node.contentDescription?.toString() ?: "")).lowercase()
                openBoxKeywords.any { kw -> text.contains(kw) }
            }
            if (trigger != null) {
                clickNodeOrParent(trigger)
                Thread.sleep(280L)
                val refreshed = rootInActiveWindow
                if (refreshed != null) inputNode = findEditableNode(refreshed)
            }
        }

        if (inputNode == null) {
            return false to "Open the chat or comment box in WhatsApp, Messenger, Facebook, or TikTok first so AIKO AI can type and send your reply."
        }

        inputNode.performAction(AccessibilityNodeInfo.ACTION_FOCUS)
        val args = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, cleanMsg)
        }
        val textSet = inputNode.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
        if (!textSet) {
            return false to "This screen blocked programmatic text input."
        }

        Thread.sleep(160L)
        val updatedRoot = rootInActiveWindow ?: root
        val sendNode = findNodeMatching(updatedRoot) { node ->
            val text = ((node.text?.toString() ?: "") + " " + (node.contentDescription?.toString() ?: "")).lowercase()
            val id = (node.viewIdResourceName ?: "").lowercase()
            (text.contains("send") || text.contains("post") || text.contains("reply") || text.contains("पठा") ||
                id.contains("send") || id.contains("post_button")) &&
                !node.isEditable
        }
        return if (sendNode != null && clickNodeOrParent(sendNode)) {
            logLocalAction("SOCIAL", "Sent reply/comment: ${cleanMsg.take(60)}")
            true to "Typed and sent: \"$cleanMsg\""
        } else {
            logLocalAction("SOCIAL", "Typed reply (tap Send): ${cleanMsg.take(60)}")
            true to "Typed \"$cleanMsg\" into the box. Tap Send if not auto-submitted."
        }
    }

    private fun logLocalAction(type: String, detail: String) {
        val snap = _screenSnapshot.value
        scope.launch {
            try {
                val app = application as? AikoApplication ?: return@launch
                app.container.appActivityLogDao.insertLog(
                    AppActivityLogEntity(
                        packageName = snap.currentPackage.ifBlank { packageName },
                        appLabel = snap.currentAppLabel.ifBlank { "AIKO AI" },
                        screenTitle = snap.visibleTexts.firstOrNull().orEmpty().ifBlank { snap.currentAppLabel },
                        summaryText = detail,
                        actionType = type
                    )
                )
            } catch (_: Throwable) {
            }
        }
    }

    private fun findEditableNode(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        return findNodeMatching(root) { node ->
            !node.isPassword && (node.isEditable || node.className?.toString()?.contains("EditText") == true)
        }
    }

    private fun clickNodeOrParent(node: AccessibilityNodeInfo): Boolean {
        if (node.isClickable && node.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true
        var parent = node.parent
        var hops = 0
        while (parent != null && hops < 4) {
            if (parent.isClickable && parent.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true
            parent = parent.parent
            hops++
        }
        // Gesture tap at node bounds as fallback
        val rect = Rect()
        node.getBoundsInScreen(rect)
        if (!rect.isEmpty) {
            val tapPath = Path().apply { moveTo(rect.exactCenterX(), rect.exactCenterY()) }
            val gesture = GestureDescription.Builder()
                .addStroke(GestureDescription.StrokeDescription(tapPath, 0L, 45L))
                .build()
            return dispatchGesture(gesture, null, null)
        }
        return false
    }

    private fun findNodeMatching(
        root: AccessibilityNodeInfo,
        predicate: (AccessibilityNodeInfo) -> Boolean
    ): AccessibilityNodeInfo? {
        if (predicate(root)) return root
        for (i in 0 until root.childCount) {
            val child = root.getChild(i) ?: continue
            val match = findNodeMatching(child, predicate)
            if (match != null) return match
        }
        return null
    }

    companion object {
        @Volatile
        private var instance: AikoAccessibilityService? = null

        private val _screenSnapshot = MutableStateFlow(ScreenMonitorSnapshot())
        val screenSnapshot: StateFlow<ScreenMonitorSnapshot> = _screenSnapshot.asStateFlow()

        fun isConnected(): Boolean = instance != null && _screenSnapshot.value.serviceConnected

        fun scrollScreen(forward: Boolean): Boolean = instance?.performScroll(forward) ?: false

        fun likeCurrentPost(): Boolean = instance?.performLike() ?: false

        fun commentOrReply(message: String, openKeywords: List<String> = listOf("comment", "reply", "message")): Pair<Boolean, String> {
            val svc = instance ?: return false to "Enable AIKO Accessibility Assistant in Permissions to reply/comment automatically."
            return svc.performCommentOrReply(message, openKeywords)
        }

        fun getScreenSummary(): String? {
            val snap = _screenSnapshot.value
            if (!snap.serviceConnected) return null
            val body = snap.visibleTexts.take(8).joinToString(". ")
            return if (body.isBlank()) {
                "Active app: ${snap.currentAppLabel}."
            } else {
                "Active app: ${snap.currentAppLabel}. On screen: $body"
            }
        }
    }
}
