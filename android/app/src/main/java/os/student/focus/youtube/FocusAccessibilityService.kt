package os.student.focus.youtube

import android.accessibilityservice.AccessibilityService
import android.graphics.PixelFormat
import android.graphics.Rect
import android.view.Gravity
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import kotlinx.coroutines.launch
import os.student.focus.FocusApp
import os.student.focus.RestrictionActivity
import os.student.focus.core.ContentKind
import os.student.focus.core.FilterAction
import os.student.focus.core.RulesCodec
import os.student.focus.core.YoutubeFilter
import os.student.focus.data.ShieldConfig
import os.student.focus.service.LocalLog

class FocusAccessibilityService : AccessibilityService() {
    private var overlay: ShieldView? = null
    private var lastScan = 0L
    private var lastBlockPkg = ""
    private var lastBlockAt = 0L
    @Volatile private var shield = ShieldConfig()
    @Volatile private var alwaysFilter = false

    override fun onServiceConnected() {
        super.onServiceConnected()
        val app = application as? FocusApp ?: return
        app.graph.scope.launch {
            app.graph.settings.shield.collect { shield = it }
        }
        app.graph.scope.launch {
            app.graph.settings.filterYoutubeAlways.collect { alwaysFilter = it }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString() ?: return
        val app = application as? FocusApp ?: return
        if (pkg == packageName) {
            hideCover()
            return
        }
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val category = app.graph.launcher.apps.value.firstOrNull { it.packageName == pkg }?.category
            val decision = runCatching { app.graph.blocks.evaluate(pkg, category) }.getOrNull()
            if (decision?.block == true) {
                val now = android.os.SystemClock.elapsedRealtime()
                if (pkg != lastBlockPkg || now - lastBlockAt > 1200) {
                    lastBlockPkg = pkg
                    lastBlockAt = now
                    app.graph.scope.launch { runCatching { app.graph.blocks.record(pkg, decision.reason) } }
                    val intent = android.content.Intent(this, RestrictionActivity::class.java).apply {
                        addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP)
                        putExtra(RestrictionActivity.EXTRA_PKG, pkg)
                        putExtra(RestrictionActivity.EXTRA_REASON, decision.reason)
                    }
                    runCatching { startActivity(intent) }.onFailure { LocalLog.e(this, "block", "restriction failed", it) }
                }
                hideCover()
                return
            }
        }
        val youtube = pkg == "com.google.android.youtube" || pkg.startsWith("com.google.android.apps.youtube")
        val focusOn = app.graph.sessions.status.value.active
        if (!youtube || (!focusOn && !alwaysFilter)) {
            if (!youtube) hideCover()
            return
        }
        val now = android.os.SystemClock.elapsedRealtime()
        if (now - lastScan < 400) return
        lastScan = now
        runCatching { scanYoutube(app) }.onFailure { LocalLog.e(this, "yt", "scan failed", it) }
    }

    private fun scanYoutube(app: FocusApp) {
        val root = rootInActiveWindow ?: return
        val chunks = ArrayList<String>(80)
        var player: Rect? = null
        var count = 0
        fun walk(node: AccessibilityNodeInfo?) {
            if (node == null || count > 240) return
            count++
            node.text?.toString()?.takeIf { it.isNotBlank() }?.let { chunks += it }
            node.contentDescription?.toString()?.takeIf { it.isNotBlank() }?.let { chunks += it }
            node.viewIdResourceName?.takeIf { it.isNotBlank() }?.let { chunks += it }
            val rect = Rect()
            node.getBoundsInScreen(rect)
            val area = rect.width() * rect.height()
            val current = player
            if (rect.width() > 200 && rect.height() > 180 && (current == null || area > current.width() * current.height())) {
                player = rect
            }
            for (i in 0 until node.childCount) {
                val child = node.getChild(i)
                walk(child)
                child?.recycle()
            }
        }
        val screen = Rect()
        root.getBoundsInScreen(screen)
        walk(root)
        root.recycle()
        val observed = YoutubeFilter.parseSignals(chunks)
        val rules = app.graph.blocks.rules.value
        val domain = RulesCodec.domainHit(chunks.joinToString("\n"), rules.blockedDomains)
        val action = when {
            domain != null -> FilterAction.COVER
            observed.kind == ContentKind.NAVIGATION && observed.videoId == null && !observed.isShort -> FilterAction.ALLOW
            else -> YoutubeFilter.evaluate(observed, RulesCodec.whitelist(rules))
        }
        if (action == FilterAction.ALLOW) {
            hideCover()
            return
        }
        if (player == null) LocalLog.e(this, "yt", "unsupported layout; center cover", null)
        showCover(screen, player, shield, observed.kind.name)
    }

    private fun showCover(screen: Rect, player: Rect?, config: ShieldConfig, kind: String) {
        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val view = overlay ?: ShieldView(this).also { overlay = it }
        view.config = config
        view.detail = kind.lowercase().replace('_', ' ')
        val base = if (config.coverage == "FULL" || player == null) {
            Rect(
                screen.left + (screen.width() * 0.05f).toInt(),
                screen.top + (screen.height() * 0.1f).toInt(),
                screen.right - (screen.width() * 0.05f).toInt(),
                screen.bottom - (screen.height() * 0.16f).toInt(),
            )
        } else Rect(player)
        val cx = (base.left + base.right) / 2
        val cy = (base.top + base.bottom) / 2
        val halfW = ((base.width() * config.scale) / 2f).toInt().coerceAtLeast(90)
        val halfH = ((base.height() * config.scale) / 2f).toInt().coerceAtLeast(90)
        val width = (halfW * 2).coerceAtMost(screen.width().coerceAtLeast(1))
        val height = (halfH * 2).coerceAtMost(screen.height().coerceAtLeast(1))
        val params = WindowManager.LayoutParams(
            width,
            height,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.OPAQUE,
        )
        params.gravity = Gravity.TOP or Gravity.START
        params.x = (cx - width / 2 + config.offsetX).coerceAtLeast(0)
        params.y = (cy - height / 2 + config.offsetY).coerceAtLeast(0)
        params.alpha = if (config.opacity >= 0.99f) 1f else config.opacity.coerceIn(0.4f, 1f)
        runCatching {
            if (view.parent == null) wm.addView(view, params) else wm.updateViewLayout(view, params)
            view.invalidate()
        }.onFailure { LocalLog.e(this, "yt", "overlay failed", it) }
    }

    private fun hideCover() {
        val view = overlay ?: return
        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        runCatching { if (view.parent != null) wm.removeView(view) }
        overlay = null
    }

    override fun onInterrupt() = hideCover()

    override fun onDestroy() {
        hideCover()
        super.onDestroy()
    }
}
