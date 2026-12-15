package pro.drsdgdbye.trackinn.ui.calorie

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.RectF
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.camera.mlkit.vision.MlKitAnalyzer
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import kotlinx.coroutines.launch
import pro.drsdgdbye.trackinn.R
import pro.drsdgdbye.trackinn.di.appContainer
import pro.drsdgdbye.trackinn.domain.calorie.model.normalizeBarcode
import pro.drsdgdbye.trackinn.domain.calorie.usecase.*

internal class BarcodeScannerViewModel(private val lookup: LookupProductByBarcodeUseCase) : ViewModel() {
    var busy by mutableStateOf(false)
        private set
    var result by mutableStateOf<BarcodeLookup?>(null)
        private set
    var failed by mutableStateOf(false)
        private set

    fun submit(code: String) {
        if (busy || result != null) return
        busy = true
        failed = false
        viewModelScope.launch {
            try { result = lookup(code) }
            catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (_: Exception) { failed = true }
            finally { busy = false }
        }
    }

    companion object {
        val Factory = viewModelFactory { initializer { BarcodeScannerViewModel(appContainer().lookupBarcode) } }
    }
}

@Composable
internal fun BarcodeButton(onClick: () -> Unit) {
    IconButton(onClick) { Icon(painterResource(R.drawable.ic_barcode), stringResource(R.string.barcode_scan)) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BarcodeScannerScreen(model: BarcodeScannerViewModel, onClose: () -> Unit, onResult: (BarcodeLookup) -> Unit) {
    val context = LocalContext.current
    var allowed by remember { mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed = it }
    var manual by rememberSaveable { mutableStateOf(false) }
    var code by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(Unit) { if (!allowed) permission.launch(Manifest.permission.CAMERA) }
    LaunchedEffect(model.result) { model.result?.let(onResult) }
    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.barcode_scan)) }, navigationIcon = {
        TextButton(onClose) { Text(stringResource(R.string.back)) }
    }) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Box(Modifier.weight(1f).fillMaxWidth().background(Color.Black), contentAlignment = Alignment.Center) {
                if (allowed && !manual && !model.busy && model.result == null && !model.failed) CameraBarcode(model::submit)
                else if (model.busy) CircularProgressIndicator()
                else Text(stringResource(if (model.failed) R.string.food_error else R.string.barcode_manual), color = Color.White)
            }
            if (manual || !allowed || model.failed) {
                OutlinedTextField(code, { code = it }, Modifier.fillMaxWidth().padding(horizontal = 16.dp), singleLine = true,
                    label = { Text(stringResource(R.string.barcode_field)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                Button({ model.submit(code) }, Modifier.padding(16.dp), enabled = !model.busy && normalizeBarcode(code) != null) {
                    Text(stringResource(R.string.barcode_lookup))
                }
            } else TextButton({ manual = true }, Modifier.align(Alignment.CenterHorizontally), enabled = !model.busy) {
                Text(stringResource(R.string.barcode_manual))
            }
        }
    }
}

@Composable
private fun CameraBarcode(onCode: (String) -> Unit) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val executor = remember(context) { ContextCompat.getMainExecutor(context) }
    val preview = remember(context) { PreviewView(context).apply { implementationMode = PreviewView.ImplementationMode.COMPATIBLE } }
    val controller = remember(context) { LifecycleCameraController(context).apply {
        cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
        setEnabledUseCases(CameraController.IMAGE_ANALYSIS)
    } }
    val density = androidx.compose.ui.platform.LocalDensity.current
    val maxWidth = with(density) { 300.dp.toPx() }
    fun frame(w: Float, h: Float): RectF {
        val width = minOf(w * .86f, maxWidth, h * .8f)
        val height = width * .75f
        return RectF((w-width)/2, (h-height)/2, (w+width)/2, (h+height)/2)
    }
    val callback by rememberUpdatedState(onCode)
    var torch by remember { mutableStateOf(false) }
    var unavailable by remember { mutableStateOf(false) }
    DisposableEffect(controller, owner, maxWidth) {
        val scanner = BarcodeScanning.getClient(BarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_EAN_13, Barcode.FORMAT_EAN_8, Barcode.FORMAT_UPC_A).build())
        var active = true
        controller.setImageAnalysisAnalyzer(executor, MlKitAnalyzer(listOf(scanner), CameraController.COORDINATE_SYSTEM_VIEW_REFERENCED, executor) { result ->
            if (!active || preview.width == 0) return@MlKitAnalyzer
            val rect = frame(preview.width.toFloat(), preview.height.toFloat())
            result.getValue(scanner)?.firstNotNullOfOrNull { barcode ->
                barcode.boundingBox?.takeIf { rect.contains(RectF(it)) }?.let { normalizeBarcode(barcode.rawValue.orEmpty()) }
            }?.let { active = false; callback(it) }
        })
        try { controller.bindToLifecycle(owner); preview.controller = controller }
        catch (_: RuntimeException) { unavailable = true }
        onDispose { active = false; preview.controller = null; controller.clearImageAnalysisAnalyzer(); controller.unbind(); scanner.close() }
    }
    Box(Modifier.fillMaxSize()) {
        if (!unavailable) {
            AndroidView({ preview }, Modifier.fillMaxSize())
            Canvas(Modifier.fillMaxSize()) {
                val r = frame(size.width, size.height)
                val shade = Color.Black.copy(alpha = .64f)
                drawRect(shade, size = Size(size.width, r.top))
                drawRect(shade, Offset(0f, r.bottom), Size(size.width, size.height-r.bottom))
                drawRect(shade, Offset(0f, r.top), Size(r.left, r.height()))
                drawRect(shade, Offset(r.right, r.top), Size(size.width-r.right, r.height()))
                drawRect(Color.White, Offset(r.left, r.top), Size(r.width(), r.height()), style = Stroke(2.dp.toPx()))
                drawLine(Color(0xFFE02639), Offset(r.left, r.centerY()), Offset(r.right, r.centerY()), 2.dp.toPx())
            }
            Column(Modifier.align(Alignment.BottomCenter).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(stringResource(R.string.barcode_frame), color = Color.White)
                Button({ torch = !torch; controller.enableTorch(torch) }, enabled = controller.cameraInfo?.hasFlashUnit() != false) {
                    Text(stringResource(if (torch) R.string.barcode_torch_off else R.string.barcode_torch))
                }
            }
        } else Text(stringResource(R.string.barcode_camera_unavailable), Modifier.align(Alignment.Center), color = Color.White)
    }
}
