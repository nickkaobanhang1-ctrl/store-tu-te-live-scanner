package com.storetute.livescanner
import android.app.Activity
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Bundle
import android.os.Build
import android.provider.Settings
import android.graphics.Color
import android.widget.*
class MainActivity: Activity() {
 private val req=501
 private lateinit var status:TextView
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState)
  val l=LinearLayout(this).apply{orientation=1;setPadding(32,40,32,24);setBackgroundColor(Color.rgb(11,18,32))}
  fun t(s:String,z:Float)=TextView(this).apply{text=s;textSize=z;setTextColor(Color.WHITE);setPadding(0,0,0,20)}
  l.addView(t("STORE TỬ TẾ LIVE SCANNER",22f));l.addView(t("Quét chữ đang hiển thị bằng quyền chia sẻ màn hình Android và OCR.",15f))
  status=t("Trạng thái: Chưa bắt đầu",14f);l.addView(status)
  l.addView(Button(this).apply{text="Cấp quyền cửa sổ nổi";setOnClickListener{if(!Settings.canDrawOverlays(this@MainActivity))startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:$packageName"))) else status.text="Đã có quyền cửa sổ nổi"}})
  l.addView(Button(this).apply{text="BẮT ĐẦU QUÉT MÀN HÌNH";setOnClickListener{val m=getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager;startActivityForResult(m.createScreenCaptureIntent(),req)}})
  l.addView(Button(this).apply{text="DỪNG QUÉT";setOnClickListener{stopService(Intent(this@MainActivity,CaptureService::class.java));status.text="Đã dừng quét"}})
  l.addView(t("Android sẽ hiện hộp thoại xác nhận chia sẻ màn hình. OCR chỉ đọc nội dung đang hiển thị; hãy tôn trọng quyền riêng tư.",12f));setContentView(l)
 }
 @Deprecated("Compatibility")
 override fun onActivityResult(r:Int,c:Int,d:Intent?){super.onActivityResult(r,c,d);if(r==req&&c==RESULT_OK&&d!=null){val i=Intent(this,CaptureService::class.java).putExtra(CaptureService.CODE,c).putExtra(CaptureService.DATA,d);if(Build.VERSION.SDK_INT>=26)startForegroundService(i) else startService(i);status.text="Đang quét màn hình"}else if(r==req)status.text="Chưa cấp quyền"}
}
