package vn.quananh.donghang

import android.app.Application
import android.content.Intent
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.videolan.libvlc.LibVLC
import org.videolan.libvlc.Media
import org.videolan.libvlc.MediaPlayer
import org.videolan.libvlc.util.VLCVideoLayout
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

enum class Trang { SAN_SANG, DANG_GHI, DANG_LUU, XONG }

/** 1 camera = 1 trình phát VLC: xem trực tiếp, hoặc vừa xem vừa ghi thẳng ra file MP4 (không mã hóa lại). */
class CamPlayer(private val ten: String, private val libVlc: LibVLC) {
    val player = MediaPlayer(libVlc)
    private val main = Handler(Looper.getMainLooper())

    var online by mutableStateOf(false)
    var status by mutableStateOf("Chưa kết nối")

    @Volatile var dangGhi = false
    @Volatile private var url = ""
    @Volatile private var latchDung: CountDownLatch? = null

    init {
        player.setEventListener(MediaPlayer.EventListener { ev ->
            when (ev.type) {
                MediaPlayer.Event.Playing -> main.post {
                    online = true
                    status = if (dangGhi) "ĐANG GHI" else "ONLINE"
                }
                MediaPlayer.Event.EncounteredError, MediaPlayer.Event.EndReached -> main.post {
                    online = false
                    if (dangGhi) {
                        status = "MẤT KẾT NỐI!"
                        RecorderManager.canhBao("$ten mất kết nối khi đang ghi!")
                    } else {
                        status = "Mất kết nối"
                        thuLai()
                    }
                }
                MediaPlayer.Event.Stopped -> latchDung?.countDown()
            }
        })
    }

    fun gan(layout: VLCVideoLayout) {
        try { player.attachViews(layout, null, false, false) } catch (e: Exception) { }
    }

    fun go() {
        try { player.detachViews() } catch (e: Exception) { }
    }

    private fun thuLai() {
        val u = url
        main.postDelayed({
            if (!dangGhi && url == u && !online && u.isNotBlank()) xemTruoc(u)
        }, 5000)
    }

    private fun phat(u: String, file: File?) {
        val m = Media(libVlc, Uri.parse(u))
        m.addOption(":network-caching=300")
        m.addOption(":rtsp-tcp")
        m.addOption(":no-audio")
        if (file != null) {
            m.addOption(":sout=#duplicate{dst=display,dst=std{access=file,mux=mp4,dst=${file.absolutePath}}}")
            m.addOption(":sout-keep")
        }
        player.media = m
        m.release()
        player.play()
    }

    fun xemTruoc(u: String) {
        url = u
        dangGhi = false
        try { player.stop() } catch (e: Exception) { }
        online = false
        if (u.isBlank()) {
            status = "Chưa cấu hình"
            return
        }
        status = "Đang kết nối..."
        phat(u, null)
    }

    fun ghi(u: String, file: File) {
        url = u
        dangGhi = true
        online = false
        status = "Đang bắt đầu ghi..."
        try { player.stop() } catch (e: Exception) { }
        phat(u, file)
    }

    fun dungGhi() {
        val l = CountDownLatch(1)
        latchDung = l
        dangGhi = false
        try { player.stop() } catch (e: Exception) { }
        l.await(4, TimeUnit.SECONDS)
        latchDung = null
    }
}

object RecorderManager {
    lateinit var app: Application
    private lateinit var libVlc: LibVLC
    lateinit var cam1: CamPlayer
    lateinit var cam2: CamPlayer

    private val main = Handler(Looper.getMainLooper())
    private val bg = Executors.newSingleThreadExecutor()

    var cfg by mutableStateOf(AppCfg())
    var trang by mutableStateOf(Trang.SAN_SANG)
    var ma by mutableStateOf("")
    var maQuetCuoi by mutableStateOf("")
    var thongBao by mutableStateOf("Sẵn sàng. Quét mã vận đơn hoặc bấm BẮT ĐẦU.")
    var giayGhi by mutableIntStateOf(0)
    var tabHienTai by mutableIntStateOf(0)
    var oNhapLieu by mutableStateOf(false)

