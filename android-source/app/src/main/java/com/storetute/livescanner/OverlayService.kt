package com.storetute.livescanner

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import android.widget.TextView

class OverlayService : Service() {

    companion object {
        const val EXTRA = "numbers"

        fun show(context: Context, numbers: List<String>) {
            if (!Settings.canDrawOverlays(context)) return

            val intent = Intent(context, OverlayService::class.java)
                .putStringArrayListExtra(EXTRA, ArrayList(numbers))

            context.startService(intent)
        }
    }

    private var windowManager: WindowManager? = null
    private var overlayView: TextView? = null

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {

        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }

        val numbers = intent
            ?.getStringArrayListExtra(EXTRA)
            .orEmpty()

        if (overlayView == null) {
            windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

            overlayView = TextView(this).apply {
                setTextColor(Color.WHITE)
                setBackgroundColor(0xDD102033.toInt())
                textSize = 15f
                setPadding(20, 16, 20, 16)
                elevation = 12f
            }

            val windowType =
                if (Build.VERSION.SDK_INT >= 26) {
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                } else {
                    WindowManager.LayoutParams.TYPE_PHONE
                }

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                windowType,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.END
                x = 12
                y = 140
            }

            windowManager?.addView(overlayView, params)
        }

        overlayView?.text = if (numbers.isEmpty()) {
            "STORE TỬ TẾ LIVE SCANNER\nĐang chờ số điện thoại..."
        } else {
            "STORE TỬ TẾ LIVE SCANNER\n" +
                numbers.distinct().joinToString("\n")
        }

        return START_NOT_STICKY
    }

    override fun onDestroy() {
        try {
            overlayView?.let {
                windowManager?.removeView(it)
            }
        } catch (_: Exception) {
        }

        overlayView = null
        windowManager = null

        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
