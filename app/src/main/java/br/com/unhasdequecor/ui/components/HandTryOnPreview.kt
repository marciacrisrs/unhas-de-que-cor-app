package br.com.unhasdequecor.ui.components

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.unhasdequecor.data.local.hand.OrientedBitmapDecoder
import br.com.unhasdequecor.data.vision.HandLandmarks
import br.com.unhasdequecor.data.vision.nail.DetectedNail
import br.com.unhasdequecor.data.vision.nail.DetectionFailureDiagnostics
import br.com.unhasdequecor.data.vision.nail.DetectionFailureReason
import br.com.unhasdequecor.data.vision.nail.ImageLightingSampler
import br.com.unhasdequecor.data.vision.nail.NailDetectionSnapshot
import br.com.unhasdequecor.data.vision.nail.NailLandmarkMapper
import br.com.unhasdequecor.data.vision.nail.NailOverlayAnchor
import br.com.unhasdequecor.data.vision.nail.NailOverlayAnchors
import br.com.unhasdequecor.data.vision.nail.NailPlateCalibration
import br.com.unhasdequecor.data.vision.nail.NailTryOnPipeline
import br.com.unhasdequecor.data.vision.nail.PolishMaskRecolorer
import br.com.unhasdequecor.data.vision.nail.TryOnHandReliability
import br.com.unhasdequecor.data.vision.nail.TryOnPreviewClaim
import br.com.unhasdequecor.data.vision.nail.TryOnPreviewLabels
import br.com.unhasdequecor.data.vision.nail.UserTryOnRenderMode
import br.com.unhasdequecor.data.vision.nail.UserTryOnRenderPlan
import br.com.unhasdequecor.ui.theme.SoftSurfaceShape
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private data class TryOnPreviewData(
    val bitmap: Bitmap,
    val ownsBitmap: Boolean,
    val anchors: List<NailOverlayAnchor>,
    val mode: TryOnMode,
    val nails: List<DetectedNail> = emptyList(),
    val landmarks: HandLandmarks? = null,
    val showDebug: Boolean = false,
    val matchEllipsePlate: Boolean = false,
    val failureReason: DetectionFailureReason? = null,
)

private data class TryOnBaseAssets(
    val decoded: Bitmap,
    val snapshot: NailDetectionSnapshot? = null,
    val sampleMask: Bitmap? = null,
    val sampleId: String? = null,
    val noLandmarkReason: DetectionFailureReason? = null,
)

private enum class TryOnMode {
    MASK,
    DETECTED,
    APPROXIMATE,
    NOT_DETECTED,
}

@Composable
fun HandTryOnPreview(
    imagePath: String,
    revision: Long,
    polishColor: Color,
    colorName: String,
    sampleId: String?,
    nailPipeline: NailTryOnPipeline,
    modifier: Modifier = Modifier,
    onImprovePhoto: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val base by rememberTryOnBaseAssets(imagePath, revision, sampleId, nailPipeline, context)
    DisposeTryOnBaseAssets(base)
    val preview by rememberPaintedPreview(base, polishColor, nailPipeline)
    DisposeTryOnPreview(preview)
    TryOnPreviewFrame(
        preview = preview,
        polishColor = polishColor,
        colorName = colorName,
        onImprovePhoto = onImprovePhoto,
        modifier = modifier,
    )
}

@Composable
private fun rememberTryOnBaseAssets(
    imagePath: String,
    revision: Long,
    sampleId: String?,
    pipeline: NailTryOnPipeline,
    context: Context,
): State<TryOnBaseAssets?> = produceState(
    initialValue = null,
    imagePath,
    revision,
    sampleId,
    pipeline,
) {
    value = withContext(Dispatchers.Default) {
        loadTryOnBaseAssets(
            imagePath = imagePath,
            sampleId = sampleId,
            pipeline = pipeline,
            appContext = context.applicationContext,
        )
    }
}

