package br.com.unhasdequecor.ui.tryon

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import android.util.Size
import android.view.WindowManager
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.unhasdequecor.data.vision.nail.TryOnPreviewLabels
import br.com.unhasdequecor.ui.components.ErrorContent
import br.com.unhasdequecor.ui.components.NailDebugOverlay
import br.com.unhasdequecor.ui.components.PrimaryCtaButton
import br.com.unhasdequecor.ui.components.SecondaryCtaButton
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

@Composable
fun LiveTryOnScreen(onBack: () -> Unit, viewModel: LiveTryOnViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    KeepScreenOn()
    if (state.errorMessage != null) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            ErrorContent(message = state.errorMessage.orEmpty(), onRetry = onBack, retryLabel = "Voltar")
        }
        return
    }
    Surface(modifier = Modifier.fillMaxSize(), color = Color.Black) {
        LiveTryOnPermissionGate(state, onBack, viewModel::consumeFrame, viewModel::onCameraUnavailable)
    }
}

@Composable
private fun KeepScreenOn() {
    val activity = LocalActivity.current
    DisposableEffect(activity) {
        val window = activity?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }
}

@Composable
private fun LiveTryOnPermissionGate(
    state: LiveTryOnUiState,
    onBack: () -> Unit,
    onFrame: (Bitmap) -> Unit,
    onCameraError: () -> Unit,
) {
    val context = LocalContext.current
    val cameraAvailable = remember { context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY) }
    var granted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    LaunchedEffect(cameraAvailable) {
        if (cameraAvailable && !granted) launcher.launch(Manifest.permission.CAMERA)
    }
    when {
        !cameraAvailable -> PermissionPane("Este aparelho não tem câmera.", "Voltar", onBack, onBack)
        granted -> LiveCameraPane(state, onBack, onFrame, onCameraError)
        else -> PermissionPane("Precisamos da câmera para o try-on ao vivo.", "Permitir câmera", { launcher.launch(Manifest.permission.CAMERA) }, onBack)
    }
}

@Composable
private fun PermissionPane(title: String, actionLabel: String, onAction: () -> Unit, onBack: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(text = title, color = Color.White, style = MaterialTheme.typography.titleMedium)
            PrimaryCtaButton(text = actionLabel, onClick = onAction)
            SecondaryCtaButton(text = "Voltar", onClick = onBack)
        }
    }
}

