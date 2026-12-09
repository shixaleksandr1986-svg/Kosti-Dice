package ru.kostidice.app

import android.app.Activity
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import kotlin.math.sqrt
import kotlin.random.Random

class MainActivity : Activity(), SensorEventListener {
    private lateinit var diceView: DiceView
    private lateinit var sensorManager: SensorManager
    private var shakeSensor: Sensor? = null
    private var lastShake = 0L
    private val gravity = FloatArray(3)
    private val gravityInitialized = booleanArrayOf(false, false, false)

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
            sqrt(
                event.values[0] * event.values[0] +
                event.values[1] * event.values[1] +
                event.values[2] * event.values[2]
            )
        } else {
            // Убираем постоянную составляющую гравитации из показаний акселерометра.
            val alpha = 0.8f
            for (i in 0..2) {
                if (!gravityInitialized[i]) {
                    gravity[i] = event.values[i]
                    gravityInitialized[i] = true
                } else {
                    gravity[i] = alpha * gravity[i] + (1f - alpha) * event.values[i]
                }
            }
            val x = event.values[0] - gravity[0]
            val y = event.values[1] - gravity[1]
            val z = event.values[2] - gravity[2]
            sqrt(x * x + y * y + z * z)
        }

        val now = System.currentTimeMillis()
        // Срабатываем только на резкое движение, не на обычный наклон телефона.
        if (acceleration > 12.5f && now - lastShake > 1100L) {
            lastShake = now
            rollDice()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun rollDice() {
        diceView.roll()
        val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        if (android.os.Build.VERSION.SDK_INT >= 26) {
            vibrator?.vibrate(VibrationEffect.createOneShot(45, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            vibrator?.vibrate(45)
        }
    }
}

private class DiceView(context: Context, private val onRoll: () -> Unit) : View(context) {
    private val bg = Paint(Paint.ANTI_ALIAS_FLAG)
    private val die = Paint(Paint.ANTI_ALIAS_FLAG)
    private val pip = Paint(Paint.ANTI_ALIAS_FLAG)
    private val text = Paint(Paint.ANTI_ALIAS_FLAG)
    private val button = Paint(Paint.ANTI_ALIAS_FLAG)
    private var first = Random.nextInt(1, 7)
    private var second = Random.nextInt(1, 7)
    private val buttonRect = RectF()

    init {
        bg.color = Color.rgb(13, 35, 29)
        die.color = Color.rgb(250, 248, 239)
        pip.color = Color.rgb(24, 34, 31)
        text.color = Color.WHITE
        text.textAlign = Paint.Align.CENTER
        text.typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD)
        button.color = Color.rgb(213, 160, 65)
        isClickable = true
    }

    fun roll() {
        first = Random.nextInt(1, 7)
        second = Random.nextInt(1, 7)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(bg.color)
        val w = width.toFloat()
        val h = height.toFloat()

        text.textSize = w * 0.095f
        canvas.drawText("КОСТИ", w / 2f, h * 0.17f, text)
        text.textSize = w * 0.042f
        text.alpha = 190
        canvas.drawText("Встряхни телефон или нажми кнопку", w / 2f, h * 0.23f, text)
        text.alpha = 255

        val size = w * 0.30f
        val gap = w * 0.075f
        val total = size * 2f + gap
        val left = (w - total) / 2f
        val top = h * 0.39f
        drawDie(canvas, left, top, size, first)
        drawDie(canvas, left + size + gap, top, size, second)

        buttonRect.set(w * 0.16f, h * 0.72f, w * 0.84f, h * 0.81f)
        canvas.drawRoundRect(buttonRect, w * 0.045f, w * 0.045f, button)
        text.color = Color.rgb(27, 35, 29)
        text.textSize = w * 0.055f
        canvas.drawText("БРОСИТЬ КОСТИ", w / 2f, h * 0.778f, text)
        text.color = Color.WHITE
        text.textSize = w * 0.035f
        text.alpha = 175
        canvas.drawText("Удача любит смелых", w / 2f, h * 0.88f, text)
        text.alpha = 255
    }

    private fun drawDie(canvas: Canvas, x: Float, y: Float, size: Float, value: Int) {
        val rect = RectF(x, y, x + size, y + size)
        canvas.drawRoundRect(rect, size * 0.16f, size * 0.16f, die)
        val c = size / 2f
        val a = size * 0.27f
        val r = size * 0.055f
        val positions = listOf(
            Pair(-a, -a), Pair(a, -a), Pair(-a, a), Pair(a, a),
            Pair(-a, 0f), Pair(a, 0f), Pair(0f, 0f)
        )
        val selected = when (value) {
            1 -> listOf(6)
            2 -> listOf(0, 3)
            3 -> listOf(0, 3, 6)
            4 -> listOf(0, 1, 2, 3)
            5 -> listOf(0, 1, 2, 3, 6)
            else -> listOf(0, 1, 2, 3, 4, 5)
        }
        selected.forEach { index ->
            val p = positions[index]
            canvas.drawCircle(x + c + p.first, y + c + p.second, r, pip)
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
