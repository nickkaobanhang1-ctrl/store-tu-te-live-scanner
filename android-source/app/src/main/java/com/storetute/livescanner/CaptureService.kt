package com.storetute.livescanner

import android.app.*
import android.content.*
import android.graphics.*
import android.hardware.display.*
import android.media.ImageReader
import android.media.projection.*
import android.os.*
import android.view.WindowManager
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.util.concurrent.atomic.AtomicBoolean

class CaptureService : Service() {

    companion object {
        const val CODE = "code"
        const val DATA = "data"
        const val CH = "scanner_capture"
    }

    private var projection: MediaProjection? = null
    private var display: VirtualDisplay? = null
    private var reader: ImageReader? = null
    private var thread: HandlerThread? = null
    private var handler: Handler? = null
    private var callback: MediaProjection.Callback? = null

    private val busy = AtomicBoolean(false)
    private val ocr by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    override fun onCreate() {
        super.onCreate()

        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(
                CH,
                "Quét màn hình",
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {

        val notification = Notification.Builder(this, CH)
            .setContentTitle("STORE TỬ TẾ LIVE SCANNER")
            .setContentText("Đang quét chữ trên màn hình")
            .setSmallIcon(android.R.drawable.ic_menu_search)
            .build()

        try {
            if (Build.VERSION.SDK_INT >= 29) {
                startForeground(
                    41,
                    notification,
                    android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
                )
            } else {
                startForeground(41, notification)
            }

            val code = intent?.getIntExtra(
                CODE,
                Activity.RESULT_CANCELED
            ) ?: Activity.RESULT_CANCELED

            @Suppress("DEPRECATION")
            val data = if (Build.VERSION.SDK_INT >= 33) {
                intent?.getParcelableExtra(DATA, Intent::class.java)
            } else {
                intent?.getParcelableExtra(DATA)
            }

            if (code != Activity.RESULT_OK || data == null) {
                stopSelf()
                return START_NOT_STICKY
            }

            val manager = getSystemService(
                MEDIA_PROJECTION_SERVICE
            ) as MediaProjectionManager

            projection = manager.getMediaProjection(code, data)

            callback = object : MediaProjection.Callback() {
                override fun onStop() {
                    stopSelf()
                }
            }

            projection?.registerCallback(callback!!, Handler(mainLooper))

            startCapture()

        } catch (e: Exception) {
            e.printStackTrace()
            stopSelf()
        }

        return START_NOT_STICKY
    }

    private fun startCapture() {

        val metrics = resources.displayMetrics
        val width = metrics.widthPixels.coerceAtLeast(1)
        val height = metrics.heightPixels.coerceAtLeast(1)
        val density = metrics.densityDpi

        thread = HandlerThread("scanner-ocr").also {
            it.start()
        }

        handler = Handler(thread!!.looper)

        reader = ImageReader.newInstance(
            width,
            height,
            PixelFormat.RGBA_8888,
            2
        )

        reader!!.setOnImageAvailableListener({ source ->

            val image = source.acquireLatestImage()
                ?: return@setOnImageAvailableListener

            if (!busy.compareAndSet(false, true)) {
                image.close()
                return@setOnImageAvailableListener
            }

            try {
                val plane = image.planes[0]
                val pixelStride = plane.pixelStride
                val rowStride = plane.rowStride
                val rowPadding = rowStride / pixelStride

                val bitmap = Bitmap.createBitmap(
                    rowPadding,
                    height,
                    Bitmap.Config.ARGB_8888
                )

                bitmap.copyPixelsFromBuffer(plane.buffer)
                image.close()

                val cropped = Bitmap.createBitmap(
                    bitmap,
                    0,
                    0,
                    width,
                    height
                )

                bitmap.recycle()

                ocr.process(InputImage.fromBitmap(cropped, 0))
                    .addOnSuccessListener { result ->

                        val regex = Regex(
                            """(?:\+?84|0)(?:[\s().-]*\d){8,10}"""
                        )

                        val numbers = regex.findAll(result.text)
                            .map {
                                it.value.replace(
                                    Regex("""[^\d+]"""),
                                    ""
                                )
                            }
                            .distinct()
                            .toList()

                        if (numbers.isNotEmpty()) {
                            OverlayService.show(this, numbers)
                        }
                    }
                    .addOnCompleteListener {
                        cropped.recycle()
                        busy.set(false)
                    }

            } catch (e: Exception) {
                try {
                    image.close()
                } catch (_: Exception) {
                }

                busy.set(false)
            }

        }, handler)

        display = projection?.createVirtualDisplay(
            "StoreTuTeScanner",
            width,
            height,
            density,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            reader!!.surface,
            null,
            handler
        )
    }

    override fun onDestroy() {
        display?.release()
        reader?.close()
        projection?.unregisterCallback(callback!!)
        projection?.stop()
        thread?.quitSafely()

        try {
            ocr.close()
        } catch (_: Exception) {
        }

        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