@Composable
private fun rememberPaintedPreview(
    base: TryOnBaseAssets?,
    polishColor: Color,
    pipeline: NailTryOnPipeline,
): State<TryOnPreviewData?> = produceState(
    initialValue = null,
    base,
    polishColor,
) {
    val assets = base
    if (assets == null) {
        value = null
        return@produceState
    }
    value = withContext(Dispatchers.Default) {
        paintPreviewSafely(assets, polishColor, pipeline)
    }
}

@Composable
private fun DisposeTryOnBaseAssets(base: TryOnBaseAssets?) {
    DisposableEffect(base) {
        val held = base
        onDispose { recycleTryOnBaseAssets(held) }
    }
}

@Composable
private fun DisposeTryOnPreview(preview: TryOnPreviewData?) {
    DisposableEffect(preview) {
        val held = preview
        onDispose { recycleIfOwned(held?.bitmap, held?.ownsBitmap == true) }
    }
}

@Composable
private fun TryOnPreviewFrame(
    preview: TryOnPreviewData?,
    polishColor: Color,
    colorName: String,
    onImprovePhoto: (() -> Unit)?,
    modifier: Modifier,
) {
    val aspect = previewAspect(preview)
    val claim = previewClaim(preview)
    val reason = preview?.failureReason
    val statusLabel = TryOnPreviewLabels.status(claim, reason)
    val retryAction = onImprovePhoto.takeIf {
        claim == TryOnPreviewClaim.NOT_DETECTED || claim == TryOnPreviewClaim.APPROXIMATE
    }
    val frameDescription = buildString {
        append(TryOnPreviewLabels.contentDescription(colorName, claim, reason))
        if (retryAction != null) {
            append(' ')
            append(TryOnPreviewLabels.RETRY_HINT)
        }
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(aspect)
            .clip(SoftSurfaceShape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            .semantics {
                contentDescription = frameDescription
                liveRegion = LiveRegionMode.Polite
            },
        contentAlignment = Alignment.Center,
    ) {
        if (preview == null) {
            CircularProgressIndicator(
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .size(36.dp)
                    .clearAndSetSemantics { },
            )
        } else {
            TryOnPreviewContent(data = preview, polishColor = polishColor)
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp)
                    .fillMaxWidth(0.92f),
            ) {
                // Aviso discreto: pílula clara sobre a foto, sem cobrir a mão.
                val isProblem = claim == TryOnPreviewClaim.NOT_DETECTED ||
                    claim == TryOnPreviewClaim.APPROXIMATE
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isProblem) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onPrimary
                    },
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .clip(SoftSurfaceShape)
                        .background(
                            if (isProblem) {
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                        )
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                        .clearAndSetSemantics { },
                )
                if (retryAction != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    TextButton(
                        onClick = retryAction,
                        modifier = Modifier.defaultMinSize(minHeight = 40.dp),
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        colors = ButtonDefaults.textButtonColors(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                            contentColor = MaterialTheme.colorScheme.primary,
                        ),
                    ) {
                        Text(
                            text = TryOnPreviewLabels.RETRY_HINT,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 2,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TryOnPreviewContent(
    data: TryOnPreviewData?,
    polishColor: Color,
) {
    if (data == null || data.bitmap.isRecycled) return
    Image(
        bitmap = data.bitmap.asImageBitmap(),
        contentDescription = null,
        contentScale = ContentScale.FillBounds,
        modifier = Modifier.fillMaxSize(),
    )
    if (data.mode != TryOnMode.MASK && data.anchors.isNotEmpty()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            data.anchors.forEach { anchor ->
                drawPolishNail(
                    anchor = anchor,
                    polishColor = polishColor,
                    matchEllipsePlate = data.matchEllipsePlate,
                )
            }
        }
    }
    if (data.showDebug) {
        NailDebugOverlay(
            landmarks = data.landmarks,
            nails = data.nails,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

private fun previewAspect(preview: TryOnPreviewData?): Float {
    val bmp = preview?.bitmap ?: return NailLandmarkMapper.PREVIEW_ASPECT
    if (bmp.isRecycled || bmp.height <= 0) return NailLandmarkMapper.PREVIEW_ASPECT
    return bmp.width.toFloat() / bmp.height.toFloat()
}

private fun previewClaim(preview: TryOnPreviewData?): TryOnPreviewClaim = when (preview?.mode) {
    null -> TryOnPreviewClaim.LOADING
    TryOnMode.MASK -> TryOnPreviewClaim.SAMPLE_MASK
    TryOnMode.DETECTED -> TryOnPreviewClaim.FULL_USER
    TryOnMode.APPROXIMATE -> TryOnPreviewClaim.APPROXIMATE
    TryOnMode.NOT_DETECTED -> TryOnPreviewClaim.NOT_DETECTED
}

private fun loadTryOnBaseAssets(
    imagePath: String,
    sampleId: String?,
    pipeline: NailTryOnPipeline,
    appContext: Context,
): TryOnBaseAssets? {
    var decoded: Bitmap? = null
    var sampleMask: Bitmap? = null
    return try {
        decoded = OrientedBitmapDecoder.decodeFile(imagePath, maxEdge = 1280) ?: return null
        val hasCalibratedMask = sampleId != null && NailOverlayAnchors.hasMaskAsset(sampleId)
        if (hasCalibratedMask) {
            sampleMask = PolishMaskRecolorer.loadMask(appContext, sampleId)
        }
        val snapshot = if (!hasCalibratedMask) {
            pipeline.detect(decoded, stabilize = false)
        } else {
            null
        }
        val noLandmarkReason =
            if (!hasCalibratedMask && snapshot == null) {
                if (pipeline.detectorUnavailable()) {
                    DetectionFailureReason.DetectorUnavailable
                } else {
                    diagnoseNoLandmarks(decoded)
                }
            } else {
                null
            }
        TryOnBaseAssets(
            decoded = decoded,
            snapshot = snapshot,
            sampleMask = sampleMask,
            sampleId = sampleId,
            noLandmarkReason = noLandmarkReason,
        ).also { decoded = null }
    } catch (cancelled: kotlinx.coroutines.CancellationException) {
        recyclePreviewBitmapQuietly(decoded)
        recyclePreviewBitmapQuietly(sampleMask)
        throw cancelled
    }
}

private fun recycleTryOnBaseAssets(held: TryOnBaseAssets?) {
    held?.snapshot?.let { snap ->
        if (snap.ownsWorkingBitmap &&
            snap.workingBitmap !== held.decoded &&
            !snap.workingBitmap.isRecycled
        ) {
            recyclePreviewBitmapQuietly(snap.workingBitmap)
        }
    }
    recyclePreviewBitmapQuietly(held?.sampleMask)
    recyclePreviewBitmapQuietly(held?.decoded)
}

private fun paintPreviewSafely(
    assets: TryOnBaseAssets,
    polishColor: Color,
    pipeline: NailTryOnPipeline,
): TryOnPreviewData? {
    if (!tryOnAssetsUsable(assets.decoded, assets.snapshot?.workingBitmap)) return null
    return try {
        paintPreview(assets, polishColor, pipeline)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: IllegalStateException) {
        // Leaving Result (or swapping the hand photo) recycles base assets while
        // this Default-dispatcher paint is still in flight.
        null
    }
}

private fun paintPreview(
    assets: TryOnBaseAssets,
    polishColor: Color,
    pipeline: NailTryOnPipeline,
): TryOnPreviewData {
    val sampleId = assets.sampleId
    val calibratedMask = sampleId != null && assets.sampleMask != null
    return if (calibratedMask) {
        paintSamplePreview(assets, polishColor)
    } else {
        paintUserPreview(assets, polishColor, pipeline)
    }
}

private fun paintSamplePreview(
    assets: TryOnBaseAssets,
    polishColor: Color,
): TryOnPreviewData {
    val mask = assets.sampleMask
    if (mask != null) {
        val recolored = PolishMaskRecolorer.recolor(assets.decoded, mask, polishColor)
        if (recolored != null) {
            return TryOnPreviewData(
                bitmap = recolored,
                ownsBitmap = true,
                anchors = emptyList(),
                mode = TryOnMode.MASK,
            )
        }
    }
    val display = claimPreviewBitmap(
        candidate = assets.decoded,
        protected = listOf(assets.decoded),
    )
    return TryOnPreviewData(
        bitmap = display.bitmap,
        ownsBitmap = display.owned,
        anchors = emptyList(),
        mode = TryOnMode.APPROXIMATE,
    )
}

private fun paintUserPreview(
    assets: TryOnBaseAssets,
    polishColor: Color,
    pipeline: NailTryOnPipeline,
): TryOnPreviewData {
    val snapshot = assets.snapshot
    val landmarks = snapshot?.landmarks
    val mappedAnchors = landmarks?.let {
        NailLandmarkMapper.fromNormalizedLandmarks(
            landmarks = it.points.map { p -> NailLandmarkMapper.NormalizedPoint(p.x, p.y) },
            imageWidth = it.imageWidth,
            imageHeight = it.imageHeight,
        )
    }
    val plan = TryOnHandReliability.planRender(
        reliability = snapshot?.reliability,
        nails = snapshot?.nails.orEmpty(),
        hasMappableAnchors = mappedAnchors != null,
    )
    return when (plan.mode) {
        UserTryOnRenderMode.NONE ->
            paintUserNotDetected(
                assets = assets,
                snapshot = snapshot,
                showDebug = pipeline.debugEnabled,
                fallbackReason = assets.noLandmarkReason,
            )
        UserTryOnRenderMode.FULL ->
            paintUserFull(checkNotNull(snapshot), assets, polishColor, pipeline)
        UserTryOnRenderMode.APPROXIMATE ->
            paintUserApproximate(
                snapshot = checkNotNull(snapshot),
                assets = assets,
                polishColor = polishColor,
                pipeline = pipeline,
                plan = plan,
            )
    }
}

private fun diagnoseNoLandmarks(bitmap: Bitmap): DetectionFailureReason {
    val stats = ImageLightingSampler.sample(bitmap) ?: return DetectionFailureReason.Generic
    return DetectionFailureDiagnostics.fromImageStats(
        meanLuminance = stats.meanLuminance,
        highlightShare = stats.highlightShare,
    )
}

private fun paintUserNotDetected(
    assets: TryOnBaseAssets,
    snapshot: NailDetectionSnapshot?,
    showDebug: Boolean,
    fallbackReason: DetectionFailureReason? = null,
): TryOnPreviewData {
    val displaySource = snapshot?.workingBitmap ?: assets.decoded
    val display = claimPreviewBitmap(
        candidate = displaySource,
        protected = listOfNotNull(snapshot?.workingBitmap, assets.decoded),
    )
    val reason = snapshot?.failureReason
        ?: fallbackReason
        ?: DetectionFailureReason.Generic
    return TryOnPreviewData(
        bitmap = display.bitmap,
        ownsBitmap = display.owned,
        anchors = emptyList(),
        mode = TryOnMode.NOT_DETECTED,
        nails = emptyList(),
        landmarks = null,
        showDebug = showDebug,
        failureReason = reason,
    )
}

private fun paintUserFull(
    snapshot: NailDetectionSnapshot,
    assets: TryOnBaseAssets,
    polishColor: Color,
    pipeline: NailTryOnPipeline,
): TryOnPreviewData {
    // Debug é um modo de diagnóstico: não podemos contaminar a foto com o
    // próprio recolor que estamos tentando avaliar. A foto original fica limpa
    // e o NailDebugOverlay mostra a NailMask efetiva, ROI, contorno e landmarks.
    if (pipeline.debugEnabled) {
        val display = claimPreviewBitmap(
            candidate = snapshot.workingBitmap,
            protected = listOfNotNull(snapshot.workingBitmap, assets.decoded),
        )
        return TryOnPreviewData(
            bitmap = display.bitmap,
            ownsBitmap = display.owned,
            anchors = emptyList(),
            mode = TryOnMode.DETECTED,
            nails = snapshot.nails,
            landmarks = snapshot.landmarks,
            showDebug = true,
            failureReason = snapshot.failureReason,
        )
    }

    val result = pipeline.recolor(snapshot, polishColor)
    val painted = claimPreviewBitmap(
        candidate = result.bitmap,
        protected = listOfNotNull(snapshot.workingBitmap, assets.decoded),
    )
    return TryOnPreviewData(
        bitmap = painted.bitmap,
        ownsBitmap = painted.owned,
        anchors = emptyList(),
        mode = TryOnMode.DETECTED,
        nails = result.nails,
        landmarks = result.landmarks,
        showDebug = result.debugEnabled,
        failureReason = null,
    )
}

private fun paintUserApproximate(
    snapshot: NailDetectionSnapshot,
    assets: TryOnBaseAssets,
    polishColor: Color,
    pipeline: NailTryOnPipeline,
    plan: UserTryOnRenderPlan,
): TryOnPreviewData {
    if (plan.useNailMasks && snapshot.nails.isNotEmpty()) {
        return paintUserFull(snapshot, assets, polishColor, pipeline).copy(
            mode = TryOnMode.APPROXIMATE,
            failureReason = snapshot.failureReason,
        )
    }
    return paintUserNotDetected(
        assets = assets,
        snapshot = snapshot,
        showDebug = pipeline.debugEnabled,
        fallbackReason = snapshot.failureReason,
    )
}

private fun DrawScope.drawPolishNail(
    anchor: NailOverlayAnchor,
    polishColor: Color,
    matchEllipsePlate: Boolean,
) {
    val widthNorm = if (matchEllipsePlate) {
        NailPlateCalibration.canvasNailWidthNorm(anchor.width)
    } else {
        anchor.width
    }
    val heightNorm = if (matchEllipsePlate) {
        NailPlateCalibration.canvasNailHeightNorm(anchor.height)
    } else {
        anchor.height
    }
    val nailWidth = size.width * widthNorm
    val nailHeight = size.height * heightNorm
    val center = Offset(size.width * anchor.centerX, size.height * anchor.centerY)
    val biasY = if (matchEllipsePlate) {
        nailHeight * NailPlateCalibration.ELLIPSE_CENTER_Y_BIAS
    } else {
        0f
    }
    val topLeft = Offset(center.x - nailWidth / 2f, center.y - nailHeight / 2f + biasY)
    val nailSize = Size(nailWidth, nailHeight)
    val radius = CornerRadius(nailWidth * 0.48f, nailHeight * 0.42f)
    rotate(degrees = anchor.rotationDegrees, pivot = center) {
        drawRoundRect(
            color = polishColor.copy(alpha = 0.55f),
            topLeft = topLeft,
            size = nailSize,
            cornerRadius = radius,
            blendMode = BlendMode.Multiply,
        )
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    polishColor.copy(alpha = 0.58f),
                    polishColor.copy(alpha = 0.86f),
                    polishColor.copy(alpha = 0.72f),
                ),
            ),
            topLeft = topLeft,
            size = nailSize,
            cornerRadius = radius,
        )
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.34f),
                    Color.White.copy(alpha = 0.05f),
                    Color.Transparent,
                ),
            ),
            topLeft = Offset(
                center.x - nailWidth * 0.12f,
                center.y - nailHeight * 0.42f + biasY,
            ),
            size = Size(nailWidth * 0.22f, nailHeight * 0.72f),
            cornerRadius = CornerRadius(nailWidth * 0.16f, nailHeight * 0.2f),
            blendMode = BlendMode.Screen,
        )
    }
}
