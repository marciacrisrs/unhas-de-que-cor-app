package br.com.unhasdequecor.ui.tryon

/**
 * Escolha da lente do Live Try-On.
 *
 * Abre na traseira: a pessoa segura o celular com uma mão e filma a outra, como
 * na foto. A frontal fica a um toque (botão de trocar câmera). Cai para a lente
 * que existir, porque forçar uma lente ausente derruba o app em tablets e emuladores.
 */
internal enum class LiveTryOnLens {
    FRONT,
    BACK,
}

internal object LiveTryOnCamera {
    fun lens(
        hasFront: Boolean,
        hasBack: Boolean,
        preferred: LiveTryOnLens = LiveTryOnLens.BACK,
    ): LiveTryOnLens? = when {
        preferred == LiveTryOnLens.BACK && hasBack -> LiveTryOnLens.BACK
        preferred == LiveTryOnLens.FRONT && hasFront -> LiveTryOnLens.FRONT
        hasBack -> LiveTryOnLens.BACK
        hasFront -> LiveTryOnLens.FRONT
        else -> null
    }

    fun canSwitch(hasFront: Boolean, hasBack: Boolean): Boolean = hasFront && hasBack

    fun other(lens: LiveTryOnLens): LiveTryOnLens = when (lens) {
        LiveTryOnLens.FRONT -> LiveTryOnLens.BACK
        LiveTryOnLens.BACK -> LiveTryOnLens.FRONT
    }

    fun shouldMirror(lens: LiveTryOnLens): Boolean = lens == LiveTryOnLens.FRONT
}
