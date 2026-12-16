package com.moviqra.extremespeed3d

import android.content.Context
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.abs
import kotlin.random.Random

class RacingView(c: Context): GLSurfaceView(c) {
 private val game = RacerRenderer()
 val speedKmh get() = game.speedKmh
 val distanceMeters get() = game.distanceMeters
 val score get() = game.score
 val isCrashed get() = game.crashed
 init { setEGLContextClientVersion(2); setRenderer(game); renderMode=RENDERMODE_CONTINUOUSLY }
 fun setControl(id:Int, down:Boolean)=game.control(id,down)
 fun restart()=game.restart()
}

private class RacerRenderer: GLSurfaceView.Renderer {
 @Volatile private var left=false
 @Volatile private var right=false
 @Volatile private var gas=false
 @Volatile private var brake=false
 @Volatile private var nitro=false
 @Volatile var crashed=false; private set
 @Volatile var speedKmh=0; private set
 @Volatile var distanceMeters=0; private set
 @Volatile var score=0; private set
 private var x=0f
 private var speed=0f
 private var distance=0f
 private var last=0L
 private var program=0
 private var aPos=0
 private var uMvp=0
 private var uColor=0
 private val proj=FloatArray(16)
 private val view=FloatArray(16)
 private val vp=FloatArray(16)
 private val model=FloatArray(16)
 private val mvp=FloatArray(16)
 private lateinit var vertices:FloatBuffer
 private val traffic=MutableList(5){ Traffic(lane(),-14f-it*13f,color()) }

 fun control(id:Int,v:Boolean){ when(id){0->left=v;1->right=v;2->gas=v;3->brake=v;4->nitro=v} }
 fun restart(){ crashed=false;x=0f;speed=0f;distance=0f;distanceMeters=0;score=0
  traffic.forEachIndexed{i,t->t.x=lane();t.z=-14f-i*13f} }

