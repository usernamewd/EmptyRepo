package com.doom.android

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot

/**
 * TouchControlsView
 *
 * Transparent overlay drawn on top of the DOOM surface.
 * Layout (landscape):
 *
 *   ┌──────────────────────────────────────────────────────────┐
 *   │  [MAP]              [MENU]               [WPON] [WPREV]  │
 *   │                                                          │
 *   │  D-PAD (left)                 LOOK ZONE (right-centre)  │
 *   │                                                          │
 *   │              [RUN]  [STRAFE]    [USE]  [FIRE]           │
 *   └──────────────────────────────────────────────────────────┘
 *
 * D-Pad: virtual joystick — any angle maps to the 8 directions.
 * Look Zone: drag anywhere in the right half to turn/look.
 * Action buttons: Fire, Use, Run, Strafe, next/prev weapon, menu, map.
 */
class TouchControlsView @JvmOverloads constructor(
    ctx: Context,
    attrs: AttributeSet? = null
) : View(ctx, attrs) {

    // ------------------------------------------------------------------
    // Paint styles
    // ------------------------------------------------------------------
    private val paintBtn = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(160, 80, 80, 80)
        style = Paint.Style.FILL
    }
    private val paintBtnPressed = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(210, 200, 60, 60)
        style = Paint.Style.FILL
    }
    private val paintStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(180, 255, 255, 255)
        style = Paint.Style.STROKE
        strokeWidth = 3f
    }
    private val paintText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
    }
    private val paintDpadRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(100, 255, 255, 255)
        style = Paint.Style.STROKE
        strokeWidth = 4f
    }
    private val paintDpadFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(60, 200, 200, 200)
        style = Paint.Style.FILL
    }
    private val paintLookZone = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(30, 200, 200, 255)
        style = Paint.Style.FILL
    }

    // ------------------------------------------------------------------
    // Button data
    // ------------------------------------------------------------------
    private data class Button(
        val id: Int,
        val label: String,
        val rect: RectF,
        var pressed: Boolean = false,
        var pointerId: Int = -1
    )

    private val buttons = mutableListOf<Button>()

    // D-Pad state
    private var dpadCenterX = 0f
    private var dpadCenterY = 0f
    private var dpadRadius  = 0f
    private var dpadPointerId = -1
    private var dpadThumbX = 0f
    private var dpadThumbY = 0f
    private var dpadActive = false

    // Which DOOM directions are currently held
    private var dpadForward   = false
    private var dpadBackward  = false
    private var dpadTurnLeft  = false
    private var dpadTurnRight = false

    // Look zone (right half)
    private var lookZoneLeft = 0f
    private var lookPointerId = -1
    private var lookLastX = 0f
    private var lookLastY = 0f

    // ------------------------------------------------------------------
    // Layout
    // ------------------------------------------------------------------

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        setupLayout(w.toFloat(), h.toFloat())
    }

    private fun setupLayout(w: Float, h: Float) {
        buttons.clear()

        val btnSz  = h * 0.18f   // button size
        val pad    = h * 0.04f   // padding
        val textSz = btnSz * 0.30f

        paintText.textSize = textSz

        // --- D-Pad (left side) ---
        val dpadX = w * 0.12f
        val dpadY = h * 0.60f
        dpadCenterX = dpadX
        dpadCenterY = dpadY
        dpadRadius  = btnSz * 1.35f
        dpadThumbX  = dpadX
        dpadThumbY  = dpadY

        // Look zone starts where D-pad area ends
        lookZoneLeft = dpadX + dpadRadius + pad

        // --- Action buttons (right side cluster) ---
        val rightX = w - pad - btnSz
        val midY   = h * 0.62f

        // Fire (bottom-right)
        buttons += Button(DoomEngine.ButtonId.FIRE, "FIRE",
            RectF(rightX - btnSz * 0.4f, midY, rightX + btnSz * 0.4f, midY + btnSz * 0.8f))

        // Use (above fire, slightly left)
        buttons += Button(DoomEngine.ButtonId.USE, "USE",
            RectF(rightX - btnSz * 1.2f, midY - btnSz * 0.5f,
                  rightX - btnSz * 0.2f, midY + btnSz * 0.3f))

        // Run
        val runBtnY = h * 0.85f
        buttons += Button(DoomEngine.ButtonId.RUN, "RUN",
            RectF(rightX - btnSz * 1.8f, runBtnY, rightX - btnSz * 0.8f, runBtnY + btnSz * 0.7f))

        // Strafe mode
        buttons += Button(DoomEngine.ButtonId.STRAFE_MODE, "STR",
            RectF(rightX - btnSz * 0.6f, runBtnY, rightX + btnSz * 0.4f, runBtnY + btnSz * 0.7f))

        // Top-left small buttons
        val topY    = pad
        val smallSz = btnSz * 0.55f
        val smallW  = smallSz * 1.4f

        buttons += Button(DoomEngine.ButtonId.AUTOMAP, "MAP",
            RectF(pad, topY, pad + smallW, topY + smallSz))

        // Top-right small buttons
        val trX = w - pad
        buttons += Button(DoomEngine.ButtonId.MENU, "MENU",
            RectF(trX - smallW * 2.4f, topY, trX - smallW * 0.9f, topY + smallSz))

        buttons += Button(DoomEngine.ButtonId.WEAPON_NEXT, "W+",
            RectF(trX - smallW * 0.8f, topY, trX, topY + smallSz))

        val wpPrevY = topY + smallSz + pad * 0.5f
        buttons += Button(DoomEngine.ButtonId.WEAPON_PREV, "W-",
            RectF(trX - smallW * 0.8f, wpPrevY, trX, wpPrevY + smallSz))
    }

    // ------------------------------------------------------------------
    // Draw
    // ------------------------------------------------------------------

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        // Look zone background
        canvas.drawRect(lookZoneLeft, 0f, width.toFloat(), height.toFloat(), paintLookZone)

        // D-Pad ring
        canvas.drawCircle(dpadCenterX, dpadCenterY, dpadRadius, paintDpadFill)
        canvas.drawCircle(dpadCenterX, dpadCenterY, dpadRadius, paintDpadRing)

        // D-Pad arrow labels
        val arrow = dpadRadius * 0.55f
        val txtSz = dpadRadius * 0.35f
        paintText.textSize = txtSz
        paintText.color = Color.WHITE
        canvas.drawText("▲", dpadCenterX, dpadCenterY - arrow, paintText)
        canvas.drawText("▼", dpadCenterX, dpadCenterY + arrow + txtSz * 0.3f, paintText)
        canvas.drawText("◀", dpadCenterX - arrow, dpadCenterY + txtSz * 0.3f, paintText)
        canvas.drawText("▶", dpadCenterX + arrow, dpadCenterY + txtSz * 0.3f, paintText)

        // D-Pad thumb knob
        if (dpadActive) {
            canvas.drawCircle(dpadThumbX, dpadThumbY, dpadRadius * 0.28f, paintBtnPressed)
        } else {
            canvas.drawCircle(dpadCenterX, dpadCenterY, dpadRadius * 0.25f, paintBtn)
        }
        canvas.drawCircle(
            if (dpadActive) dpadThumbX else dpadCenterX,
            if (dpadActive) dpadThumbY else dpadCenterY,
            dpadRadius * 0.26f, paintStroke
        )

        // Action buttons
        val savedTextSz = buttons.firstOrNull()?.let {
            paintText.textSize.also { _ ->
                paintText.textSize = it.rect.height() * 0.38f
            }
        }
        for (btn in buttons) {
            paintText.textSize = btn.rect.height() * 0.40f
            val fill = if (btn.pressed) paintBtnPressed else paintBtn
            canvas.drawRoundRect(btn.rect, 14f, 14f, fill)
            canvas.drawRoundRect(btn.rect, 14f, 14f, paintStroke)
            paintText.color = Color.WHITE
            canvas.drawText(
                btn.label,
                btn.rect.centerX(),
                btn.rect.centerY() + paintText.textSize * 0.35f,
                paintText
            )
        }
    }

    // ------------------------------------------------------------------
    // Touch handling
    // ------------------------------------------------------------------

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val actionMask   = event.actionMasked
        val actionIndex  = event.actionIndex
        val pointerId    = event.getPointerId(actionIndex)
        val x            = event.getX(actionIndex)
        val y            = event.getY(actionIndex)

        when (actionMask) {
            MotionEvent.ACTION_DOWN,
            MotionEvent.ACTION_POINTER_DOWN -> {
                handleDown(pointerId, x, y)
            }
            MotionEvent.ACTION_MOVE -> {
                // Move delivers all active pointers
                for (i in 0 until event.pointerCount) {
                    handleMove(event.getPointerId(i), event.getX(i), event.getY(i))
                }
            }
            MotionEvent.ACTION_UP,
            MotionEvent.ACTION_POINTER_UP,
            MotionEvent.ACTION_CANCEL -> {
                handleUp(pointerId, x, y)
            }
        }

        invalidate()
        return true
    }

    private fun handleDown(pid: Int, x: Float, y: Float) {
        // Check D-pad
        val dx = x - dpadCenterX
        val dy = y - dpadCenterY
        if (hypot(dx, dy) <= dpadRadius * 1.3f && dpadPointerId == -1) {
            dpadPointerId = pid
            dpadActive = true
            moveDpad(x, y)
            return
        }

        // Check look zone
        if (x > lookZoneLeft) {
            val hitButton = buttonAt(x, y)
            if (hitButton == null && lookPointerId == -1) {
                lookPointerId = pid
                lookLastX = x
                lookLastY = y
                return
            }
        }

        // Check buttons
        buttonAt(x, y)?.let {
            if (it.pointerId == -1) {
                it.pressed   = true
                it.pointerId = pid
                DoomEngine.nativeKeyEvent(it.id, true)
            }
        }
    }

    private fun handleMove(pid: Int, x: Float, y: Float) {
        // D-pad move
        if (pid == dpadPointerId) {
            moveDpad(x, y)
            return
        }

        // Look zone drag
        if (pid == lookPointerId) {
            val ddx = x - lookLastX
            val ddy = y - lookLastY
            if (abs(ddx) > 1f || abs(ddy) > 1f) {
                DoomEngine.nativeSetLookDelta(ddx, ddy)
                lookLastX = x
                lookLastY = y
            }
        }
    }

    private fun handleUp(pid: Int, x: Float, y: Float) {
        if (pid == dpadPointerId) {
            dpadPointerId = -1
            dpadActive    = false
            dpadThumbX    = dpadCenterX
            dpadThumbY    = dpadCenterY
            releaseDpadKeys()
            return
        }

        if (pid == lookPointerId) {
            lookPointerId = -1
            return
        }

        buttons.find { it.pointerId == pid }?.let {
            it.pressed   = false
            it.pointerId = -1
            DoomEngine.nativeKeyEvent(it.id, false)
        }
    }

    // ------------------------------------------------------------------
    // D-Pad logic
    // ------------------------------------------------------------------

    private fun moveDpad(x: Float, y: Float) {
        val dx = x - dpadCenterX
        val dy = y - dpadCenterY
        val dist = hypot(dx, dy)
        val clampedDist = dist.coerceAtMost(dpadRadius)
        val angle = atan2(dy, dx)  // radians, 0 = right

        // Thumb position (clamped to ring)
        dpadThumbX = dpadCenterX + Math.cos(angle.toDouble()).toFloat() * clampedDist
        dpadThumbY = dpadCenterY + Math.sin(angle.toDouble()).toFloat() * clampedDist

        if (dist < dpadRadius * 0.15f) {
            // Dead zone — release all
            releaseDpadKeys()
            return
        }

        // Map angle to directions (8-way)
        // DOOM: up = forward, down = backward, left = turn-left, right = turn-right
        val deg = Math.toDegrees(angle.toDouble()).toFloat()
        // Normalise to 0-360
        val a = ((deg + 360f) % 360f)

        val wantForward   = a in 247.5f..292.5f  // up (270°)
        val wantBackward  = a <= 67.5f || a >= 292.5f  // down (0° / 360°) — wait, recalc:
        // atan2: right=0, down=90, left=180, up=-90(=270)
        // So: forward (up)   = 225..315
        //     backward (down) = 45..135
        //     turn-right      = 315..360 or 0..45
        //     turn-left       = 135..225
        val fwd  = a in 225f..315f
        val bak  = a in 45f..135f
        val rgt  = a < 45f || a > 315f
        val lft  = a in 135f..225f

        updateDpadKey(fwd,  dpadForward,   DoomEngine.ButtonId.FORWARD)
        updateDpadKey(bak,  dpadBackward,  DoomEngine.ButtonId.BACKWARD)
        updateDpadKey(rgt,  dpadTurnRight, DoomEngine.ButtonId.TURN_RIGHT)
        updateDpadKey(lft,  dpadTurnLeft,  DoomEngine.ButtonId.TURN_LEFT)

        dpadForward   = fwd
        dpadBackward  = bak
        dpadTurnRight = rgt
        dpadTurnLeft  = lft
    }

    private fun updateDpadKey(nowWant: Boolean, wasDown: Boolean, id: Int) {
        if (nowWant && !wasDown) DoomEngine.nativeKeyEvent(id, true)
        if (!nowWant && wasDown) DoomEngine.nativeKeyEvent(id, false)
    }

    private fun releaseDpadKeys() {
        if (dpadForward)   DoomEngine.nativeKeyEvent(DoomEngine.ButtonId.FORWARD,    false)
        if (dpadBackward)  DoomEngine.nativeKeyEvent(DoomEngine.ButtonId.BACKWARD,   false)
        if (dpadTurnLeft)  DoomEngine.nativeKeyEvent(DoomEngine.ButtonId.TURN_LEFT,  false)
        if (dpadTurnRight) DoomEngine.nativeKeyEvent(DoomEngine.ButtonId.TURN_RIGHT, false)
        dpadForward   = false
        dpadBackward  = false
        dpadTurnLeft  = false
        dpadTurnRight = false
    }

    private fun buttonAt(x: Float, y: Float): Button? =
        buttons.find { it.rect.contains(x, y) }
}
