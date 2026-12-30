package com.exemplo.popupfx

import android.app.Service
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.CheckBox
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.SeekBar
import android.widget.TextView
import kotlin.math.abs

class FloatingPopupService : Service() {

    private lateinit var windowManager: WindowManager
    private var bubbleView: View? = null
    private var panelView: View? = null
    private var fovOverlayView: FovCircleView? = null

    private var activeTab = 0
    private var showFov = false
    private var fovValue = 980.0f
    private var pullIndex = 0
    private var ignoreIndex = 0
    private var aimMode = 0

    private val pullOptions = listOf("Cabeça", "Pescoço", "Peito")
    private val ignoreOptions = listOf(
        "Bots, Caídos, Atrás Paredes",
        "Apenas Caídos",
        "Nenhum"
    )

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
                setColor(0xFF6A1B9A.toInt())
                setStroke(4, 0xFFCE93D8.toInt())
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

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                cornerRadius = 12f
                setColor(0xF2120E18.toInt())
                setStroke(3, 0xFF7B1FA2.toInt())
            }
        }

        // Cabeçalho roxo (arraste aqui + X)
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(0xFF6A1B9A.toInt())
            setPadding(18, 12, 18, 12)
        }

        val title = TextView(this).apply {
            text = "FFH4X UI MOCK v1.0"
            setTextColor(Color.WHITE)
            textSize = 13f
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val closeBtn = TextView(this).apply {
            text = "✕"
            setTextColor(Color.WHITE)
            textSize = 16f
            setPadding(16, 0, 4, 0)
            setOnClickListener { showBubble() }
        }

        header.addView(title)
        header.addView(closeBtn)
        root.addView(header)

        // Corpo: barra lateral esquerda + área de controles
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(10, 10, 10, 10)
        }

        val sidebar = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 0, 10, 0)
        }

        val contentContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                cornerRadius = 8f
                setColor(0xFF1A1424.toInt())
                setStroke(2, 0xFF4A148C.toInt())
            }
            setPadding(14, 12, 14, 12)
        }

        val tabLabels = listOf("◎", "◉", "⚙", "▤")
        val tabButtons = mutableListOf<Button>()

        fun renderTabContent() {
            contentContainer.removeAllViews()
            tabButtons.forEachIndexed { idx, btn ->
                btn.setBackgroundColor(
                    if (idx == activeTab) 0xFF7B1FA2.toInt() else 0xFF2E1A47.toInt()
                )
            }

            when (activeTab) {
                0 -> buildAimMockTab(contentContainer)
                1 -> buildVisualMockTab(contentContainer)
                2 -> buildConfigMockTab(contentContainer)
                else -> buildInfoMockTab(contentContainer)
            }
        }

        tabLabels.forEachIndexed { index, symbol ->
            val btn = Button(this).apply {
                text = symbol
                textSize = 14f
                setTextColor(Color.WHITE)
                layoutParams = LinearLayout.LayoutParams(92, 92).apply {
                    bottomMargin = 10
                }
                setOnClickListener {
                    activeTab = index
                    renderTabContent()
                }
            }
            tabButtons.add(btn)
            sidebar.addView(btn)
        }

        renderTabContent()

        val scrollContent = HorizontalScrollView(this).apply {
            addView(contentContainer)
        }

        body.addView(sidebar)
        body.addView(scrollContent)
        root.addView(body)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = startX.coerceAtLeast(16)
            y = startY.coerceAtLeast(40)
        }

        attachDragAndClick(header, params, windowParamsTarget = params, viewTarget = root) {}

        panelView = root
        windowManager.addView(panelView, params)
    }

    private fun buildAimMockTab(container: LinearLayout) {
        val grid = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        val row1 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val cbAim = makeCheck("Ativar Aimbot", false)
        val cbFov = makeCheck("Mostrar Fov", showFov) { checked ->
            showFov = checked
            updateFovOverlay()
        }
        row1.addView(cbAim)
        row1.addView(cbFov)

        val row2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val cbLegit = makeCheck("Aimbot Legit", false)
        val cbHead = makeCheck("Only HeadShot", false)
        row2.addView(cbLegit)
        row2.addView(cbHead)

        val fovValueLabel = TextView(this).apply {
            text = String.format("%.1f", fovValue)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setBackgroundColor(0xFF2B2238.toInt())
            setPadding(12, 8, 12, 8)
        }

        val fovSeek = SeekBar(this).apply {
            max = 1000
            progress = fovValue.toInt()
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                    fovValue = progress.toFloat()
                    fovValueLabel.text = String.format("%.1f", fovValue)
                    fovOverlayView?.radiusPx = (progress / 1000f) * 320f + 40f
                    fovOverlayView?.invalidate()
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }

        val pullBtn = Button(this).apply {
            text = "${pullOptions[pullIndex]}   ▾  Puxada"
            setTextColor(Color.WHITE)
            setBackgroundColor(0xFF2B2238.toInt())
            setOnClickListener {
                pullIndex = (pullIndex + 1) % pullOptions.size
                text = "${pullOptions[pullIndex]}   ▾  Puxada"
            }
        }

        val ignoreBtn = Button(this).apply {
            text = "${ignoreOptions[ignoreIndex]}  ▾  Ignorar"
            setTextColor(Color.WHITE)
            setBackgroundColor(0xFF2B2238.toInt())
            setOnClickListener {
                ignoreIndex = (ignoreIndex + 1) % ignoreOptions.size
                text = "${ignoreOptions[ignoreIndex]}  ▾  Ignorar"
            }
        }

        val modeTitle = TextView(this).apply {
            text = "Tipo de Aimbot:"
            setTextColor(0xFFE1BEE7.toInt())
            setPadding(0, 10, 0, 4)
        }

        val radioGroup = RadioGroup(this).apply {
            orientation = RadioGroup.HORIZONTAL
        }
        val rShoot = RadioButton(this).apply {
            text = "Ao Atirar"
            setTextColor(Color.WHITE)
            id = View.generateViewId()
        }
        val rLook = RadioButton(this).apply {
            text = "Ao Olhar"
            setTextColor(Color.WHITE)
            id = View.generateViewId()
        }
        radioGroup.addView(rShoot)
        radioGroup.addView(rLook)
        if (aimMode == 0) rShoot.isChecked = true else rLook.isChecked = true
        radioGroup.setOnCheckedChangeListener { _, checkedId ->
            aimMode = if (checkedId == rShoot.id) 0 else 1
        }

        grid.addView(row1)
        grid.addView(row2)
        grid.addView(fovValueLabel)
        grid.addView(fovSeek)
        grid.addView(pullBtn)
        grid.addView(ignoreBtn)
        grid.addView(modeTitle)
        grid.addView(radioGroup)
        container.addView(grid)
    }

    private fun buildVisualMockTab(container: LinearLayout) {
        container.addView(makeCheck("Anel FOV (Demo)", showFov) {
            showFov = it
            updateFovOverlay()
        })
        container.addView(makeCheck("HUD Neon (Demo)", false))
    }

    private fun buildConfigMockTab(container: LinearLayout) {
        val stopBtn = Button(this).apply {
            text = "Encerrar Serviço"
            setTextColor(Color.WHITE)
            setBackgroundColor(0xFF880E4F.toInt())
            setOnClickListener { stopSelf() }
        }
        container.addView(stopBtn)
    }

    private fun buildInfoMockTab(container: LinearLayout) {
        val info = TextView(this).apply {
            text = "Apenas interface de demonstração (sem leitura de memória ou cheat)."
            setTextColor(0xFFD1C4E9.toInt())
        }
        container.addView(info)
    }

    private fun makeCheck(
        label: String,
        initial: Boolean,
        onToggle: ((Boolean) -> Unit)? = null
    ): CheckBox {
        return CheckBox(this).apply {
            text = label
            isChecked = initial
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                rightMargin = 16
                bottomMargin = 6
            }
            setOnCheckedChangeListener { _, isChecked -> onToggle?.invoke(isChecked) }
        }
    }

    private fun updateFovOverlay() {
        if (showFov) {
            if (fovOverlayView == null) {
                val view = FovCircleView(this).apply {
                    radiusPx = (fovValue / 1000f) * 320f + 40f
                }
                val params = WindowManager.LayoutParams(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.MATCH_PARENT,
                    overlayType,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                    PixelFormat.TRANSLUCENT
                )
                fovOverlayView = view
                windowManager.addView(fovOverlayView, params)
            }
        } else {
            fovOverlayView?.let { windowManager.removeView(it) }
            fovOverlayView = null
        }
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
        fovOverlayView?.let { windowManager.removeView(it) }
        fovOverlayView = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private class FovCircleView(context: android.content.Context) : View(context) {
        var radiusPx: Float = 180f
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = 0x99CE93D8.toInt()
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            canvas.drawCircle(width / 2f, height / 2f, radiusPx, paint)
        }
    }
}
