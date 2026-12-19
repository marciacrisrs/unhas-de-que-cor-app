package br.com.unhasdequecor.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Paleta dos boards de identidade (design/guia).
 *
 * Claro (board TEMA CLARO):
 * #FCF1EE base · #E45C8B primária (acentos, FAB, chips) · #9B4D8C secundária ·
 * #3A1F2B destaque / texto · #F6D8CE neutra.
 * Botões cheios usam #C93B74, um tom mais fundo da primária, para o texto branco
 * passar no contraste AA (4,8:1; com #E45C8B seria 3,4:1).
 *
 * Escuro (board TEMA ESCURO):
 * #1A1120 base · #D9468B ação · #FFB6D5 diversão ·
 * #2C1F29 cards · #FCF1EE texto
 */
val BrandBase = Color(0xFFFCF1EE)
val BrandSoftSurface = Color(0xFFF6D8CE)
val BrandFun = Color(0xFFE45C8B)
val BrandAction = Color(0xFFC93B74)
val BrandInk = Color(0xFF3A1F2B)
val BrandPlum = Color(0xFF9B4D8C)
val BrandBlush = Color(0xFFFADCE7)
val BrandMuted = Color(0xFF6B4B58)
val BrandOnFun = Color(0xFF2E1822)

val BrandOnAction = Color(0xFFFFFFFF)
val BrandCard = Color(0xFFFFFAF8)
val BrandOutline = Color(0xFFE8C3CE)
val BrandOutlineSoft = Color(0xFFF3DEE3)

val DarkBase = Color(0xFF1A1120)
val DarkSoftSurface = Color(0xFF2C1F29)
val DarkFun = Color(0xFFFFB6D5)
val DarkAction = Color(0xFFD9468B)
val DarkInk = Color(0xFFFCF1EE)
val DarkCard = Color(0xFF2C1F29)
val DarkOutline = Color(0xFF4A3340)
val DarkOnAction = Color(0xFFFFFFFF)

val LightBase = BrandBase
val LightPrimary = BrandAction
val LightSecondary = BrandFun
val LightHighlight = BrandInk
val LightNeutral = BrandSoftSurface
val LightOnPrimary = BrandOnAction
val LightSurface = BrandCard
val LightOutline = BrandOutline

val DarkPrimary = DarkAction
val DarkSecondary = DarkFun
val DarkHighlight = DarkInk
val DarkSurface = DarkCard
val DarkOnPrimary = DarkOnAction
