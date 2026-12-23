package com.aftabkhan.akcompanion.core.system

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.aftabkhan.akcompanion.MainActivity
import com.aftabkhan.akcompanion.R
import com.aftabkhan.akcompanion.core.model.VoiceState
import com.aftabkhan.akcompanion.core.tasks.TaskExecutor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sin

/**
 * Flagship 60dp Floating Chrono-Core Orb overlay:
 * - Rotating segmented tungsten-gold (#E2B46E) gyro arcs + counter-rotating ice-cyan (#63D2FF) telemetry ring
 * - Centered exact transparent brushed-titanium AR logo with breathing specular glow
 * - Live reactive states (IDLE/WAKE READY, LISTENING, THINKING, SPEAKING)
 * - Smooth drag + magnetic edge snap + 30% idle translucency after 5s
 * - Single tap: voice listen | Double tap: open RUAK | Long press: Quick Action Pill (Mic|Torch|Lock|Open|Hide)
 */
class RuakOverlayService : Service() {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var windowManager: WindowManager? = null
    private var orbView: RuakFloatingOrbView? = null
    private var orbParams: WindowManager.LayoutParams? = null
    private var pillView: View? = null
    private var pillExpanded = false
    private var snappedRight = true
    private var lastTapMs = 0L
    private var pendingSingleTap: Runnable? = null
    private var pendingLongPress: Runnable? = null
    private var dimRunnable: Runnable? = null
    private lateinit var taskExecutor: TaskExecutor

    @SuppressLint("ClickableViewAccessibility")
    override fun onCreate() {
        super.onCreate()
        val canDraw = runCatching { Settings.canDrawOverlays(this) }.getOrDefault(false)
        if (!canDraw) {
            stopSelf()
            return
        }
        val wm = runCatching { getSystemService(Context.WINDOW_SERVICE) as? WindowManager }.getOrNull()
        if (wm == null) {
            stopSelf()
            return
        }
        windowManager = wm
        taskExecutor = TaskExecutor(applicationContext)

        val d = resources.displayMetrics.density
        val sizePx = (74f * d).toInt() // 60dp core + halo breathing margin
        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            sizePx,
            sizePx,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (resources.displayMetrics.widthPixels - sizePx - (10f * d).toInt()).coerceAtLeast(0)
            y = (180f * d).toInt()
        }
        orbParams = params

        val view = RuakFloatingOrbView(this)
        var startX = 0
        var startY = 0
        var touchX = 0f
        var touchY = 0f
        var moved = false
        var longPressed = false

