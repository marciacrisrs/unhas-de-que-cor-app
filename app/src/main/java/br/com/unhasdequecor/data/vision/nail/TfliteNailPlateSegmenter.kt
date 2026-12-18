package br.com.unhasdequecor.data.vision.nail

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Rect
import dagger.hilt.android.qualifiers.ApplicationContext
import org.tensorflow.lite.DataType
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Learned nail-plate segmenter. MediaPipe/ROI provide localization only; the
 * learned model supplies the nail-plate shape. The selected model component is
 * returned as is, fenced by its own convex hull. The previous strict boundary
 * refiner grew the paint toward the geometric prior (square edge on the skin at
 * the cuticle, free edge left unpainted) and dropped nails the model found; see
 * docs/nail-segmentation-benchmark.md.
 */
@Singleton
class TfliteNailPlateSegmenter @Inject constructor(
    @ApplicationContext private val context: Context,
) : NailSegmenter, NailFrameSegmenter {

    private val lock = Any()
    private var interpreter: Interpreter? = null

    override fun segment(image: Bitmap, roi: NailRoi): NailMask? {
        val bounds = roi.bounds
        if (bounds.width() < MIN_SIZE || bounds.height() < MIN_SIZE) return null
        if (!validBounds(bounds, image)) return null

        val roiRect = Rect(bounds.left, bounds.top, bounds.right, bounds.bottom)
        val contextRect = expandedBounds(roiRect, image)
        val inputBitmap = Bitmap.createBitmap(
            image,
            contextRect.left,
            contextRect.top,
            contextRect.width(),
            contextRect.height(),
        )
        val inference = try {
            inferProbability(inputBitmap)
        } finally {
            if (!inputBitmap.isRecycled) inputBitmap.recycle()
        } ?: return null
        val probability = inference.probability
        val inputWidth = inference.inputWidth
        val inputHeight = inference.inputHeight

        // Keep the model probability field until projection. Nearest-neighbour
        // expansion was turning the low-resolution model boundary into visible
        // stair steps; bilinear sampling gives the refiner a continuous edge
        // signal without inventing coverage outside the learned probability.
        val fullMask = projectProbabilityToContext(
            probability = probability,
            modelWidth = inputWidth,
            modelHeight = inputHeight,
            contextBounds = contextRect,
        )

        val cleaned = NailComponentSelector.select(
            field = NailComponentSelector.Field(
                alpha = fullMask,
                width = contextRect.width(),
                height = contextRect.height(),
                originX = contextRect.left,
                originY = contextRect.top,
            ),
            roi = roi,
        ) ?: return null

        val hull = componentHull(cleaned, contextRect.width(), contextRect.height(), contextRect.left, contextRect.top)
            ?: return null
        return NailMask(
            width = contextRect.width(),
            height = contextRect.height(),
            alpha = cleaned,
            originX = contextRect.left,
            originY = contextRect.top,
            boundaryPolygon = hull,
        )
    }

    override fun segmentFrame(image: Bitmap): NailProbabilityField? {
        if (image.width < MIN_SIZE || image.height < MIN_SIZE) return null
        var used: Pair<Int, Int>? = null
        val inference = inferProbability { spec ->
            val scale = min(
                spec.inputWidth.toFloat() / image.width,
                spec.inputHeight.toFloat() / image.height,
            )
            val usedWidth = (image.width * scale).roundToInt().coerceIn(1, spec.inputWidth)
            val usedHeight = (image.height * scale).roundToInt().coerceIn(1, spec.inputHeight)
            used = usedWidth to usedHeight
            val scaled = Bitmap.createScaledBitmap(image, usedWidth, usedHeight, true)
            val scaledPixels = IntArray(usedWidth * usedHeight)
            scaled.getPixels(scaledPixels, 0, usedWidth, 0, 0, usedWidth, usedHeight)
            if (scaled !== image) scaled.recycle()
            // Foto no canto superior esquerdo, resto preto: mesma proporção da foto.
            val pixels = IntArray(spec.inputWidth * spec.inputHeight)
            for (y in 0 until usedHeight) {
                System.arraycopy(scaledPixels, y * usedWidth, pixels, y * spec.inputWidth, usedWidth)
            }
            encodePixels(pixels, spec.inputDataType, spec.inputQuantization)
        } ?: return null
        val (usedWidth, usedHeight) = used ?: return null
        return NailProbabilityField(
            probability = inference.probability,
            gridWidth = inference.inputWidth,
            gridHeight = inference.inputHeight,
            usedWidth = usedWidth,
            usedHeight = usedHeight,
            imageWidth = image.width,
            imageHeight = image.height,
        )
    }

    /**
     * Result still-try-on runs on `Dispatchers.Default` and Live frames run on
     * the CameraX analyzer thread. Both share this singleton. TFLite's
     * [Interpreter] is not thread-safe, so tensor metadata and [Interpreter.run]
     * stay on the same lock. Reading `getOutputTensor` while another thread is
     * inside `run()` is a native crash.
     */
    private fun inferProbability(inputBitmap: Bitmap): InferenceResult? = inferProbability { spec ->
        encodeInput(
            source = inputBitmap,
            width = spec.inputWidth,
            height = spec.inputHeight,
            dataType = spec.inputDataType,
            quantization = spec.inputQuantization,
        )
    }

    private fun inferProbability(encode: (ModelIoSpec) -> ByteBuffer): InferenceResult? {
        val spec: ModelIoSpec
        synchronized(lock) {
            spec = snapshotModelIoLocked() ?: return null
        }
        val inputBuffer = encode(spec)
        val outputBuffer = ByteBuffer.allocateDirect(spec.outputNumBytes).order(ByteOrder.nativeOrder())
        synchronized(lock) {
            val model = interpreterOrNullLocked() ?: return null
            inputBuffer.rewind()
            outputBuffer.rewind()
            model.run(inputBuffer, outputBuffer)
        }
        outputBuffer.rewind()
        val probability = decodeTfliteSegmentationOutput(
            buffer = outputBuffer,
            shape = spec.outputShape,
            dataType = spec.outputDataType,
            quantization = spec.outputQuantization,
        ) ?: return null
        return InferenceResult(probability, spec.inputWidth, spec.inputHeight)
    }

    private fun snapshotModelIoLocked(): ModelIoSpec? {
        val model = interpreterOrNullLocked() ?: return null
        val input = model.getInputTensor(0)
        val output = model.getOutputTensor(0)
        val inputShape = input.shape()
        if (inputShape.size != 4) return null
        return ModelIoSpec(
            inputWidth = inputShape[2],
            inputHeight = inputShape[1],
            inputDataType = input.dataType(),
            inputQuantization = input.quantizationParams(),
            outputNumBytes = output.numBytes(),
            outputShape = output.shape().copyOf(),
            outputDataType = output.dataType(),
            outputQuantization = output.quantizationParams(),
        )
    }

    private fun interpreterOrNullLocked(): Interpreter? {
        interpreter?.let { return it }
        return runCatching {
            Interpreter(
                loadModel(),
                Interpreter.Options().apply { setNumThreads(INFERENCE_THREADS) },
            ).also { interpreter = it }
        }.getOrNull()
    }

    private fun loadModel(): ByteBuffer {
        val descriptor = context.assets.openFd(MODEL_ASSET)
        FileInputStream(descriptor.fileDescriptor).use { stream ->
            return stream.channel.map(
                FileChannel.MapMode.READ_ONLY,
                descriptor.startOffset,
                descriptor.declaredLength,
            ).load()
        }
    }

    private fun encodeInput(
        source: Bitmap,
        width: Int,
        height: Int,
        dataType: DataType,
        quantization: org.tensorflow.lite.Tensor.QuantizationParams,
    ): ByteBuffer {
        val scaled = Bitmap.createScaledBitmap(source, width, height, true)
        val pixels = IntArray(width * height)
        scaled.getPixels(pixels, 0, width, 0, 0, width, height)
        scaled.recycle()
        return encodePixels(pixels, dataType, quantization)
    }

    private fun encodePixels(
        pixels: IntArray,
        dataType: DataType,
        quantization: org.tensorflow.lite.Tensor.QuantizationParams,
    ): ByteBuffer {
        val bytesPerElement = if (dataType == DataType.FLOAT32) 4 else 1
        val buffer = ByteBuffer.allocateDirect(pixels.size * CHANNELS * bytesPerElement)
            .order(ByteOrder.nativeOrder())
        for (pixel in pixels) {
            val channels = intArrayOf(pixel shr 16 and 0xFF, pixel shr 8 and 0xFF, pixel and 0xFF)
            for (channel in channels) {
                when (dataType) {
                    DataType.FLOAT32 -> buffer.putFloat(channel / 255f)
                    DataType.UINT8 -> buffer.put(channel.toByte())
                    DataType.INT8 -> {
                        val scale = quantization.scale.takeIf { it > 0f } ?: 1f
                        buffer.put((channel / 255f / scale + quantization.zeroPoint)
                            .roundToInt().coerceIn(-128, 127).toByte())
                    }
                    else -> error("Unsupported TFLite input type: $dataType")
                }
            }
        }
        return buffer
    }

    private data class ModelIoSpec(
        val inputWidth: Int,
        val inputHeight: Int,
        val inputDataType: DataType,
        val inputQuantization: org.tensorflow.lite.Tensor.QuantizationParams,
        val outputNumBytes: Int,
        val outputShape: IntArray,
        val outputDataType: DataType,
        val outputQuantization: org.tensorflow.lite.Tensor.QuantizationParams,
    )

    private data class InferenceResult(
        val probability: FloatArray,
        val inputWidth: Int,
        val inputHeight: Int,
    )

    /**
     * Projects the learned probability field directly to the image context.
     * The returned alpha remains a soft confidence field, so later contour
     * stages can use the model's sub-pixel transition instead of a staircase
     * produced by binary nearest-neighbour upscaling.
     */
    private fun projectProbabilityToContext(
        probability: FloatArray,
        modelWidth: Int,
        modelHeight: Int,
        contextBounds: Rect,
    ): ByteArray {
        val width = contextBounds.width()
        val height = contextBounds.height()
        val alpha = ByteArray(width * height)
        val maxX = modelWidth - 1
        val maxY = modelHeight - 1
        for (y in 0 until height) {
            val modelY = if (height <= 1) 0f else y.toFloat() * maxY / (height - 1).toFloat()
            val y0 = modelY.toInt().coerceIn(0, maxY)
            val y1 = (y0 + 1).coerceAtMost(maxY)
            val fy = modelY - y0
            for (x in 0 until width) {
                val modelX = if (width <= 1) 0f else x.toFloat() * maxX / (width - 1).toFloat()
                val x0 = modelX.toInt().coerceIn(0, maxX)
                val x1 = (x0 + 1).coerceAtMost(maxX)
                val fx = modelX - x0
                val top = probability[y0 * modelWidth + x0] * (1f - fx) +
                    probability[y0 * modelWidth + x1] * fx
                val bottom = probability[y1 * modelWidth + x0] * (1f - fx) +
                    probability[y1 * modelWidth + x1] * fx
                val value = top * (1f - fy) + bottom * fy
                alpha[y * width + x] = (value * 255f).roundToInt().coerceIn(0, 255).toByte()
            }
        }
        return alpha
    }

    private fun expandedBounds(bounds: Rect, image: Bitmap): Rect {
        val width = max(bounds.width(), (bounds.width() * CONTEXT_FACTOR).roundToInt())
        val height = max(bounds.height(), (bounds.height() * CONTEXT_FACTOR).roundToInt())
        val left = (bounds.centerX() - width / 2).coerceIn(0, max(0, image.width - width))
        val top = (bounds.centerY() - height / 2).coerceIn(0, max(0, image.height - height))
        return Rect(
            left,
            top,
            min(image.width, left + width),
            min(image.height, top + height),
        )
    }

    private fun validBounds(bounds: ImageCoordinates.PixelRect, image: Bitmap): Boolean =
        bounds.left >= 0 && bounds.top >= 0 &&
            bounds.right <= image.width && bounds.bottom <= image.height

    fun close() {
        synchronized(lock) {
            interpreter?.close()
            interpreter = null
        }
    }

    private companion object {
        const val MODEL_ASSET = "nail_segmentation_mobilenet_v2.tflite"
        const val CONTEXT_FACTOR = 1.75f
        const val INFERENCE_THREADS = 4
        const val CHANNELS = 3
        const val MIN_SIZE = 12
    }
}

