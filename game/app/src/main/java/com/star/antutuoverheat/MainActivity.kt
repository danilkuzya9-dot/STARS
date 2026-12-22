package com.star.antutuoverheat

import android.app.Activity
import android.os.Bundle
import android.graphics.*
import android.view.MotionEvent
import android.view.View
import android.content.Context
import android.os.Handler
import android.os.Looper
import kotlin.math.max

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(15, 9, 27)
        window.navigationBarColor = Color.rgb(15, 9, 27)
        setContentView(GameView(this))
    }
}

private class GameView(ctx: Context) : View(ctx) {
    private val p = Paint(3)
    private val h = Handler(Looper.getMainLooper())
    private var temp = 32f
    private var score = 0
    private var power = 100f
    private var coolerPower = 55f
    private var heatPower = 55f
    private var running = false
    private var exploded = false
    private var last = System.currentTimeMillis()

    private val tick = object : Runnable {
        override fun run() {
            val now = System.currentTimeMillis()
            val dt = ((now - last) / 1000f).coerceAtMost(0.2f)
            last = now
            if (running && !exploded) {
                val heating = 0.25f + heatPower / 100f * 5.2f
                val cooling = coolerPower / 100f * 4.4f
                temp = (temp + (heating - cooling) * dt).coerceIn(20f, 100f)
                if (temp > 78f) {
                    power = max(20f, power - (temp - 76f) * 0.18f * dt)
                } else {
                    power = (power + 8f * dt).coerceAtMost(100f)
                }
                score = max(0, score + ((power / 100f * 38f) * dt).toInt())
                if (temp >= 100f) { exploded = true; running = false }
            }
            invalidate()
            h.postDelayed(this, 100)
        }
    }

    init { isClickable = true; h.post(tick) }

    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        val w = width.toFloat()
        val s = height.toFloat()
        c.drawColor(Color.rgb(17, 10, 30))
        p.typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
        p.color = Color.rgb(195, 115, 255); p.textSize = 27f
        c.drawText("ANTUTU OVERHEAT", 24f, 42f, p)
        p.typeface = Typeface.DEFAULT; p.color = Color.LTGRAY; p.textSize = 12f
        c.drawText("POCO X3 PRO  •  SIMULATOR", 25f, 63f, p)

        // Front view of a POCO X3 Pro-style phone.
        val phoneW = w * 0.43f
        val phoneH = 190f
        val left = (w - phoneW) / 2f
        val top = 82f
        p.color = Color.rgb(8, 8, 12)
        c.drawRoundRect(left - 7, top - 7, left + phoneW + 7, top + phoneH + 7, 27f, 27f, p)
        p.color = Color.rgb(70, 65, 80)
        c.drawRoundRect(left, top, left + phoneW, top + phoneH, 22f, 22f, p)
        p.color = Color.rgb(25, 17, 39)
        c.drawRoundRect(left + 5, top + 5, left + phoneW - 5, top + phoneH - 5, 18f, 18f, p)
        p.color = Color.BLACK
        c.drawCircle(left + phoneW / 2, top + 12, 4.5f, p)
        p.color = Color.rgb(160, 90, 225)
        c.drawRoundRect(left + 13, top + 28, left + phoneW - 13, top + phoneH - 20, 12f, 12f, p)
        p.color = Color.WHITE; p.textSize = 15f; p.typeface = Typeface.DEFAULT_BOLD
        val label = "POCO"
        c.drawText(label, w / 2 - p.measureText(label) / 2, top + 78, p)
        p.textSize = 10f; p.typeface = Typeface.DEFAULT
        val model = "X3 PRO"
        c.drawText(model, w / 2 - p.measureText(model) / 2, top + 96, p)
        p.color = if (temp > 80) Color.RED else Color.rgb(255, 190, 80)
        c.drawCircle(w / 2, top + 125, 17f, p)
        p.color = Color.WHITE; p.textSize = 12f
        c.drawText("${temp.toInt()}°", w / 2 - 13, top + 129, p)

