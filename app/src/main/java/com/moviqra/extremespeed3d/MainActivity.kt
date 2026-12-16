package com.moviqra.extremespeed3d

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.*
import android.widget.*
import android.graphics.Color

class MainActivity : Activity() {
 private lateinit var game: RacingView
 private lateinit var hud: TextView
 private val handler = Handler(Looper.getMainLooper())
 private val refresh = object: Runnable {
  override fun run() {
   if (::game.isInitialized) {
    hud.text = "SPEED ${game.speedKmh} km/h    DISTANCE ${game.distanceMeters} m    SCORE ${game.score}" +
      if (game.isCrashed) "     CRASH! Press RESTART" else ""
   }
   handler.postDelayed(this, 200)
  }
 }
 override fun onCreate(savedInstanceState: Bundle?) {
  super.onCreate(savedInstanceState)
  window.decorView.systemUiVisibility = 5894 or 1024 or 512
  window.addFlags(128)
  game = RacingView(this)
  val root = FrameLayout(this)
  root.addView(game, FrameLayout.LayoutParams(-1,-1))
  hud = TextView(this).apply {
   text = "SPEED 0 km/h    DISTANCE 0 m    SCORE 0"
   setTextColor(Color.WHITE); textSize = 16f; setShadowLayer(5f,2f,2f,Color.BLACK)
   setPadding(16,12,16,12)
  }
  root.addView(hud, FrameLayout.LayoutParams(-2,-2,Gravity.TOP or Gravity.CENTER_HORIZONTAL))
  val steering = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
  steering.addView(control("◀",0), LinearLayout.LayoutParams(78,68).apply { rightMargin=10 })
  steering.addView(control("▶",1), LinearLayout.LayoutParams(78,68))
  root.addView(steering, FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM or Gravity.START).apply { leftMargin=20; bottomMargin=20 })
  val pedals = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
  pedals.addView(control("NITRO",4), LinearLayout.LayoutParams(105,46).apply { bottomMargin=5 })
  pedals.addView(control("BRAKE",3), LinearLayout.LayoutParams(105,46).apply { bottomMargin=5 })
  pedals.addView(control("GAS",2), LinearLayout.LayoutParams(105,52))
  root.addView(pedals, FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM or Gravity.END).apply { rightMargin=20; bottomMargin=20 })
  val restart = Button(this).apply { text="RESTART"; setOnClickListener { game.restart() } }
  root.addView(restart, FrameLayout.LayoutParams(120,48,Gravity.TOP or Gravity.END).apply { topMargin=8; rightMargin=12 })
  setContentView(root)
  handler.post(refresh)
 }
 private fun control(label:String, id:Int) = Button(this).apply {
  text=label; textSize=if(id<2) 24f else 12f; alpha=.85f
  setOnTouchListener { _, e ->
   when(e.action) {
    MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> game.setControl(id,true)
    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> game.setControl(id,false)
   }; true
  }
 }
 override fun onPause(){ super.onPause(); if(::game.isInitialized) game.onPause() }
 override fun onResume(){ super.onResume(); if(::game.isInitialized) game.onResume() }
 override fun onDestroy(){ handler.removeCallbacks(refresh); super.onDestroy() }
}
