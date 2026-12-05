package com.nitin.procamx

import android.Manifest
import android.content.ContentValues
import android.content.pm.PackageManager
import android.graphics.ImageFormat
import android.hardware.camera2.*
import android.media.ImageReader
import android.os.*
import android.provider.MediaStore
import android.view.*
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.util.concurrent.TimeUnit

class MainActivity : AppCompatActivity(), TextureView.SurfaceTextureListener {
 private lateinit var preview: TextureView
 private lateinit var status: TextView
 private lateinit var manager: CameraManager
 private var camera: CameraDevice? = null
 private var session: CameraCaptureSession? = null
 private var request: CaptureRequest.Builder? = null
 private var reader: ImageReader? = null
 private val handler = Handler(Looper.getMainLooper())
 private var iso = 100
 private var shutter = 10000000L
 private var focus = 0f
 private var minIso = 50
 private var maxIso = 3200
 private var minExposure = 100000L
 private var maxExposure = 1000000000L
 private var maxFocus = 0f
 private var manual = false
 private var wb = CaptureRequest.CONTROL_AWB_MODE_AUTO
 private var flash = false
 private var supportedScenes = intArrayOf(CameraCharacteristics.CONTROL_SCENE_MODE_DISABLED)
 private var selectedScene = CaptureRequest.CONTROL_SCENE_MODE_DISABLED

