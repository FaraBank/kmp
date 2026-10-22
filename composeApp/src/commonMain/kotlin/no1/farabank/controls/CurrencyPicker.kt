package no1.farabank.controls

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import no1.farabank.api.model.CurrencyPublicPortable
import no1.farabank.generated.resources.Res
import no1.farabank.generated.resources.choose_currency
import no1.farabank.generated.resources.label_currency
import no1.farabank.generated.resources.no_matching_currencies
import no1.farabank.generated.resources.search_currencies
import no1.farabank.utility.isUseful
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CurrencyPicker(
	currencies: List<CurrencyPublicPortable>,
	selected: CurrencyPublicPortable?,
	onSelect: (CurrencyPublicPortable) -> Unit,
	modifier: Modifier = Modifier,
	error: String?,
) {
	var open by remember { mutableStateOf(false) }
	var query by remember { mutableStateOf("") }
	val labeled = currencies.map { it to it.label() }
	val visible = remember(labeled, query) { labeled.matchingCurrencyQuery(query) }
	val selectedName = selected?.let { currency -> labeled.first { it.first == currency }.first.textual() }.orEmpty()

	Box(modifier = modifier.fillMaxWidth()) {
		TextField(
			leadingIcon = {
				val flag = selected?.flag
				if (flag.isNullOrBlank()) {
					Icon(Icons.Filled.CurrencyExchange, contentDescription = null)
				} else {
					LeadingGlyph(flag, "currency-flag")
				}
			},
			value = selectedName,
			onValueChange = {},
			readOnly = true,
			label = { Text(stringResource(Res.string.label_currency)) },
			supportingText = if (error.isNullOrEmpty()) null else {
				{ Text(error) }
			},
			isError = error.isUseful(),
			modifier = Modifier.fillMaxWidth(),
		)
		Box(
			Modifier
				.matchParentSize()
				.testTag("currency")
				.clickable {
					query = ""
					open = true
				},
		)
	}

	if (open) {
		ModalBottomSheet(
			onDismissRequest = { open = false },
			sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
		) {
			Column(
				modifier = Modifier
					.fillMaxWidth()
					.imePadding()
					.padding(horizontal = 16.dp)
					.padding(bottom = 24.dp),
				verticalArrangement = Arrangement.spacedBy(12.dp),
			) {
				Text(stringResource(Res.string.choose_currency))
				TextField(
					value = query,
					onValueChange = { query = it },
					label = { Text(stringResource(Res.string.search_currencies)) },
					singleLine = true,
					modifier = Modifier
						.fillMaxWidth()
						.testTag("currency-search"),
				)
				if (visible.isEmpty()) {
					Text(stringResource(Res.string.no_matching_currencies))
				} else {
					LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 480.dp)) {
						items(
							items = visible,
							key = { (currency, _) -> currency.label() },
						) { (currency, name) ->
							ListItem(
								headlineContent = { Text(name) },
								modifier = Modifier
									.fillMaxWidth()
									.clickable {
										onSelect(currency)
										open = false
									},
							)
						}
					}
				}
			}
		}
	}
}

private fun CurrencyPublicPortable.label(): String {
	return "$symbol $flag $key $name"
}

private fun CurrencyPublicPortable.textual(): String {
	return "$symbol $key $name"
}

private fun List<Pair<CurrencyPublicPortable, String>>.matchingCurrencyQuery(
	query: String,
): List<Pair<CurrencyPublicPortable, String>> {
	val needle = query.trim()
	if (needle.isEmpty()) return this
	return filter { (currency, name) -> name.contains(needle, ignoreCase = true) }
}
