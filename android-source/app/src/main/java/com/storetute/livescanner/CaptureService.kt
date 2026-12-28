package com.storetute.livescanner
import android.app.*
import android.content.*
import android.graphics.*
import android.hardware.display.*
import android.media.ImageReader
import android.media.projection.*
import android.os.*
import android.util.DisplayMetrics
import android.view.WindowManager
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.util.concurrent.atomic.AtomicBoolean
class CaptureService:Service(){
 companion object{const val CODE="code";const val DATA="data";const val CH="scanner_capture"}
 private var projection:MediaProjection?=null;private var display:VirtualDisplay?=null;private var reader:ImageReader?=null;private var thread:HandlerThread?=null;private var handler:Handler?=null
 private val busy=AtomicBoolean(false);private val ocr by lazy{TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)}
 override fun onCreate(){super.onCreate();if(Build.VERSION.SDK_INT>=26){val c=NotificationChannel(CH,"Quét màn hình",NotificationManager.IMPORTANCE_LOW);getSystemService(NotificationManager::class.java).createNotificationChannel(c)}}
 override fun onStartCommand(i:Intent?,f:Int,id:Int):Int{
  val n=Notification.Builder(this,CH).setContentTitle("Store Tử Tế LIVE Scanner").setContentText("Đang nhận diện chữ trên màn hình").setSmallIcon(android.R.drawable.ic_menu_search).build();startForeground(41,n)
  val code=i?.getIntExtra(CODE,Activity.RESULT_CANCELED)?:Activity.RESULT_CANCELED
  @Suppress("DEPRECATION") val data=i?.getParcelableExtra<Intent>(DATA)
  if(code!=Activity.RESULT_OK||data==null){stopSelf();return START_NOT_STICKY}
  val m=getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager;projection=m.getMediaProjection(code,data);startCapture();return START_NOT_STICKY
 }
 private fun startCapture(){
  val dm=DisplayMetrics();@Suppress("DEPRECATION")(getSystemService(WINDOW_SERVICE) as WindowManager).defaultDisplay.getRealMetrics(dm)
  val w=dm.widthPixels.coerceAtLeast(1);val h=dm.heightPixels.coerceAtLeast(1)
  thread=HandlerThread("scanner-ocr").also{it.start()};handler=Handler(thread!!.looper);reader=ImageReader.newInstance(w,h,PixelFormat.RGBA_8888,2)
  reader!!.setOnImageAvailableListener({src->val im=src.acquireLatestImage()?:return@setOnImageAvailableListener
   if(!busy.compareAndSet(false,true)){im.close();return@setOnImageAvailableListener}
   try{val p=im.planes[0];val bmp=Bitmap.createBitmap(p.rowStride/p.pixelStride,h,Bitmap.Config.ARGB_8888);bmp.copyPixelsFromBuffer(p.buffer);im.close();val crop=Bitmap.createBitmap(bmp,0,0,w,h);bmp.recycle()
    ocr.process(InputImage.fromBitmap(crop,0)).addOnSuccessListener{r->
     val re=Regex("""(?:\+?84|0)(?:[\s().-]*\d){8,10}""");val found=re.findAll(r.text).map{it.value.replace(Regex("""[^\d+]"""),"")}.distinct().toList()
     if(found.isNotEmpty())OverlayService.show(this,found)
    }.addOnCompleteListener{crop.recycle();busy.set(false)}
   }catch(e:Exception){try{im.close()}catch(_:Exception){};busy.set(false)}
  },handler)
  display=projection?.createVirtualDisplay("StoreTuTeScanner",w,h,dm.densityDpi,DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,reader!!.surface,null,handler)
 }
 override fun onDestroy(){display?.release();reader?.close();projection?.stop();thread?.quitSafely();try{ocr.close()}catch(_:Exception){};super.onDestroy()}
 override fun onBind(i:Intent?):IBinder?=null
}
