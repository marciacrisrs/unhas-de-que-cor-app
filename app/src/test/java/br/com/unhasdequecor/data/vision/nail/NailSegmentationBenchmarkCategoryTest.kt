package br.com.unhasdequecor.data.vision.nail

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class NailSegmentationBenchmarkCategoryTest {

    private fun score(iou: Float, outside: Float) = NailSegmentationScore(
        intersectionOverUnion = iou,
        precision = 1f - outside,
        recall = iou,
        boundaryErrorPx = 1f,
        falsePositiveRatio = outside,
    )

    @Test
    fun `averages each category separately`() {
        val reports = NailSegmentationBenchmark.byCategory(
            listOf(
                "pele clara" to score(iou = 0.8f, outside = 0.02f),
                "pele clara" to score(iou = 0.6f, outside = 0.04f),
                "pele retinta" to score(iou = 0.5f, outside = 0.10f),
            ),
        )

        val clara = reports.single { it.category == "pele clara" }
        assertThat(clara.photos).isEqualTo(2)
        assertThat(clara.meanIou).isWithin(1e-4f).of(0.7f)
        assertThat(clara.meanOutsideRatio).isWithin(1e-4f).of(0.03f)
    }

    @Test
    fun `flags a category over the outside target that the overall mean hides`() {
        val reports = NailSegmentationBenchmark.byCategory(
            listOf(
                "pele clara" to score(iou = 0.9f, outside = 0.01f),
                "pele clara" to score(iou = 0.9f, outside = 0.01f),
                "pele clara" to score(iou = 0.9f, outside = 0.01f),
                "pele retinta" to score(iou = 0.6f, outside = 0.12f),
            ),
        )

        assertThat(reports.single { it.category == "pele retinta" }.withinOutsideTarget).isFalse()
        assertThat(reports.single { it.category == "pele clara" }.withinOutsideTarget).isTrue()
    }

    @Test
    fun `lists the category with most paint outside the nail first`() {
        val reports = NailSegmentationBenchmark.byCategory(
            listOf(
                "luz boa" to score(iou = 0.8f, outside = 0.03f),
                "luz baixa" to score(iou = 0.5f, outside = 0.20f),
                "contraluz" to score(iou = 0.6f, outside = 0.08f),
            ),
        )

        assertThat(reports.map { it.category }).containsExactly("luz baixa", "contraluz", "luz boa").inOrder()
    }

    @Test
    fun `short term target is five percent of the paint outside the nail`() {
        assertThat(NailSegmentationBenchmark.SHORT_TERM_MAX_OUTSIDE_RATIO).isEqualTo(0.05f)
    }
}
