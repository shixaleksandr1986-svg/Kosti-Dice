package ru.kostidice.app

import android.animation.ValueAnimator
import android.app.Activity
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.MotionEvent
import android.view.View
import android.view.animation.DecelerateInterpolator
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class MainActivity : Activity(), SensorEventListener {
    private lateinit var diceView: DiceView
    private lateinit var sensorManager: SensorManager
    private var shakeSensor: Sensor? = null
    private var lastShake = 0L
    private val gravity = FloatArray(3)
    private var gravityReady = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        diceView = DiceView(this) { rollDice() }
        setContentView(diceView)
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        shakeSensor = sensorManager.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)
            ?: sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    }

    override fun onResume() {
        super.onResume()
        shakeSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
    }

    override fun onPause() {
        sensorManager.unregisterListener(this)
        super.onPause()
    }

    override fun onSensorChanged(event: SensorEvent) {
        val acceleration = if (event.sensor.type == Sensor.TYPE_LINEAR_ACCELERATION) {
            sqrt(event.values[0] * event.values[0] + event.values[1] * event.values[1] + event.values[2] * event.values[2])
        } else {
            val alpha = 0.82f
            if (!gravityReady) {
                for (i in 0..2) gravity[i] = event.values[i]
                gravityReady = true
                return
            }
            for (i in 0..2) gravity[i] = alpha * gravity[i] + (1f - alpha) * event.values[i]
            val x = event.values[0] - gravity[0]
            val y = event.values[1] - gravity[1]
            val z = event.values[2] - gravity[2]
            sqrt(x * x + y * y + z * z)
        }
        val now = System.currentTimeMillis()
        if (acceleration > 13.0f && now - lastShake > 1000L && !diceView.isRolling()) {
            lastShake = now
            rollDice()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun rollDice() {
        if (!::diceView.isInitialized || isFinishing) return
        diceView.roll()
        try {
            val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            if (Build.VERSION.SDK_INT >= 26) {
                vibrator?.vibrate(VibrationEffect.createOneShot(45, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(45)
            }
        } catch (_: Exception) {
            // Вибрация необязательна: отсутствие поддержки не должно ломать игру.
        }
    }
}

private data class Vec3(val x: Float, val y: Float, val z: Float) {
    operator fun plus(b: Vec3) = Vec3(x + b.x, y + b.y, z + b.z)
    operator fun times(k: Float) = Vec3(x * k, y * k, z * k)
}

private data class DieFace(val normal: Vec3, val u: Vec3, val v: Vec3, val value: Int)

private class DiceView(context: Context, private val onRoll: () -> Unit) : View(context) {
    private val white = Paint(Paint.ANTI_ALIAS_FLAG)
    private val pip = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shadow = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bg = Paint(Paint.ANTI_ALIAS_FLAG)
    private val text = Paint(Paint.ANTI_ALIAS_FLAG)
    private val button = Paint(Paint.ANTI_ALIAS_FLAG)
    private val buttonRect = RectF()

    private var first = Random.nextInt(1, 7)
    private var second = Random.nextInt(1, 7)
    private var angleX = -0.22f
    private var angleY = 0.25f
    private var angleZ = 0f
    private var rolling = false
    private var animator: ValueAnimator? = null

    init {
        white.color = Color.rgb(250, 248, 239)
        white.style = Paint.Style.FILL
        pip.color = Color.rgb(28, 35, 33)
        shadow.color = 0x66000000
        bg.color = Color.rgb(13, 35, 29)
        text.color = Color.WHITE
        text.textAlign = Paint.Align.CENTER
        text.typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD)
        button.color = Color.rgb(213, 160, 65)
        isClickable = true
    }

    fun isRolling() = rolling

    fun roll() {
        if (rolling) return
        first = Random.nextInt(1, 7)
        second = Random.nextInt(1, 7)
        rolling = true
        val startX = angleX
        val startY = angleY
        val startZ = angleZ
        val spinsX = (4 + Random.nextInt(2)) * (if (Random.nextBoolean()) 1f else -1f) * (Math.PI.toFloat() * 2f)
        val spinsY = (4 + Random.nextInt(3)) * (if (Random.nextBoolean()) 1f else -1f) * (Math.PI.toFloat() * 2f)
        val spinsZ = (2 + Random.nextInt(3)) * (if (Random.nextBoolean()) 1f else -1f) * (Math.PI.toFloat() * 2f)
        animator?.cancel()
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 1250L
            interpolator = DecelerateInterpolator(1.7f)
            addUpdateListener {
                val t = it.animatedValue as Float
                angleX = startX + spinsX * (1f - t) - 0.22f * (1f - t)
                angleY = startY + spinsY * (1f - t) + 0.25f * (1f - t)
                angleZ = startZ + spinsZ * (1f - t)
                invalidate()
            }
            addListener(object : android.animation.AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: android.animation.Animator) {
                    angleX = -0.22f
                    angleY = 0.25f
                    angleZ = 0f
                    rolling = false
                    invalidate()
                }
            })
            start()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(bg.color)
        val w = width.toFloat()
        val h = height.toFloat()

        text.textSize = w * 0.095f
        canvas.drawText("КОСТИ", w / 2f, h * 0.15f, text)
        text.textSize = w * 0.041f
        text.alpha = 205
        canvas.drawText(if (rolling) "Кубики катятся..." else "Встряхни телефон или нажми кнопку", w / 2f, h * 0.22f, text)
        text.alpha = 255

        val size = w * 0.34f
        val gap = w * 0.075f
        val total = size * 2f + gap
        val left = (w - total) / 2f
        val top = h * 0.39f
        drawDie(canvas, left + size / 2f, top + size / 2f, size, first, 0)
        drawDie(canvas, left + size + gap + size / 2f, top + size / 2f, size, second, 1)

        buttonRect.set(w * 0.13f, h * 0.73f, w * 0.87f, h * 0.825f)
        canvas.drawRoundRect(buttonRect, w * 0.05f, w * 0.05f, button)
        text.color = Color.rgb(27, 35, 29)
        text.textSize = w * 0.055f
        canvas.drawText(if (rolling) "БРОСАЕМ..." else "БРОСИТЬ КОСТИ", w / 2f, h * 0.792f, text)
        text.color = Color.WHITE
        text.textSize = w * 0.035f
        text.alpha = 175
        canvas.drawText("Удача любит смелых", w / 2f, h * 0.90f, text)
        text.alpha = 255
    }

    private fun drawDie(canvas: Canvas, cx: Float, cy: Float, size: Float, frontValue: Int, index: Int) {
        val scale = size * 0.43f
        val faces = listOf(
            DieFace(Vec3(0f, 0f, 1f), Vec3(1f, 0f, 0f), Vec3(0f, 1f, 0f), frontValue),
            DieFace(Vec3(0f, 0f, -1f), Vec3(-1f, 0f, 0f), Vec3(0f, 1f, 0f), 7 - frontValue),
            DieFace(Vec3(1f, 0f, 0f), Vec3(0f, 0f, -1f), Vec3(0f, 1f, 0f), 2 + index),
            DieFace(Vec3(-1f, 0f, 0f), Vec3(0f, 0f, 1f), Vec3(0f, 1f, 0f), 5 - index),
            DieFace(Vec3(0f, -1f, 0f), Vec3(1f, 0f, 0f), Vec3(0f, 0f, 1f), 3),
            DieFace(Vec3(0f, 1f, 0f), Vec3(1f, 0f, 0f), Vec3(0f, 0f, -1f), 4)
        )

        val ax = angleX
        val ay = angleY
        val az = angleZ
        fun rotate(p: Vec3): Vec3 {
            val x1 = p.x
            val y1 = p.y * cos(ax) - p.z * sin(ax)
            val z1 = p.y * sin(ax) + p.z * cos(ax)
            val x2 = x1 * cos(ay) + z1 * sin(ay)
            val y2 = y1
            val z2 = -x1 * sin(ay) + z1 * cos(ay)
            return Vec3(x2 * cos(az) - y2 * sin(az), x2 * sin(az) + y2 * cos(az), z2)
        }
        fun project(p: Vec3): Pair<Float, Float> {
            val q = rotate(p)
            val perspective = 3.8f / (3.8f - q.z * 0.20f)
            return Pair(cx + q.x * scale * perspective, cy + q.y * scale * perspective)
        }

        canvas.drawOval(RectF(cx - size * 0.46f, cy + size * 0.34f, cx + size * 0.46f, cy + size * 0.52f), shadow)

        val visible = faces.map { face ->
            val n = rotate(face.normal)
            val center = rotate(face.normal)
            Triple(face, n.z, center.z)
        }.filter { it.second > -0.02f }.sortedBy { it.third }

        for ((face, _, _) in visible) {
            val corners = listOf(
                face.normal + face.u * -1f + face.v * -1f,
                face.normal + face.u * 1f + face.v * -1f,
                face.normal + face.u * 1f + face.v * 1f,
                face.normal + face.u * -1f + face.v * 1f
            )
            val path = Path()
            corners.forEachIndexed { i, point ->
                val pt = project(point)
                if (i == 0) path.moveTo(pt.first, pt.second) else path.lineTo(pt.first, pt.second)
            }
            path.close()
            white.color = when {
                face.normal.z > 0f -> Color.rgb(255, 253, 245)
                face.normal.x > 0f -> Color.rgb(220, 220, 207)
                face.normal.y < 0f -> Color.rgb(235, 234, 221)
                else -> Color.rgb(205, 207, 195)
            }
            canvas.drawPath(path, white)

            val spots = pipPositions(face.value)
            val pipRadius = size * 0.027f
            for ((u, v) in spots) {
                val point = face.normal + face.u * u + face.v * v + face.normal * 0.012f
                val pt = project(point)
                canvas.drawCircle(pt.first, pt.second, pipRadius, pip)
            }
        }
    }

    private fun pipPositions(value: Int): List<Pair<Float, Float>> {
        val a = 0.48f
        return when (value) {
            1 -> listOf(0f to 0f)
            2 -> listOf(-a to -a, a to a)
            3 -> listOf(-a to -a, 0f to 0f, a to a)
            4 -> listOf(-a to -a, a to -a, -a to a, a to a)
            5 -> listOf(-a to -a, a to -a, 0f to 0f, -a to a, a to a)
            else -> listOf(-a to -a, a to -a, -a to 0f, a to 0f, -a to a, a to a)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_UP) {
            if (buttonRect.contains(event.x, event.y)) onRoll()
            performClick()
            return true
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }
}
