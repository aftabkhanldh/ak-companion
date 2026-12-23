package com.aftabkhan.akcompanion.core.system

import android.annotation.SuppressLint
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import com.aftabkhan.akcompanion.MainActivity
import kotlin.math.abs

/**
 * Draggable Floating Core Orb overlay hardened against BadTokenException / SecurityException on MIUI & Android 9-15.
 */
class RuakOverlayService : Service() {

    private var windowManager: WindowManager? = null
    private var orbView: View? = null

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

        val density = resources.displayMetrics.density
        val sizePx = (58f * density).toInt()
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
            gravity = Gravity.TOP or Gravity.END
            x = (16f * density).toInt()
            y = (180f * density).toInt()
        }

        val view = FloatingOrbView(this)
        var startX = 0
        var startY = 0
        var touchX = 0f
        var touchY = 0f
        var downTime = 0L
        var moved = false

        view.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = params.x
                    startY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    downTime = System.currentTimeMillis()
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (touchX - event.rawX).toInt()
                    val dy = (event.rawY - touchY).toInt()
                    if (abs(dx) > 8 || abs(dy) > 8) moved = true
                    params.x = startX + dx
                    params.y = startY + dy
                    try {
                        wm.updateViewLayout(view, params)
                    } catch (_: IllegalArgumentException) {
                    } catch (_: WindowManager.BadTokenException) {
                    } catch (_: Exception) {
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    val heldMs = System.currentTimeMillis() - downTime
                    if (!moved && heldMs >= 650L) {
                        stopSelf()
                    } else if (!moved) {
                        val launch = Intent(this, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                        }
                        runCatching { startActivity(launch) }
                    }
                    true
                }
                else -> false
            }
        }

        try {
            wm.addView(view, params)
            orbView = view
        } catch (_: WindowManager.BadTokenException) {
            stopSelf()
        } catch (_: SecurityException) {
            stopSelf()
        } catch (_: IllegalStateException) {
            stopSelf()
        } catch (_: Exception) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        orbView?.let { v ->
            try {
                windowManager?.removeView(v)
            } catch (_: IllegalArgumentException) {
            } catch (_: Exception) {
            }
        }
        orbView = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private class FloatingOrbView(context: Context) : View(context) {
        private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E60B0F17")
            style = Paint.Style.FILL
        }
        private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFE2B46E")
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        private val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#9963D2FF")
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        private val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFE2B46E")
            style = Paint.Style.FILL
        }

        override fun onDraw(canvas: Canvas) {
            val cx = width / 2f
            val cy = height / 2f
            val r = minOf(width, height) * 0.44f
            canvas.drawCircle(cx, cy, r, bgPaint)
            canvas.drawCircle(cx, cy, r, rimPaint)
            canvas.drawCircle(cx, cy, r * 0.62f, innerPaint)
            canvas.drawCircle(cx, cy, r * 0.24f, corePaint)
        }
    }

    companion object {
        fun start(context: Context): Boolean {
            val canDraw = runCatching { Settings.canDrawOverlays(context) }.getOrDefault(false)
            if (!canDraw) return false
            return try {
                context.applicationContext.startService(Intent(context, RuakOverlayService::class.java))
                true
            } catch (_: SecurityException) {
                false
            } catch (_: IllegalStateException) {
                false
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
