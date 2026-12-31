package no1.farabank.controls

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun LeadingGlyph(text: String, tag: String) {
	Box(
		modifier = Modifier
			.size(24.dp)
			.semantics(mergeDescendants = true) {
				testTag = tag
			},
		contentAlignment = Alignment.Center,
	) {
		Text(
			text = text,
			maxLines = 1,
			softWrap = false,
			style = TextStyle(
				fontFamily = LocalTextStyle.current.fontFamily,
				fontSize = 16.sp,
				textAlign = TextAlign.Center,
				textDirection = TextDirection.Ltr,
			),
		)
	}
}