/**
 * Decodes a copied TFLite output buffer. Callers must snapshot tensor metadata
 * under the interpreter lock; this must not touch [Interpreter] itself.
 */
internal fun decodeTfliteSegmentationOutput(
    buffer: ByteBuffer,
    shape: IntArray,
    dataType: DataType,
    quantization: org.tensorflow.lite.Tensor.QuantizationParams,
): FloatArray? {
    if (shape.size != 4) return null
    val channels: Int
    val height: Int
    val width: Int
    if (shape[3] <= MAX_SEGMENT_CHANNELS) {
        height = shape[1]
        width = shape[2]
        channels = shape[3]
    } else if (shape[1] <= MAX_SEGMENT_CHANNELS) {
        channels = shape[1]
        height = shape[2]
        width = shape[3]
    } else {
        return null
    }
    if (channels < 1) return null

    val values = FloatArray(height * width)
    for (index in values.indices) {
        val channelValues = FloatArray(channels)
        for (channel in 0 until channels) {
            channelValues[channel] = readTfliteValue(buffer, dataType, quantization)
        }
        values[index] = if (channels == 1) {
            normalizeTfliteProbability(channelValues[0])
        } else {
            softmaxPositiveChannel(channelValues)
        }
    }
    return values
}

private fun readTfliteValue(
    buffer: ByteBuffer,
    dataType: DataType,
    quantization: org.tensorflow.lite.Tensor.QuantizationParams,
): Float {
    val raw = when (dataType) {
        DataType.FLOAT32 -> buffer.float
        DataType.UINT8 -> (buffer.get().toInt() and 0xFF).toFloat()
        DataType.INT8 -> buffer.get().toFloat()
        else -> return 0f
    }
    return when (dataType) {
        DataType.FLOAT32 -> raw
        DataType.UINT8, DataType.INT8 -> (raw - quantization.zeroPoint) * quantization.scale
        else -> raw
    }
}

