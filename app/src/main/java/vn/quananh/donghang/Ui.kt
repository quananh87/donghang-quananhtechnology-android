package vn.quananh.donghang

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import org.videolan.libvlc.util.VLCVideoLayout
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

val Vang = Color(0xFFFFC107)
val Den = Color(0xFF111111)
val XamDam = Color(0xFF1E1E1E)
val Xanh = Color(0xFF2E7D32)
val Do = Color(0xFFC62828)

@Composable
fun GiaoDienChinh() {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Vang, onPrimary = Den, background = Den, surface = XamDam,
            onBackground = Color.White, onSurface = Color.White
        )
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = Den) {
            Column(Modifier.fillMaxSize()) {
                Column(Modifier.fillMaxWidth().background(Vang).padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Text("QUAN ANH TECHNOLOGY", color = Den, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text("CAMERA & SMART HOME  •  Hotline 0937.677.889", color = Den, fontSize = 11.sp)
                }
                TabRow(
                    selectedTabIndex = RecorderManager.tabHienTai,
                    containerColor = Den,
                    contentColor = Vang
                ) {
                    listOf("ĐÓNG HÀNG", "TÌM VIDEO", "CẤU HÌNH").forEachIndexed { i, t ->
                        Tab(
                            selected = RecorderManager.tabHienTai == i,
                            onClick = {
                                RecorderManager.oNhapLieu = false
                                RecorderManager.tabHienTai = i
                            },
                            text = { Text(t, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                        )
                    }
                }
                when (RecorderManager.tabHienTai) {
                    0 -> ManHinhDongHang()
                    1 -> ManHinhTim()
                    else -> ManHinhCauHinh()
                }
            }
        }
    }
}

fun dinhDang(giay: Int): String = "%02d:%02d".format(giay / 60, giay % 60)

@Composable
fun CamBox(tieuDe: String, cam: CamPlayer) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(tieuDe, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Spacer(Modifier.weight(1f))
            Text(
                cam.status, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                color = if (cam.online) Color(0xFF66BB6A) else Color(0xFFFF9800)
            )
        }
        Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).background(Color.Black)) {
            AndroidView(
                factory = { ctx -> VLCVideoLayout(ctx).also { cam.gan(it) } },
                onRelease = { cam.go() },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun ManHinhDongHang() {
    val r = RecorderManager
    var tay by remember { mutableStateOf("") }
    val ctx = LocalContext.current
    val coQuyenCam = ContextCompat.checkSelfPermission(ctx, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED
    val xinCam = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) r.datQuetCam(true)
        else r.canhBao("Cần cho phép Camera để quét bằng camera điện thoại.")
    }
    val (nhan, mau) = when (r.trang) {
        Trang.SAN_SANG -> "SẴN SÀNG" to Color(0xFF455A64)
        Trang.DANG_GHI -> "ĐANG GHI  ${dinhDang(r.giayGhi)}" to Do
        Trang.DANG_LUU -> "ĐANG LƯU..." to Color(0xFFEF6C00)
        Trang.XONG -> "ĐÃ LƯU XONG" to Xanh
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Card(colors = CardDefaults.cardColors(containerColor = mau), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(nhan, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Text(
                    if (r.ma.isEmpty()) "CHƯA CÓ MÃ VẬN ĐƠN" else r.ma,
                    fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color.White,
                    textAlign = TextAlign.Center
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = r.cfg.quetCam, onCheckedChange = { b ->
                if (!b) r.datQuetCam(false)
                else if (coQuyenCam) r.datQuetCam(true)
                else xinCam.launch(Manifest.permission.CAMERA)
            })
            Text("Quét mã bằng camera điện thoại / máy tính bảng", fontSize = 13.sp)
        }
        if (r.cfg.quetCam && coQuyenCam) CameraQuet()

        CamBox("CAM TỔNG THỂ", r.cam1)
        CamBox("CAM MÃ QR", r.cam2)

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { r.batDau(null) },
                enabled = r.trang == Trang.SAN_SANG,
                modifier = Modifier.weight(1f).height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Xanh, contentColor = Color.White)
            ) { Text("BẮT ĐẦU", fontWeight = FontWeight.Bold) }
            Button(
                onClick = { r.ketThuc() },
                enabled = r.trang == Trang.DANG_GHI,
                modifier = Modifier.weight(1f).height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Do, contentColor = Color.White)
            ) { Text("KẾT THÚC", fontWeight = FontWeight.Bold) }
            Button(
                onClick = { r.tiepTuc() },
                enabled = r.trang == Trang.XONG,
                modifier = Modifier.weight(1f).height(56.dp)
            ) { Text("TIẾP TỤC", fontWeight = FontWeight.Bold) }
        }

        Text(r.thongBao, fontSize = 14.sp)

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = tay,
                onValueChange = { tay = it },
                label = { Text("Nhập mã tay (khi không dùng máy quét)") },
                singleLine = true,
                modifier = Modifier.weight(1f).onFocusChanged { r.oNhapLieu = it.isFocused },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    if (tay.isNotBlank()) { r.khiQuet(tay); tay = "" }
                })
            )
            Spacer(Modifier.padding(4.dp))
            Button(onClick = { if (tay.isNotBlank()) { r.khiQuet(tay); tay = "" } }) { Text("OK") }
        }

        Text(
            "Mã máy quét vừa nhận: " + (if (r.maQuetCuoi.isEmpty()) "(chưa có)" else r.maQuetCuoi),
            fontSize = 12.sp, color = Color.Gray
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = r.cfg.amBao, onCheckedChange = { r.datAmBao(it) })
            Text("Âm báo khi bắt đầu / kết thúc", fontSize = 13.sp)
        }
    }
}

