package vn.quananh.donghang

import android.app.Application

class DongHangApp : Application() {
    override fun onCreate() {
        super.onCreate()
        RecorderManager.init(this)
    }
}
