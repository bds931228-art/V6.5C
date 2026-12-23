package com.chery.eq7.launcher.ui.classic

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import android.graphics.Typeface
import android.os.SystemClock
import android.view.View
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

/**
 * Ultra-smooth 60 FPS luxury cockpit gauge for Chery eQ7 Launcher.
 * - Critically damped fluid interpolation (never jumps tick-by-tick).
 * - Continuous glowing luminous comet trail that stretches dynamically behind the needle.
 * - Hardware-acceleration friendly (no BlurMaskFilter / software layers needed).
 * - Delegates Kind.CLOCK directly to ClassicLuxuryWatchRenderer for a Swiss-style luxury chronometer.
 */
class ClassicGaugeView(context: Context) : View(context) {

    enum class Kind { SPEED, PEDAL, CHARGE, CLOCK, COMPASS }

    var kind: Kind = Kind.SPEED
        set(value) {
            if (field != value) {
                field = value
                hasInitializedValue = false
                trailInitialized = false
                ensureAnimating()
                invalidate()
            }
        }

    var maxValue: Float = 160f
        set(value) {
            field = value.coerceAtLeast(1f)
            invalidate()
        }

    var tickCount: Int = 8
        set(value) {
            field = value.coerceIn(2, 16)
            invalidate()
        }

    var unitLabel: String = ""
        set(value) {
            if (field != value) {
                field = value
                invalidate()
            }
        }

    var subtitle: String = ""
        set(value) {
            if (field != value) {
                field = value
                invalidate()
            }
        }

    var noDataLabel: String = "--"
        set(value) {
            if (field != value) {
                field = value
                invalidate()
            }
        }

    var regenLabel: String = "REGEN"
        set(value) {
            if (field != value) {
                field = value
                invalidate()
            }
        }

    var regenActive: Boolean = false
        set(value) {
            if (field != value) {
                field = value
                ensureAnimating()
            }
        }

    var isCharging: Boolean = false
        set(value) {
            if (field != value) {
                field = value
                ensureAnimating()
                invalidate()
            }
        }

    var alertThreshold: Float = 120f
        set(value) {
            field = value
            invalidate()
        }

    var alertActive: Boolean = false
        set(value) {
            if (field != value) {
                field = value
                ensureAnimating()
            }
        }

    var alertPillText: String? = null
        set(value) {
            if (field != value) {
                field = value
                invalidate()
            }
        }

    var appTheme: ClassicAppTheme = ClassicAppTheme.NIGHT
        set(value) {
            if (field != value) {
                field = value
                invalidate()
            }
        }

    var driveMode: ClassicDriveMode = ClassicDriveMode.NORMAL
        set(value) {
            if (field != value) {
                field = value
                invalidate()
            }
        }

    var gaugeStyle: ClassicGaugeStyle = ClassicGaugeStyle.DIGITAL
        set(value) {
            if (field != value) {
                field = value
                invalidate()
            }
        }

    var uiScale: ClassicUiScale = ClassicUiScale.NORMAL
        set(value) {
            if (field != value) {
                field = value
                invalidate()
            }
        }

    /**
     * Target reading; smoothly animated at 60 FPS with velocity-responsive comet trail.
     */
    var value: Float? = null
        set(newVal) {
            field = newVal
            if (newVal == null) {
                hasInitializedValue = false
                trailInitialized = false
                invalidate()
            } else {
                val clamped = when (kind) {
                    Kind.COMPASS -> ((newVal % 360f) + 360f) % 360f
                    Kind.PEDAL -> newVal.coerceIn(-99f, 150f)
                    else -> newVal.coerceIn(0f, maxValue)
                }
                targetValue = clamped
                if (!hasInitializedValue) {
                    displayValue = clamped
                    displayVelocity = 0f
                    hasInitializedValue = true
                }
                ensureAnimating()
            }
        }

    // Arc geometry: sweeping 264° automotive cockpit dial (138° bottom-left clockwise to 402°/42° bottom-right)
    private val startAngleDeg = 138f
    private val sweepAngleDeg = 264f

    // Continuous smooth animation state
    private var hasInitializedValue = false
    private var targetValue = 0f
    private var displayValue = 0f
    private var displayVelocity = 0f

    // Continuous glowing needle trail anchor (exponentially lags behind needle to leave a liquid light wake)
    private var trailInitialized = false
    private var trailLagAngleDeg = startAngleDeg
    private var prevNeedleAngleDeg = startAngleDeg
    private var smoothedAngularVel = 0f

    // Smooth color transition state (0..1)
    private var regenMix = 0f
    private var alertMix = 0f

    private var lastFrameMs = 0L
    private var animating = false

