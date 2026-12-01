package vn.quananh.donghang

import android.content.Context
import org.json.JSONObject
import java.net.URLEncoder

val DANH_SACH_HANG = listOf("Hikvision", "Dahua", "Imou", "Ezviz")
const val MA_KHONG_QUET = "KHONGMA"
const val THU_MUC_LUU = "VideoDongHang"
const val MIN_DO_DAI_MA_CAM = 6   // quét bằng camera: bỏ qua mã ngắn hơn 6 ký tự (tránh quét nhầm)

data class CamCfg(
    val hang: String = "Hikvision",
    val ip: String = "",
    val port: Int = 554,
    val user: String = "admin",
    val pwd: String = "",
    val kenh: Int = 1,
    val chinh: Boolean = true,
    val link: String = ""
) {
    fun toJson(): JSONObject = JSONObject()
        .put("hang", hang).put("ip", ip).put("port", port).put("user", user)
        .put("pwd", pwd).put("kenh", kenh).put("chinh", chinh).put("link", link)

    companion object {
        fun fromJson(o: JSONObject, mac: CamCfg) = CamCfg(
            hang = o.optString("hang", mac.hang),
            ip = o.optString("ip", mac.ip),
            port = o.optInt("port", mac.port),
            user = o.optString("user", mac.user),
            pwd = o.optString("pwd", mac.pwd),
            kenh = o.optInt("kenh", mac.kenh),
            chinh = o.optBoolean("chinh", mac.chinh),
            link = o.optString("link", mac.link)
        )
    }
}

data class AppCfg(
    val cam1: CamCfg = CamCfg(hang = "Ezviz"),   // camera tổng thể
    val cam2: CamCfg = CamCfg(hang = "Imou"),    // camera cận mã QR
    val amBao: Boolean = true,
    val quetCam: Boolean = false
) {
    fun toJson(): JSONObject = JSONObject()
        .put("cam1", cam1.toJson()).put("cam2", cam2.toJson()).put("amBao", amBao).put("quetCam", quetCam)

    companion object {
        fun fromJson(o: JSONObject): AppCfg {
            val mac = AppCfg()
            return AppCfg(
                cam1 = o.optJSONObject("cam1")?.let { CamCfg.fromJson(it, mac.cam1) } ?: mac.cam1,
                cam2 = o.optJSONObject("cam2")?.let { CamCfg.fromJson(it, mac.cam2) } ?: mac.cam2,
                amBao = o.optBoolean("amBao", true),
                quetCam = o.optBoolean("quetCam", false)
            )
        }
    }
}

object CfgStore {
    private const val KEY = "cau_hinh_json"

    fun load(ctx: Context): AppCfg = try {
        val s = ctx.getSharedPreferences("donghang", Context.MODE_PRIVATE).getString(KEY, null)
        if (s == null) AppCfg() else AppCfg.fromJson(JSONObject(s))
    } catch (e: Exception) {
        AppCfg()
    }

    fun save(ctx: Context, cfg: AppCfg) {
        ctx.getSharedPreferences("donghang", Context.MODE_PRIVATE)
            .edit().putString(KEY, cfg.toJson().toString()).apply()
    }
}

/** Tạo link RTSP từ cấu hình 1 camera (giống hàm tao_rtsp bên bản Python). Trả về "" nếu chưa nhập. */
fun taoRtsp(c: CamCfg): String {
    if (c.link.isNotBlank()) return c.link.trim()
    val ip = c.ip.trim()
    if (ip.isEmpty()) return ""
    fun q(s: String) = URLEncoder.encode(s, "UTF-8").replace("+", "%20")
    val auth = if (c.user.isNotEmpty() || c.pwd.isNotEmpty()) "${q(c.user)}:${q(c.pwd)}@" else ""
    return when (c.hang.lowercase()) {
        "hikvision" -> "rtsp://$auth$ip:${c.port}/Streaming/Channels/${c.kenh}${if (c.chinh) "01" else "02"}"
        "dahua", "imou" -> "rtsp://$auth$ip:${c.port}/cam/realmonitor?channel=${c.kenh}&subtype=${if (c.chinh) 0 else 1}"
        "ezviz" -> "rtsp://$auth$ip:${c.port}/h264/ch${c.kenh}/${if (c.chinh) "main" else "sub"}/av_stream"
        else -> ""
    }
}

fun cheMatKhau(url: String): String =
    Regex("(rtsp://[^:/@]+:)[^@]*(@)").replace(url, "$1***$2")

fun lamSach(s: String): String =
    Regex("""[\\/:*?"<>|\s]+""").replace(s.trim(), "_")
