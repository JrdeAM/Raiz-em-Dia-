package br.com.skala.app.ui.theme

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

private val SkalaColorScheme = lightColorScheme(
    primary = SkalaColors.Rose,
    onPrimary = Color.White,
    secondary = SkalaColors.Wine,
    onSecondary = Color.White,
    background = SkalaColors.Ivory,
    onBackground = SkalaColors.Wine,
    surface = Color.White,
    onSurface = SkalaColors.Wine,
    onSurfaceVariant = SkalaColors.Muted,
    outline = SkalaColors.Border,
    outlineVariant = SkalaColors.CardBorder,
    error = SkalaColors.Error,
)

/** Largura (em dp) para a qual os tamanhos de fonte do design foram pensados. */
private const val LARGURA_REFERENCIA_DP = 390f

/** Quanto os textos podem diminuir em telas estreitas e crescer em telas largas/tablets. */
private const val ESCALA_MIN = 0.85f
private const val ESCALA_MAX = 1.20f

/**
 * Limite da fonte grande do sistema (acessibilidade). Ainda aumenta bastante o texto, mas sem
 * quebrar botões, pílulas e cartões em telas pequenas.
 */
private const val FONTE_SISTEMA_MAX = 1.4f

/**
 * Fator aplicado a todos os `sp` do app conforme a largura da tela: celular pequeno (320dp) fica
 * em ~0,85×, o tamanho do design (390dp) em 1×, e tablets chegam a 1,2×.
 */
internal fun escalaDaTela(larguraDp: Float): Float =
    (larguraDp / LARGURA_REFERENCIA_DP).coerceIn(ESCALA_MIN, ESCALA_MAX)

/** O app usa sempre o tema claro, como definido no design. Os textos se adaptam ao tamanho da tela. */
@Composable
fun SkalaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SkalaColorScheme,
        typography = SkalaTypography,
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val densidade = LocalDensity.current
            // Em telas muito largas (tablet deitado), o menor lado manda, para o texto não ficar enorme.
            val referencia = minOf(maxWidth.value, maxHeight.value)
            val fonteSistema = densidade.fontScale.coerceAtMost(FONTE_SISTEMA_MAX)
            val escala = fonteSistema * escalaDaTela(referencia)
            CompositionLocalProvider(LocalDensity provides Density(densidade.density, escala)) {
                content()
            }
        }
    }
}
