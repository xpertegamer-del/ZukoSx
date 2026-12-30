package com.exemplo.popupfx

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.abs

class FloatingPopupService : Service() {

    private lateinit var windowManager: WindowManager
    private var bubbleView: View? = null
    private var panelView: View? = null

    private val overlayType =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else
            @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        showBubble()
    }

    private fun showBubble() {
        removePanel()
        if (bubbleView != null) return

        val bubble = TextView(this).apply {
            text = "FX"
            setTextColor(Color.WHITE)
            textSize = 14f
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(0xFF00B4D8.toInt())
                setStroke(4, 0xFF90E0EF.toInt())
            }
        }

        val params = WindowManager.LayoutParams(
            140, 140, overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 40
            y = 300
        }

        attachDragAndClick(bubble, params) {
            showPanel(params.x, params.y)
        }

        bubbleView = bubble
        windowManager.addView(bubbleView, params)
    }

    private fun showPanel(startX: Int, startY: Int) {
        removeBubble()
        if (panelView != null) return

        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 24, 28, 24)
            background = GradientDrawable().apply {
                cornerRadius = 32f
                setColor(0xE6101826.toInt())
                setStroke(3, 0xFF00F5D4.toInt())
            }
        }

        val header = TextView(this).apply {
            text = "Painel FX (arraste aqui)"
            setTextColor(0xFF72EFDD.toInt())
            textSize = 14f
            setPadding(0, 0, 0, 16)
        }

        val btnMinimize = Button(this).apply {
            text = "Fechar p/ Bolha"
            setOnClickListener { showBubble() }
        }

        val btnExit = Button(this).apply {
            text = "Encerrar"
            setOnClickListener { stopSelf() }
        }

        panel.addView(header)
        panel.addView(btnMinimize)
        panel.addView(btnExit)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = startX
            y = startY
        }

        attachDragAndClick(header, params, windowParamsTarget = params, viewTarget = panel) {}

        panelView = panel
        windowManager.addView(panelView, params)
    }

    private fun attachDragAndClick(
        touchTarget: View,
        params: WindowManager.LayoutParams,
        windowParamsTarget: WindowManager.LayoutParams = params,
        viewTarget: View = touchTarget,
        onClick: () -> Unit
    ) {
        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        var moved = false

        touchTarget.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = windowParamsTarget.x
                    initialY = windowParamsTarget.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - initialTouchX).toInt()
                    val dy = (event.rawY - initialTouchY).toInt()
                    if (abs(dx) > 10 || abs(dy) > 10) moved = true
                    windowParamsTarget.x = initialX + dx
                    windowParamsTarget.y = initialY + dy
                    windowManager.updateViewLayout(viewTarget, windowParamsTarget)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) onClick()
                    true
                }
                else -> false
            }
        }
    }

    private fun removeBubble() {
        bubbleView?.let { windowManager.removeView(it) }
        bubbleView = null
    }

    private fun removePanel() {
        panelView?.let { windowManager.removeView(it) }
        panelView = null
    }

    override fun onDestroy() {
        removeBubble()
        removePanel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