@Composable
private fun LiveCameraPane(
    state: LiveTryOnUiState,
    onBack: () -> Unit,
    onFrame: (Bitmap) -> Unit,
    onCameraError: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember { PreviewView(context) }
    val executor = remember { Executors.newSingleThreadExecutor() }
    val statusText = TryOnPreviewLabels.status(state.claim, state.failureReason)
    val frameDescription = TryOnPreviewLabels.contentDescription(state.colorName, state.claim, state.failureReason)

    var preferredLens by rememberSaveable { mutableStateOf(LiveTryOnLens.BACK) }
    var activeLens by remember { mutableStateOf<LiveTryOnLens?>(null) }
    var canSwitch by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner, preferredLens) {
        val session = LiveCameraSession(
            context = context,
            lifecycleOwner = lifecycleOwner,
            previewView = previewView,
            executor = executor,
            preferredLens = preferredLens,
            onFrame = onFrame,
            onCameraError = onCameraError,
            onLensBound = { lens, switchable ->
                activeLens = lens
                canSwitch = switchable
            },
        )
        session.start()
        onDispose { session.release() }
    }
    DisposableEffect(Unit) { onDispose { executor.shutdown() } }

    Box(modifier = Modifier.fillMaxSize().semantics {
        contentDescription = frameDescription
        liveRegion = LiveRegionMode.Polite
    }) {
        AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
        val overlay = state.overlay
        if (overlay != null && !overlay.isRecycled) {
            // Só a camada de tinta das unhas; Crop = mesmo enquadramento da PreviewView (FILL_CENTER).
            Image(
                bitmap = overlay.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                filterQuality = FilterQuality.High,
                modifier = Modifier.fillMaxSize(),
            )
        }
        if (state.showDebug) {
            NailDebugOverlay(
                landmarks = state.landmarks,
                nails = state.nails,
                diagnostics = state.diagnostics,
                modifier = Modifier.fillMaxSize(),
            )
        }
        IconButton(
            onClick = onBack,
            modifier = Modifier.align(Alignment.TopStart).padding(4.dp).background(Color.Black.copy(alpha = CHROME_CHIP_ALPHA), MaterialTheme.shapes.medium),
        ) {
            Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar", tint = Color.White)
        }
        val current = activeLens
        if (canSwitch && current != null) {
            IconButton(
                onClick = { preferredLens = LiveTryOnCamera.other(current) },
                modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).background(Color.Black.copy(alpha = CHROME_CHIP_ALPHA), MaterialTheme.shapes.medium),
            ) {
                Icon(
                    imageVector = Icons.Filled.Cameraswitch,
                    contentDescription = if (current == LiveTryOnLens.BACK) "Usar câmera frontal" else "Usar câmera traseira",
                    tint = Color.White,
                )
            }
        }
        Column(
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 12.dp).background(Color.Black.copy(alpha = CHROME_CHIP_ALPHA), MaterialTheme.shapes.medium).padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(text = "Try-on ao vivo", color = Color.White, style = MaterialTheme.typography.titleMedium)
            Text(text = state.colorName, color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodySmall)
            Text(text = statusText, color = Color.White, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

private class LiveCameraSession(
    context: Context,
    private val lifecycleOwner: LifecycleOwner,
    private val previewView: PreviewView,
    private val executor: ExecutorService,
    private val preferredLens: LiveTryOnLens,
    private val onFrame: (Bitmap) -> Unit,
    private val onCameraError: () -> Unit,
    private val onLensBound: (LiveTryOnLens, Boolean) -> Unit,
) {
    private val mainExecutor = ContextCompat.getMainExecutor(context)
    private val providerFuture = ProcessCameraProvider.getInstance(context)
    @Volatile private var disposed = false

    fun start() { providerFuture.addListener(::onProviderReady, mainExecutor) }

    fun release() {
        disposed = true
        if (providerFuture.isDone) runCatching { providerFuture.get().unbindAll() }
    }

    private fun onProviderReady() {
        if (disposed) return
        val provider = runCatching { providerFuture.get() }.getOrNull()
        if (disposed) return
        if (provider == null) { onCameraError(); return }
        val hasFront = hasLens(provider, CameraSelector.DEFAULT_FRONT_CAMERA)
        val hasBack = hasLens(provider, CameraSelector.DEFAULT_BACK_CAMERA)
        val lens = LiveTryOnCamera.lens(hasFront = hasFront, hasBack = hasBack, preferred = preferredLens)
        if (lens == null) { onCameraError(); return }
        if (bindUseCases(provider, lens)) onLensBound(lens, LiveTryOnCamera.canSwitch(hasFront, hasBack))
    }

    private fun bindUseCases(provider: ProcessCameraProvider, lens: LiveTryOnLens): Boolean {
        val cameraSelector = when (lens) {
            LiveTryOnLens.FRONT -> CameraSelector.DEFAULT_FRONT_CAMERA
            LiveTryOnLens.BACK -> CameraSelector.DEFAULT_BACK_CAMERA
        }
        // Prévia e análise no mesmo formato (4:3): o quadro pintado cobre a prévia sem
        // deslocar. A análise vai a ~960x720 porque é ela que aparece na tela quando há tinta.
        val sameAspect = ResolutionSelector.Builder()
            .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
            .build()
        val analysisResolution = ResolutionSelector.Builder()
            .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
            .setResolutionStrategy(
                ResolutionStrategy(Size(960, 720), ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER),
            )
            .build()
        val preview = Preview.Builder()
            .setResolutionSelector(sameAspect)
            .build()
            .also { it.surfaceProvider = previewView.surfaceProvider }
        val analysis = ImageAnalysis.Builder()
            .setResolutionSelector(analysisResolution)
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
            .build()
            .also { it.setAnalyzer(executor, LiveFrameAnalyzer(onFrame, LiveTryOnCamera.shouldMirror(lens))) }
        val bound = runCatching {
            if (disposed || !lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.INITIALIZED)) return@runCatching
            provider.unbindAll()
            if (disposed) return@runCatching
            provider.bindToLifecycle(lifecycleOwner, cameraSelector, preview, analysis)
        }
        if (bound.isFailure && !disposed) onCameraError()
        return bound.isSuccess && !disposed
    }

    private fun hasLens(provider: ProcessCameraProvider, selector: CameraSelector): Boolean = runCatching { provider.hasCamera(selector) }.getOrDefault(false)
}

private class LiveFrameAnalyzer(private val onFrame: (Bitmap) -> Unit, private val mirror: Boolean) : ImageAnalysis.Analyzer {
    override fun analyze(image: ImageProxy) {
        try {
            val raw = image.toBitmap()
            val oriented = orientLiveFrame(raw, image.imageInfo.rotationDegrees, mirror)
            if (oriented !== raw && !raw.isRecycled) raw.recycle()
            onFrame(oriented)
        } finally { image.close() }
    }
}

internal fun orientLiveFrame(source: Bitmap, rotationDegrees: Int, mirror: Boolean): Bitmap {
    if (rotationDegrees == 0 && !mirror) return source
    val matrix = Matrix()
    if (rotationDegrees != 0) matrix.postRotate(rotationDegrees.toFloat())
    if (mirror) matrix.postScale(-1f, 1f)
    return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, false)
}

private const val CHROME_CHIP_ALPHA = 0.42f
