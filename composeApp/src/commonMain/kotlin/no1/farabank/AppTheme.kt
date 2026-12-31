package no1.farabank

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import no1.farabank.generated.resources.Res
import no1.farabank.generated.resources.vazirmatn_medium
import no1.farabank.generated.resources.vazirmatn_regular
import no1.farabank.settings.AppLanguage
import org.jetbrains.compose.resources.Font

/** Shows [content] in [language], with the colors and the font of the app. */
@Composable
fun AppTheme(language: AppLanguage, content: @Composable () -> Unit) {
	LocalizedContent(language) {
		MaterialTheme(
			colorScheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme(),
			typography = when (language) {
				AppLanguage.English -> Typography()
				AppLanguage.Persian -> Typography().withFont(vazirmatn())
			},
			content = content,
		)
	}
}

@Composable
private fun vazirmatn() = FontFamily(
	Font(Res.font.vazirmatn_regular, FontWeight.Normal),
	Font(Res.font.vazirmatn_medium, FontWeight.Medium),
)

private fun Typography.withFont(family: FontFamily) = Typography(
	displayLarge = displayLarge.copy(fontFamily = family),
	displayMedium = displayMedium.copy(fontFamily = family),
	displaySmall = displaySmall.copy(fontFamily = family),
	headlineLarge = headlineLarge.copy(fontFamily = family),
	headlineMedium = headlineMedium.copy(fontFamily = family),
	headlineSmall = headlineSmall.copy(fontFamily = family),
	titleLarge = titleLarge.copy(fontFamily = family),
	titleMedium = titleMedium.copy(fontFamily = family),
	titleSmall = titleSmall.copy(fontFamily = family),
	bodyLarge = bodyLarge.copy(fontFamily = family),
	bodyMedium = bodyMedium.copy(fontFamily = family),
	bodySmall = bodySmall.copy(fontFamily = family),
	labelLarge = labelLarge.copy(fontFamily = family),
	labelMedium = labelMedium.copy(fontFamily = family),
	labelSmall = labelSmall.copy(fontFamily = family),
)
