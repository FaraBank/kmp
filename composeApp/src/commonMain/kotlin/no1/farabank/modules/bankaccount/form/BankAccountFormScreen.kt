package no1.farabank.modules.bankaccount.form

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Comment
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Money
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.dp
import no1.farabank.controls.BalanceEntry
import no1.farabank.controls.CurrencyPicker
import no1.farabank.controls.IbanEntry
import no1.farabank.controls.LeftToRightInput
import no1.farabank.generated.resources.Res
import no1.farabank.generated.resources.bank_account_form_title_creating
import no1.farabank.generated.resources.bank_account_form_title_updating
import no1.farabank.generated.resources.label_balance
import no1.farabank.generated.resources.label_comment
import no1.farabank.generated.resources.label_customer_id
import no1.farabank.generated.resources.label_iban
import no1.farabank.generated.resources.label_account_name
import no1.farabank.generated.resources.label_holder_name
import no1.farabank.generated.resources.optional_details
import no1.farabank.generated.resources.placeholder_account_name
import no1.farabank.generated.resources.placeholder_holder_name
import no1.farabank.generated.resources.submit
import no1.farabank.modules.bankenterprise.BankEnterprisePicker
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun BankAccountFormScreen(
	onAccountPersisted: () -> Unit = {},
) {
	val vm: BankAccountFormViewModel = koinViewModel()
	LaunchedEffect(vm.accountPersisted.value) {
		if (vm.accountPersisted.value) {
			onAccountPersisted()
		}
	}
	val bankEnterprises = vm.bankEnterprises.collectAsState()
	val currencies = vm.currencies.collectAsState()
	var open by remember { mutableStateOf(false) }

	Column(
		modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
		verticalArrangement = Arrangement.spacedBy(12.dp),
		horizontalAlignment = Alignment.CenterHorizontally,
	) {
		Text(
			text = if (vm.bankAccountValue.value == null) stringResource(Res.string.bank_account_form_title_creating) else stringResource(Res.string.bank_account_form_title_updating),
			fontSize = TextUnit(24f, TextUnitType.Sp),
			modifier = Modifier.fillMaxWidth(),
			fontWeight = FontWeight.Black
		)
		vm.loadError.value?.let { message ->
			Text(
				text = message,
				color = MaterialTheme.colorScheme.error,
				modifier = Modifier.fillMaxWidth().testTag("load-error"),
			)
		}
		BankEnterprisePicker(
			selected = vm.bankEnterpriseValue.value,
			enterprises = bankEnterprises.value,
			loading = false,
			failed = false,
			onOpen = {},
			onSelect = vm::selectBankEnterprise,
			error = vm.bankEnterpriseError.value,
		)
		IbanEntry(
			value = vm.ibanValue.value,
			onValueChange = vm::setIban,
			label = { Text(stringResource(Res.string.label_iban)) },
			error = vm.ibanError.value,
		)
		CurrencyPicker(
			currencies = currencies.value,
			selected = vm.currencyValue.value,
			onSelect = vm::selectCurrency,
			error = vm.currencyError.value,
		)
		Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
			Row(
				modifier = Modifier
					.fillMaxWidth()
					.testTag("optional-details")
					.clickable { open = !open }
					.background(Color.LightGray, shape = RoundedCornerShape(5.dp))
					.padding(16.dp),
				horizontalArrangement = Arrangement.SpaceBetween,
				verticalAlignment = Alignment.CenterVertically,
			) {
				Text(stringResource(Res.string.optional_details))
				Icon(
					imageVector = if (open) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
					contentDescription = null,
				)
			}
			AnimatedVisibility(
				visible = open,
				enter = expandVertically() + fadeIn(),
				exit = shrinkVertically() + fadeOut(),
			) {
				Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
					TextField(
						value = vm.helperNameValue.value,
						onValueChange = vm::setAccountName,
						leadingIcon = { Icon(Icons.Filled.Money, contentDescription = null) },
						label = { Text(stringResource(Res.string.label_account_name)) },
						placeholder = { Text(stringResource(Res.string.placeholder_account_name)) },
						singleLine = true,
						modifier = Modifier.fillMaxWidth().testTag("account-name"),
					)
					TextField(
						value = vm.holderNameValue.value,
						onValueChange = vm::setHolderName,
						leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
						label = { Text(stringResource(Res.string.label_holder_name)) },
						placeholder = { Text(stringResource(Res.string.placeholder_holder_name)) },
						singleLine = true,
						modifier = Modifier.fillMaxWidth().testTag("holder-name"),
					)
					// Written left to right in every language, like the IBAN and the balance.
					LeftToRightInput { inPageDirection ->
						TextField(
							value = vm.customerIdValue.value,
							onValueChange = vm::setCustomerId,
							leadingIcon = { Icon(Icons.Filled.Badge, contentDescription = null) },
							label = inPageDirection { Text(stringResource(Res.string.label_customer_id)) },
							singleLine = true,
							modifier = Modifier.fillMaxWidth().testTag("customer-id"),
							textStyle = TextStyle(textDirection = TextDirection.Ltr),
						)
					}
					TextField(
						value = vm.commentValue.value,
						onValueChange = vm::setComment,
						leadingIcon = { Icon(Icons.AutoMirrored.Filled.Comment, contentDescription = null) },
						label = { Text(stringResource(Res.string.label_comment)) },
						modifier = Modifier.fillMaxWidth().testTag("comment"),
					)
					BalanceEntry(
						value = vm.balanceValue.value,
						onValueChange = vm::setBalance,
						label = { Text(stringResource(Res.string.label_balance)) },
						error = vm.balanceError.value,
						symbol = vm.currencyValue.value?.symbol,
					)
				}
			}
		}
		vm.submitError.value?.let { message ->
			Text(
				text = message,
				color = MaterialTheme.colorScheme.error,
				modifier = Modifier.fillMaxWidth().testTag("submit-error"),
			)
		}
		Button(onClick = { vm.submit() }, enabled = vm.submitEnabled.value) {
			Text(stringResource(Res.string.submit))
		}
	}
}
