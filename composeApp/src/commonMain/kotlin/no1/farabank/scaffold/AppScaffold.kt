package no1.farabank.scaffold

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import no1.farabank.NavigationPaths
import no1.farabank.controls.countryFlag
import no1.farabank.generated.resources.Res
import no1.farabank.generated.resources.app_name
import no1.farabank.generated.resources.close_drawer
import no1.farabank.generated.resources.logout
import no1.farabank.generated.resources.navigate_back
import no1.farabank.generated.resources.open_drawer
import no1.farabank.settings.AppLanguage
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppScaffold(
	title: String,
	current: NavigationPaths,
	canNavigateBack: Boolean,
	onNavigateBack: () -> Unit,
	paths: List<NavigationPaths>,
	onNavigate: (NavigationPaths) -> Unit,
	userName: String?,
	onLanguageChange: (AppLanguage) -> Unit,
	onLogout: () -> Unit,
	content: @Composable (PaddingValues) -> Unit,
) {
	val drawerItems = paths.filter { it.drawerSupport }.sortedBy { it.drawerIndex }
	val tabs = paths.filter { it.tabSupport }.sortedBy { it.tabIndex }
	val drawerState = rememberDrawerState(DrawerValue.Closed)
	val scope = rememberCoroutineScope()
	val openDrawer: () -> Unit = {
		scope.launch { drawerState.open() }
	}
	val selectDrawerItem: (NavigationPaths) -> Unit = { path ->
		scope.launch { drawerState.close() }
		onNavigate(path)
	}
	val scaffold = @Composable {
		Scaffold(
			topBar = {
				if (current.scaffoldSupport) TopAppBar(
					title = { Text(title, modifier = Modifier.testTag("scaffold-title")) },
					navigationIcon = {
						when {
							canNavigateBack -> {
								IconButton(onClick = onNavigateBack, modifier = Modifier.testTag("navigate-back")) {
									Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(Res.string.navigate_back))
								}
							}
							drawerItems.isNotEmpty() -> {
								IconButton(onClick = openDrawer, modifier = Modifier.testTag("open-drawer")) {
									Icon(Icons.Filled.Menu, contentDescription = stringResource(Res.string.open_drawer))
								}
							}
						}
					},
				)
			},
			bottomBar = {
				if (tabs.isNotEmpty()) {
					NavigationBar {
						tabs.forEach { tab ->
							NavigationBarItem(
								selected = tab == current,
								onClick = { onNavigate(tab) },
								icon = { Icon(tab.tabIcon, contentDescription = null) },
								label = { Text(stringResource(tab.tabLabel)) },
							)
						}
					}
				}
			},
			content = content,
		)
	}

	if (drawerItems.isEmpty()) {
		scaffold()
		return
	}

	ModalNavigationDrawer(
		drawerState = drawerState,
		gesturesEnabled = !canNavigateBack,
		drawerContent = {
			// The drawer opens from the start edge: left in English, right in Persian.
			ModalDrawerSheet(modifier = Modifier.testTag("drawer")) {
				Row(
					modifier = Modifier.fillMaxWidth().padding(start = 28.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
					verticalAlignment = Alignment.CenterVertically,
				) {
					Text(
						text = userName?.takeIf { it.isNotBlank() } ?: stringResource(Res.string.app_name),
						style = MaterialTheme.typography.titleLarge,
						modifier = Modifier.weight(1f),
					)
					IconButton(
						onClick = { scope.launch { drawerState.close() } },
						modifier = Modifier.testTag("close-drawer"),
					) {
						Icon(Icons.Filled.Close, contentDescription = stringResource(Res.string.close_drawer))
					}
				}
				drawerItems.forEach { path ->
					NavigationDrawerItem(
						label = { Text(stringResource(path.drawerLabel)) },
						selected = path == current,
						onClick = { selectDrawerItem(path) },
						icon = { Icon(path.drawerIcon, contentDescription = null) },
						modifier = Modifier.padding(horizontal = 12.dp),
					)
				}
				Spacer(Modifier.weight(1f))
				Row(
					modifier = Modifier.fillMaxWidth().padding(12.dp),
					horizontalArrangement = Arrangement.spacedBy(4.dp),
					verticalAlignment = Alignment.CenterVertically,
				) {
					LanguageSwitch(onLanguageChange)
					Spacer(Modifier.weight(1f))
					IconButton(
						onClick = {
							scope.launch { drawerState.close() }
							onLogout()
						},
						modifier = Modifier.testTag("logout"),
					) {
						Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = stringResource(Res.string.logout))
					}
				}
			}
		},
		content = scaffold,
	)
}

/** One flag per language. The name of the language is only read out by screen readers. */
@Composable
private fun LanguageSwitch(onLanguageChange: (AppLanguage) -> Unit) {
	val current = AppLanguage.ofDevice()
	AppLanguage.entries.forEach { language ->
		IconToggleButton(
			checked = language == current,
			onCheckedChange = { onLanguageChange(language) },
			colors = IconButtonDefaults.iconToggleButtonColors(
				checkedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
			),
			modifier = Modifier.testTag("language-${language.tag}"),
		) {
			Text(
				text = countryFlag(language.tag.substringAfter('-')).orEmpty(),
				style = MaterialTheme.typography.titleLarge,
				modifier = Modifier.clearAndSetSemantics { contentDescription = language.label },
			)
		}
	}
}
