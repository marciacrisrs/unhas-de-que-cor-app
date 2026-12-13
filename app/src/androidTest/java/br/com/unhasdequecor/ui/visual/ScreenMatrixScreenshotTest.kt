package br.com.unhasdequecor.ui.visual

import android.graphics.Bitmap
import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import br.com.unhasdequecor.domain.model.ColorRecommendation
import br.com.unhasdequecor.domain.model.HistoryEntry
import br.com.unhasdequecor.domain.model.NailColor
import br.com.unhasdequecor.domain.model.NailStyle
import br.com.unhasdequecor.domain.model.RecommendationContext
import br.com.unhasdequecor.domain.model.RecommendationSource
import br.com.unhasdequecor.ui.home.HomeActions
import br.com.unhasdequecor.ui.home.HomeContent
import br.com.unhasdequecor.ui.home.HomeUiState
import br.com.unhasdequecor.ui.result.ResultSuccessContent
import br.com.unhasdequecor.ui.result.ResultTopBar
import br.com.unhasdequecor.ui.result.ResultUiState
import br.com.unhasdequecor.ui.theme.UnhasDeQueCorTheme
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

/**
 * Matriz visual (issue #122): Home e Resultado em tema claro/escuro, fonte normal/maior
 * e largura do aparelho/tela estreita. Gera um PNG por combinação; não compara pixels.
 *
 * Os PNGs vão para o diretório de saída adicional dos testes conectados, que o Gradle
 * copia para app/build/outputs/connected_android_test_additional_output/ e o CI publica
 * como artefato "screen-matrix".
 */
@RunWith(Parameterized::class)
class ScreenMatrixScreenshotTest(private val variant: Variant) {

    data class Variant(
        val darkTheme: Boolean,
        val fontScale: Float,
        val width: Dp?,
    ) {
        val label: String
            get() = buildString {
                append(if (darkTheme) "dark" else "light")
                append("_font").append((fontScale * PERCENT).toInt())
                append(if (width == null) "_device" else "_w${width.value.toInt()}")
            }

        override fun toString(): String = label
    }

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun home() = capture("home") {
        HomeContent(state = sampleHomeState, actions = HomeActions())
    }

    @Test
    fun result() = capture("result") {
        Column(modifier = Modifier.fillMaxSize()) {
            ResultTopBar(onBack = {})
            ResultSuccessContent(
                state = sampleResultState,
                nailTryOnPipeline = null,
                onOpenHandReference = {},
                onOpenLiveTryOn = {},
                onToggleFavorite = {},
                onSelectColor = {},
                onRecommendAgain = {},
                onOpenHistory = {},
            )
        }
    }

    private fun capture(screen: String, content: @Composable () -> Unit) {
        composeRule.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, variant.fontScale)) {
                UnhasDeQueCorTheme(darkTheme = variant.darkTheme) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        val frame = variant.width?.let { Modifier.width(it).fillMaxHeight() } ?: Modifier.fillMaxSize()
                        Surface(
                            modifier = frame.testTag(SCREEN_TAG),
                            color = MaterialTheme.colorScheme.background,
                        ) { content() }
                    }
                }
            }
        }
        composeRule.waitForIdle()
        val bitmap = composeRule.onNodeWithTag(SCREEN_TAG).captureToImage().asAndroidBitmap()
        val file = File(outputDir(), "${screen}_${variant.label}.png")
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, it) }
        Log.i(TAG, "Saved ${file.absolutePath}")
    }

    private fun outputDir(): File {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val fromRunner = InstrumentationRegistry.getArguments().getString("additionalTestOutputDir")
        val dir = fromRunner?.let(::File)
            ?: File(checkNotNull(instrumentation.targetContext.getExternalFilesDir(null)), "screen-matrix")
        dir.mkdirs()
        return dir
    }

    companion object {
        private const val TAG = "ScreenMatrix"
        private const val SCREEN_TAG = "screen-matrix-root"
        private const val PERCENT = 100
        private const val PNG_QUALITY = 100
        private const val LARGE_FONT = 1.3f
        private val NARROW_WIDTH = 320.dp

        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun variants(): List<Variant> = buildList {
            for (dark in listOf(false, true)) {
                for (font in listOf(1f, LARGE_FONT)) {
                    for (width in listOf<Dp?>(null, NARROW_WIDTH)) {
                        add(Variant(darkTheme = dark, fontScale = font, width = width))
                    }
                }
            }
        }

        private val sampleColor = NailColor(
            id = "malva-suave",
            name = "Malva Suave",
            hex = 0xFFB48A9A,
            tags = listOf(NailStyle.ROMANTICO),
            description = "Um rosado acinzentado, delicado e elegante.",
            tip = "Combina com acabamento cremoso e unhas curtas.",
        )

        private val similarColors = listOf(
            sampleColor.copy(id = "rosa-antigo", name = "Rosa Antigo", hex = 0xFFC48B98),
            sampleColor.copy(id = "nude-rose", name = "Nude Rosé", hex = 0xFFE3B5B0),
            sampleColor.copy(id = "vinho", name = "Vinho", hex = 0xFF6D1A2E),
        )

        private val sampleHomeState = HomeUiState(
            displayName = "Márcia",
            recentColors = (listOf(sampleColor) + similarColors).mapIndexed { index, color ->
                HistoryEntry(
                    id = index.toLong(),
                    colorId = color.id,
                    colorName = color.name,
                    colorHex = color.hex,
                    tags = color.tags,
                    source = RecommendationSource.FOR_ME,
                    occasion = null,
                    mood = null,
                    createdAtEpochMs = 0L,
                )
            },
            inspiration = sampleColor,
            showHandInvite = true,
        )

        private val sampleResultState = ResultUiState(
            isLoading = false,
            recommendation = ColorRecommendation(
                color = sampleColor,
                similarColors = similarColors,
                source = RecommendationSource.FOR_ME,
                context = RecommendationContext(),
                rationale = "Escolhida porque combina com o seu estilo romântico.",
            ),
        )
    }
}