internal fun normalizeTfliteProbability(value: Float): Float = when {
    value in 0f..1f -> value
    else -> 1f / (1f + exp(-value))
}

internal fun softmaxPositiveChannel(values: FloatArray): Float {
    val maxValue = values.maxOrNull() ?: return 0f
    var sum = 0f
    for (value in values) sum += exp(value - maxValue)
    val positive = exp(values.last() - maxValue)
    return (positive / sum).coerceIn(0f, 1f)
}

private const val MAX_SEGMENT_CHANNELS = 4

/**
 * Convex hull (image coordinates) of the non-zero pixels of [alpha], using the
 * outer corners of the leftmost and rightmost pixel of each row. Returns null
 * when there are fewer than 3 hull points.
 */
internal fun componentHull(
    alpha: ByteArray,
    width: Int,
    height: Int,
    originX: Int,
    originY: Int,
): List<ImageCoordinates.PixelPoint>? {
    val pts = ArrayList<Pair<Float, Float>>()
    for (y in 0 until height) {
        var minX = -1
        var maxX = -1
        val row = y * width
        for (x in 0 until width) {
            if (alpha[row + x].toInt() and 0xFF != 0) {
                if (minX < 0) minX = x
                maxX = x
            }
        }
        if (minX < 0) continue
        val top = (originY + y).toFloat()
        val bottom = top + 1f
        val left = (originX + minX).toFloat()
        val right = (originX + maxX + 1).toFloat()
        pts += left to top
        pts += left to bottom
        pts += right to top
        pts += right to bottom
    }
    if (pts.size < 3) return null
    val sorted = pts.distinct().sortedWith(compareBy<Pair<Float, Float>>({ it.first }, { it.second }))
    if (sorted.size < 3) return null
    fun cross(o: Pair<Float, Float>, a: Pair<Float, Float>, b: Pair<Float, Float>): Float =
        (a.first - o.first) * (b.second - o.second) - (a.second - o.second) * (b.first - o.first)
    val lower = ArrayList<Pair<Float, Float>>()
    for (p in sorted) {
        while (lower.size >= 2 && cross(lower[lower.size - 2], lower[lower.size - 1], p) <= 0f) lower.removeAt(lower.size - 1)
        lower += p
    }
    val upper = ArrayList<Pair<Float, Float>>()
    for (p in sorted.asReversed()) {
        while (upper.size >= 2 && cross(upper[upper.size - 2], upper[upper.size - 1], p) <= 0f) upper.removeAt(upper.size - 1)
        upper += p
    }
    val hull = lower.dropLast(1) + upper.dropLast(1)
    if (hull.size < 3) return null
    return hull.map { ImageCoordinates.PixelPoint(it.first, it.second) }
}
