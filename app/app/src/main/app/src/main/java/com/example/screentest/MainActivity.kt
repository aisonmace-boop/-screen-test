package com.example.screentest

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.DisplayMetrics
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {

    private var projection: android.media.projection.MediaProjection? = null
    private var reader: ImageReader? = null
    private var display: VirtualDisplay? = null
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        status = TextView(this).apply { text = "Готов"; textSize = 20f }
        val btn = Button(this).apply { text = "Запустить захват" }

        layout.addView(btn)
        layout.addView(status)
        setContentView(layout)

        btn.setOnClickListener {
            val mgr = getSystemService(Context.MEDIA_PROJECTION_SERVICE)
                    as MediaProjectionManager
            startActivityForResult(mgr.createScreenCaptureIntent(), 1)
        }
    }

    override fun onActivityResult(req: Int, res: Int, data: Intent?) {
        super.onActivityResult(req, res, data)
        if (req != 1 || res != RESULT_OK || data == null) {
            status.text = "Отказано в захвате"
            return
        }
        val mgr = getSystemService(Context.MEDIA_PROJECTION_SERVICE)
                as MediaProjectionManager
        projection = mgr.getMediaProjection(res, data)

        val m = DisplayMetrics()
        (getSystemService(WINDOW_SERVICE) as WindowManager).defaultDisplay.getRealMetrics(m)

        reader = ImageReader.newInstance(m.widthPixels, m.heightPixels, 1, 2)
        reader!!.setOnImageAvailableListener({ r ->
            val img = r.acquireLatestImage() ?: return@setOnImageAvailableListener
            val buf = img.planes[0].buffer
            val bytes = ByteArray(buf.remaining())
            buf.get(bytes)
            img.close()

            var sum = 0L
            for (b in bytes) sum += (b.toInt() and 0xFF)
            val avg = sum / bytes.size

            runOnUiThread {
                status.text = "Средняя яркость: $avg\n" +
                    if (avg < 5) "❌ ЗАХВАТ ЗАБЛОКИРОВАН (чёрный кадр)"
                    else "✅ ЗАХВАТ РАБОТАЕТ"
            }
        }, Handler(Looper.getMainLooper()))

        display = projection!!.createVirtualDisplay(
            "test", m.widthPixels, m.heightPixels, m.densityDpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            reader!!.surface, null, Handler(Looper.getMainLooper())
        )
        status.text = "Захват запущен. Свернись в игру и вернись."
    }
}
