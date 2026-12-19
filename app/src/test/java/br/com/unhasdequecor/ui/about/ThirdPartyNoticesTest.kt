package br.com.unhasdequecor.ui.about

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ThirdPartyNoticesTest {

    @Test
    fun `credits the nail segmentation model with author, project and declared license`() {
        val model = ThirdPartyNotices.entries.single { it.name.contains("segmentação de unhas") }

        assertThat(model.author).isEqualTo("Ferri Krisdiantoro")
        assertThat(model.source).isEqualTo("https://github.com/ferrikrisdiantoro/nail-color-studio")
        assertThat(model.license).contains("MIT")
    }

    @Test
    fun `credits the libraries and fonts bundled with the app`() {
        val names = ThirdPartyNotices.entries.map { it.name }

        assertThat(names).containsAtLeast("MediaPipe Hand Landmarker", "TensorFlow Lite", "Playfair Display", "Poppins")
    }

    @Test
    fun `plain text lists every entry with its license`() {
        val text = ThirdPartyNotices.asPlainText()

        ThirdPartyNotices.entries.forEach { entry ->
            assertThat(text).contains(entry.name)
            assertThat(text).contains(entry.license)
        }
    }
}
