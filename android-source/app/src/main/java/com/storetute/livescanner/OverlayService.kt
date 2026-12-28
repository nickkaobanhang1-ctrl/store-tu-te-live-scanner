package com.storetute.livescanner
import android.app.Service
import android.content.*
import android.graphics.*
import android.os.*
import android.provider.Settings
import android.view.*
import android.widget.TextView
class OverlayService:Service(){
 companion object{const val EXTRA="numbers";fun show(c:Context,n:List<String>){if(!Settings.canDrawOverlays(c))return;val i=Intent(c,OverlayService::class.java).putStringArrayListExtra(EXTRA,ArrayList(n));if(Build.VERSION.SDK_INT>=26)c.startForegroundService(i)else c.startService(i)}}
 private var wm:WindowManager?=null;private var v:TextView?=null
 override fun onStartCommand(i:Intent?,f:Int,id:Int):Int{if(!Settings.canDrawOverlays(this)){stopSelf();return START_NOT_STICKY}
  if(v==null){wm=getSystemService(WINDOW_SERVICE) as WindowManager;v=TextView(this).apply{setTextColor(Color.WHITE);setBackgroundColor(0xDD102033.toInt());textSize=15f;setPadding(16,12,16,12)}
   val type=if(Build.VERSION.SDK_INT>=26)WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else WindowManager.LayoutParams.TYPE_PHONE
   val p=WindowManager.LayoutParams(-2,-2,type,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,PixelFormat.TRANSLUCENT).apply{gravity=Gravity.TOP or Gravity.END;x=12;y=140};wm?.addView(v,p)}
  v?.text="LIVE SCANNER\n"+i?.getStringArrayListExtra(EXTRA).orEmpty().joinToString("\n");return START_NOT_STICKY}
 override fun onDestroy(){if(v!=null)wm?.removeView(v);v=null;super.onDestroy()}
 override fun onBind(i:Intent?):IBinder?=null
}
