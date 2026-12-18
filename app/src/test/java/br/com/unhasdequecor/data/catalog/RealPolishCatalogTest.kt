package br.com.unhasdequecor.data.catalog

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class RealPolishCatalogTest {

    @Test
    fun `catalog has unique ids, brand and name`() {
        val polishes = RealPolishCatalog.polishes
        assertThat(polishes).isNotEmpty()
        assertThat(polishes.map { it.id }.toSet()).hasSize(polishes.size)
        polishes.forEach { polish ->
            assertThat(polish.brand).isNotEmpty()
            assertThat(polish.name).isNotEmpty()
            assertThat(polish.hex ushr 24).isEqualTo(0xFFL)
        }
    }

    @Test
    fun `only the brand with an official color sample has exact tones`() {
        val (estimated, official) = RealPolishCatalog.polishes.partition { it.estimated }
        assertThat(official.map { it.brand }.toSet()).containsExactly("Risqué")
        assertThat(estimated.map { it.brand }.toSet()).containsExactly("Impala", "Colorama", "Vult", "Avon")
    }
}
