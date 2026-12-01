package vn.quananh.donghang

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity() {
    private val buf = StringBuilder()
    private var lanPhimCuoi = 0L

    private val xinQuyen =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            xinQuyen.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        RecorderManager.ketNoiLai()
        setContent { GiaoDienChinh() }
    }

    /**
     * Máy quét Bluetooth ở chế độ HID hoạt động như bàn phím: gõ từng ký tự của mã rồi bấm Enter.
     * Ta gom ký tự, gặp Enter thì coi là 1 mã vận đơn.
     */
    override fun dispatchKeyEvent(e: KeyEvent): Boolean {
        if (RecorderManager.choPhepQuet && e.action == KeyEvent.ACTION_DOWN) {
            val now = SystemClock.uptimeMillis()
            if (now - lanPhimCuoi > 1500) buf.setLength(0)
            lanPhimCuoi = now
            val k = e.keyCode
            if (k == KeyEvent.KEYCODE_ENTER || k == KeyEvent.KEYCODE_NUMPAD_ENTER) {
                val s = buf.toString().trim()
                buf.setLength(0)
                if (s.isNotEmpty()) {
                    RecorderManager.khiQuet(s)
                    return true
                }
            } else if (!e.isSystem && !e.isCtrlPressed && !e.isAltPressed) {
                val ch = e.unicodeChar
                if (ch > 0) {
                    buf.append(ch.toChar())
                    return true
                }
            }
        }
        return super.dispatchKeyEvent(e)
    }
}
