package br.com.unhasdequecor.domain.recommendation

import br.com.unhasdequecor.data.catalog.DefaultColorCatalog
import br.com.unhasdequecor.data.catalog.RealPolishCatalog
import br.com.unhasdequecor.domain.model.RealPolish
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class RealPolishMatcherTest {

    private val red = RealPolish(id = "red", brand = "Marca", name = "Vermelho", hex = 0xFFC00000)
    private val blue = RealPolish(id = "blue", brand = "Marca", name = "Azul", hex = 0xFF0000C0)

    @Test
    fun `picks the closest polish`() {
        val matcher = RealPolishMatcher(listOf(red, blue))
        assertThat(matcher.closestTo(0xFFB01010)).isEqualTo(red)
        assertThat(matcher.closestTo(0xFF1010B0)).isEqualTo(blue)
    }

    @Test
    fun `returns null when nothing is close enough`() {
        val matcher = RealPolishMatcher(listOf(red, blue))
        assertThat(matcher.closestTo(0xFF00C000)).isNull()
        assertThat(RealPolishMatcher(emptyList()).closestTo(0xFFC00000)).isNull()
    }

    @Test
    fun `identical colors have zero distance`() {
        val lab = RealPolishMatcher.toLab(0xFF7A4E6E)
        assertThat(RealPolishMatcher.deltaE(lab, lab)).isEqualTo(0.0)
    }

    @Test
    fun `white and black sit at the ends of lightness`() {
        assertThat(RealPolishMatcher.toLab(0xFFFFFFFF)[0]).isWithin(0.5).of(100.0)
        assertThat(RealPolishMatcher.toLab(0xFF000000)[0]).isWithin(0.5).of(0.0)
    }

    @Test
    fun `real catalog finds a polish for known app colors`() {
        val matcher = RealPolishMatcher(RealPolishCatalog.polishes)
        val byId = DefaultColorCatalog.colors.associateBy { it.id }
        assertThat(matcher.closestTo(byId.getValue("rosa_antigo"))?.name).isEqualTo("Duna")
        assertThat(matcher.closestTo(byId.getValue("nude_rosado"))?.name).isEqualTo("Cosmo & The City")
        assertThat(matcher.closestTo(byId.getValue("preto_glam"))?.name).isEqualTo("Preto Sépia")
    }
}
