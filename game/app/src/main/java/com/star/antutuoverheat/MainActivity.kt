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
        window.statusBarColor = Color.rgb(20,12,35)
        window.navigationBarColor = Color.rgb(20,12,35)
        setContentView(GameView(this))
    }
}
private class GameView(ctx: Context) : View(ctx) {
    private val p=Paint(3)
    private val h=Handler(Looper.getMainLooper())
    private var temp=32f; private var score=0; private var power=100f
    private var cooler=false; private var running=false; private var exploded=false
    private var last=System.currentTimeMillis()
    private val tick=object:Runnable { override fun run() {
        val now=System.currentTimeMillis(); val dt=((now-last)/1000f).coerceAtMost(0.2f); last=now
        if(running && !exploded) {
            temp += if(cooler) 0.65f*dt else 2.7f*dt
            if(temp>78) { power=max(25f,power-12f*dt); score=max(0,score-(8*dt).toInt()) }
            score += if(cooler) (10*dt).toInt() else (30*dt).toInt()
            if(temp>=100) { temp=100f; exploded=true; running=false }
        }
        invalidate(); h.postDelayed(this,100)
    } }
    init { isClickable=true; h.post(tick) }
    override fun onDraw(c:Canvas) {
        super.onDraw(c); val w=width.toFloat(); val s=height.toFloat(); c.drawColor(Color.rgb(17,10,30))
        p.color=Color.rgb(180,90,255); p.textSize=30f; p.typeface=Typeface.create("sans-serif-black",Typeface.BOLD); c.drawText("ANTUTU",w/2-75,65f,p)
        p.textSize=20f; p.color=Color.WHITE; c.drawText("OVERHEAT",w/2-55,92f,p)
        p.color=Color.rgb(42,30,58); c.drawRoundRect(25f,125f,w-25,330f,24f,24f,p)
        p.color=Color.rgb(105,65,150); c.drawRoundRect(w/2-55,155f,w/2+55,285f,24f,24f,p)
        p.color=Color.rgb(220,190,255); c.drawRoundRect(w/2-38,172f,w/2+38,267f,14f,14f,p)
        p.color=Color.rgb(25,18,38); c.drawCircle(w/2,220f,22f,p); p.color=Color.rgb(190,100,255); c.drawCircle(w/2,220f,12f,p)
        p.color=Color.WHITE; p.textSize=17f; c.drawText("CPU TEMPERATURE",35f,375f,p)
        p.textSize=38f; p.typeface=Typeface.DEFAULT_BOLD; p.color=if(temp>80) Color.RED else Color.rgb(220,190,255); c.drawText("${temp.toInt()}°C",35f,420f,p)
        p.color=Color.rgb(60,45,75); c.drawRoundRect(35f,438f,w-35,455f,9f,9f,p)
        p.color=if(temp>80) Color.RED else Color.rgb(170,80,255); c.drawRoundRect(35f,438f,35f+(w-70)*temp/100f,455f,9f,9f,p)
        p.color=Color.WHITE; p.textSize=17f; c.drawText("POWER  ${power.toInt()}%",35f,500f,p); c.drawText("SCORE  $score",35f,535f,p)
        button(c,35f,s-230,w-35,s-165,if(running) "BENCHMARK RUNNING..." else "START BENCHMARK",Color.rgb(135,65,220))
        button(c,35f,s-145,w-35,s-80,if(cooler) "COOLER: ON" else "TURBO COOLER: OFF",if(cooler) Color.rgb(20,145,190) else Color.rgb(55,105,145))
        p.color=Color.LTGRAY; p.textSize=13f; c.drawText("Keep it cool. Don't let the chip hit 100°C.",35f,s-35,p)
        if(exploded) {
            p.color=Color.argb(210,0,0,0); c.drawRect(0f,0f,w,s,p)
            p.color=Color.RED; p.textSize=42f; p.typeface=Typeface.DEFAULT_BOLD; c.drawText("BOOM!",w/2-75,s/2-20,p)
            p.color=Color.WHITE; p.textSize=18f; c.drawText("PHONE OVERHEATED",w/2-92,s/2+18,p)
            button(c,w/2-100,s/2+55,w/2+100,s/2+115,"PLAY AGAIN",Color.rgb(135,65,220))
        }
    }
    private fun button(c:Canvas,l:Float,t:Float,r:Float,b:Float,label:String,color:Int) {
        p.color=color; c.drawRoundRect(l,t,r,b,18f,18f,p); p.color=Color.WHITE; p.textSize=16f; p.typeface=Typeface.DEFAULT_BOLD
        val tw=p.measureText(label); c.drawText(label,(l+r-tw)/2,(t+b)/2+6,p)
    }
    override fun onTouchEvent(e:MotionEvent):Boolean {
        if(e.action!=MotionEvent.ACTION_UP) return true
        val y=e.y; val s=height.toFloat()
        if(exploded && y in (s/2+55)..(s/2+115)) { temp=32f; score=0; power=100f; exploded=false; running=false }
        else if(y in (s-230)..(s-165)) { if(!exploded) { running=!running; last=System.currentTimeMillis() } }
        else if(y in (s-145)..(s-80)) cooler=!cooler
        invalidate(); return true
    }
}