    // Reusable drawing primitives (zero allocation per frame)
    private val rect = RectF()
    private val rectInner = RectF()
    private val needlePath = Path()
    private val rotMatrix = Matrix()
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }

    private val frameRunnable = object : Runnable {
        override fun run() {
            if (!animating || visibility != VISIBLE) return
            val now = SystemClock.uptimeMillis()
            val dt = if (lastFrameMs == 0L) 0.016f else ((now - lastFrameMs) / 1000f).coerceIn(0.001f, 0.05f)
            lastFrameMs = now

            val keepGoing = stepPhysics(dt)
            invalidate()

            if (keepGoing || kind == Kind.CLOCK || alertActive) {
                postOnAnimation(this)
            } else {
                animating = false
                lastFrameMs = 0L
            }
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        ensureAnimating()
    }

    override fun onDetachedFromWindow() {
        stopAnimating()
        super.onDetachedFromWindow()
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        if (visibility == VISIBLE) ensureAnimating() else stopAnimating()
    }

    private fun ensureAnimating() {
        if (!isAttachedToWindow || visibility != VISIBLE) return
        if (!animating) {
            animating = true
            lastFrameMs = 0L
            postOnAnimation(frameRunnable)
        }
    }

    private fun stopAnimating() {
        animating = false
        lastFrameMs = 0L
        removeCallbacks(frameRunnable)
    }

    private fun valueToAngleDeg(v: Float): Float {
        if (kind == Kind.COMPASS) return v
        if (kind == Kind.PEDAL) {
            // Zero is at 12 o'clock. Regeneration occupies the left half;
            // positive motor power occupies the right half.
            return if (v < 0f) 270f + (v / 99f) * 132f
            else 270f + (v / 150f) * 132f
        }
        val frac = (v / maxValue.coerceAtLeast(1f)).coerceIn(0f, 1f)
        return startAngleDeg + frac * sweepAngleDeg
    }

    private fun stepPhysics(dt: Float): Boolean {
        var needsMoreFrames = false

        // Smooth color crossfades
        val targetRegen = if (regenActive) 1f else 0f
        val targetAlert = if (alertActive) 1f else 0f
        val colorRate = 1f - exp(-7.5f * dt)
        regenMix += (targetRegen - regenMix) * colorRate
        alertMix += (targetAlert - alertMix) * colorRate
        if (abs(targetRegen - regenMix) > 0.008f || abs(targetAlert - alertMix) > 0.008f) {
            needsMoreFrames = true
        }

        if (kind == Kind.CLOCK) return true

        if (value != null && hasInitializedValue) {
            if (kind == Kind.COMPASS) {
                // Shortest-path angular wrap across 0°/360°
                var diff = ((targetValue - displayValue + 540f) % 360f) - 180f
                if (diff < -180f) diff += 360f
                val stiffness = 28f
                val damping = 10.6f
                displayVelocity += (diff * stiffness - displayVelocity * damping) * dt
                displayValue = ((displayValue + displayVelocity * dt) % 360f + 360f) % 360f
                if (abs(diff) > 0.08f || abs(displayVelocity) > 0.08f) {
                    needsMoreFrames = true
                } else {
                    displayValue = targetValue
                    displayVelocity = 0f
                }

                // Trail lag angle chases display angle smoothly
                val curDeg = displayValue
                if (!trailInitialized) {
                    trailLagAngleDeg = curDeg
                    prevNeedleAngleDeg = curDeg
                    trailInitialized = true
                }
                var trailDiff = ((curDeg - trailLagAngleDeg + 540f) % 360f) - 180f
                if (trailDiff < -180f) trailDiff += 360f
                trailLagAngleDeg = ((trailLagAngleDeg + trailDiff * (1f - exp(-3.4f * dt))) % 360f + 360f) % 360f
                if (abs(trailDiff) > 0.25f) needsMoreFrames = true
            } else {
                // Critically-damped smooth automotive needle spring (zero jitter, silky fluid motion)
                val diff = targetValue - displayValue
                val stiffness = when (kind) {
                    Kind.SPEED -> 36f
                    Kind.PEDAL -> 46f
                    Kind.CHARGE -> 30f
                    else -> 36f
                }
                val damping = 2f * kotlin.math.sqrt(stiffness) * 0.96f
                displayVelocity += (diff * stiffness - displayVelocity * damping) * dt
                displayValue += displayVelocity * dt

                // Prevent tiny negative drift beyond arc bounds
                val minReading = if (kind == Kind.PEDAL) -99f else 0f
                val maxReading = if (kind == Kind.PEDAL) 150f else maxValue
                if (displayValue < minReading) {
                    displayValue = minReading
                    if (displayVelocity < 0f) displayVelocity = 0f
                } else if (displayValue > maxReading) {
                    displayValue = maxReading
                    if (displayVelocity > 0f) displayVelocity = 0f
                }

                val eps = (maxValue * 0.0005f).coerceAtLeast(0.02f)
                if (abs(diff) > eps || abs(displayVelocity) > eps) {
                    needsMoreFrames = true
                } else {
                    displayValue = targetValue
                    displayVelocity = 0f
                }

                // Track angular velocity + continuous luminous comet trail lag anchor
                val curAngle = valueToAngleDeg(displayValue)
                if (!trailInitialized) {
                    trailLagAngleDeg = curAngle
                    prevNeedleAngleDeg = curAngle
                    smoothedAngularVel = 0f
                    trailInitialized = true
                } else {
                    val instVel = (curAngle - prevNeedleAngleDeg) / dt
                    prevNeedleAngleDeg = curAngle
                    smoothedAngularVel += (instVel - smoothedAngularVel) * (1f - exp(-10f * dt))
                    // Slower follow rate creates a fluid continuous glowing ribbon trailing behind the needle
                    val lagFollow = 1f - exp(-3.2f * dt)
                    trailLagAngleDeg += (curAngle - trailLagAngleDeg) * lagFollow
                    if (abs(curAngle - trailLagAngleDeg) > 0.18f || abs(smoothedAngularVel) > 0.5f) {
                        needsMoreFrames = true
                    }
                }
            }
        }

        return needsMoreFrames
    }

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

    private fun resolveActiveAccent(pal: ClassicPalette): Int {
        var c = pal.modeAccent
        if (regenMix > 0.01f) c = mixColor(c, pal.regenGreen, regenMix)
        if (alertMix > 0.01f) c = mixColor(c, pal.alertRed, alertMix)
        return c
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val pal = ClassicDriveModeTheme.palette(appTheme, driveMode)
        val cx = w * 0.5f
        val cy = h * 0.5f
        val radius = min(w, h) * 0.455f
        if (radius <= 14f) return

        when (kind) {
            Kind.PEDAL -> drawBipolarPowerGauge(canvas, cx, cy, radius, pal)
            Kind.CLOCK -> {
                ClassicLuxuryWatchRenderer.draw(
                    canvas = canvas,
                    cx = cx,
                    cy = cy,
                    radius = radius * 1.02f,
                    palette = pal,
                    theme = appTheme,
                    timeMs = System.currentTimeMillis(),
                    batteryPercent = value,
                    isCharging = isCharging,
                    showDateWindow = true,
                    showBrand = true,
                    showTrail = true,
                    showBatteryArc = (value != null)
                )
            }
            Kind.COMPASS -> drawCompass(canvas, cx, cy, radius, pal)
            else -> {
                if (gaugeStyle == ClassicGaugeStyle.NUMERIC && kind != Kind.SPEED && kind != Kind.CHARGE) {
                    drawNumericGauge(canvas, cx, cy, radius, pal)
                } else {
                    drawAnalogDigitalGauge(canvas, cx, cy, radius, pal)
                }
            }
        }
    }

    private fun drawAnalogDigitalGauge(canvas: Canvas, cx: Float, cy: Float, radius: Float, pal: ClassicPalette) {
        strokePaint.style = Paint.Style.STROKE
        val isDark = appTheme == ClassicAppTheme.NIGHT
        val hasData = value != null && hasInitializedValue
        val activeColor = if (kind == Kind.CHARGE) chargeBandColor(if (hasData) displayValue else 0f) else resolveActiveAccent(pal)
        val pulse = if (alertActive) (0.5f + 0.5f * sin(SystemClock.uptimeMillis() / 160.0).toFloat()) else 0f

        // 1. Subtle Ambient Backing Glow
        fillPaint.style = Paint.Style.FILL
        fillPaint.shader = RadialGradient(
            cx, cy, radius * 1.08f,
            intArrayOf(
                withAlpha(activeColor, if (isDark) (26 + (pulse * 32).toInt()) else 12),
                withAlpha(if (isDark) Color.parseColor("#0B111A") else Color.parseColor("#ECE8DF"), if (isDark) 140 else 80),
                Color.TRANSPARENT
            ),
            floatArrayOf(0.28f, 0.80f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, radius * 1.08f, fillPaint)
        fillPaint.shader = null

        // 2. Sculpted Outer Metallic Bezel Ring
        val ringR = radius * 0.90f
        strokePaint.shader = SweepGradient(
            cx, cy,
            if (isDark) {
                intArrayOf(Color.parseColor("#2A3240"), Color.parseColor("#6A7689"), Color.parseColor("#232A36"), Color.parseColor("#8894A7"), Color.parseColor("#2A3240"))
            } else {
                intArrayOf(Color.parseColor("#A5ACB8"), Color.parseColor("#E3E7EE"), Color.parseColor("#8F96A3"), Color.parseColor("#D8DDE6"), Color.parseColor("#A5ACB8"))
            },
            floatArrayOf(0f, 0.25f, 0.50f, 0.75f, 1f)
        )
        strokePaint.strokeCap = Paint.Cap.ROUND
        strokePaint.strokeWidth = radius * 0.022f
        canvas.drawCircle(cx, cy, radius * 0.965f, strokePaint)
        strokePaint.shader = null

        // Inner recessed dial plate
        fillPaint.color = if (isDark) Color.argb(185, 9, 13, 21) else Color.argb(215, 250, 248, 243)
        canvas.drawCircle(cx, cy, radius * 0.945f, fillPaint)

        // 3. Track Arc (smooth dark groove)
        val arcR = radius * 0.82f
        val arcStroke = radius * 0.072f
        rect.set(cx - arcR, cy - arcR, cx + arcR, cy + arcR)
        strokePaint.strokeCap = Paint.Cap.ROUND
        strokePaint.strokeWidth = arcStroke
        strokePaint.color = if (isDark) Color.argb(135, 36, 46, 62) else Color.argb(70, 50, 60, 75)
        canvas.drawArc(rect, startAngleDeg, sweepAngleDeg, false, strokePaint)

        if (kind == Kind.CHARGE) {
            val colorTrackR = arcR + arcStroke * 0.66f
            rectInner.set(cx - colorTrackR, cy - colorTrackR, cx + colorTrackR, cy + colorTrackR)
            strokePaint.strokeWidth = radius * 0.018f
            val chargeColors = chargeBandColors()
            for (band in 0..3) {
                strokePaint.color = withAlpha(chargeColors[band], if (isDark) 150 else 112)
                canvas.drawArc(rectInner, startAngleDeg + band * 66f, 65.2f, false, strokePaint)
            }
        }

        // Subtle danger/threshold zone hint along outer edge
        if (alertThreshold > 0f && alertThreshold < maxValue && kind != Kind.CHARGE) {
            val thStart = valueToAngleDeg(alertThreshold)
            val thSweep = (startAngleDeg + sweepAngleDeg) - thStart
            if (thSweep > 1f) {
                strokePaint.strokeWidth = radius * 0.020f
                val thR = arcR + arcStroke * 0.68f
                rectInner.set(cx - thR, cy - thR, cx + thR, cy + thR)
                strokePaint.color = withAlpha(pal.alertRed, if (isDark) 140 else 115)
                canvas.drawArc(rectInner, thStart, thSweep, false, strokePaint)
            }
        }

        // 4. Precision Graduated Tick Marks.
        // Speed: 9 intervals (0..180 by 20), with 9 minor marks per interval.
        // Charge: 4 intervals (0, 25, 50, 75, 100), with 24 minor marks per interval.
        val subdivisions = when (kind) {
            Kind.SPEED -> 10
            Kind.CHARGE -> 25
            else -> 4
        }
        val totalMinor = tickCount * subdivisions
        for (i in 0..totalMinor) {
            val isMajor = (i % subdivisions == 0)
            val frac = i / totalMinor.toFloat()
            val deg = startAngleDeg + frac * sweepAngleDeg
            val rad = Math.toRadians(deg.toDouble())
            val cosA = cos(rad).toFloat()
            val sinA = sin(rad).toFloat()
            val outerT = arcR - arcStroke * 0.62f
            val innerT = if (isMajor) outerT - radius * 0.085f else outerT - radius * 0.042f

            val lit = hasData && (frac <= (displayValue / maxValue).coerceIn(0f, 1f) + 0.005f)
            strokePaint.strokeCap = Paint.Cap.ROUND
            strokePaint.strokeWidth = if (isMajor) radius * 0.017f else radius * 0.009f
            val tickBandColor = if (kind == Kind.CHARGE) chargeBandColor(maxValue * frac) else activeColor
            strokePaint.color = when {
                lit -> mixColor(tickBandColor, Color.WHITE, if (isMajor) 0.30f else 0.10f)
                kind == Kind.CHARGE -> withAlpha(tickBandColor, if (isMajor) 170 else 92)
                isDark -> Color.argb(if (isMajor) 145 else 72, 195, 208, 224)
                else -> Color.argb(if (isMajor) 140 else 75, 45, 52, 66)
            }
            canvas.drawLine(
                cx + cosA * innerT, cy + sinA * innerT,
                cx + cosA * outerT, cy + sinA * outerT,
                strokePaint
            )

            // Crisp major tick numeric labels
            if (isMajor && radius > 68f) {
                val labelR = arcR - arcStroke * 0.62f - radius * 0.165f
                val lblVal = (maxValue * frac).toInt()
                textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textPaint.textSize = (radius * 0.082f * uiScale.textScale).coerceAtLeast(8.5f)
                textPaint.color = when {
                    kind == Kind.CHARGE -> tickBandColor
                    lit -> if (isDark) Color.WHITE else Color.parseColor("#181E26")
                    isDark -> Color.argb(145, 180, 194, 214)
                    else -> Color.argb(145, 55, 63, 76)
                }
                canvas.drawText(
                    lblVal.toString(),
                    cx + cosA * labelR,
                    cy + sinA * labelR + textPaint.textSize * 0.34f,
                    textPaint
                )
            }
        }

        // 5. Continuous Glowing Progress Arc + Luminous Trail Cone Behind Needle
        if (hasData) {
            val currentFrac = (displayValue / maxValue).coerceIn(0f, 1f)
            val currentSweep = sweepAngleDeg * currentFrac
            val curAngle = startAngleDeg + currentSweep

            // Base active glowing arc. Charge uses four distinct colour bands;
            // speed keeps the continuous single-colour neon ribbon.
            if (kind == Kind.CHARGE) {
                val chargeColors = chargeBandColors()
                for (band in 0..3) {
                    val bandStart = band * 0.25f
                    val bandEnd = min(currentFrac, (band + 1) * 0.25f)
                    if (bandEnd > bandStart) {
                        val bandStartAngle = startAngleDeg + sweepAngleDeg * bandStart
                        val bandSweep = sweepAngleDeg * (bandEnd - bandStart)
                        val bandColor = chargeColors[band]
                        strokePaint.shader = null
                        strokePaint.color = withAlpha(bandColor, if (isDark) 90 else 50)
                        strokePaint.strokeWidth = arcStroke * 1.55f
                        canvas.drawArc(rect, bandStartAngle, bandSweep, false, strokePaint)
                        strokePaint.color = mixColor(bandColor, Color.WHITE, 0.22f)
                        strokePaint.strokeWidth = arcStroke * 0.86f
                        canvas.drawArc(rect, bandStartAngle, bandSweep, false, strokePaint)
                    }
                }
            } else if (currentSweep > 0.3f) {
                val arcGradient = SweepGradient(
                    cx, cy,
                    intArrayOf(
                        withAlpha(activeColor, 80),
                        withAlpha(activeColor, 205),
                        mixColor(activeColor, Color.WHITE, 0.35f),
                        withAlpha(activeColor, 80)
                    ),
                    floatArrayOf(0f, (currentSweep * 0.55f / 360f).coerceIn(0.01f, 0.7f), (currentSweep / 360f).coerceIn(0.02f, 0.76f), 1f)
                )
                rotMatrix.setRotate(startAngleDeg, cx, cy)
                arcGradient.setLocalMatrix(rotMatrix)
                strokePaint.shader = arcGradient
                strokePaint.strokeCap = Paint.Cap.ROUND
                strokePaint.strokeWidth = arcStroke * 1.48f
                strokePaint.alpha = if (isDark) 78 else 42
                canvas.drawArc(rect, startAngleDeg, currentSweep, false, strokePaint)
                strokePaint.strokeWidth = arcStroke * 0.86f
                strokePaint.alpha = 240
                canvas.drawArc(rect, startAngleDeg, currentSweep, false, strokePaint)
                strokePaint.shader = null
                strokePaint.alpha = 255
            }

            // Dynamic Continuous Luminous Comet Trail Behind the Moving Needle!
            drawContinuousNeedleTrail(canvas, cx, cy, arcR, arcStroke, radius, curAngle, activeColor, isDark)

            // 6. Sculpted Glowing Needle (moves continuously pixel-smooth with tip glow!)
            drawGlowingNeedle(canvas, cx, cy, radius, arcR, curAngle, activeColor, isDark)
        }

        // 7. Center Readout (smoothly animated value, unit, subtitle, regen/alert pill)
        drawCenterReadout(canvas, cx, cy, radius, pal, activeColor, hasData, isDark)
    }

    private fun drawContinuousNeedleTrail(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        arcR: Float,
        arcStroke: Float,
        radius: Float,
        curAngle: Float,
        activeColor: Int,
        isDark: Boolean
    ) {
        // Compute trail tail from physical lag + velocity + subtle resting luminous wake
        val physicalLag = curAngle - trailLagAngleDeg
        val velBoost = (smoothedAngularVel * 0.08f).coerceIn(-38f, 38f)
        val restingWake = 15f

        // Direction of trailing arc (negative sweep behind needle moving forward, positive if falling quickly)
        val rawSignedTrail = when {
            abs(physicalLag) >= 1.8f -> physicalLag + velBoost * 0.45f
            else -> restingWake // graceful ambient glow trail even when steady
        }
        val clampedSignedTrail = if (rawSignedTrail >= 0f) {
            rawSignedTrail.coerceIn(restingWake, 72f)
        } else {
            rawSignedTrail.coerceIn(-72f, -12f)
        }

        val tailAbs = abs(clampedSignedTrail)
        val movingForward = clampedSignedTrail >= 0f
        val startDrawAngle = if (movingForward) curAngle - tailAbs else curAngle
        val sweepFrac = (tailAbs / 360f).coerceIn(0.01f, 0.22f)

        // Colors ordered from tail -> head (forward) or head -> tail (reverse)
        val glowColors = if (movingForward) {
            intArrayOf(
                Color.TRANSPARENT,
                withAlpha(activeColor, if (isDark) 42 else 26),
                withAlpha(activeColor, if (isDark) 138 else 92),
                withAlpha(mixColor(activeColor, Color.WHITE, 0.55f), if (isDark) 235 else 175),
                Color.TRANSPARENT
            )
        } else {
            intArrayOf(
                withAlpha(mixColor(activeColor, Color.WHITE, 0.55f), if (isDark) 235 else 175),
                withAlpha(activeColor, if (isDark) 138 else 92),
                withAlpha(activeColor, if (isDark) 42 else 26),
                Color.TRANSPARENT,
                Color.TRANSPARENT
            )
        }
        val glowStops = if (movingForward) {
            floatArrayOf(0f, sweepFrac * 0.35f, sweepFrac * 0.78f, sweepFrac, (sweepFrac + 0.008f).coerceAtMost(1f))
        } else {
            floatArrayOf(0f, sweepFrac * 0.24f, sweepFrac * 0.65f, sweepFrac, (sweepFrac + 0.008f).coerceAtMost(1f))
        }

        val trailShader = SweepGradient(cx, cy, glowColors, glowStops)
        rotMatrix.setRotate(startDrawAngle, cx, cy)
        trailShader.setLocalMatrix(rotMatrix)

        // Layer A: Broad soft glowing light-cone swept by the needle shaft
        val coneStroke = radius * 0.44f
        val coneR = radius * 0.59f
        rectInner.set(cx - coneR, cy - coneR, cx + coneR, cy + coneR)
        strokePaint.shader = trailShader
        strokePaint.strokeCap = Paint.Cap.BUTT
        strokePaint.strokeWidth = coneStroke
        strokePaint.alpha = if (isDark) 96 else 62
        canvas.drawArc(rectInner, startDrawAngle, tailAbs, false, strokePaint)

        // Layer B: Razor-bright neon outer ribbon trail attached directly to the glowing tip
        rectInner.set(cx - arcR, cy - arcR, cx + arcR, cy + arcR)
        strokePaint.strokeWidth = arcStroke * 0.96f
        strokePaint.alpha = if (isDark) 230 else 185
        canvas.drawArc(rectInner, startDrawAngle, tailAbs, false, strokePaint)

        // Layer C: Ultra-fine luminous inner laser edge
        val edgeR = arcR + arcStroke * 0.40f
        rectInner.set(cx - edgeR, cy - edgeR, cx + edgeR, cy + edgeR)
        strokePaint.strokeWidth = (radius * 0.018f).coerceAtLeast(2f)
        strokePaint.alpha = 255
        canvas.drawArc(rectInner, startDrawAngle, tailAbs, false, strokePaint)

        strokePaint.shader = null
        strokePaint.alpha = 255
    }

    private fun drawGlowingNeedle(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        arcR: Float,
        angleDeg: Float,
        activeColor: Int,
        isDark: Boolean
    ) {
        canvas.save()
        canvas.rotate(angleDeg, cx, cy)
        // Needle points rightward along +X in local rotated coordinates (since Android 0° = 3 o'clock)
        val innerStart = radius * 0.34f
        val tipEnd = arcR + radius * 0.055f

        // Soft outer bloom glow along needle blade
        strokePaint.shader = null
        strokePaint.strokeCap = Paint.Cap.ROUND
        strokePaint.strokeWidth = radius * 0.072f
        strokePaint.color = withAlpha(activeColor, if (isDark) 58 else 36)
        canvas.drawLine(cx + innerStart, cy, cx + tipEnd, cy, strokePaint)

        strokePaint.strokeWidth = radius * 0.036f
        strokePaint.color = withAlpha(activeColor, if (isDark) 135 else 92)
        canvas.drawLine(cx + innerStart, cy, cx + tipEnd, cy, strokePaint)

        // Tapered sculpted metallic needle blade
        val halfBase = radius * 0.018f
        val halfTip = radius * 0.006f
        needlePath.reset()
        needlePath.moveTo(cx + innerStart, cy - halfBase)
        needlePath.lineTo(cx + tipEnd, cy - halfTip)
        needlePath.lineTo(cx + tipEnd, cy + halfTip)
        needlePath.lineTo(cx + innerStart, cy + halfBase)
        needlePath.close()

        fillPaint.style = Paint.Style.FILL
        fillPaint.shader = LinearGradient(
            cx + innerStart, cy, cx + tipEnd, cy,
            intArrayOf(
                withAlpha(activeColor, 85),
                mixColor(activeColor, Color.WHITE, 0.45f),
                Color.WHITE
            ),
            floatArrayOf(0f, 0.65f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawPath(needlePath, fillPaint)
        fillPaint.shader = null

        // Bright glowing plasma bead at needle tip
        val tipGlowR = radius * 0.052f
        fillPaint.shader = RadialGradient(
            cx + arcR, cy, tipGlowR,
            intArrayOf(Color.WHITE, withAlpha(activeColor, 200), Color.TRANSPARENT),
            floatArrayOf(0f, 0.35f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx + arcR, cy, tipGlowR, fillPaint)
        fillPaint.shader = null

        canvas.restore()
    }

    private fun drawNumericGauge(canvas: Canvas, cx: Float, cy: Float, radius: Float, pal: ClassicPalette) {
        strokePaint.style = Paint.Style.STROKE
        val isDark = appTheme == ClassicAppTheme.NIGHT
        val activeColor = resolveActiveAccent(pal)
        val hasData = value != null && hasInitializedValue
        val ringR = radius * 0.87f
        val strokeW = radius * 0.058f

        // Sleek dark halo plate
        fillPaint.style = Paint.Style.FILL
        fillPaint.shader = RadialGradient(
            cx, cy, radius * 1.02f,
            intArrayOf(
                withAlpha(activeColor, if (isDark) 32 else 14),
                if (isDark) Color.argb(190, 8, 12, 19) else Color.argb(215, 250, 248, 243),
                Color.TRANSPARENT
            ),
            floatArrayOf(0.20f, 0.85f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, radius * 1.02f, fillPaint)
        fillPaint.shader = null

        // Subtle outer track circle
        rect.set(cx - ringR, cy - ringR, cx + ringR, cy + ringR)
        strokePaint.strokeCap = Paint.Cap.ROUND
        strokePaint.strokeWidth = strokeW
        strokePaint.color = if (isDark) Color.argb(105, 42, 52, 68) else Color.argb(65, 50, 60, 75)
        canvas.drawArc(rect, startAngleDeg, sweepAngleDeg, false, strokePaint)

        if (hasData) {
            val frac = (displayValue / maxValue).coerceIn(0f, 1f)
            val sweep = sweepAngleDeg * frac
            val curAngle = startAngleDeg + sweep
            if (sweep > 0.4f) {
                strokePaint.color = withAlpha(activeColor, if (isDark) 60 else 36)
                strokePaint.strokeWidth = strokeW * 1.9f
                canvas.drawArc(rect, startAngleDeg, sweep, false, strokePaint)

                strokePaint.color = activeColor
                strokePaint.strokeWidth = strokeW
                canvas.drawArc(rect, startAngleDeg, sweep, false, strokePaint)
            }
            drawContinuousNeedleTrail(canvas, cx, cy, ringR, strokeW, radius * 0.92f, curAngle, activeColor, isDark)
            // Luminous orb marker gliding smoothly along the numeric ring
            val rad = Math.toRadians(curAngle.toDouble())
            val ox = cx + cos(rad).toFloat() * ringR
            val oy = cy + sin(rad).toFloat() * ringR
            fillPaint.shader = RadialGradient(
                ox, oy, radius * 0.09f,
                intArrayOf(Color.WHITE, withAlpha(activeColor, 200), Color.TRANSPARENT),
                floatArrayOf(0f, 0.35f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(ox, oy, radius * 0.09f, fillPaint)
            fillPaint.shader = null
        }

        drawCenterReadout(canvas, cx, cy, radius * 1.12f, pal, activeColor, hasData, isDark)
    }

    private fun chargeBandColors(): IntArray = intArrayOf(
        Color.rgb(239, 83, 80),   // 0–25%
        Color.rgb(242, 166, 66),  // 25–50%
        Color.rgb(55, 178, 194),  // 50–75%
        Color.rgb(86, 205, 124)   // 75–100%
    )

    private fun chargeBandColor(percent: Float): Int {
        val colors = chargeBandColors()
        return when {
            percent < 25f -> colors[0]
            percent < 50f -> colors[1]
            percent < 75f -> colors[2]
            else -> colors[3]
        }
    }

    private fun drawBatteryCenter(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        pal: ClassicPalette,
        hasData: Boolean,
        isDark: Boolean
    ) {
        val level = if (hasData) displayValue.coerceIn(0f, 100f) / 100f else 0f
        val color = if (hasData) chargeBandColor(displayValue) else pal.textSecondary
        val bodyW = radius * 0.92f
        val bodyH = radius * 0.48f
        val left = cx - bodyW * 0.5f
        val top = cy - bodyH * 0.40f
        val body = RectF(left, top, left + bodyW, top + bodyH)
        val inset = radius * 0.045f
        val inner = RectF(body.left + inset, body.top + inset, body.right - inset, body.bottom - inset)
        val terminalW = radius * 0.095f
        val terminalH = bodyH * 0.34f
        val terminalCenterY = cy + bodyH * 0.10f
        val terminal = RectF(body.right - 1f, terminalCenterY - terminalH * 0.5f, body.right + terminalW, terminalCenterY + terminalH * 0.5f)

        fillPaint.style = Paint.Style.FILL
        fillPaint.color = if (isDark) Color.argb(195, 10, 16, 24) else Color.argb(215, 235, 238, 240)
        canvas.drawRoundRect(body, radius * 0.08f, radius * 0.08f, fillPaint)
        canvas.drawRoundRect(terminal, radius * 0.035f, radius * 0.035f, fillPaint)

        // Progress fill clipped to the battery body.
        canvas.save()
        val clip = RectF(inner)
        canvas.clipRect(clip)
        val filledRight = inner.left + inner.width() * level
        if (level > 0f) {
            fillPaint.shader = LinearGradient(
                inner.left, inner.top, maxOf(filledRight, inner.left + 1f), inner.bottom,
                intArrayOf(withAlpha(color, 175), color, mixColor(color, Color.WHITE, 0.24f)),
                floatArrayOf(0f, 0.72f, 1f), Shader.TileMode.CLAMP
            )
            canvas.drawRoundRect(RectF(inner.left, inner.top, filledRight, inner.bottom), radius * 0.045f, radius * 0.045f, fillPaint)
            fillPaint.shader = null
        }
        canvas.restore()

        strokePaint.shader = null
        strokePaint.style = Paint.Style.STROKE
        strokePaint.strokeWidth = radius * 0.025f
        strokePaint.color = withAlpha(if (hasData) color else pal.textSecondary, 220)
        canvas.drawRoundRect(body, radius * 0.08f, radius * 0.08f, strokePaint)
        strokePaint.style = Paint.Style.FILL
        canvas.drawRoundRect(terminal, radius * 0.035f, radius * 0.035f, strokePaint)

        textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textPaint.textSize = radius * 0.24f * uiScale.textScale
        textPaint.color = if (level > 0.44f && hasData) Color.WHITE else if (hasData) pal.textPrimary else pal.textSecondary
        val percentText = if (hasData) "${displayValue.toInt()}%" else noDataLabel
        canvas.drawText(percentText, cx, cy + bodyH * 0.10f + textPaint.textSize * 0.36f, textPaint)

        if (subtitle.isNotBlank()) {
            textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textPaint.textSize = (radius * 0.085f * uiScale.textScale).coerceAtLeast(8f)
            textPaint.color = pal.textSecondary
            canvas.drawText(subtitle, cx, cy + radius * 0.48f, textPaint)
        }
        if (isCharging) {
            textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textPaint.textSize = radius * 0.12f
            textPaint.color = color
            canvas.drawText("⚡", cx + bodyW * 0.42f, cy - radius * 0.25f, textPaint)
        }
    }

    private fun drawBipolarPowerGauge(canvas: Canvas, cx: Float, cy: Float, radius: Float, pal: ClassicPalette) {
        strokePaint.style = Paint.Style.STROKE
        val isDark = appTheme == ClassicAppTheme.NIGHT
        val hasData = value != null && hasInitializedValue
        val power = if (hasData) displayValue.coerceIn(-99f, 150f) else 0f
        val activeColor = resolveActiveAccent(pal)
        val pulse = if (power > 45f) (0.5f + 0.5f * sin(SystemClock.uptimeMillis() / 160.0).toFloat()) else 0f

        fillPaint.style = Paint.Style.FILL
        fillPaint.shader = RadialGradient(
            cx, cy, radius * 1.08f,
            intArrayOf(withAlpha(activeColor, if (isDark) (24 + (pulse * 30).toInt()) else 12),
                if (isDark) Color.argb(145, 9, 13, 21) else Color.argb(90, 250, 248, 243), Color.TRANSPARENT),
            floatArrayOf(0.26f, 0.82f, 1f), Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, radius * 1.08f, fillPaint)
        fillPaint.shader = null

        strokePaint.shader = SweepGradient(
            cx, cy,
            if (isDark) intArrayOf(Color.parseColor("#283241"), Color.parseColor("#9AA7B8"), Color.parseColor("#202A38"), Color.parseColor("#8795A8"), Color.parseColor("#283241"))
            else intArrayOf(Color.parseColor("#A5ACB8"), Color.parseColor("#F0F2F5"), Color.parseColor("#929BA8"), Color.parseColor("#E3E7EC"), Color.parseColor("#A5ACB8")),
            floatArrayOf(0f, .25f, .5f, .75f, 1f)
        )
        strokePaint.strokeWidth = radius * .022f
        strokePaint.strokeCap = Paint.Cap.ROUND
        canvas.drawCircle(cx, cy, radius * .965f, strokePaint)
        strokePaint.shader = null
        fillPaint.color = if (isDark) Color.argb(185, 9, 13, 21) else Color.argb(215, 250, 248, 243)
        canvas.drawCircle(cx, cy, radius * .945f, fillPaint)

        val arcR = radius * .82f
        val arcStroke = radius * .072f
        rect.set(cx - arcR, cy - arcR, cx + arcR, cy + arcR)
        strokePaint.strokeCap = Paint.Cap.ROUND
        strokePaint.strokeWidth = arcStroke
        strokePaint.color = if (isDark) Color.argb(135, 36, 46, 62) else Color.argb(70, 50, 60, 75)
        canvas.drawArc(rect, 138f, 264f, false, strokePaint)

        // Green regeneration side and red overload zone (>45 kW).
        val zeroAngle = 270f
        strokePaint.strokeWidth = radius * .019f
        strokePaint.color = withAlpha(pal.regenGreen, if (isDark) 155 else 120)
        canvas.drawArc(rect, 138f, 131.7f, false, strokePaint)
        val warningStart = valueToAngleDeg(45f)
        strokePaint.color = withAlpha(pal.alertRed, if (isDark) 175 else 130)
        canvas.drawArc(rect, warningStart, 402f - warningStart, false, strokePaint)

        // 9 minor strokes between each adjacent numbered value.
        val labels = listOf(-99f, -75f, -50f, -25f, 0f, 30f, 60f, 90f, 120f, 150f)
        val outerT = arcR - arcStroke * .62f
        for (segment in 0 until labels.lastIndex) {
            val from = labels[segment]
            val to = labels[segment + 1]
            for (part in 0..10) {
                if (segment > 0 && part == 0) continue
                val v = from + (to - from) * (part / 10f)
                val angle = valueToAngleDeg(v)
                val rad = Math.toRadians(angle.toDouble())
                val ca = cos(rad).toFloat()
                val sa = sin(rad).toFloat()
                val major = part == 0 || part == 10
                val innerT = outerT - if (major) radius * .088f else radius * .041f
                val tickColor = when {
                    v < 0f -> pal.regenGreen
                    v > 45f -> pal.alertRed
                    else -> pal.modeAccent
                }
                strokePaint.strokeWidth = if (major) radius * .017f else radius * .009f
                strokePaint.color = if (major) withAlpha(tickColor, 220) else withAlpha(tickColor, if (isDark) 132 else 100)
                canvas.drawLine(cx + ca * innerT, cy + sa * innerT, cx + ca * outerT, cy + sa * outerT, strokePaint)
            }
        }
        textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textPaint.textSize = (radius * .078f * uiScale.textScale).coerceAtLeast(8f)
        for (v in labels) {
            val angle = valueToAngleDeg(v)
            val rad = Math.toRadians(angle.toDouble())
            val labelR = radius * .615f
            val color = when {
                v < 0f -> pal.regenGreen
                v > 45f -> pal.alertRed
                else -> pal.textPrimary
            }
            textPaint.color = withAlpha(color, 235)
            val text = if (v > 0f) v.toInt().toString() else v.toInt().toString()
            canvas.drawText(text, cx + cos(rad).toFloat() * labelR, cy + sin(rad).toFloat() * labelR + textPaint.textSize * .34f, textPaint)
        }

        if (hasData) {
            val angle = valueToAngleDeg(power)
            val sweep = angle - zeroAngle
            if (abs(sweep) > .3f) {
                strokePaint.strokeCap = Paint.Cap.ROUND
                strokePaint.strokeWidth = arcStroke * 1.42f
                strokePaint.color = withAlpha(activeColor, if (isDark) 80 else 44)
                canvas.drawArc(rect, zeroAngle, sweep, false, strokePaint)
                strokePaint.strokeWidth = arcStroke * .86f
                strokePaint.color = mixColor(activeColor, Color.WHITE, .22f)
                canvas.drawArc(rect, zeroAngle, sweep, false, strokePaint)
            }
            drawContinuousNeedleTrail(canvas, cx, cy, arcR, arcStroke, radius, angle, activeColor, isDark)
            drawGlowingNeedle(canvas, cx, cy, radius, arcR, angle, activeColor, isDark)
        }
        drawCenterReadout(canvas, cx, cy, radius, pal, activeColor, hasData, isDark)
    }

    private fun drawCompass(canvas: Canvas, cx: Float, cy: Float, radius: Float, pal: ClassicPalette) {
        strokePaint.style = Paint.Style.STROKE
        val isDark = appTheme == ClassicAppTheme.NIGHT
        val hasData = value != null && hasInitializedValue
        val heading = if (hasData) displayValue else 0f
        val gold = Color.parseColor("#D9B978")
        val roseAccent = mixColor(gold, pal.modeAccent, .28f)

        // Layered brushed-metal case and recessed compass face.
        fillPaint.style = Paint.Style.FILL
        fillPaint.shader = RadialGradient(
            cx, cy, radius * 1.04f,
            intArrayOf(withAlpha(roseAccent, if (isDark) 54 else 30),
                if (isDark) Color.rgb(8, 13, 22) else Color.rgb(246, 245, 239),
                if (isDark) Color.rgb(5, 8, 14) else Color.rgb(226, 229, 230)),
            floatArrayOf(0f, .72f, 1f), Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, radius * .98f, fillPaint)
        fillPaint.shader = null

        strokePaint.shader = SweepGradient(
            cx, cy,
            intArrayOf(Color.parseColor("#343D4A"), Color.parseColor("#C1A875"), Color.parseColor("#4B5667"), Color.parseColor("#E0D2B1"), Color.parseColor("#343D4A")),
            floatArrayOf(0f, .24f, .5f, .76f, 1f)
        )
        strokePaint.strokeWidth = radius * .026f
        strokePaint.strokeCap = Paint.Cap.ROUND
        canvas.drawCircle(cx, cy, radius * .955f, strokePaint)
        strokePaint.shader = null
        strokePaint.strokeWidth = radius * .008f
        strokePaint.color = withAlpha(gold, 135)
        canvas.drawCircle(cx, cy, radius * .895f, strokePaint)

        // Fine inner concentric engraving.
        strokePaint.color = withAlpha(if (isDark) Color.WHITE else Color.BLACK, 34)
        strokePaint.strokeWidth = radius * .006f
        canvas.drawCircle(cx, cy, radius * .55f, strokePaint)
        canvas.drawCircle(cx, cy, radius * .48f, strokePaint)

        // Rotating rose: 72 precision marks, eight engraved directions, and an inner halo.
        val ringR = radius * .84f
        canvas.save()
        canvas.rotate(-heading, cx, cy)
        for (deg in 0 until 360 step 5) {
            val isCardinal = deg % 90 == 0
            val isDiagonal = deg % 45 == 0
            val isMajor = deg % 15 == 0
            val rad = Math.toRadians(deg - 90.0)
            val ca = cos(rad).toFloat()
            val sa = sin(rad).toFloat()
            val inner = when {
                isCardinal -> ringR * .76f
                isDiagonal -> ringR * .80f
                isMajor -> ringR * .86f
                else -> ringR * .91f
            }
            strokePaint.strokeCap = Paint.Cap.ROUND
            strokePaint.strokeWidth = when {
                isCardinal -> radius * .022f
                isDiagonal -> radius * .016f
                isMajor -> radius * .010f
                else -> radius * .006f
            }
            strokePaint.color = when {
                deg == 0 -> pal.alertRed
                isCardinal || isDiagonal -> roseAccent
                isDark -> Color.argb(128, 190, 202, 218)
                else -> Color.argb(126, 57, 66, 78)
            }
            canvas.drawLine(cx + ca * inner, cy + sa * inner, cx + ca * ringR, cy + sa * ringR, strokePaint)
        }

        val directions = arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
        for (i in directions.indices) {
            val deg = i * 45f
            val rad = Math.toRadians(deg - 90.0)
            val labelRadius = if (i % 2 == 0) ringR * .66f else ringR * .70f
            textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textPaint.textSize = (if (i % 2 == 0) radius * .12f else radius * .085f).coerceAtLeast(8f)
            textPaint.color = when (i) {
                0 -> pal.alertRed
                2, 4, 6 -> roseAccent
                else -> if (isDark) Color.argb(205, 202, 211, 224) else Color.argb(205, 57, 66, 78)
            }
            canvas.drawText(directions[i], cx + cos(rad).toFloat() * labelRadius,
                cy + sin(rad).toFloat() * labelRadius + textPaint.textSize * .34f, textPaint)
        }

        // Delicate rose petals around the central hub.
        val petalRadius = radius * .42f
        for (deg in 0 until 360 step 90) {
            canvas.save()
            canvas.rotate(deg.toFloat(), cx, cy)
            needlePath.reset()
            needlePath.moveTo(cx, cy - petalRadius)
            needlePath.lineTo(cx - radius * .045f, cy - radius * .07f)
            needlePath.lineTo(cx, cy + radius * .025f)
            needlePath.lineTo(cx + radius * .045f, cy - radius * .07f)
            needlePath.close()
            fillPaint.color = if (deg == 0) pal.alertRed else withAlpha(roseAccent, 190)
            canvas.drawPath(needlePath, fillPaint)
            canvas.restore()
        }
        canvas.restore()

        // Fixed north pointer with a polished, two-tone compass tip.
        needlePath.reset()
        needlePath.moveTo(cx, cy - radius * .96f)
        needlePath.lineTo(cx - radius * .055f, cy - radius * .81f)
        needlePath.lineTo(cx, cy - radius * .845f)
        needlePath.lineTo(cx + radius * .055f, cy - radius * .81f)
        needlePath.close()
        fillPaint.shader = LinearGradient(cx - radius * .055f, cy - radius * .90f, cx + radius * .055f, cy - radius * .81f,
            intArrayOf(Color.WHITE, pal.alertRed, Color.parseColor("#7D2028")), null, Shader.TileMode.CLAMP)
        canvas.drawPath(needlePath, fillPaint)
        fillPaint.shader = null

        // Sapphire-like central glass medallion and live heading readout.
        fillPaint.shader = RadialGradient(cx, cy, radius * .31f,
            intArrayOf(if (isDark) Color.rgb(34, 48, 66) else Color.rgb(250, 249, 244),
                if (isDark) Color.rgb(11, 18, 29) else Color.rgb(226, 230, 231)),
            null, Shader.TileMode.CLAMP)
        canvas.drawCircle(cx, cy, radius * .305f, fillPaint)
        fillPaint.shader = null
        strokePaint.strokeWidth = radius * .012f
        strokePaint.color = withAlpha(roseAccent, 185)
        canvas.drawCircle(cx, cy, radius * .305f, strokePaint)

        textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textPaint.textSize = radius * .245f * uiScale.textScale
        textPaint.color = if (hasData) pal.textPrimary else pal.textSecondary
        canvas.drawText(if (hasData) "${displayValue.toInt()}°" else noDataLabel, cx, cy + textPaint.textSize * .16f, textPaint)
        textPaint.textSize = (radius * .075f * uiScale.textScale).coerceAtLeast(8f)
        textPaint.color = roseAccent
        val bearingName = if (hasData) compassDirection(displayValue) else "HEADING"
        canvas.drawText(bearingName, cx, cy + radius * .22f, textPaint)
        if (subtitle.isNotBlank()) {
            textPaint.textSize = (radius * .065f * uiScale.textScale).coerceAtLeast(7f)
            textPaint.color = pal.textSecondary
            canvas.drawText(subtitle, cx, cy + radius * .43f, textPaint)
        }
    }

    private fun compassDirection(degrees: Float): String {
        val names = arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
        val index = (((degrees + 22.5f) / 45f).toInt() % 8 + 8) % 8
        return names[index]
    }

    private fun drawCenterReadout(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        pal: ClassicPalette,
        activeColor: Int,
        hasData: Boolean,
        isDark: Boolean
    ) {
        val textScale = uiScale.textScale
        if (kind == Kind.CHARGE) {
            drawBatteryCenter(canvas, cx, cy, radius, pal, hasData, isDark)
            return
        }
        val mainStr = if (!hasData) {
            noDataLabel
        } else if (kind == Kind.PEDAL) {
            String.format(Locale.US, "%.1f", displayValue)
        } else {
            kotlin.math.round(displayValue).toInt().toString()
        }

        // Main bold value
        textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textPaint.textSize = (if (hasData) radius * 0.38f else radius * 0.25f) * textScale
        textPaint.color = when {
            !hasData -> pal.textSecondary
            kind == Kind.PEDAL && displayValue < 0f -> mixColor(pal.regenGreen, Color.WHITE, 0.18f)
            alertActive -> mixColor(pal.alertRed, Color.WHITE, 0.20f)
            else -> pal.textPrimary
        }
        canvas.drawText(mainStr, cx, cy + textPaint.textSize * 0.14f, textPaint)

        // Unit label
        if (unitLabel.isNotBlank()) {
            textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textPaint.textSize = (radius * 0.115f * textScale).coerceAtLeast(9.5f)
            textPaint.color = withAlpha(activeColor, 225)
            canvas.drawText(unitLabel, cx, cy + radius * 0.26f, textPaint)
        }

        // Subtitle
        if (subtitle.isNotBlank()) {
            textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textPaint.textSize = (radius * 0.088f * textScale).coerceAtLeast(8.5f)
            textPaint.color = pal.textSecondary
            canvas.drawText(subtitle, cx, cy - radius * 0.26f, textPaint)
        }

        // Status pill at bottom gap (alert pill or regen badge)
        val pillMsg = when {
            alertActive && !alertPillText.isNullOrBlank() -> alertPillText!!
            regenActive && regenLabel.isNotBlank() -> regenLabel
            else -> null
        }
        if (pillMsg != null && radius > 56f) {
            val pillColor = if (alertActive) pal.alertRed else pal.regenGreen
            textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textPaint.textSize = (radius * 0.090f * textScale).coerceAtLeast(9f)
            val tw = textPaint.measureText(pillMsg)
            val ph = textPaint.textSize * 1.95f
            val pw = (tw + radius * 0.24f).coerceAtMost(radius * 1.15f)
            val py = cy + radius * 0.63f
            rect.set(cx - pw * 0.5f, py - ph * 0.5f, cx + pw * 0.5f, py + ph * 0.5f)

            fillPaint.style = Paint.Style.FILL
            fillPaint.color = withAlpha(pillColor, if (isDark) 58 else 38)
            canvas.drawRoundRect(rect, ph * 0.5f, ph * 0.5f, fillPaint)

            strokePaint.shader = null
            strokePaint.strokeWidth = 1.6f
            strokePaint.color = withAlpha(pillColor, 200)
            canvas.drawRoundRect(rect, ph * 0.5f, ph * 0.5f, strokePaint)

            textPaint.color = if (isDark) mixColor(pillColor, Color.WHITE, 0.35f) else pillColor
            canvas.drawText(pillMsg, cx, py + textPaint.textSize * 0.35f, textPaint)
        }
    }
}