    /** Chỉ nhận mã từ máy quét khi đang ở tab ĐÓNG HÀNG và không gõ vào ô nhập nào. */
    val choPhepQuet: Boolean get() = tabHienTai == 0 && !oNhapLieu

    private var f1: File? = null
    private var f2: File? = null
    private var batDauLuc: Date = Date()
    private var t0 = 0L

    fun init(application: Application) {
        app = application
        cfg = CfgStore.load(application)
        libVlc = LibVLC(application, arrayListOf("--rtsp-tcp"))
        cam1 = CamPlayer("Cam tổng thể", libVlc)
        cam2 = CamPlayer("Cam mã QR", libVlc)
    }

    fun ketNoiLai() {
        if (trang == Trang.DANG_GHI || trang == Trang.DANG_LUU) return
        cam1.xemTruoc(taoRtsp(cfg.cam1))
        cam2.xemTruoc(taoRtsp(cfg.cam2))
    }

    fun luuCauHinh(moi: AppCfg) {
        if (trang == Trang.DANG_GHI || trang == Trang.DANG_LUU) {
            canhBao("Đang ghi video, không đổi cấu hình được!")
            return
        }
        cfg = moi
        CfgStore.save(app, moi)
        toast("Đã lưu cấu hình, đang kết nối camera...")
        ketNoiLai()
    }

    fun datAmBao(b: Boolean) {
        cfg = cfg.copy(amBao = b)
        CfgStore.save(app, cfg)
    }

    // ---------------- Máy quét ----------------
    fun khiQuet(maRaw: String) {
        val m = lamSach(maRaw)
        if (m.isEmpty()) return
        maQuetCuoi = m
        when (trang) {
            Trang.SAN_SANG, Trang.XONG -> batDau(m)
            Trang.DANG_GHI ->
                if (ma.isEmpty()) {
                    ma = m
                    thongBao = "Đã gắn mã $m vào video đang ghi."
                    beep(1)
                } else {
                    canhBao("Đang ghi mã $ma. Bấm KẾT THÚC trước khi quét mã mới!")
                }
            Trang.DANG_LUU -> canhBao("Đang lưu video, đợi giây lát...")
        }
    }

    // ---------------- Quét bằng camera điện thoại / máy tính bảng ----------------
    private var camCuoi = ""
    private var camLuc = 0L

    fun datQuetCam(b: Boolean) {
        cfg = cfg.copy(quetCam = b)
        CfgStore.save(app, cfg)
    }

    /** Mã đọc từ camera (đọc liên tục từng khung hình nên phải lọc trùng). */
    fun khiQuetCamera(raw: String) {
        val m = lamSach(raw)
        if (m.length < MIN_DO_DAI_MA_CAM) return
        val now = SystemClock.elapsedRealtime()
        val giong = m == camCuoi && now - camLuc < 4000
        camCuoi = m
        camLuc = now          // mã còn nằm trong khung thì liên tục gia hạn -> không quét lại
        if (giong) return
        when (trang) {
            Trang.SAN_SANG, Trang.XONG -> khiQuet(m)
            Trang.DANG_GHI -> if (ma.isEmpty()) khiQuet(m)
            Trang.DANG_LUU -> { }
        }
    }

