package no1.farabank.modules.bankaccount.form

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import no1.farabank.api.model.BankEnterprisePublicPortable
import no1.farabank.generated.resources.Res
import no1.farabank.generated.resources.banks_unavailable
import no1.farabank.generated.resources.choose_bank
import no1.farabank.generated.resources.label_bank
import no1.farabank.generated.resources.no_banks
import no1.farabank.generated.resources.no_matching_banks
import no1.farabank.generated.resources.retry
import no1.farabank.generated.resources.search_banks
import no1.farabank.generated.resources.unnamed_bank
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BankEnterprisePicker(
	selected: BankEnterprisePublicPortable?,
	enterprises: List<BankEnterprisePublicPortable>,
	loading: Boolean,
	failed: Boolean,
	onOpen: () -> Unit,
	onSelect: (BankEnterprisePublicPortable) -> Unit,
	modifier: Modifier = Modifier,
) {
	var open by remember { mutableStateOf(false) }
	var query by remember { mutableStateOf("") }
	val unnamed = stringResource(Res.string.unnamed_bank)
	val visible = remember(enterprises, query) { enterprises.matchingBankQuery(query) }

	Box(modifier = modifier.fillMaxWidth()) {
		TextField(
			value = selected?.displayName(unnamed).orEmpty(),
			onValueChange = {},
			readOnly = true,
			label = { Text(stringResource(Res.string.label_bank)) },
			modifier = Modifier.fillMaxWidth(),
		)
		Box(
			Modifier
				.matchParentSize()
				.testTag("bank-enterprise")
				.clickable {
					query = ""
					open = true
					onOpen()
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
				Text(stringResource(Res.string.choose_bank))
				TextField(
					value = query,
					onValueChange = { query = it },
					label = { Text(stringResource(Res.string.search_banks)) },
					singleLine = true,
					modifier = Modifier
						.fillMaxWidth()
						.testTag("bank-search"),
				)
				when {
					loading && enterprises.isEmpty() -> {
						Row(
							modifier = Modifier.fillMaxWidth(),
							horizontalArrangement = Arrangement.Center,
						) {
							CircularProgressIndicator()
						}
					}

					failed && enterprises.isEmpty() -> {
						Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
							Text(stringResource(Res.string.banks_unavailable))
							TextButton(onClick = onOpen) {
								Text(stringResource(Res.string.retry))
							}
						}
					}

					visible.isEmpty() -> {
						Text(
							stringResource(
								if (query.isBlank()) Res.string.no_banks else Res.string.no_matching_banks,
							),
						)
					}

					else -> {
						LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 480.dp)) {
							itemsIndexed(
								items = visible,
								key = { index, bank -> bank.globalID ?: "bank-$index" },
							) { _, bank ->
								ListItem(
									headlineContent = { Text(bank.displayName(unnamed)) },
									supportingContent = bank.bic?.takeIf { it.isNotBlank() }?.let { bic ->
										{ Text(bic) }
									},
									modifier = Modifier
										.fillMaxWidth()
										.clickable {
											onSelect(bank)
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
}

private fun List<BankEnterprisePublicPortable>.matchingBankQuery(
	query: String,
): List<BankEnterprisePublicPortable> {
	val needle = query.trim()
	if (needle.isEmpty()) return this
	return filter { bank ->
		bank.name.orEmpty().contains(needle, ignoreCase = true) ||
			bank.bic.orEmpty().contains(needle, ignoreCase = true)
	}
}

private fun BankEnterprisePublicPortable.displayName(unnamed: String): String {
	return name?.takeIf { it.isNotBlank() }
		?: bic?.takeIf { it.isNotBlank() }
		?: unnamed
}