 override fun onCreate(savedInstanceState: Bundle?) {
  super.onCreate(savedInstanceState)
  window.decorView.systemUiVisibility = 5894 or 1024 or 512
  manager = getSystemService(CAMERA_SERVICE) as CameraManager
  makeUi()
  if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED)
   ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.CAMERA), 5)
 }
 private fun makeUi() {
  val root = LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL; setBackgroundColor(0xFF050608.toInt()) }
  preview = TextureView(this).apply { surfaceTextureListener=this@MainActivity }
  root.addView(preview, LinearLayout.LayoutParams(0,-1,1f))
  val panel = LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(16,10,16,10); setBackgroundColor(0xFF111218.toInt()) }
  root.addView(ScrollView(this).apply { addView(panel) }, LinearLayout.LayoutParams(290,-1))
  status = TextView(this).apply { text="PROCAM X  •  MANUAL CAMERA"; textSize=15f; setTextColor(0xFFD6B36A.toInt()) }
  panel.addView(status)
  panel.addView(section("SHOOTING MODE"))
  panel.addView(button("AUTO PHOTO") { selectedScene=CaptureRequest.CONTROL_SCENE_MODE_DISABLED; manual=false; applySettings(); refreshStatus() })
  panel.addView(button("HDR  •  DEVICE PROCESSING") { selectScene(CaptureRequest.CONTROL_SCENE_MODE_HDR, "HDR") })
  panel.addView(button("NIGHT  •  DEVICE PROCESSING") { selectScene(CaptureRequest.CONTROL_SCENE_MODE_NIGHT, "Night") })
  panel.addView(button("MANUAL EXPOSURE") { selectedScene=CaptureRequest.CONTROL_SCENE_MODE_DISABLED; manual=true; applySettings(); refreshStatus() })
  slider(panel,"ISO",50,6400,100) { iso=it; applySettings(); refreshStatus() }
  slider(panel,"SHUTTER SPEED  (1/SEC)",1,1000,100) { shutter=1000000000L/it.coerceAtLeast(1); applySettings(); refreshStatus() }
  slider(panel,"MANUAL FOCUS",0,100,0) { focus=maxFocus*it/100f; applySettings() }
  panel.addView(section("WHITE BALANCE"))
  panel.addView(button("AUTO WB") { wb=CaptureRequest.CONTROL_AWB_MODE_AUTO; applySettings() })
  panel.addView(button("DAYLIGHT WB") { wb=CaptureRequest.CONTROL_AWB_MODE_DAYLIGHT; applySettings() })
  panel.addView(button("CLOUDY WB") { wb=CaptureRequest.CONTROL_AWB_MODE_CLOUDY_DAYLIGHT; applySettings() })
  panel.addView(button("FLASH ON / OFF") { flash=!flash; applySettings() })
  panel.addView(button("CAPTURE PHOTO  •  JPEG") { takePhoto() }.apply { setTextColor(0xFF090909.toInt()); setBackgroundColor(0xFFD6B36A.toInt()) })
  panel.addView(TextView(this).apply { text="Controls depend on your phone's Camera2 hardware support."; textSize=10f; setTextColor(0xFFAAAAAA.toInt()); setPadding(0,12,0,0) })
  setContentView(root)
 }
 private fun section(t:String)=TextView(this).apply { text=t; textSize=11f; setTextColor(0xFFD6B36A.toInt()); setPadding(0,15,0,4) }
 private fun button(t:String, action:()->Unit)=Button(this).apply { text=t; textSize=10f; setOnClickListener { action() } }
 private fun slider(p:LinearLayout,t:String,lo:Int,hi:Int,start:Int,change:(Int)->Unit) {
  p.addView(section(t))
  p.addView(SeekBar(this).apply { max=hi-lo; progress=(start-lo).coerceIn(0,max); setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener {
   override fun onProgressChanged(s:SeekBar?,v:Int,user:Boolean) { if(user) change(v+lo) }
   override fun onStartTrackingTouch(s:SeekBar?) {}
   override fun onStopTrackingTouch(s:SeekBar?) {}
  }) })
 }
 private fun refreshStatus() { val mode=when(selectedScene){CaptureRequest.CONTROL_SCENE_MODE_HDR->"HDR"; CaptureRequest.CONTROL_SCENE_MODE_NIGHT->"NIGHT"; else->if(manual) "MANUAL" else "AUTO"}; status.text="PROCAM X  •  $mode  •  ISO $iso  •  1/"+(1000000000L/shutter.coerceAtLeast(1))+"s" }
 private fun selectScene(scene:Int, label:String) {
  if(scene !in supportedScenes) { Toast.makeText(this, "$label mode is not exposed by this camera. Try Auto or Manual.", Toast.LENGTH_LONG).show(); return }
  selectedScene=scene; manual=false; applySettings(); refreshStatus()
  Toast.makeText(this, "$label scene processing enabled", Toast.LENGTH_SHORT).show()
 }
 override fun onRequestPermissionsResult(r:Int,p:Array<out String>,g:IntArray) { super.onRequestPermissionsResult(r,p,g); if(r==5 && g.firstOrNull()==PackageManager.PERMISSION_GRANTED && preview.isAvailable) openCamera() }
 override fun onSurfaceTextureAvailable(s:android.graphics.SurfaceTexture,w:Int,h:Int) { openCamera() }
 override fun onSurfaceTextureSizeChanged(s:android.graphics.SurfaceTexture,w:Int,h:Int) {}
 override fun onSurfaceTextureDestroyed(s:android.graphics.SurfaceTexture):Boolean { closeCamera(); return true }
 override fun onSurfaceTextureUpdated(s:android.graphics.SurfaceTexture) {}
 private fun openCamera() {
  if(ContextCompat.checkSelfPermission(this,Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED) return
  try {
   val id=manager.cameraIdList.firstOrNull { manager.getCameraCharacteristics(it).get(CameraCharacteristics.LENS_FACING)==CameraCharacteristics.LENS_FACING_BACK } ?: manager.cameraIdList.first()
   val c=manager.getCameraCharacteristics(id)
   val sr=c.get(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE); minIso=sr?.lower?:100; maxIso=sr?.upper?:1600; iso=minIso
   val er=c.get(CameraCharacteristics.SENSOR_INFO_EXPOSURE_TIME_RANGE); minExposure=er?.lower?:1000000L; maxExposure=er?.upper?:100000000L; shutter=minExposure.coerceAtMost(10000000L)
   maxFocus=c.get(CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE)?:0f
   supportedScenes=c.get(CameraCharacteristics.CONTROL_AVAILABLE_SCENE_MODES) ?: intArrayOf(CameraCharacteristics.CONTROL_SCENE_MODE_DISABLED)
   val caps=c.get(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES)?:intArrayOf()
   manual=CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_SENSOR in caps
   manager.openCamera(id,object:CameraDevice.StateCallback(){
    override fun onOpened(d:CameraDevice){ camera=d; startPreview() }
    override fun onDisconnected(d:CameraDevice){ d.close(); camera=null }
    override fun onError(d:CameraDevice,e:Int){ d.close(); camera=null; status.text="Camera error: "+e }
   },handler)
  } catch(e:Exception) { status.text="Camera unavailable" }
 }
 private fun startPreview() {
  val d=camera?:return
  try {
   val st=preview.surfaceTexture?:return
   st.setDefaultBufferSize(preview.width.coerceAtLeast(640),preview.height.coerceAtLeast(480))
   val surf=Surface(st)
   reader=ImageReader.newInstance(1920,1080,ImageFormat.JPEG,2)
   request=d.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply { addTarget(surf) }
   d.createCaptureSession(listOf(surf,reader!!.surface),object:CameraCaptureSession.StateCallback(){
    override fun onConfigured(s:CameraCaptureSession){ session=s; applySettings() }
    override fun onConfigureFailed(s:CameraCaptureSession){ status.text="Preview setup failed" }
   },handler)
  } catch(e:Exception) { status.text="Preview error" }
 }
 private fun applySettings() {
  val b=request?:return; val s=session?:return
  try {
   b.set(CaptureRequest.CONTROL_AWB_MODE,wb)
   if(selectedScene != CaptureRequest.CONTROL_SCENE_MODE_DISABLED) {
    b.set(CaptureRequest.CONTROL_MODE,CaptureRequest.CONTROL_MODE_USE_SCENE_MODE)
    b.set(CaptureRequest.CONTROL_SCENE_MODE,selectedScene)
   } else {
    b.set(CaptureRequest.CONTROL_MODE,CaptureRequest.CONTROL_MODE_AUTO)
   }
   if(selectedScene != CaptureRequest.CONTROL_SCENE_MODE_DISABLED) {
    b.set(CaptureRequest.CONTROL_AE_MODE,CaptureRequest.CONTROL_AE_MODE_ON)
    b.set(CaptureRequest.CONTROL_AF_MODE,CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE)
   } else if(manual) {
    b.set(CaptureRequest.CONTROL_AE_MODE,CaptureRequest.CONTROL_AE_MODE_OFF)
    b.set(CaptureRequest.SENSOR_SENSITIVITY,iso.coerceIn(minIso,maxIso))
    b.set(CaptureRequest.SENSOR_EXPOSURE_TIME,shutter.coerceIn(minExposure,maxExposure))
    if(maxFocus>0f){ b.set(CaptureRequest.CONTROL_AF_MODE,CaptureRequest.CONTROL_AF_MODE_OFF); b.set(CaptureRequest.LENS_FOCUS_DISTANCE,focus.coerceIn(0f,maxFocus)) }
   } else {
    b.set(CaptureRequest.CONTROL_AE_MODE,if(flash) CaptureRequest.CONTROL_AE_MODE_ON_AUTO_FLASH else CaptureRequest.CONTROL_AE_MODE_ON)
    b.set(CaptureRequest.CONTROL_AF_MODE,CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE)
   }
   b.set(CaptureRequest.FLASH_MODE,if(flash && manual) CaptureRequest.FLASH_MODE_SINGLE else CaptureRequest.FLASH_MODE_OFF)
   s.setRepeatingRequest(b.build(),null,handler)
  } catch(_:Exception) {}
 }
 private fun takePhoto() {
  val d=camera?:return; val s=session?:return; val r=reader?:return
  try {
   r.setOnImageAvailableListener({ src ->
    val img=src.acquireNextImage()?:return@setOnImageAvailableListener
    val buf=img.planes[0].buffer; val bytes=ByteArray(buf.remaining()); buf.get(bytes); img.close()
    val v=ContentValues().apply { put(MediaStore.Images.Media.DISPLAY_NAME,"PROCAM_"+System.currentTimeMillis()+".jpg"); put(MediaStore.Images.Media.MIME_TYPE,"image/jpeg"); if(Build.VERSION.SDK_INT>=29) put(MediaStore.Images.Media.RELATIVE_PATH,"DCIM/ProCamX") }
    contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,v)?.let { uri -> contentResolver.openOutputStream(uri)?.use { it.write(bytes) } }
    runOnUiThread { Toast.makeText(this,"Saved to DCIM/ProCamX",Toast.LENGTH_SHORT).show() }
   },handler)
   val b=d.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE).apply {
    addTarget(r.surface); set(CaptureRequest.CONTROL_AWB_MODE,wb)
    if(selectedScene != CaptureRequest.CONTROL_SCENE_MODE_DISABLED) { set(CaptureRequest.CONTROL_MODE,CaptureRequest.CONTROL_MODE_USE_SCENE_MODE); set(CaptureRequest.CONTROL_SCENE_MODE,selectedScene); set(CaptureRequest.CONTROL_AE_MODE,CaptureRequest.CONTROL_AE_MODE_ON) }
    else if(manual){ set(CaptureRequest.CONTROL_AE_MODE,CaptureRequest.CONTROL_AE_MODE_OFF); set(CaptureRequest.SENSOR_SENSITIVITY,iso.coerceIn(minIso,maxIso)); set(CaptureRequest.SENSOR_EXPOSURE_TIME,shutter.coerceIn(minExposure,maxExposure)) } else set(CaptureRequest.CONTROL_AE_MODE,CaptureRequest.CONTROL_AE_MODE_ON)
   }
   s.capture(b.build(),object:CameraCaptureSession.CaptureCallback(){},handler)
  } catch(e:Exception){ Toast.makeText(this,"Capture failed",Toast.LENGTH_SHORT).show() }
 }
 private fun closeCamera(){ try{session?.close();camera?.close();reader?.close()}catch(_:Exception){};session=null;camera=null;reader=null }
 override fun onPause(){ closeCamera(); super.onPause() }
 override fun onResume(){ super.onResume(); if(preview.isAvailable && camera==null) openCamera() }
}