        val infoTop = 292f
        p.color = Color.WHITE; p.textSize = 16f; p.typeface = Typeface.DEFAULT_BOLD
        c.drawText("CPU TEMPERATURE", 25f, infoTop, p)
        p.textSize = 31f; p.color = if (temp > 80) Color.RED else Color.rgb(225, 190, 255)
        c.drawText("${temp.toInt()}°C", 25f, infoTop + 38, p)
        p.color = Color.rgb(60, 45, 75)
        c.drawRoundRect(25f, infoTop + 49, w - 25f, infoTop + 62, 7f, 7f, p)
        p.color = if (temp > 80) Color.RED else Color.rgb(175, 85, 255)
        c.drawRoundRect(25f, infoTop + 49, 25f + (w - 50f) * temp / 100f, infoTop + 62, 7f, 7f, p)
        p.color = Color.WHITE; p.textSize = 15f
        c.drawText("POWER  ${power.toInt()}%", 25f, infoTop + 91, p)
        c.drawText("SCORE  $score", w / 2 + 5, infoTop + 91, p)

        val heatY = s - 238f
        val coolY = s - 166f
        drawSlider(c, 25f, heatY, w - 25f, heatPower, "HEAT POWER")
        drawSlider(c, 25f, coolY, w - 25f, coolerPower, "COOLER POWER")
        button(c, 25f, s - 92f, w - 25f, s - 30f,
            if (running) "STOP BENCHMARK" else "START BENCHMARK",
            if (running) Color.rgb(175, 65, 75) else Color.rgb(135, 65, 220))

        if (exploded) {
            p.color = Color.argb(220, 0, 0, 0); c.drawRect(0f, 0f, w, s, p)
            p.color = Color.RED; p.textSize = 40f; p.typeface = Typeface.DEFAULT_BOLD
            c.drawText("BOOM!", w / 2 - 75, s / 2 - 25, p)
            p.color = Color.WHITE; p.textSize = 16f
            c.drawText("POCO X3 PRO OVERHEATED", w / 2 - 105, s / 2 + 10, p)
            button(c, w / 2 - 105, s / 2 + 38, w / 2 + 105, s / 2 + 98, "PLAY AGAIN", Color.rgb(135, 65, 220))
        }
    }

    private fun drawSlider(c: Canvas, l: Float, y: Float, r: Float, value: Float, title: String) {
        p.typeface = Typeface.DEFAULT_BOLD; p.textSize = 13f; p.color = Color.WHITE
        c.drawText(title, l, y, p)
        p.typeface = Typeface.DEFAULT; p.textSize = 12f
        val v = "${value.toInt()}%"
        c.drawText(v, r - p.measureText(v), y, p)
        p.color = Color.rgb(60, 45, 75)
        c.drawRoundRect(l, y + 10, r, y + 22, 7f, 7f, p)
        p.color = Color.rgb(170, 85, 245)
        c.drawRoundRect(l, y + 10, l + (r - l) * value / 100f, y + 22, 7f, 7f, p)
        p.color = Color.WHITE
        c.drawCircle(l + (r - l) * value / 100f, y + 16, 9f, p)
    }

    private fun button(c: Canvas, l: Float, t: Float, r: Float, b: Float, label: String, color: Int) {
        p.color = color; c.drawRoundRect(l, t, r, b, 18f, 18f, p)
        p.color = Color.WHITE; p.textSize = 16f; p.typeface = Typeface.DEFAULT_BOLD
        val tw = p.measureText(label)
        c.drawText(label, (l + r - tw) / 2, (t + b) / 2 + 6, p)
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.action != MotionEvent.ACTION_UP && e.action != MotionEvent.ACTION_MOVE) return true
        val y = e.y
        val s = height.toFloat()
        val x = e.x
        val heatY = s - 238f
        val coolY = s - 166f
        if (exploded) {
            if (e.action == MotionEvent.ACTION_UP && y in (s / 2 + 38)..(s / 2 + 98)) {
                temp = 32f; score = 0; power = 100f; exploded = false; running = false
            }
        } else if (y in (heatY - 13)..(heatY + 27)) {
            heatPower = ((x - 25f) / (width - 50f) * 100f).coerceIn(0f, 100f)
        } else if (y in (coolY - 13)..(coolY + 27)) {
            coolerPower = ((x - 25f) / (width - 50f) * 100f).coerceIn(0f, 100f)
        } else if (e.action == MotionEvent.ACTION_UP && y in (s - 92f)..(s - 30f)) {
            running = !running
            last = System.currentTimeMillis()
        }
        invalidate()
        return true
    }
}
