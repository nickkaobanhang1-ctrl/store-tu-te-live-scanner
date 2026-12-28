package com.storetute.livescanner

import android.app.Activity
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.graphics.Color
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {

    private val requestCode = 501
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 40, 32, 24)
            setBackgroundColor(Color.rgb(11, 18, 32))
        }

        fun makeText(value: String, size: Float): TextView {
            return TextView(this).apply {
                text = value
                textSize = size
                setTextColor(Color.WHITE)
                setPadding(0, 0, 0, 20)
            }
        }

        layout.addView(makeText("STORE TỬ TẾ LIVE SCANNER", 22f))
        layout.addView(
            makeText(
                "Công cụ quét bình luận livestream bằng OCR.",
                15f
            )
        )

        status = makeText("Trạng thái: Chưa bắt đầu", 14f)
        layout.addView(status)

        layout.addView(Button(this).apply {
            text = "CẤP QUYỀN CỬA SỔ NỔI"

            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    val intent = Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName")
                    )
                    startActivity(intent)
                } else {
                    status.text = "Đã có quyền cửa sổ nổi"
                }
            }
        })

        layout.addView(Button(this).apply {
            text = "BẮT ĐẦU QUÉT MÀN HÌNH"

            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    status.text = "Vui lòng cấp quyền cửa sổ nổi trước"
                    return@setOnClickListener
                }

                val manager = getSystemService(
                    MEDIA_PROJECTION_SERVICE
                ) as MediaProjectionManager

                startActivityForResult(
                    manager.createScreenCaptureIntent(),
                    requestCode
                )
            }
        })

        layout.addView(Button(this).apply {
            text = "DỪNG QUÉT"

            setOnClickListener {
                stopService(
                    Intent(this@MainActivity, CaptureService::class.java)
                )

                stopService(
                    Intent(this@MainActivity, OverlayService::class.java)
                )

                status.text = "Đã dừng quét"
            }
        })

        layout.addView(
            makeText(
                "Ứng dụng chỉ đọc nội dung đang hiển thị sau khi bạn cấp quyền chia sẻ màn hình.",
                12f
            )
        )

        setContentView(layout)
    }

    @Deprecated("Compatibility")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == this.requestCode &&
            resultCode == RESULT_OK &&
            data != null
        ) {

            val serviceIntent = Intent(
                this,
                CaptureService::class.java
            ).apply {
                putExtra(CaptureService.CODE, resultCode)
                putExtra(CaptureService.DATA, data)
            }

            try {
                if (Build.VERSION.SDK_INT >= 26) {
                    startForegroundService(serviceIntent)
                } else {
                    startService(serviceIntent)
                }

                status.text = "Đang khởi động quét màn hình..."

            } catch (e: Exception) {
                status.text = "Không thể khởi động: ${e.message}"
            }

        } else if (requestCode == this.requestCode) {
            status.text = "Bạn chưa cấp quyền chia sẻ màn hình"
        }
    }
}
