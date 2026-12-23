package com.chery.eq7.launcher.ui.classic

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import android.graphics.Typeface
import android.graphics.Matrix
import android.view.View
import java.util.Calendar
import java.util.Locale
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Shared Haute-Horlogerie Swiss automotive chronometer renderer.
 * Used both in the left gauge widget (ClassicGaugeView.Kind.CLOCK) and in full-screen OLED Sleep Mode.
 * Hardware-acceleration friendly: uses layered alpha/gradients instead of BlurMaskFilter.
 */
object ClassicLuxuryWatchRenderer {

    private val tmpRect = RectF()
    private val handPath = Path()
    private val shadowPath = Path()
    private val rotMatrix = Matrix()
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }

    private val WEEKDAYS = arrayOf("SUN", "MON", "TUE", "WED", "THU", "FRI", "SAT")

    private fun mixColor(a: Int, b: Int, t: Float): Int {
        val k = t.coerceIn(0f, 1f)
        val aa = Color.alpha(a) + ((Color.alpha(b) - Color.alpha(a)) * k).toInt()
        val rr = Color.red(a) + ((Color.red(b) - Color.red(a)) * k).toInt()
        val gg = Color.green(a) + ((Color.green(b) - Color.green(a)) * k).toInt()
        val bb = Color.blue(a) + ((Color.blue(b) - Color.blue(a)) * k).toInt()
        return Color.argb(aa, rr, gg, bb)
    }

    private fun withAlpha(color: Int, alpha: Int): Int {
        return Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))
    }

    fun draw(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        palette: ClassicPalette,
        theme: ClassicAppTheme,
        timeMs: Long,
        batteryPercent: Float? = null,
        isCharging: Boolean = false,
        showDateWindow: Boolean = true,
        showBrand: Boolean = true,
        showTrail: Boolean = true,
        showBatteryArc: Boolean = true
    ) {
        if (radius <= 12f) return
        val isDark = theme == ClassicAppTheme.NIGHT
        val accent = palette.modeAccent
        val goldTint = if (isDark) Color.parseColor("#DFC28C") else Color.parseColor("#9F7E46")
        val goldLight = if (isDark) Color.parseColor("#F5E2B8") else Color.parseColor("#C9A86A")
        val bezelBaseDark = if (isDark) Color.parseColor("#2A303B") else Color.parseColor("#7D8590")
        val bezelBright = if (isDark) Color.parseColor("#B6C0CE") else Color.parseColor("#F2F5F8")
        val dialCenter = if (isDark) Color.parseColor("#121D2B") else Color.parseColor("#FAF8F3")
        val dialMid = if (isDark) Color.parseColor("#0B131B") else Color.parseColor("#ECE8DE")
        val dialEdge = if (isDark) Color.parseColor("#081018") else Color.parseColor("#D9D2C4")

        val cal = Calendar.getInstance().apply { timeInMillis = timeMs }
        val millis = cal.get(Calendar.MILLISECOND)
        val sec = cal.get(Calendar.SECOND) + millis / 1000f
        val min = cal.get(Calendar.MINUTE) + sec / 60f
        val hour = (cal.get(Calendar.HOUR) % 12) + min / 60f

        val outerR = radius * 0.96f
        val bezelInnerR = outerR * 0.895f
        val dialR = bezelInnerR * 0.965f

        // 1. Subtle Ambient Halo Glow behind the watch case
        fillPaint.style = Paint.Style.FILL
        fillPaint.shader = RadialGradient(
            cx, cy, outerR * 1.16f,
            intArrayOf(
                withAlpha(if (isDark) accent else Color.BLACK, if (isDark) 36 else 18),
                withAlpha(goldTint, if (isDark) 22 else 8),
                Color.TRANSPARENT
            ),
            floatArrayOf(0.76f, 0.88f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, outerR * 1.16f, fillPaint)
        fillPaint.shader = null

        // 2. Sculpted Multi-Step Brushed Metallic Outer Bezel
        val bezelSweep = SweepGradient(
            cx, cy,
            intArrayOf(
                bezelBaseDark, bezelBright, bezelBaseDark,
                mixColor(bezelBright, goldLight, 0.35f), bezelBaseDark,
                bezelBright, bezelBaseDark
            ),
            floatArrayOf(0f, 0.14f, 0.32f, 0.50f, 0.68f, 0.84f, 1f)
        )
        rotMatrix.setRotate(-35f, cx, cy)
        bezelSweep.setLocalMatrix(rotMatrix)
        fillPaint.shader = bezelSweep
        canvas.drawCircle(cx, cy, outerR, fillPaint)
        fillPaint.shader = null

        // Outer chamfer highlight
        strokePaint.shader = null
        strokePaint.strokeWidth = outerR * 0.014f
        strokePaint.color = withAlpha(Color.WHITE, if (isDark) 95 else 150)
        canvas.drawCircle(cx, cy, outerR - strokePaint.strokeWidth * 0.5f, strokePaint)

        // Recessed bezel step shadow ring
        fillPaint.color = if (isDark) Color.parseColor("#0B0E14") else Color.parseColor("#4D5259")
        canvas.drawCircle(cx, cy, bezelInnerR * 1.015f, fillPaint)

        // Fine chamfered champagne/gold inner ring
        val innerGoldSweep = SweepGradient(
            cx, cy,
            intArrayOf(goldTint, goldLight, mixColor(goldTint, Color.BLACK, 0.3f), goldLight, goldTint),
            floatArrayOf(0f, 0.22f, 0.52f, 0.78f, 1f)
        )
        rotMatrix.setRotate(-45f, cx, cy)
        innerGoldSweep.setLocalMatrix(rotMatrix)
        strokePaint.shader = innerGoldSweep
        strokePaint.strokeWidth = outerR * 0.022f
        canvas.drawCircle(cx, cy, bezelInnerR, strokePaint)
        strokePaint.shader = null

        // 3. Sunburst Guilloché Luxury Dial Background
        fillPaint.shader = RadialGradient(
            cx - dialR * 0.18f, cy - dialR * 0.22f, dialR * 1.25f,
            intArrayOf(dialCenter, dialMid, dialEdge),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, dialR, fillPaint)
        fillPaint.shader = null

        // Delicate concentric guilloché texture rings
        val guillocheCount = if (radius > 160f) 18 else 9
        strokePaint.strokeWidth = (outerR * 0.004f).coerceAtLeast(0.75f)
        for (i in 1..guillocheCount) {
            val rr = dialR * (0.28f + 0.50f * (i / guillocheCount.toFloat()))
            strokePaint.color = withAlpha(if (isDark) Color.WHITE else Color.BLACK, if (i % 2 == 0) 9 else 4)
            canvas.drawCircle(cx, cy, rr, strokePaint)
        }

        // Subtle inner chapter ring border
        strokePaint.strokeWidth = (outerR * 0.006f).coerceAtLeast(1f)
        strokePaint.color = withAlpha(goldTint, if (isDark) 70 else 95)
        canvas.drawCircle(cx, cy, dialR * 0.905f, strokePaint)
        canvas.drawCircle(cx, cy, dialR * 0.68f, strokePaint)

        // 4. Precision Railroad Minute Track (60 fine ticks)
        val tickOuter = dialR * 0.90f
        for (i in 0 until 60) {
            val angleRad = Math.toRadians((i * 6.0) - 90.0)
            val cosA = cos(angleRad).toFloat()
            val sinA = sin(angleRad).toFloat()
            val isHour = (i % 5 == 0)
            val inner = if (isHour) dialR * 0.845f else dialR * 0.865f
            strokePaint.strokeCap = Paint.Cap.ROUND
            strokePaint.strokeWidth = if (isHour) outerR * 0.011f else outerR * 0.0055f
            strokePaint.color = if (isHour) withAlpha(goldLight, 210) else withAlpha(if (isDark) Color.WHITE else Color.BLACK, if (isDark) 105 else 95)
            canvas.drawLine(
                cx + cosA * inner, cy + sinA * inner,
                cx + cosA * tickOuter, cy + sinA * tickOuter,
                strokePaint
            )
        }

        // 5. Applied 3D Beveled Metallic Hour Baton Indices (double baton at 12)
        for (h in 0 until 12) {
            val skipForDate = showDateWindow && h == 3 && radius > 75f
            if (skipForDate) continue

            val deg = h * 30f
            val isQuarter = (h % 3 == 0)
            val bLen = if (h == 0) dialR * 0.165f else if (isQuarter) dialR * 0.155f else dialR * 0.125f
            val bW = if (isQuarter) dialR * 0.044f else dialR * 0.028f
            val tipR = dialR * 0.825f
            val baseR = tipR - bLen

            canvas.save()
            canvas.rotate(deg, cx, cy)
            if (h == 0) {
                // Iconic double baton at 12 o'clock
                drawBeveledBaton(canvas, cx - bW * 0.68f, cy - tipR, cx - bW * 0.14f, cy - baseR, isDark, goldLight, goldTint, accent)
                drawBeveledBaton(canvas, cx + bW * 0.14f, cy - tipR, cx + bW * 0.68f, cy - baseR, isDark, goldLight, goldTint, accent)
            } else {
                drawBeveledBaton(canvas, cx - bW * 0.5f, cy - tipR, cx + bW * 0.5f, cy - baseR, isDark, goldLight, goldTint, accent)
            }
            // Subtle luminous pip above hour index
            fillPaint.style = Paint.Style.FILL
            fillPaint.color = withAlpha(if (isDark) Color.parseColor("#E9F4FF") else goldTint, 215)
            canvas.drawCircle(cx, cy - dialR * 0.935f, (dialR * 0.015f).coerceAtLeast(1.4f), fillPaint)
            canvas.restore()
        }

        // 6. Optional Curved Power-Reserve / Battery Sub-Arc (bottom 7→5 o'clock)
        val hasBatt = showBatteryArc && batteryPercent != null && radius > 75f
        if (hasBatt) {
            val pct = (batteryPercent ?: 0f).coerceIn(0f, 100f)
            val prR = dialR * 0.56f
            tmpRect.set(cx - prR, cy - prR, cx + prR, cy + prR)
            strokePaint.strokeCap = Paint.Cap.ROUND
            strokePaint.strokeWidth = (dialR * 0.020f).coerceAtLeast(2f)
            // Track
            strokePaint.color = withAlpha(if (isDark) Color.WHITE else Color.BLACK, if (isDark) 36 else 28)
            canvas.drawArc(tmpRect, 130f, -80f, false, strokePaint)
            // Active power arc (green when charging, gold/accent otherwise)
            val arcColor = when {
                isCharging -> palette.regenGreen
                pct <= 18f -> palette.alertRed
                else -> goldLight
            }
            val sweep = -80f * (pct / 100f)
            strokePaint.color = withAlpha(arcColor, 220)
            canvas.drawArc(tmpRect, 130f, sweep, false, strokePaint)
            // Subtle battery percent readout nestled cleanly inside power reserve arc
            textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textPaint.textSize = (dialR * 0.072f).coerceAtLeast(8f)
            textPaint.color = withAlpha(arcColor, 230)
            val bolt = if (isCharging) "⚡ " else ""
            canvas.drawText("$bolt${pct.toInt()}%", cx, cy + dialR * 0.45f, textPaint)
        }

        // 7. Engraved Luxury Brand Signature
        if (showBrand && radius > 68f) {
            textPaint.typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textPaint.textSize = (dialR * 0.095f).coerceAtLeast(7.5f)
            textPaint.letterSpacing = 0.28f
            textPaint.color = withAlpha(if (isDark) Color.parseColor("#ECE6D8") else Color.parseColor("#2A2620"), 235)
            canvas.drawText("CHERY", cx, cy - dialR * 0.34f, textPaint)

            textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textPaint.textSize = (dialR * 0.062f).coerceAtLeast(6f)
            textPaint.letterSpacing = 0.32f
            textPaint.color = goldLight
            canvas.drawText("eQ7", cx, cy - dialR * 0.23f, textPaint)

            if (!hasBatt) {
                textPaint.letterSpacing = 0.22f
                textPaint.textSize = (dialR * 0.052f).coerceAtLeast(5.5f)
                textPaint.color = withAlpha(if (isDark) Color.WHITE else Color.BLACK, 125)
                canvas.drawText("CHRONOMETER", cx, cy + dialR * 0.36f, textPaint)
            }
            textPaint.letterSpacing = 0f
        }

        // 8. Recessed Beveled Date Window at 3 o'clock
        if (showDateWindow && radius > 75f) {
            val winW = dialR * 0.28f
            val winH = dialR * 0.14f
            val winCx = cx + dialR * 0.56f
            val winCy = cy
            val frameRect = RectF(winCx - winW * 0.5f, winCy - winH * 0.5f, winCx + winW * 0.5f, winCy + winH * 0.5f)
            val corner = winH * 0.18f

            // Metallic frame
            fillPaint.style = Paint.Style.FILL
            fillPaint.shader = LinearGradient(
                frameRect.left, frameRect.top, frameRect.right, frameRect.bottom,
                goldLight, mixColor(goldTint, Color.BLACK, 0.35f),
                Shader.TileMode.CLAMP
            )
            canvas.drawRoundRect(frameRect, corner, corner, fillPaint)
            fillPaint.shader = null

            // Inner aperture
            val pad = (winH * 0.10f).coerceAtLeast(1.4f)
            tmpRect.set(frameRect.left + pad, frameRect.top + pad, frameRect.right - pad, frameRect.bottom - pad)
            fillPaint.color = if (isDark) Color.parseColor("#0A0D12") else Color.parseColor("#FFFFFF")
            canvas.drawRoundRect(tmpRect, corner * 0.7f, corner * 0.7f, fillPaint)

            val dayName = WEEKDAYS[(cal.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)]
            val dayNum = String.format(Locale.US, "%02d", cal.get(Calendar.DAY_OF_MONTH))
            textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textPaint.textSize = winH * 0.52f
            textPaint.color = goldLight
            val baseY = winCy + textPaint.textSize * 0.34f
            canvas.drawText(dayName, winCx - winW * 0.20f, baseY - winH * 0.03f, textPaint.apply {
                textSize = winH * 0.36f
            })
            textPaint.textSize = winH * 0.56f
            textPaint.color = if (isDark) Color.WHITE else Color.parseColor("#181A1E")
            canvas.drawText(dayNum, winCx + winW * 0.20f, baseY, textPaint)
        }

        // 9. Continuous Luminous Sweep Trail Behind the Mechanical Second Hand
        val secDeg = sec * 6f
        if (showTrail) {
            val trailAngle = 52f
            val trailR = dialR * 0.875f
            val trailSweep = SweepGradient(
                cx, cy,
                intArrayOf(
                    Color.TRANSPARENT,
                    withAlpha(accent, if (isDark) 32 else 22),
                    withAlpha(accent, if (isDark) 130 else 95),
                    withAlpha(goldLight, if (isDark) 210 else 150),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.06f, 0.12f, trailAngle / 360f, (trailAngle + 1f) / 360f)
            )
            val mat = Matrix()
            mat.setRotate(secDeg - 90f - trailAngle, cx, cy)
            trailSweep.setLocalMatrix(mat)

            // Outer glowing sweeping arc trail
            strokePaint.shader = trailSweep
            strokePaint.strokeCap = Paint.Cap.BUTT
            strokePaint.strokeWidth = (dialR * 0.045f).coerceAtLeast(3f)
            tmpRect.set(cx - trailR * 0.94f, cy - trailR * 0.94f, cx + trailR * 0.94f, cy + trailR * 0.94f)
            canvas.drawArc(tmpRect, secDeg - 90f - trailAngle, trailAngle, false, strokePaint)

            // Soft radial comet cone sweeping across the dial
            strokePaint.strokeWidth = dialR * 0.55f
            val coneR = dialR * 0.56f
            tmpRect.set(cx - coneR, cy - coneR, cx + coneR, cy + coneR)
            val coneSweep = SweepGradient(
                cx, cy,
                intArrayOf(
                    Color.TRANSPARENT,
                    withAlpha(accent, if (isDark) 18 else 12),
                    withAlpha(accent, if (isDark) 62 else 40),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.08f, trailAngle / 360f, (trailAngle + 1f) / 360f)
            )
            coneSweep.setLocalMatrix(mat)
            strokePaint.shader = coneSweep
            canvas.drawArc(tmpRect, secDeg - 90f - trailAngle, trailAngle, false, strokePaint)
            strokePaint.shader = null
        }

        // 10. Sculpted Faceted Dauphine Hour Hand
        val hourDeg = hour * 30f
        drawDauphineHand(
            canvas, cx, cy, hourDeg,
            length = dialR * 0.50f,
            tail = dialR * 0.11f,
            halfWidth = dialR * 0.042f,
            isDark = isDark,
            lightColor = if (isDark) Color.parseColor("#F5F7FA") else Color.parseColor("#2A2F38"),
            darkColor = if (isDark) Color.parseColor("#8A95A5") else Color.parseColor("#555D6B"),
            lumeColor = if (isDark) Color.parseColor("#E3F2FD") else goldLight
        )

        // 11. Sculpted Faceted Dauphine Minute Hand
        val minDeg = min * 6f
        drawDauphineHand(
            canvas, cx, cy, minDeg,
            length = dialR * 0.76f,
            tail = dialR * 0.13f,
            halfWidth = dialR * 0.031f,
            isDark = isDark,
            lightColor = if (isDark) Color.parseColor("#FFFFFF") else Color.parseColor("#1D222B"),
            darkColor = if (isDark) Color.parseColor("#9BA6B6") else Color.parseColor("#4D5562"),
            lumeColor = if (isDark) Color.parseColor("#E3F2FD") else goldLight
        )

        // 12. Sweeping Mechanical Second Hand with Glowing Tip & Counterweight Ring
        canvas.save()
        canvas.rotate(secDeg, cx, cy)
        val secLen = dialR * 0.875f
        val secTail = dialR * 0.22f
        val secColor = if (isDark) mixColor(accent, goldLight, 0.25f) else palette.alertRed

        // Soft shadow
        strokePaint.shader = null
        strokePaint.strokeCap = Paint.Cap.ROUND
        strokePaint.strokeWidth = (dialR * 0.016f).coerceAtLeast(1.8f)
        strokePaint.color = Color.argb(if (isDark) 130 else 65, 0, 0, 0)
        canvas.drawLine(cx + 2f, cy + secTail + 3f, cx + 2f, cy - secLen + 3f, strokePaint)

        // Glow aura layers around second hand
        strokePaint.color = withAlpha(secColor, 48)
        strokePaint.strokeWidth = (dialR * 0.044f).coerceAtLeast(5f)
        canvas.drawLine(cx, cy + secTail, cx, cy - secLen, strokePaint)

        strokePaint.color = withAlpha(secColor, 110)
        strokePaint.strokeWidth = (dialR * 0.022f).coerceAtLeast(2.8f)
        canvas.drawLine(cx, cy + secTail, cx, cy - secLen, strokePaint)

        // Crisp core needle
        strokePaint.color = mixColor(secColor, Color.WHITE, 0.35f)
        strokePaint.strokeWidth = (dialR * 0.010f).coerceAtLeast(1.4f)
        canvas.drawLine(cx, cy + secTail, cx, cy - secLen, strokePaint)

        // Glowing luminous tip diamond/dot
        fillPaint.style = Paint.Style.FILL
        fillPaint.color = withAlpha(secColor, 95)
        canvas.drawCircle(cx, cy - secLen * 0.89f, (dialR * 0.032f).coerceAtLeast(3.5f), fillPaint)
        fillPaint.color = Color.WHITE
        canvas.drawCircle(cx, cy - secLen * 0.89f, (dialR * 0.014f).coerceAtLeast(1.6f), fillPaint)

        // Circular open counterweight
        val cwY = cy + secTail * 0.64f
        val cwR = (dialR * 0.034f).coerceAtLeast(3.2f)
        fillPaint.color = if (isDark) Color.parseColor("#0D121A") else Color.parseColor("#F5F2EB")
        canvas.drawCircle(cx, cwY, cwR, fillPaint)
        strokePaint.color = secColor
        strokePaint.strokeWidth = (dialR * 0.011f).coerceAtLeast(1.5f)
        canvas.drawCircle(cx, cwY, cwR, strokePaint)
        canvas.restore()

        // 13. Multi-Layer Machined Center Pinion Cap
        val capR = dialR * 0.056f
        fillPaint.color = Color.argb(120, 0, 0, 0)
        canvas.drawCircle(cx + 1.5f, cy + 2f, capR * 1.15f, fillPaint)

        fillPaint.shader = RadialGradient(
            cx - capR * 0.3f, cy - capR * 0.35f, capR * 1.3f,
            intArrayOf(Color.WHITE, goldLight, bezelBaseDark),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, capR, fillPaint)
        fillPaint.shader = null
        fillPaint.color = if (isDark) Color.parseColor("#11161F") else Color.parseColor("#2A2F38")
        canvas.drawCircle(cx, cy, capR * 0.42f, fillPaint)

        // 14. Subtle Domed Sapphire Crystal Glare
        canvas.save()
        val clipPath = Path().apply { addCircle(cx, cy, dialR * 1.01f, Path.Direction.CW) }
        canvas.clipPath(clipPath)
        fillPaint.shader = LinearGradient(
            cx - dialR * 0.85f, cy - dialR * 0.95f,
            cx + dialR * 0.15f, cy + dialR * 0.15f,
            intArrayOf(
                withAlpha(Color.WHITE, if (isDark) 34 else 62),
                withAlpha(Color.WHITE, if (isDark) 10 else 20),
                Color.TRANSPARENT
            ),
            floatArrayOf(0f, 0.45f, 1f),
            Shader.TileMode.CLAMP
        )
        val glassOval = RectF(cx - dialR * 1.15f, cy - dialR * 1.28f, cx + dialR * 0.88f, cy + dialR * 0.12f)
        canvas.drawOval(glassOval, fillPaint)
        fillPaint.shader = null
        canvas.restore()
    }

    private fun drawBeveledBaton(
        canvas: Canvas,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        isDark: Boolean,
        goldLight: Int,
        goldTint: Int,
        accent: Int
    ) {
        val midX = (left + right) * 0.5f
        val r = (right - left) * 0.25f

        // Soft drop shadow
        fillPaint.style = Paint.Style.FILL
        fillPaint.color = Color.argb(if (isDark) 140 else 70, 0, 0, 0)
        tmpRect.set(left + 1.5f, top + 2f, right + 1.5f, bottom + 2f)
        canvas.drawRoundRect(tmpRect, r, r, fillPaint)

        // Left lit facet
        fillPaint.color = if (isDark) mixColor(goldLight, Color.WHITE, 0.22f) else goldTint
        canvas.drawRect(left, top, midX, bottom, fillPaint)

        // Right brushed shadow facet
        fillPaint.color = if (isDark) mixColor(goldTint, Color.BLACK, 0.15f) else mixColor(goldTint, Color.BLACK, 0.35f)
        canvas.drawRect(midX, top, right, bottom, fillPaint)

        // Fine center hairline sheen
        val insetW = (right - left) * 0.18f
        val insetH = (bottom - top) * 0.14f
        fillPaint.color = if (isDark) mixColor(Color.WHITE, accent, 0.12f) else Color.parseColor("#FFFDF5")
        tmpRect.set(left + insetW, top + insetH, right - insetW, bottom - insetH)
        canvas.drawRoundRect(tmpRect, r * 0.5f, r * 0.5f, fillPaint)
    }

    private fun drawDauphineHand(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        angleDeg: Float,
        length: Float,
        tail: Float,
        halfWidth: Float,
        isDark: Boolean,
        lightColor: Int,
        darkColor: Int,
        lumeColor: Int
    ) {
        canvas.save()
        canvas.rotate(angleDeg, cx, cy)

        // Shadow offset slightly downward-right
        shadowPath.reset()
        shadowPath.moveTo(cx + 2.5f, cy - length + 3.5f)
        shadowPath.lineTo(cx + halfWidth + 2.5f, cy + 3.5f)
        shadowPath.lineTo(cx + 2.5f, cy + tail + 3.5f)
        shadowPath.lineTo(cx - halfWidth + 2.5f, cy + 3.5f)
        shadowPath.close()
        fillPaint.style = Paint.Style.FILL
        fillPaint.shader = null
        fillPaint.color = Color.argb(if (isDark) 135 else 65, 0, 0, 0)
        canvas.drawPath(shadowPath, fillPaint)

        // Left luminous bright facet
        handPath.reset()
        handPath.moveTo(cx, cy - length)
        handPath.lineTo(cx - halfWidth, cy)
        handPath.lineTo(cx, cy + tail)
        handPath.close()
        fillPaint.color = lightColor
        canvas.drawPath(handPath, fillPaint)

        // Right brushed shadow facet
        handPath.reset()
        handPath.moveTo(cx, cy - length)
        handPath.lineTo(cx + halfWidth, cy)
        handPath.lineTo(cx, cy + tail)
        handPath.close()
        fillPaint.color = darkColor
        canvas.drawPath(handPath, fillPaint)

        // Central luminous inlay strip
        val lumeW = halfWidth * 0.24f
        strokePaint.shader = null
        strokePaint.strokeCap = Paint.Cap.ROUND
        strokePaint.strokeWidth = lumeW.coerceAtLeast(1.3f)
        strokePaint.color = withAlpha(lumeColor, if (isDark) 235 else 190)
        canvas.drawLine(cx, cy - length * 0.14f, cx, cy - length * 0.72f, strokePaint)

        canvas.restore()
    }
}

