package no1.farabank.controls

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val BarWidth = 3.dp
private val MinThumbHeight = 24.dp

/** A column with a scrollbar at its end side, shown only while the content is taller than the column. */
@Composable
fun ScrollableColumn(
	modifier: Modifier = Modifier,
	verticalArrangement: Arrangement.Vertical = Arrangement.Top,
	horizontalAlignment: Alignment.Horizontal = Alignment.Start,
	content: @Composable ColumnScope.() -> Unit,
) {
	val scroll = rememberScrollState()
	Box(modifier) {
		Column(
			// The padding keeps the content clear of the scrollbar. It is small, so a whole IBAN fits on a phone.
			modifier = Modifier.fillMaxWidth().verticalScroll(scroll).padding(end = BarWidth * 2),
			verticalArrangement = verticalArrangement,
			horizontalAlignment = horizontalAlignment,
			content = content,
		)
		// The maximum is Int.MAX_VALUE until the content is measured.
		if (scroll.maxValue in 1..<Int.MAX_VALUE) {
			val color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
			Canvas(Modifier.matchParentSize().testTag("scrollbar")) {
				val width = BarWidth.toPx()
				val height = (size.height * size.height / (size.height + scroll.maxValue))
					.coerceAtLeast(MinThumbHeight.toPx())
					.coerceAtMost(size.height)
				val top = (size.height - height) * scroll.value / scroll.maxValue
				val left = if (layoutDirection == LayoutDirection.Rtl) 0f else size.width - width
				drawRoundRect(color, Offset(left, top), Size(width, height), CornerRadius(width / 2))
			}
		}
	}
}