 override fun onSurfaceCreated(gl:GL10?,cfg:EGLConfig?){
  GLES20.glClearColor(.42f,.72f,.94f,1f); GLES20.glEnable(GLES20.GL_DEPTH_TEST)
  val vs="uniform mat4 uMVP; attribute vec3 aPosition; void main(){gl_Position=uMVP*vec4(aPosition,1.0);}"
  val fs="precision mediump float; uniform vec4 uColor; void main(){gl_FragColor=uColor;}"
  program=GLES20.glCreateProgram()
  val v=shader(GLES20.GL_VERTEX_SHADER,vs); val f=shader(GLES20.GL_FRAGMENT_SHADER,fs)
  GLES20.glAttachShader(program,v);GLES20.glAttachShader(program,f);GLES20.glLinkProgram(program)
  aPos=GLES20.glGetAttribLocation(program,"aPosition")
  uMvp=GLES20.glGetUniformLocation(program,"uMVP")
  uColor=GLES20.glGetUniformLocation(program,"uColor")
  val p=floatArrayOf(
   -.5f,-.5f,.5f, .5f,-.5f,.5f, .5f,.5f,.5f, -.5f,-.5f,.5f, .5f,.5f,.5f, -.5f,.5f,.5f,
   .5f,-.5f,-.5f, -.5f,-.5f,-.5f, -.5f,.5f,-.5f, .5f,-.5f,-.5f, -.5f,.5f,-.5f, .5f,.5f,-.5f,
   -.5f,-.5f,-.5f, -.5f,-.5f,.5f, -.5f,.5f,.5f, -.5f,-.5f,-.5f, -.5f,.5f,.5f, -.5f,.5f,-.5f,
   .5f,-.5f,.5f, .5f,-.5f,-.5f, .5f,.5f,-.5f, .5f,-.5f,.5f, .5f,.5f,-.5f, .5f,.5f,.5f,
   -.5f,.5f,.5f, .5f,.5f,.5f, .5f,.5f,-.5f, -.5f,.5f,.5f, .5f,.5f,-.5f, -.5f,.5f,-.5f,
   -.5f,-.5f,-.5f, .5f,-.5f,-.5f, .5f,-.5f,.5f, -.5f,-.5f,-.5f, .5f,-.5f,.5f, -.5f,-.5f,.5f)
  vertices=ByteBuffer.allocateDirect(p.size*4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply{put(p);position(0)}
 }
 override fun onSurfaceChanged(gl:GL10?,w:Int,h:Int){
  GLES20.glViewport(0,0,w,h);Matrix.perspectiveM(proj,0,58f,w.toFloat()/h.coerceAtLeast(1),.1f,120f)
 }
 override fun onDrawFrame(gl:GL10?){
  val now=System.nanoTime();val dt=if(last==0L).016f else ((now-last)/1e9f).coerceIn(0f,.05f);last=now
  update(dt);GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
  Matrix.setLookAtM(view,0,0f,5.3f,9f,0f,0f,-10f,0f,1f,0f)
  Matrix.multiplyMM(vp,0,proj,0,view,0);GLES20.glUseProgram(program)
  box(0f,-.18f,-30f,8.5f,.25f,85f,floatArrayOf(.16f,.17f,.19f,1f))
  box(-4.5f,-.24f,-30f,1f,.18f,85f,floatArrayOf(.12f,.48f,.18f,1f))
  box(4.5f,-.24f,-30f,1f,.18f,85f,floatArrayOf(.12f,.48f,.18f,1f))
  for(z in -70..10 step 7){
   box(-1.42f,-.035f,z.toFloat(),.09f,.025f,3.2f,floatArrayOf(.95f,.91f,.72f,1f))
   box(1.42f,-.035f,z.toFloat(),.09f,.025f,3.2f,floatArrayOf(.95f,.91f,.72f,1f))
  }
  for(i in 0..9){val z=-i*8f-4f
   box(-5f,.7f,z,.35f,1.5f,.35f,floatArrayOf(.34f,.2f,.1f,1f))
   box(-5f,1.8f,z,1.35f,1.5f,1.35f,floatArrayOf(.08f,.38f,.15f,1f))
   box(5f,.7f,z-3f,.35f,1.5f,.35f,floatArrayOf(.34f,.2f,.1f,1f))
   box(5f,1.8f,z-3f,1.35f,1.5f,1.35f,floatArrayOf(.1f,.43f,.18f,1f))
  }
  traffic.forEach{car(it.x,.18f,it.z,it.color)}
  car(x,.18f,2f,floatArrayOf(.04f,.3f,.92f,1f),true)
 }
 private fun update(dt:Float){
  if(crashed){speed=0f;speedKmh=0;return}
  val target=when{gas&&nitro->48f;gas->34f;brake->8f;else->20f}
  speed+=(target-speed)*dt*1.5f
  if(left)x-=4.2f*dt;if(right)x+=4.2f*dt;x=x.coerceIn(-2.65f,2.65f)
  val move=speed*dt
  traffic.forEach{t->
   t.z+=move
   if(t.z>5f){t.z=-65f-Random.nextFloat()*18f;t.x=lane();t.color=color();score+=10}
   if(abs(t.z-2f)<2.1f&&abs(t.x-x)<1.25f)crashed=true
  }
  distance+=move*.55f;distanceMeters=distance.toInt();score=maxOf(score,distanceMeters);speedKmh=(speed*4f).toInt()
 }
 private fun car(x:Float,y:Float,z:Float,c:FloatArray,player:Boolean=false){
  box(x,y,z,1.35f,.42f,2.25f,c)
  box(x,y+.36f,z-.12f,.88f,.42f,1.08f,floatArrayOf(.12f,.19f,.25f,1f))
  val black=floatArrayOf(.025f,.025f,.03f,1f)
  for(s in listOf(-.72f,.72f)){box(x+s,y-.12f,z-.68f,.22f,.35f,.48f,black);box(x+s,y-.12f,z+.68f,.22f,.35f,.48f,black)}
  if(player){val lamp=floatArrayOf(1f,.95f,.7f,1f);box(x-.43f,y+.02f,z+1.14f,.22f,.12f,.05f,lamp);box(x+.43f,y+.02f,z+1.14f,.22f,.12f,.05f,lamp)}
 }
 private fun box(x:Float,y:Float,z:Float,sx:Float,sy:Float,sz:Float,c:FloatArray){
  Matrix.setIdentityM(model,0);Matrix.translateM(model,0,x,y,z);Matrix.scaleM(model,0,sx,sy,sz)
  Matrix.multiplyMM(mvp,0,vp,0,model,0);GLES20.glUniformMatrix4fv(uMvp,1,false,mvp,0)
  GLES20.glUniform4fv(uColor,1,c,0);vertices.position(0);GLES20.glEnableVertexAttribArray(aPos)
  GLES20.glVertexAttribPointer(aPos,3,GLES20.GL_FLOAT,false,12,vertices)
  GLES20.glDrawArrays(GLES20.GL_TRIANGLES,0,36);GLES20.glDisableVertexAttribArray(aPos)
 }
 private fun shader(type:Int,src:String):Int{val s=GLES20.glCreateShader(type);GLES20.glShaderSource(s,src);GLES20.glCompileShader(s);return s}
 private fun lane()=listOf(-1.9f,0f,1.9f).random()
 private fun color()=listOf(floatArrayOf(.85f,.12f,.1f,1f),floatArrayOf(.95f,.65f,.04f,1f),floatArrayOf(.1f,.72f,.55f,1f),floatArrayOf(.65f,.16f,.78f,1f)).random()
 private data class Traffic(var x:Float,var z:Float,var color:FloatArray)
}
