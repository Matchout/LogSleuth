package io.github.shiaho777.logsleuth.app.mcp

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import androidx.compose.ui.graphics.toArgb
import io.github.shiaho777.logsleuth.app.ui.theme.sleuthColors
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.TextView
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.shiaho777.logsleuth.app.MainActivity
import io.github.shiaho777.logsleuth.app.R
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

@Singleton
internal class McpOverlayPreference @Inject constructor(@ApplicationContext context: Context) {
    private val prefs = context.getSharedPreferences("mcp_ui", Context.MODE_PRIVATE)
    private val requested = MutableStateFlow(prefs.getBoolean("overlay", false))
    val enabled = requested.asStateFlow()
    private val attached = MutableStateFlow(false)
    val visible = attached.asStateFlow()

    fun enable(value: Boolean) {
        prefs.edit().putBoolean("overlay", value).apply()
        requested.value = value
    }

    fun shown(value: Boolean) { attached.value = value }
}

/** Owned by McpService on the main thread. Never starts a recorder or polls the server. */
internal class McpOverlay(private val service: McpService, private val preference: McpOverlayPreference) {
    private var pill: TextView? = null
    private var manager: WindowManager? = null

    private var mode = "system"
    private var dynamic = false

    fun setTheme(theme: String, dynamicColor: Boolean) {
        mode = theme
        dynamic = dynamicColor
        refreshColors()
    }

    fun refreshColors() {
        val view = pill ?: return
        val dark = when (mode) {
            "dark" -> true
            "light" -> false
            else -> service.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
        }
        val palette = sleuthColors(view.context, dark, dynamic)
        view.setTextColor(palette.onPrimary.toArgb())
        (view.background as GradientDrawable).setColor(palette.primary.copy(alpha = 210f / 255f).toArgb())
    }

    fun hide() {
        pill?.let { view -> runCatching { manager?.removeViewImmediate(view) } }
        pill = null
        manager = null
        preference.shown(false)
    }

    fun show() {
        if (pill != null) return
        try {
            if (!Settings.canDrawOverlays(service)) return
            val type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            val context = if (Build.VERSION.SDK_INT >= 30) {
                val display = service.getSystemService(android.hardware.display.DisplayManager::class.java)
                    .getDisplay(android.view.Display.DEFAULT_DISPLAY) ?: return
                service.createDisplayContext(display).createWindowContext(type, null)
            } else service
            val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
                type, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT,
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = 0
                y = context.resources.displayMetrics.heightPixels / 3
            }
            val density = context.resources.displayMetrics.density
            val view = TextView(context).apply {
                setText(R.string.mcp_pill)
                textSize = 13f
                gravity = Gravity.CENTER
                minHeight = (36 * density).roundToInt()
                minWidth = (66 * density).roundToInt()
                background = GradientDrawable().apply {
                    cornerRadius = 24 * density
                }
                contentDescription = service.getString(R.string.mcp_open)
                setOnClickListener {
                    service.startActivity(Intent(service, MainActivity::class.java)
                        .setAction(MainActivity.OPEN_MCP)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP))
                }
            }
            drag(view, wm, params)
            wm.addView(view, params)
            pill = view
            manager = wm
            refreshColors()
            preference.shown(true)
        } catch (_: RuntimeException) {
            // OEM policy may still reject an overlay after permission was granted.
            hide()
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun drag(view: TextView, wm: WindowManager, params: WindowManager.LayoutParams) {
        var startX = 0f
        var startY = 0f
        var left = 0
        var top = 0
        var dragging = false
        val slop = ViewConfiguration.get(view.context).scaledTouchSlop
        view.setOnTouchListener { v, e ->
            val dx = e.rawX - startX
            val dy = e.rawY - startY
            val metrics = v.resources.displayMetrics
            val right = (metrics.widthPixels - v.width).coerceAtLeast(0)
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    startX = e.rawX
                    startY = e.rawY
                    left = params.x
                    top = params.y
                    dragging = false
                }
                MotionEvent.ACTION_MOVE -> {
                    dragging = dragging || abs(dx) > slop || abs(dy) > slop
                    if (dragging) {
                        params.x = (left + dx.roundToInt()).coerceIn(0, right)
                        params.y = (top + dy.roundToInt()).coerceIn(0, (metrics.heightPixels - v.height).coerceAtLeast(0))
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (dragging) params.x = if (params.x > right / 2) right else 0
                    else if (e.actionMasked == MotionEvent.ACTION_UP) v.performClick()
                }
            }
            if (dragging) runCatching { wm.updateViewLayout(v, params) }.onFailure { hide() }
            true
        }
    }
}