        view.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    wakeOrbBrightness(view)
                    startX = params.x
                    startY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    moved = false
                    longPressed = false
                    pendingLongPress?.let { mainHandler.removeCallbacks(it) }
                    pendingLongPress = Runnable {
                        if (!moved) {
                            longPressed = true
                            toggleQuickPill()
                        }
                    }.also { mainHandler.postDelayed(it, 520L) }
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - touchX).toInt()
                    val dy = (event.rawY - touchY).toInt()
                    if (abs(dx) > 10 || abs(dy) > 10) {
                        moved = true
                        pendingLongPress?.let { mainHandler.removeCallbacks(it) }
                        if (pillExpanded) hideQuickPill()
                    }
                    val maxX = (resources.displayMetrics.widthPixels - params.width).coerceAtLeast(0)
                    val maxY = (resources.displayMetrics.heightPixels - params.height - (24f * d).toInt()).coerceAtLeast(0)
                    params.x = (startX + dx).coerceIn(0, maxX)
                    params.y = (startY + dy).coerceIn((28f * d).toInt(), maxY)
                    safeUpdateView(view, params)
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    pendingLongPress?.let { mainHandler.removeCallbacks(it) }
                    if (moved) {
                        snapOrbToEdge(view, params)
                    } else if (!longPressed && event.action == MotionEvent.ACTION_UP) {
                        if (pillExpanded) {
                            hideQuickPill()
                        } else {
                            handleOrbTap()
                        }
                    }
                    scheduleIdleDim(view)
                    true
                }
                else -> false
            }
        }

        try {
            wm.addView(view, params)
            orbView = view
            scheduleIdleDim(view)
        } catch (_: Exception) {
            stopSelf()
            return
        }

        serviceScope.launch {
            RuakRuntimeBus.orbVisualState.collect { st ->
                orbView?.setVoiceState(st)
                if (st != VoiceState.IDLE && st != VoiceState.CALM) {
                    orbView?.let { wakeOrbBrightness(it) }
                } else {
                    orbView?.let { scheduleIdleDim(it) }
                }
            }
        }
        serviceScope.launch {
            RuakRuntimeBus.orbAudioLevel.collect { lvl ->
                orbView?.setAudioLevel(lvl)
            }
        }
    }

    private fun handleOrbTap() {
        val now = System.currentTimeMillis()
        if (now - lastTapMs < 270L) {
            pendingSingleTap?.let { mainHandler.removeCallbacks(it) }
            lastTapMs = 0L
            openRuakHome()
        } else {
            lastTapMs = now
            pendingSingleTap = Runnable {
                RuakRuntimeBus.emitOverlayAction(OverlayAction.MIC)
                if (!RuakRuntimeBus.appInForeground.value) {
                    val launch = Intent(this, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                        putExtra(RuakForegroundService.EXTRA_WAKE_TRIGGERED, true)
                    }
                    runCatching { startActivity(launch) }
                }
            }.also { mainHandler.postDelayed(it, 260L) }
        }
    }

    private fun snapOrbToEdge(view: View, params: WindowManager.LayoutParams) {
        val d = resources.displayMetrics.density
        val screenW = resources.displayMetrics.widthPixels
        val margin = (8f * d).toInt()
        val isRight = (params.x + params.width / 2) >= screenW / 2
        snappedRight = isRight
        val targetX = if (isRight) (screenW - params.width - margin).coerceAtLeast(0) else margin
        ValueAnimator.ofInt(params.x, targetX).apply {
            duration = 220L
            interpolator = DecelerateInterpolator()
            addUpdateListener { anim ->
                params.x = anim.animatedValue as Int
                safeUpdateView(view, params)
            }
            start()
        }
    }

    private fun wakeOrbBrightness(view: View) {
        dimRunnable?.let { mainHandler.removeCallbacks(it) }
        view.animate().alpha(1f).setDuration(150L).start()
    }

    private fun scheduleIdleDim(view: View) {
        dimRunnable?.let { mainHandler.removeCallbacks(it) }
        dimRunnable = Runnable {
            if (!pillExpanded && RuakRuntimeBus.orbVisualState.value == VoiceState.IDLE) {
                view.animate().alpha(0.32f).setDuration(380L).start()
            }
        }.also { mainHandler.postDelayed(it, 5000L) }
    }

    private fun toggleQuickPill() {
        if (pillExpanded) hideQuickPill() else showQuickPill()
    }

    private fun showQuickPill() {
        val wm = windowManager ?: return
        val op = orbParams ?: return
        hideQuickPill()

        val d = resources.displayMetrics.density
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding((10 * d).toInt(), (8 * d).toInt(), (10 * d).toInt(), (8 * d).toInt())
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#F00B0F17"))
                setStroke((1 * d).toInt().coerceAtLeast(1), Color.parseColor("#B0E2B46E"))
                cornerRadius = 10f * d
            }
        }

        val actions = listOf(
            "MIC" to {
                hideQuickPill()
                RuakRuntimeBus.emitOverlayAction(OverlayAction.MIC)
                if (!RuakRuntimeBus.appInForeground.value) {
                    val launch = Intent(this, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                        putExtra(RuakForegroundService.EXTRA_WAKE_TRIGGERED, true)
                    }
                    runCatching { startActivity(launch) }
                }
            },
            "TORCH" to {
                val (_, msg) = taskExecutor.setTorch(!taskExecutor.isTorchEnabled())
                Toast.makeText(applicationContext, msg, Toast.LENGTH_SHORT).show()
                RuakRuntimeBus.emitOverlayAction(OverlayAction.TORCH)
                hideQuickPill()
            },
            "LOCK" to {
                val msg = SystemAccessHelper.lockScreenNow(applicationContext)
                Toast.makeText(applicationContext, msg, Toast.LENGTH_SHORT).show()
                RuakRuntimeBus.emitOverlayAction(OverlayAction.LOCK)
                hideQuickPill()
            },
            "OPEN" to {
                hideQuickPill()
                openRuakHome()
            },
            "HIDE" to {
                hideQuickPill()
                RuakRuntimeBus.emitOverlayAction(OverlayAction.HIDE_ORB)
                stopSelf()
            }
        )

        actions.forEachIndexed { idx, (label, onClick) ->
            val btn = TextView(this).apply {
                text = label
                textSize = 10.5f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                setTextColor(
                    when (label) {
                        "MIC" -> Color.parseColor("#E2B46E")
                        "HIDE" -> Color.parseColor("#FF7A7A")
                        else -> Color.parseColor("#F3F7FC")
                    }
                )
                setPadding((8 * d).toInt(), (6 * d).toInt(), (8 * d).toInt(), (6 * d).toInt())
                setOnClickListener { onClick() }
            }
            row.addView(btn)
            if (idx < actions.lastIndex) {
                val div = View(this).apply {
                    setBackgroundColor(Color.parseColor("#2E3B50"))
                    layoutParams = LinearLayout.LayoutParams(1, (16 * d).toInt())
                }
                row.addView(div)
            }
        }

        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val pillParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            val pillEstW = (240 * d).toInt()
            x = if (snappedRight) (op.x - pillEstW - (6 * d).toInt()).coerceAtLeast((8 * d).toInt())
            else (op.x + op.width + (6 * d).toInt()).coerceAtMost((resources.displayMetrics.widthPixels - pillEstW).coerceAtLeast(0))
            y = (op.y + (16 * d).toInt()).coerceAtLeast((36 * d).toInt())
        }

        runCatching {
            wm.addView(row, pillParams)
            pillView = row
            pillExpanded = true
            orbView?.let { wakeOrbBrightness(it) }
        }
    }

    private fun hideQuickPill() {
        pillView?.let { v ->
            runCatching { windowManager?.removeView(v) }
        }
        pillView = null
        pillExpanded = false
    }

    private fun openRuakHome() {
        val launch = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        runCatching { startActivity(launch) }
    }

    private fun safeUpdateView(view: View, params: WindowManager.LayoutParams) {
        try {
            windowManager?.updateViewLayout(view, params)
        } catch (_: Exception) {
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        pendingSingleTap?.let { mainHandler.removeCallbacks(it) }
        pendingLongPress?.let { mainHandler.removeCallbacks(it) }
        dimRunnable?.let { mainHandler.removeCallbacks(it) }
        hideQuickPill()
        orbView?.let { v ->
            v.stopAnim()
            runCatching { windowManager?.removeView(v) }
        }
        orbView = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    /**
     * Sculpted 60dp Floating Chrono-Core Orb Canvas view with dual rotating titanium/gold & ice-cyan rings,
     * exact transparent AR logo centerpiece, and reactive pulse states.
     */
    private class RuakFloatingOrbView(context: Context) : View(context) {
        private val density = context.resources.displayMetrics.density
        private var voiceState: VoiceState = VoiceState.IDLE
        private var audioLevel = 0f
        private var phase = 0f
        private var active = true

        private val arLogo: Bitmap? = runCatching {
            val raw = BitmapFactory.decodeResource(resources, R.drawable.ruak_ar_logo)
            val target = (28f * density).toInt().coerceAtLeast(24)
            Bitmap.createScaledBitmap(raw, target, target, true)
        }.getOrNull()

        private val corePaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val goldArcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.4f * density
            strokeCap = Paint.Cap.BUTT
        }
        private val cyanArcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.6f * density
            strokeCap = Paint.Cap.ROUND
        }
        private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#662E3B50")
            style = Paint.Style.STROKE
            strokeWidth = 1.1f * density
        }
        private val ovalOuter = RectF()
        private val ovalInner = RectF()
        private val frameRunnable = object : Runnable {
            override fun run() {
                if (!active) return
                val speed = when (voiceState) {
                    VoiceState.LISTENING -> 0.085f
                    VoiceState.THINKING -> 0.14f
                    VoiceState.SPEAKING -> 0.065f
                    else -> 0.022f
                }
                phase += speed
                invalidate()
                // Throttle gently in idle to keep CPU near zero
                val fpsDelay = if (voiceState == VoiceState.IDLE || voiceState == VoiceState.CALM) 33L else 16L
                postDelayed(this, fpsDelay)
            }
        }

        init {
            post(frameRunnable)
        }

        fun setVoiceState(state: VoiceState) {
            voiceState = state
            invalidate()
        }

        fun setAudioLevel(lvl: Float) {
            audioLevel = lvl
        }

        fun stopAnim() {
            active = false
            removeCallbacks(frameRunnable)
        }

        override fun onDraw(canvas: Canvas) {
            val cx = width / 2f
            val cy = height / 2f
            val coreR = 29f * density
            val breathe = ((sin(phase * 1.6f) + 1f) * 0.5f)
            val pulseBoost = if (voiceState == VoiceState.LISTENING || voiceState == VoiceState.SPEAKING) {
                (audioLevel * 5f + breathe * 3f) * density
            } else {
                breathe * 2f * density
            }

            // Ambient reactive outer halo
            val haloColor = when (voiceState) {
                VoiceState.LISTENING -> Color.argb((120 + (audioLevel * 90)).toInt().coerceIn(0, 220), 99, 210, 255)
                VoiceState.THINKING -> Color.argb(140, 99, 210, 255)
                VoiceState.SPEAKING -> Color.argb((130 + (breathe * 80)).toInt().coerceIn(0, 220), 226, 180, 110)
                else -> Color.argb((52 + (breathe * 38)).toInt(), 226, 180, 110)
            }
            haloPaint.shader = RadialGradient(
                cx, cy, coreR + 8f * density + pulseBoost,
                intArrayOf(haloColor, Color.TRANSPARENT),
                floatArrayOf(0.55f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(cx, cy, coreR + 8f * density + pulseBoost, haloPaint)

            // Obsidian circular core sphere
            corePaint.shader = RadialGradient(
                cx - coreR * 0.2f, cy - coreR * 0.25f, coreR * 1.15f,
                intArrayOf(Color.parseColor("#18202C"), Color.parseColor("#05070A")),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(cx, cy, coreR, corePaint)
            canvas.drawCircle(cx, cy, coreR, rimPaint)

            // Outer rotating segmented tungsten-gold precision gyro arcs
            val outerR = coreR - 2.5f * density
            ovalOuter.set(cx - outerR, cy - outerR, cx + outerR, cy + outerR)
            val deg = (phase * 57.2958f) % 360f
            goldArcPaint.color = if (voiceState == VoiceState.LISTENING) Color.parseColor("#9963D2FF") else Color.parseColor("#FFE2B46E")
            canvas.drawArc(ovalOuter, deg, 74f, false, goldArcPaint)
            canvas.drawArc(ovalOuter, deg + 120f, 68f, false, goldArcPaint)
            canvas.drawArc(ovalOuter, deg + 240f, 80f, false, goldArcPaint)

            // Inner counter-rotating ice-cyan holographic telemetry ring
            val innerR = coreR - 7f * density
            ovalInner.set(cx - innerR, cy - innerR, cx + innerR, cy + innerR)
            cyanArcPaint.color = if (voiceState == VoiceState.SPEAKING) Color.parseColor("#FFE2B46E") else Color.parseColor("#CC63D2FF")
            val revDeg = (-deg * 1.45f) % 360f
            canvas.drawArc(ovalInner, revDeg, 105f, false, cyanArcPaint)
            canvas.drawArc(ovalInner, revDeg + 180f, 95f, false, cyanArcPaint)

            // Exact transparent brushed-titanium AR logo centered inside core
            arLogo?.let { bmp ->
                val bx = cx - bmp.width / 2f
                val by = cy - bmp.height / 2f
                canvas.drawBitmap(bmp, bx, by, null)
            }
        }
    }

    companion object {
        fun start(context: Context): Boolean {
            val canDraw = runCatching { Settings.canDrawOverlays(context) }.getOrDefault(false)
            if (!canDraw) return false
            return try {
                context.applicationContext.startService(Intent(context, RuakOverlayService::class.java))
                true
            } catch (_: Exception) {
                false
            }
        }

        fun stop(context: Context) {
            runCatching {
                context.applicationContext.stopService(Intent(context, RuakOverlayService::class.java))
            }
        }
    }
}
