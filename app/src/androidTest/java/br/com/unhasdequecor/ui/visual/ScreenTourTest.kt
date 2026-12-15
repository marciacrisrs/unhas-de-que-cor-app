package br.com.unhasdequecor.ui.visual

import android.Manifest
import android.graphics.Bitmap
import android.util.Log
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.unhasdequecor.MainActivity
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Passeio pelas telas do app real (temporário, para a revisão visual).
 * Cada passo tira uma captura da tela inteira; um passo que falha só é registrado no log.
 */
@RunWith(AndroidJUnit4::class)
class ScreenTourTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val prefix = InstrumentationRegistry.getArguments().getString("tourPrefix") ?: "tour"

    @Test
    fun tour() {
        instrumentation.uiAutomation.grantRuntimePermission(
            instrumentation.targetContext.packageName,
            Manifest.permission.CAMERA,
        )
        settle(LONG_WAIT)
        shot("01_home")
        step("00a_historico_vazio") { tap(desc("Ir para histórico")) }
        step("00b_favoritos_vazio") { tap(desc("Ir para favoritos")) }
        step("00c_perfil") { tap(desc("Ir para perfil")) }
        step("00d_volta_inicio") { tap(desc("Ir para início")) }
        step("02_home_rolada") { scrollDown() }
        step("03_contexto") { tap(desc("Escolher minha cor")) }
        step("04_contexto_selecionado") { tap(desc("Dia a dia")); tap(desc("Romântica")) }
        step("05_resultado") { tap(text("Continuar")); settle(LONG_WAIT) }
        step("06_resultado_rolado") { scrollDown() }
        step("07_resultado_rolado_fim") { scrollDown(); scrollDown() }
        step("08_ao_vivo") { tap(text("Ao vivo")); settle(LONG_WAIT) }
        step("09_escolha_por_mim") {
            tap(desc("Voltar"))
            tap(desc("Voltar"))
            tap(desc("Voltar"))
            tap(desc("Ir para início"))
            tap(text("Escolha por mim"))
            settle(LONG_WAIT)
        }
        step("10_historico") { tap(desc("Voltar")); tap(desc("Ir para histórico")) }
        step("11_favoritos") { tap(desc("Ir para favoritos")) }
        step("12_perfil") { tap(desc("Ir para perfil")) }
        step("13_estilo") { tap(desc("Definir meu estilo")) }
        step("14_minha_mao") { tap(desc("Voltar")); tap(desc("Cadastrar minha mão")); settle(LONG_WAIT) }
        step("15_sobre") { tap(desc("Voltar")); tap(desc("Abrir sobre o app")) }
        step("16_sobre_rolada") { scrollDown() }
    }

    private fun tap(node: SemanticsNodeInteraction) {
        runCatching { node.performScrollTo() }
        node.performClick()
        settle()
    }

    private fun text(value: String): SemanticsNodeInteraction =
        rule.onAllNodesWithText(value, substring = true, ignoreCase = true, useUnmergedTree = true).onFirst()

    private fun desc(value: String): SemanticsNodeInteraction =
        rule.onAllNodesWithContentDescription(value, substring = true).onFirst()

    private fun scrollDown() = rule.onRoot().performTouchInput { swipeUp() }

    private fun scrollUp() = rule.onRoot().performTouchInput { swipeDown() }

    private fun step(name: String, action: () -> Unit) {
        runCatching {
            action()
            settle()
        }.onFailure { Log.w(TAG, "Passo $name falhou", it) }
        shot(name)
    }

    private fun settle(millis: Long = SHORT_WAIT) {
        rule.waitForIdle()
        Thread.sleep(millis)
        rule.waitForIdle()
    }

    private fun shot(name: String) {
        val bitmap = instrumentation.uiAutomation.takeScreenshot() ?: return
        val dir = InstrumentationRegistry.getArguments().getString("additionalTestOutputDir")?.let(::File)
            ?: File(checkNotNull(instrumentation.targetContext.getExternalFilesDir(null)), "screen-tour")
        dir.mkdirs()
        val file = File(dir, "${prefix}_$name.png")
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, it) }
        Log.i(TAG, "Saved ${file.absolutePath}")
    }

    companion object {
        private const val TAG = "ScreenTour"
        private const val SHORT_WAIT = 900L
        private const val LONG_WAIT = 2500L
        private const val PNG_QUALITY = 100
    }
}
