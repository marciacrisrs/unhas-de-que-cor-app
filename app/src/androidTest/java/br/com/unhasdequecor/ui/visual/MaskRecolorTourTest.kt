package br.com.unhasdequecor.ui.visual

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.Color
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.unhasdequecor.data.vision.nail.PolishMaskRecolorer
import java.io.File
import org.junit.Test
import org.junit.runner.RunWith

/** Temporário: pinta cada mão de exemplo com a máscara, para revisão visual. */
@RunWith(AndroidJUnit4::class)
class MaskRecolorTourTest {
    @Test
    fun recolorSamples() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val dir = InstrumentationRegistry.getArguments().getString("additionalTestOutputDir")?.let(::File)
            ?: File(checkNotNull(context.getExternalFilesDir(null)), "screen-tour")
        dir.mkdirs()
        val ids = listOf("clara_vermelho", "media_rosa", "morena_clara_coral", "retinta_vinho")
        val colors = mapOf(
            "rosa" to Color(0xFFF2B5C4),
            "vermelho" to Color(0xFFB0102A),
            "verde" to Color(0xFF1F5C4A),
            "nude" to Color(0xFFD9A48C),
        )
        for (id in ids) {
            val photo = context.assets.open("hand_samples/hand_sample_$id.webp").use(BitmapFactory::decodeStream)
            val mask = checkNotNull(PolishMaskRecolorer.loadMask(context, id)) { "mask $id" }
            for ((name, color) in colors) {
                val out = checkNotNull(PolishMaskRecolorer.recolor(photo, mask, color)) { "recolor $id" }
                File(dir, "pintura_${id}_$name.png").outputStream().use {
                    out.compress(Bitmap.CompressFormat.PNG, 100, it)
                }
            }
        }
    }
}