    // ---------------- Bắt đầu / Kết thúc / Tiếp tục ----------------
    fun batDau(maQuet: String?) {
        if (trang == Trang.DANG_GHI || trang == Trang.DANG_LUU) return
        val u1 = taoRtsp(cfg.cam1)
        val u2 = taoRtsp(cfg.cam2)
        if (u1.isBlank() || u2.isBlank()) {
            canhBao("Chưa cấu hình đủ 2 camera. Vào tab CẤU HÌNH.")
            return
        }
        if (!cam1.online || !cam2.online) {
            canhBao("Một trong hai camera chưa kết nối (ONLINE). Kiểm tra tab CẤU HÌNH.")
            return
        }
        val dir = File(app.getExternalFilesDir(null) ?: app.cacheDir, "tmp").apply { mkdirs() }
        batDauLuc = Date()
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(batDauLuc)
        val a = File(dir, "rec1_$stamp.mp4")
        val b = File(dir, "rec2_$stamp.mp4")
        f1 = a
        f2 = b
        ma = maQuet ?: ""
        giayGhi = 0
        t0 = SystemClock.elapsedRealtime()
        trang = Trang.DANG_GHI
        thongBao = if (ma.isEmpty()) "Đang ghi (chưa có mã - quét mã bất cứ lúc nào)."
        else "Đang ghi mã $ma"
        app.startForegroundService(Intent(app, RecordService::class.java))
        bg.execute {
            cam1.ghi(u1, a)
            cam2.ghi(u2, b)
        }
        main.post(tick)
        main.postDelayed({
            if (trang == Trang.DANG_GHI && (!cam1.online || !cam2.online)) {
                canhBao("Camera chưa trả hình sau 8 giây - kiểm tra kết nối rồi KẾT THÚC và ghi lại.")
            }
        }, 8000)
        beep(1)
    }

    private val tick = object : Runnable {
        override fun run() {
            if (trang == Trang.DANG_GHI) {
                giayGhi = ((SystemClock.elapsedRealtime() - t0) / 1000).toInt()
                main.postDelayed(this, 1000)
            }
        }
    }

    fun ketThuc() {
        if (trang != Trang.DANG_GHI) return
        trang = Trang.DANG_LUU
        thongBao = "Đang lưu video..."
        val maCuoi = if (ma.isEmpty()) MA_KHONG_QUET else ma
        val t = batDauLuc
        val a = f1
        val b = f2
        bg.execute {
            cam1.dungGhi()
            cam2.dungGhi()
            Thread.sleep(500)
            val ngay = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(t)
            val gio = SimpleDateFormat("HHmmss", Locale.US).format(t)
            val base = "${maCuoi}_${ngay}_$gio"
            val loi = mutableListOf<String>()
            listOf(a to "tongthe", b to "maqr").forEach { (f, hau) ->
                if (f != null && f.exists() && f.length() > 2048) {
                    val ok = Luu.luuVaoMovies(app, f, "${base}_$hau.mp4") != null
                    if (ok) f.delete() else loi += hau
                } else {
                    loi += hau
                }
            }
            main.post {
                app.stopService(Intent(app, RecordService::class.java))
                trang = Trang.XONG
                thongBao = if (loi.isEmpty()) "✔ Đã lưu: $base (2 video)"
                else "⚠ Không lưu được: ${loi.joinToString()} - kiểm tra camera/dung lượng."
                ketNoiLai()
                beep(2)
            }
        }
    }

    fun tiepTuc() {
        if (trang != Trang.XONG) return
        trang = Trang.SAN_SANG
        ma = ""
        giayGhi = 0
        thongBao = "Sẵn sàng. Quét mã vận đơn tiếp theo."
    }

    // ---------------- Tiện ích ----------------
    fun canhBao(s: String) {
        main.post {
            thongBao = "⚠ $s"
            toast(s)
        }
    }

    private fun toast(s: String) {
        main.post { Toast.makeText(app, s, Toast.LENGTH_LONG).show() }
    }

    fun beep(n: Int) {
        if (!cfg.amBao) return
        Thread {
            try {
                val tg = ToneGenerator(AudioManager.STREAM_MUSIC, 100)
                repeat(n) {
                    tg.startTone(ToneGenerator.TONE_PROP_BEEP, 150)
                    Thread.sleep(250)
                }
                tg.release()
            } catch (e: Exception) {
            }
        }.start()
    }
}