/**
 * Full-screen luxury analog watch view for OLED Sleep Mode.
 * Smooth 60 FPS sweeping mechanical second hand with subtle burn-in orbit drift.
 */
class ClassicLuxuryClockView(context: Context) : View(context) {

    var appTheme: ClassicAppTheme = ClassicAppTheme.NIGHT
        set(value) {
            field = value
            invalidate()
        }

    var driveMode: ClassicDriveMode = ClassicDriveMode.NORMAL
        set(value) {
            field = value
            invalidate()
        }

    var batteryPercent: Float? = null
    var isCharging: Boolean = false
    var showBatteryArc: Boolean = true
    var burnInShiftEnabled: Boolean = true

    private var animating = false
    private val frameRunnable = object : Runnable {
        override fun run() {
            if (!animating || visibility != VISIBLE) return
            invalidate()
            postOnAnimation(this)
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        startTicker()
    }

    override fun onDetachedFromWindow() {
        stopTicker()
        super.onDetachedFromWindow()
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        if (visibility == VISIBLE) startTicker() else stopTicker()
    }

    private fun startTicker() {
        if (animating) return
        animating = true
        postOnAnimation(frameRunnable)
    }

    private fun stopTicker() {
        animating = false
        removeCallbacks(frameRunnable)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val nowMs = System.currentTimeMillis()
        // Subtle OLED burn-in protection: slow micro-orbit shift (±3.5dp across 60 minutes)
        val shiftPx = if (burnInShiftEnabled) 3.5f * resources.displayMetrics.density else 0f
        val minuteAngle = ((nowMs / 60_000L) % 60L) * (Math.PI * 2.0 / 60.0)
        val driftX = (cos(minuteAngle) * shiftPx).toFloat()
        val driftY = (sin(minuteAngle) * shiftPx).toFloat()

        val cx = w * 0.5f + driftX
        val cy = h * 0.5f + driftY
        val radius = min(w, h) * 0.46f
        val pal = ClassicDriveModeTheme.palette(appTheme, driveMode)

        ClassicLuxuryWatchRenderer.draw(
            canvas = canvas,
            cx = cx,
            cy = cy,
            radius = radius,
            palette = pal,
            theme = appTheme,
            timeMs = nowMs,
            batteryPercent = batteryPercent,
            isCharging = isCharging,
            showDateWindow = true,
            showBrand = true,
            showTrail = true,
            showBatteryArc = showBatteryArc
        )
    }
}
