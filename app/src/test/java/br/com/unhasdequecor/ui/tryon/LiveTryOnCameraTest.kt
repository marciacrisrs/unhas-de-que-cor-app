package br.com.unhasdequecor.ui.tryon

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class LiveTryOnCameraTest {

    @Test
    fun `opens on the back camera when both lenses exist`() {
        assertThat(LiveTryOnCamera.lens(hasFront = true, hasBack = true))
            .isEqualTo(LiveTryOnLens.BACK)
        assertThat(LiveTryOnCamera.shouldMirror(LiveTryOnLens.BACK)).isFalse()
    }

    @Test
    fun `honours the front camera when the person switches to it`() {
        assertThat(
            LiveTryOnCamera.lens(hasFront = true, hasBack = true, preferred = LiveTryOnLens.FRONT),
        ).isEqualTo(LiveTryOnLens.FRONT)
        assertThat(LiveTryOnCamera.shouldMirror(LiveTryOnLens.FRONT)).isTrue()
    }

    @Test
    fun `falls back to the lens that exists`() {
        assertThat(LiveTryOnCamera.lens(hasFront = true, hasBack = false))
            .isEqualTo(LiveTryOnLens.FRONT)
        assertThat(
            LiveTryOnCamera.lens(hasFront = false, hasBack = true, preferred = LiveTryOnLens.FRONT),
        ).isEqualTo(LiveTryOnLens.BACK)
    }

    @Test
    fun `returns null when the device has no camera`() {
        assertThat(LiveTryOnCamera.lens(hasFront = false, hasBack = false)).isNull()
    }

    @Test
    fun `switch is offered only with both lenses`() {
        assertThat(LiveTryOnCamera.canSwitch(hasFront = true, hasBack = true)).isTrue()
        assertThat(LiveTryOnCamera.canSwitch(hasFront = false, hasBack = true)).isFalse()
        assertThat(LiveTryOnCamera.other(LiveTryOnLens.BACK)).isEqualTo(LiveTryOnLens.FRONT)
    }
}
