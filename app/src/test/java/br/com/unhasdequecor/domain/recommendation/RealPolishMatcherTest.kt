package br.com.unhasdequecor.domain.recommendation

import br.com.unhasdequecor.data.catalog.DefaultColorCatalog
import br.com.unhasdequecor.data.catalog.RealPolishCatalog
import br.com.unhasdequecor.domain.model.RealPolish
import com.google.common.collect.Range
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
        assertThat(matcher.closestTo(byId.getValue("preto_glam"))?.name).isEqualTo("Café do Brasil")
        assertThat(matcher.closestTo(byId.getValue("vinho_noite"))?.brand).isEqualTo("Impala")
        assertThat(matcher.closestTo(byId.getValue("vermelho_cereja"))?.name).isEqualTo("Padrãozinho Para Quem?")
    }

    @Test
    fun `estimated tone only counts when it is very close`() {
        // ΔE ≈ 10 do alvo: passa no limite oficial (13), não no estimado (8).
        val target = 0xFFC00000
        val official = red.copy(id = "official", hex = 0xFFA60000)
        val estimated = official.copy(id = "estimated", estimated = true)
        assertThat(RealPolishMatcher.deltaE(RealPolishMatcher.toLab(target), RealPolishMatcher.toLab(official.hex)))
            .isIn(Range.open(8.0, 13.0))
        assertThat(RealPolishMatcher(listOf(official)).closestTo(target)).isEqualTo(official)
        assertThat(RealPolishMatcher(listOf(estimated)).closestTo(target)).isNull()
    }

    @Test
    fun `close estimated tone still wins over a farther official one`() {
        val official = red.copy(id = "official", hex = 0xFFA60000)
        val estimated = red.copy(id = "estimated", hex = 0xFFBE0204, estimated = true)
        assertThat(RealPolishMatcher(listOf(official, estimated)).closestTo(0xFFC00000)).isEqualTo(estimated)
    }
}
