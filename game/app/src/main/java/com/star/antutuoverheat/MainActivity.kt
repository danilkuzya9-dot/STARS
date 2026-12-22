package com.star.antutuoverheat

import android.app.Activity
import android.os.Bundle
import android.graphics.*
import android.view.MotionEvent
import android.view.View
import android.content.Context
import android.os.Handler
import android.os.Looper
import kotlin.math.*
import kotlin.random.Random

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(10, 8, 20)
        window.navigationBarColor = Color.rgb(10, 8, 20)
        setContentView(GameView(this))
    }
}

private data class Shard(var x: Float, var y: Float, var vx: Float, var vy: Float, var size: Float, var angle: Float, var spin: Float, var color: Int)

private class GameView(ctx: Context) : View(ctx) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val h = Handler(Looper.getMainLooper())
    private var temp = 32f
    private var score = 0
    private var power = 100f
    private var cooler = 55f
    private var heat = 55f
    private var running = false
    private var exploded = false
    private var flash = 0f
    private var elapsed = 0f
    private var last = System.currentTimeMillis()
    private val shards = mutableListOf<Shard>()
    private var heatTrack = RectF()
    private var coolTrack = RectF()
    private var startButton = RectF()
    private var resetButton = RectF()
    private val purple = Color.rgb(174, 91, 255)

    private val tick = object : Runnable {
        override fun run() {
            val now = System.currentTimeMillis()
            val dt = ((now - last) / 1000f).coerceIn(0f, .05f)
            last = now
            elapsed += dt
            if (running && !exploded) {
                val warming = .35f + heat / 100f * 6.0f
                val cooling = cooler / 100f * 4.7f
                temp = (temp + (warming - cooling) * dt).coerceIn(20f, 100f)
                if (temp > 72f) power = max(18f, power - (temp - 70f) * .28f * dt)
                else power = (power + 10f * dt).coerceAtMost(100f)
                score += (power * .42f * dt).toInt()
                if (temp >= 100f) explode()
            }
            if (exploded) {
                flash = max(0f, flash - dt * 2.4f)
                shards.forEach {
                    it.x += it.vx * dt
                    it.y += it.vy * dt
                    it.vy += 520f * dt
                    it.angle += it.spin * dt
                }
            }
            invalidate()
            h.postDelayed(this, 32)
        }
    }

    init { isClickable = true; h.post(tick) }

    private fun explode() {
        exploded = true
        running = false
        flash = 1f
        shards.clear()
        val cx = width / 2f
        val cy = height * .32f
        val colors = intArrayOf(Color.rgb(26,24,34), Color.rgb(85,77,100), Color.rgb(175,115,235), Color.rgb(80,180,255), Color.LTGRAY)
        repeat(30) {
            val a = Random.nextFloat() * Math.PI.toFloat() * 2f
            val speed = 180f + Random.nextFloat() * 570f
            shards.add(Shard(cx, cy, cos(a) * speed, sin(a) * speed - 130f,
                7f + Random.nextFloat() * 24f, Random.nextFloat() * 360f,
                -480f + Random.nextFloat() * 960f, colors.random()))
        }
    }

    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        val w = width.toFloat()
        val hh = height.toFloat()
        c.drawColor(Color.rgb(10, 8, 20))
        // soft ambient glow
        p.shader = RadialGradient(w/2, hh*.27f, w*.62f, intArrayOf(Color.argb(55,112,45,190), Color.TRANSPARENT), null, Shader.TileMode.CLAMP)
        c.drawRect(0f,0f,w,hh,p); p.shader = null

        p.color = Color.WHITE; p.textSize = 23f; p.typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
        c.drawText("OVERHEAT LAB", 22f, 39f, p)
        p.color = Color.rgb(170,155,190); p.textSize = 10f; p.typeface = Typeface.DEFAULT_BOLD
        c.drawText("POCO X3 PRO  /  DEVICE STRESS SIMULATOR", 23f, 57f, p)

        val phoneW = min(w*.47f, 205f)
        val phoneH = min(hh*.355f, 315f)
        val left = (w-phoneW)/2f
        val top = 72f
        if (!exploded) drawPhone(c,left,top,phoneW,phoneH)
        else drawShards(c)

        // status pill
        p.color = if (exploded) Color.rgb(110,25,35) else if(temp>80) Color.rgb(100,50,20) else Color.rgb(38,25,55)
        c.drawRoundRect(22f, top+phoneH+13f, w-22f, top+phoneH+43f, 15f,15f,p)
        p.color = if(exploded) Color.rgb(255,110,110) else if(temp>80) Color.rgb(255,190,90) else Color.rgb(205,170,255)
        p.textSize=11f; p.typeface=Typeface.DEFAULT_BOLD
        val state = if(exploded) "DEVICE DESTROYED" else if(temp>80) "THERMAL THROTTLING" else if(running) "BENCHMARK RUNNING" else "READY TO TEST"
        c.drawText(state, 34f, top+phoneH+33f,p)

        val infoY = top+phoneH+76f
        p.color=Color.WHITE; p.textSize=12f; p.typeface=Typeface.DEFAULT_BOLD
        c.drawText("TEMPERATURE",22f,infoY,p)
        p.textSize=25f; p.color=if(temp>=80) Color.rgb(255,91,91) else Color.rgb(225,200,255)
        c.drawText("${temp.toInt()}°C",22f,infoY+29f,p)
        p.color=Color.rgb(190,175,205); p.textSize=11f; p.typeface=Typeface.DEFAULT
        c.drawText("SCORE  ${score}",w-125f,infoY+1f,p)
        c.drawText("PERFORMANCE  ${power.toInt()}%",w-125f,infoY+20f,p)
        p.color=Color.rgb(52,42,66); c.drawRoundRect(22f,infoY+39f,w-22f,infoY+48f,6f,6f,p)
        p.color=if(temp>=80) Color.rgb(245,75,70) else purple
        c.drawRoundRect(22f,infoY+39f,22f+(w-44f)*temp/100f,infoY+48f,6f,6f,p)

        val controlsY = hh-178f
        drawSlider(c,22f,controlsY,w-22f,heat,"HEAT POWER",heatTrack)
        drawSlider(c,22f,controlsY+55f,w-22f,cooler,"COOLER POWER",coolTrack)
        startButton.set(22f,hh-58f,w-22f,hh-14f)
        p.color=if(running) Color.rgb(155,55,70) else purple
        c.drawRoundRect(startButton,16f,16f,p)
        p.color=Color.WHITE; p.textSize=14f; p.typeface=Typeface.DEFAULT_BOLD
        val label=if(running) "STOP TEST" else "START BENCHMARK"
        c.drawText(label,w/2-p.measureText(label)/2,hh-31f,p)

        if(exploded) {
            p.color=Color.argb(170,5,3,10); c.drawRect(0f,0f,w,hh,p)
            p.color=Color.rgb(255,75,65); p.textSize=37f; p.typeface=Typeface.create("sans-serif-black",Typeface.BOLD)
            val boom="KABOOM!"
            c.drawText(boom,w/2-p.measureText(boom)/2,hh*.64f,p)
            p.color=Color.WHITE; p.textSize=13f; p.typeface=Typeface.DEFAULT_BOLD
            val sub="POCO X3 PRO OVERHEATED"
            c.drawText(sub,w/2-p.measureText(sub)/2,hh*.64f+24f,p)
            resetButton.set(w/2-100f,hh*.64f+43f,w/2+100f,hh*.64f+94f)
            p.color=purple; c.drawRoundRect(resetButton,15f,15f,p)
            p.color=Color.WHITE; p.textSize=14f
            val again="REBUILD PHONE"
            c.drawText(again,w/2-p.measureText(again)/2,resetButton.centerY()+5f,p)
            if(flash>0f) { p.color=Color.argb((flash*150).toInt(),255,220,170); c.drawRect(0f,0f,w,hh,p) }
        }
    }

    private fun blend(a:Int,b:Int,f:Float):Int { val q=f.coerceIn(0f,1f); return Color.rgb((Color.red(a)+(Color.red(b)-Color.red(a))*q).toInt(),(Color.green(a)+(Color.green(b)-Color.green(a))*q).toInt(),(Color.blue(a)+(Color.blue(b)-Color.blue(a))*q).toInt()) }\n\n    private fun drawPhone(c:Canvas,l:Float,t:Float,pw:Float,ph:Float) {
        // Rear shell peeking behind the front: curved frame, chroma strip and quad camera.
        p.color=Color.rgb(66,72,91)
        c.save(); c.rotate(7f,l+pw*.56f,t+ph*.5f)
        c.drawRoundRect(l+pw*.24f,t+8f,l+pw+13f,t+ph-5f,25f,25f,p)
        p.color=Color.rgb(36,47,70); c.drawRoundRect(l+pw*.27f,t+12f,l+pw+9f,t+ph-9f,22f,22f,p)
        p.color=Color.rgb(100,135,180); c.drawRoundRect(l+pw*.58f,t+12f,l+pw*.77f,t+ph-9f,10f,10f,p)
        p.color=Color.rgb(12,15,23); c.drawRoundRect(l+pw*.31f,t+22f,l+pw*.60f,t+ph*.31f,15f,15f,p)
        repeat(4) { i -> p.color=Color.rgb(80,90,110); c.drawCircle(l+pw*(.37f+(i%2)*.105f),t+ph*(.10f+(i/2)*.105f),pw*.035f,p) }
        p.color=Color.WHITE; p.textSize=11f; p.typeface=Typeface.DEFAULT_BOLD
        c.drawText("POCO",l+pw*.38f,t+ph*.56f,p)
        c.restore()

        // Front glass and aluminium frame.
        p.color=Color.rgb(115,119,135); c.drawRoundRect(l-4,t-4,l+pw+4,t+ph+4,27f,27f,p)
        p.color=Color.rgb(5,6,11); c.drawRoundRect(l,t,l+pw,t+ph,24f,24f,p)
        p.color=Color.rgb(18,15,28); c.drawRoundRect(l+5,t+5,l+pw-5,t+ph-5,20f,20f,p)
        // Screen heat gradient
        val heatLevel = ((temp - 25f) / 75f).coerceIn(0f, 1f)
        val coolColor = Color.rgb(53, 26, 82)
        val warmColor = Color.rgb(170, 55, 35)
        val hotColor = Color.rgb(255, 75, 20)
        val screenColor = if (heatLevel < .5f) blend(coolColor, warmColor, heatLevel * 2f) else blend(warmColor, hotColor, (heatLevel - .5f) * 2f)
        p.shader=LinearGradient(l,t,l+pw,t+ph,intArrayOf(screenColor,Color.rgb(14,17,35),blend(Color.rgb(32,13,48),screenColor,.55f)),null,Shader.TileMode.CLAMP)
        c.drawRoundRect(l+8,t+8,l+pw-8,t+ph-8,17f,17f,p); p.shader=null
        // centered punch-hole camera and earpiece
        p.color=Color.BLACK; c.drawCircle(l+pw/2,t+13f,5.5f,p)
        p.color=Color.rgb(60,60,72); c.drawRoundRect(l+pw/2-12,t+4,l+pw/2+12,t+6,2f,2f,p)
        p.color=Color.argb(35,255,255,255); c.drawRoundRect(l+12,t+36,l+pw-12,t+ph-25,12f,12f,p)
        p.color=Color.WHITE; p.textSize=15f; p.typeface=Typeface.DEFAULT_BOLD
        val brand="POCO"; c.drawText(brand,l+pw/2-p.measureText(brand)/2,t+ph*.44f,p)
        p.color=Color.rgb(210,190,235); p.textSize=10f; p.typeface=Typeface.DEFAULT
        val model="X3 PRO"; c.drawText(model,l+pw/2-p.measureText(model)/2,t+ph*.44f+16f,p)
        p.color=if(temp>80) Color.rgb(255,85,65) else Color.rgb(255,175,80)
        c.drawCircle(l+pw/2,t+ph*.68f,15f,p)
        p.color=Color.WHITE; p.textSize=11f
        val degree="${temp.toInt()}°"; c.drawText(degree,l+pw/2-p.measureText(degree)/2,t+ph*.68f+4f,p)
        // right-side volume and power buttons
        p.color=Color.rgb(150,150,165)
        c.drawRoundRect(l+pw-1,t+ph*.22f,l+pw+4,t+ph*.34f,3f,3f,p)
        c.drawRoundRect(l+pw-1,t+ph*.39f,l+pw+4,t+ph*.49f,3f,3f,p)
        // warm edge glow
        if(temp>40) { val glow=((temp-40)*3.2f).toInt().coerceIn(0,190); p.color=Color.argb(glow,255,(210- temp*1.8f).toInt().coerceIn(35,180),25); p.style=Paint.Style.STROKE; p.strokeWidth=3f+heatLevel*5f; c.drawRoundRect(l-2,t-2,l+pw+2,t+ph+2,25f,25f,p); p.style=Paint.Style.FILL }
    }

    private fun drawShards(c:Canvas) {
        shards.forEach { sh ->
            c.save(); c.rotate(sh.angle,sh.x,sh.y)
            p.color=sh.color
            val path=Path()
            path.moveTo(sh.x-sh.size,sh.y-sh.size*.45f)
            path.lineTo(sh.x+sh.size*.8f,sh.y-sh.size*.6f)
            path.lineTo(sh.x+sh.size*.45f,sh.y+sh.size)
            path.lineTo(sh.x-sh.size*.65f,sh.y+sh.size*.55f)
            path.close(); c.drawPath(path,p)
            p.color=Color.argb(100,255,255,255); p.style=Paint.Style.STROKE; p.strokeWidth=1f; c.drawPath(path,p); p.style=Paint.Style.FILL
            c.restore()
        }
        // smoke puffs
        repeat(7) { i ->
            p.color=Color.argb(22,190,180,205)
            val x=width*.5f+sin(elapsed*1.3f+i)*width*.22f
            val y=height*.22f-((elapsed*25+i*29)%150)
            c.drawCircle(x,y,18f+i*4f,p)
        }
    }

    private fun drawSlider(c:Canvas,l:Float,y:Float,r:Float,v:Float,label:String,track:RectF) {
        p.color=Color.WHITE; p.textSize=11f; p.typeface=Typeface.DEFAULT_BOLD
        c.drawText(label,l,y,p)
        p.color=Color.rgb(185,165,205); p.typeface=Typeface.DEFAULT; p.textSize=11f
        val value="${v.toInt()}%"
        c.drawText(value,r-p.measureText(value),y,p)
        track.set(l,y+9f,r,y+19f)
        p.color=Color.rgb(48,38,61); c.drawRoundRect(track,6f,6f,p)
        p.color=purple; c.drawRoundRect(l,y+9f,l+(r-l)*v/100f,y+19f,6f,6f,p)
        p.color=Color.WHITE; c.drawCircle(l+(r-l)*v/100f,y+14f,8f,p)
    }

    override fun onTouchEvent(e:MotionEvent):Boolean {
        if(e.action!=MotionEvent.ACTION_DOWN && e.action!=MotionEvent.ACTION_MOVE && e.action!=MotionEvent.ACTION_UP) return true
        val x=e.x; val y=e.y
        if(exploded) {
            if(e.action==MotionEvent.ACTION_UP && resetButton.contains(x,y)) {
                temp=32f; score=0; power=100f; exploded=false; running=false; shards.clear(); heat=55f; cooler=55f
            }
        } else if(heatTrack.contains(x,y) || (y in (heatTrack.top-12)..(heatTrack.bottom+12))) {
            heat=((x-heatTrack.left)/heatTrack.width()*100f).coerceIn(0f,100f)
        } else if(coolTrack.contains(x,y) || (y in (coolTrack.top-12)..(coolTrack.bottom+12))) {
            cooler=((x-coolTrack.left)/coolTrack.width()*100f).coerceIn(0f,100f)
        } else if(e.action==MotionEvent.ACTION_UP && startButton.contains(x,y)) {
            running=!running; last=System.currentTimeMillis()
        }
        invalidate()
        return true
    }
}
