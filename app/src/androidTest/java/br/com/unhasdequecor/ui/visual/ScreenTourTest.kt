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
        step("02_home_rolada") { scrollDown() }
        step("03_contexto") { scrollUp(); desc("Escolher minha cor").performClick() }
        step("04_contexto_selecionado") { text("Dia a dia").performClick(); text("Romântica").performClick() }
        step("05_resultado") { text("Continuar").performClick(); settle(LONG_WAIT) }
        step("06_resultado_rolado") { scrollDown() }
        step("07_resultado_rolado_fim") { scrollDown() }
        step("08_ao_vivo") { scrollUp(); scrollUp(); text("Ao vivo").performClick(); settle(LONG_WAIT) }
        step("09_escolha_por_mim") {
            back(); back(); back()
            text("Escolha por mim").performClick()
            settle(LONG_WAIT)
        }
        step("10_historico") { back(); desc("Ir para histórico").performClick() }
        step("11_favoritos") { desc("Ir para favoritos").performClick() }
        step("12_perfil") { desc("Ir para perfil").performClick() }
        step("13_estilo") { desc("Definir meu estilo").performClick() }
        step("14_minha_mao") { back(); desc("Cadastrar minha mão").performClick(); settle(LONG_WAIT) }
        step("15_sobre") { back(); desc("Abrir sobre o app").performClick() }
        step("16_sobre_rolada") { scrollDown() }
    }

    private fun text(value: String): SemanticsNodeInteraction =
        rule.onAllNodesWithText(value, substring = true, useUnmergedTree = true).onFirst()

    private fun desc(value: String): SemanticsNodeInteraction =
        rule.onAllNodesWithContentDescription(value, substring = true).onFirst()

    private fun scrollDown() = rule.onRoot().performTouchInput { swipeUp() }

    private fun scrollUp() = rule.onRoot().performTouchInput { swipeDown() }

    private fun back() {
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        settle()
    }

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
