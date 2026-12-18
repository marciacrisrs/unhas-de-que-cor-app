package br.com.unhasdequecor.domain.usage

/**
 * Eventos contados só no aparelho para o resumo do teste fechado.
 * Nada aqui sai do celular sem a pessoa tocar em "Enviar resumo".
 */
enum class UsageEvent {
    APP_OPENED,
    RECOMMENDATION_SHOWN,
    FAVORITE_ADDED,
    LIVE_TRY_ON_OPENED,
}
