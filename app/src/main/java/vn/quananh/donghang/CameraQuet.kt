package vn.quananh.donghang

import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors

private class GiuCam {
    var camera: Camera? = null
    var provider: ProcessCameraProvider? = null
}

@androidx.annotation.OptIn(ExperimentalGetImage::class)
private fun xuLyKhung(proxy: ImageProxy, scanner: BarcodeScanner) {
    val img = proxy.image
    if (img == null) {
        proxy.close()
        return
    }
    try {
        val input = InputImage.fromMediaImage(img, proxy.imageInfo.rotationDegrees)
        scanner.process(input)
            .addOnSuccessListener { ds ->
                ds.firstNotNullOfOrNull { it.rawValue }?.let { RecorderManager.khiQuetCamera(it) }
            }
            .addOnCompleteListener { proxy.close() }
    } catch (e: Exception) {
        proxy.close()
    }
}

/** Khung camera sau của điện thoại/máy tính bảng để quét mã vạch thanh + QR. */
@Composable
fun CameraQuet() {
    val owner = LocalLifecycleOwner.current
    val giu = remember { GiuCam() }
    var den by remember { mutableStateOf(false) }
    val executor = remember { Executors.newSingleThreadExecutor() }
    val scanner = remember {
        BarcodeScanning.getClient(
            BarcodeScannerOptions.Builder().setBarcodeFormats(
                Barcode.FORMAT_QR_CODE, Barcode.FORMAT_CODE_128, Barcode.FORMAT_CODE_39,
                Barcode.FORMAT_CODE_93, Barcode.FORMAT_EAN_13, Barcode.FORMAT_EAN_8,
                Barcode.FORMAT_UPC_A, Barcode.FORMAT_ITF, Barcode.FORMAT_CODABAR
            ).build()
        )
    }

    DisposableEffect(Unit) {
        onDispose {
            try { giu.provider?.unbindAll() } catch (e: Exception) { }
            executor.shutdown()
            scanner.close()
        }
    }

    Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).background(Color.Black)) {
        AndroidView(
            factory = { c ->
                val pv = PreviewView(c)
                pv.implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                pv.scaleType = PreviewView.ScaleType.FILL_CENTER
                val fut = ProcessCameraProvider.getInstance(c)
                fut.addListener({
                    try {
                        val provider = fut.get()
                        giu.provider = provider
                        val preview = Preview.Builder().build()
                        preview.setSurfaceProvider(pv.surfaceProvider)
                        val analysis = ImageAnalysis.Builder()
                            .setTargetResolution(android.util.Size(1920, 1080))
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .build()
                        analysis.setAnalyzer(executor) { proxy -> xuLyKhung(proxy, scanner) }
                        provider.unbindAll()
                        giu.camera = provider.bindToLifecycle(
                            owner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis
                        )
                    } catch (e: Exception) {
                        RecorderManager.canhBao("Không mở được camera quét: ${e.message}")
                    }
                }, ContextCompat.getMainExecutor(c))
                pv
            },
            modifier = Modifier.fillMaxSize()
        )
        Box(
            Modifier.align(Alignment.Center).fillMaxWidth(0.85f).fillMaxHeight(0.55f)
                .border(2.dp, Vang)
        )
        Text(
            "Đưa mã vạch / QR vào khung",
            color = Color.White, fontSize = 11.sp,
            modifier = Modifier.align(Alignment.BottomCenter).background(Color(0x99000000))
                .padding(horizontal = 8.dp, vertical = 2.dp)
        )
        Button(
            onClick = {
                den = !den
                giu.camera?.cameraControl?.enableTorch(den)
            },
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (den) Vang else Color(0xAA000000),
                contentColor = if (den) Den else Color.White
            ),
            modifier = Modifier.align(Alignment.TopEnd).padding(6.dp)
        ) { Text(if (den) "TẮT ĐÈN" else "BẬT ĐÈN", fontSize = 11.sp) }
    }
}