@Composable
fun ManHinhTim() {
    val ctx = LocalContext.current
    var tuKhoa by remember { mutableStateOf("") }
    var ds by remember { mutableStateOf<List<Luu.Item>>(emptyList()) }
    val focus = remember { FocusRequester() }
    val fmt = remember { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US) }

    fun tim() { ds = Luu.tim(ctx, tuKhoa) }

    LaunchedEffect(Unit) {
        tim()
        try { focus.requestFocus() } catch (e: Exception) { }
    }

    Column(Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = tuKhoa,
                onValueChange = { tuKhoa = it },
                label = { Text("Nhập hoặc quét mã vận đơn để tìm") },
                singleLine = true,
                modifier = Modifier.weight(1f).focusRequester(focus).onPreviewKeyEvent {
                    if ((it.key == Key.Enter || it.key == Key.NumPadEnter) && it.type == KeyEventType.KeyDown) {
                        tim(); true
                    } else false
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { tim() })
            )
            Spacer(Modifier.padding(4.dp))
            Button(onClick = { tim() }) { Text("TÌM") }
        }
        Text("Tìm thấy ${ds.size} video (mới nhất trước). Chạm vào video để mở.", fontSize = 12.sp, color = Color.Gray)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(ds) { v ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = XamDam),
                    modifier = Modifier.fillMaxWidth().clickable {
                        try {
                            ctx.startActivity(
                                Intent(Intent.ACTION_VIEW)
                                    .setDataAndType(v.uri, "video/mp4")
                                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            )
                        } catch (e: Exception) {
                            RecorderManager.canhBao("Không mở được video (chưa có app xem video?)")
                        }
                    }
                ) {
                    Column(Modifier.padding(10.dp)) {
                        Text(v.ten, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(
                            "${v.dungLuong / 1024 / 1024} MB  •  " + fmt.format(Date(v.ngay * 1000)),
                            fontSize = 11.sp, color = Color.Gray
                        )
                    }
                }
            }
        }
    }
}

class FormCam(c: CamCfg) {
    var hang by mutableStateOf(c.hang)
    var ip by mutableStateOf(c.ip)
    var port by mutableStateOf(c.port.toString())
    var user by mutableStateOf(c.user)
    var pwd by mutableStateOf(c.pwd)
    var kenh by mutableStateOf(c.kenh.toString())
    var chinh by mutableStateOf(c.chinh)
    var link by mutableStateOf(c.link)

    fun toCfg() = CamCfg(
        hang, ip.trim(), port.trim().toIntOrNull() ?: 554, user.trim(), pwd,
        kenh.trim().toIntOrNull() ?: 1, chinh, link.trim()
    )
}

@Composable
fun O(label: String, value: String, number: Boolean = false, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value, onValueChange = onChange,
        label = { Text(label) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = if (number) KeyboardType.Number else KeyboardType.Text),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
fun KhungCam(tieuDe: String, f: FormCam) {
    Card(colors = CardDefaults.cardColors(containerColor = XamDam), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(tieuDe, fontWeight = FontWeight.Bold, color = Vang)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                DANH_SACH_HANG.forEach { h ->
                    val chon = f.hang == h
                    Button(
                        onClick = { f.hang = h },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(2.dp),
                        colors = if (chon) ButtonDefaults.buttonColors()
                        else ButtonDefaults.buttonColors(containerColor = Color(0xFF333333), contentColor = Color.White)
                    ) { Text(h, fontSize = 11.sp, maxLines = 1) }
                }
            }
            O("Địa chỉ IP camera", f.ip) { f.ip = it }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Column(Modifier.weight(1f)) { O("Cổng RTSP", f.port, true) { f.port = it } }
                Column(Modifier.weight(1f)) { O("Kênh", f.kenh, true) { f.kenh = it } }
            }
            O("Tài khoản", f.user) { f.user = it }
            O("Mật khẩu (Imou/Ezviz: mã dưới đáy camera)", f.pwd) { f.pwd = it }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = f.chinh, onCheckedChange = { f.chinh = it })
                Spacer(Modifier.padding(4.dp))
                Text(if (f.chinh) "Luồng CHÍNH (nét, nặng)" else "Luồng PHỤ (nhẹ)", fontSize = 13.sp)
            }
            O("Link RTSP tự nhập (bỏ trống = tự tạo)", f.link) { f.link = it }
            val xem = cheMatKhau(taoRtsp(f.toCfg()))
            Text(
                "Link đang dùng: " + xem.ifBlank { "(chưa nhập IP)" },
                fontSize = 11.sp, color = Color.Gray
            )
        }
    }
}

@Composable
fun ManHinhCauHinh() {
    val f1 = remember { FormCam(RecorderManager.cfg.cam1) }
    val f2 = remember { FormCam(RecorderManager.cfg.cam2) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        KhungCam("CAMERA 1 - TỔNG THỂ", f1)
        KhungCam("CAMERA 2 - CẬN MÃ QR", f2)
        Button(
            onClick = {
                RecorderManager.luuCauHinh(
                    RecorderManager.cfg.copy(cam1 = f1.toCfg(), cam2 = f2.toCfg())
                )
            },
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) { Text("LƯU & KẾT NỐI LẠI", fontWeight = FontWeight.Bold) }
        Text(
            "Điện thoại phải cùng mạng Wi-Fi/LAN với camera. Video lưu tại: Movies/VideoDongHang " +
                "(xem trong Thư viện hoặc Quản lý tệp).",
            fontSize = 12.sp, color = Color.Gray
        )
    }
}
