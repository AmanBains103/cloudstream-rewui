package com.lagradost.cloudstream3.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.lagradost.cloudstream3.utils.DataStoreHelper // Assuming AppTheme is here

@Composable
fun SettingsScreen(
    navController: NavHostController,
    viewModel: SettingsViewModel
) {
    val appTheme by viewModel.appTheme.collectAsState()
    val dynamicColorEnabled by viewModel.dynamicColorEnabled.collectAsState()

    var showThemeDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
        ) {
            item {
                SettingItem(
                    title = "Theme",
                    description = appTheme.name.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
                        .replace(Regex("([a-z])([A-Z])"), "$1 $2"), // Add space before capital letters for readability
                    onClick = { showThemeDialog = true }
                )
            }

            item {
                SettingItemSwitch(
                    title = "Dynamic Color",
                    description = "Adjusts app colors based on your wallpaper (Android 12+)",
                    checked = dynamicColorEnabled,
                    onCheckedChange = { viewModel.updateDynamicColorEnabled(it) }
                )
            }

            // Placeholder for other settings
            item {
                Text(
                    text = "Other settings (e.g., UI, Player, Subtitles) will be re-implemented here.",
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.caption
                )
            }
        }
    }

    if (showThemeDialog) {
        ThemeSelectionDialog(
            currentTheme = appTheme,
            onThemeSelected = { theme ->
                viewModel.updateAppTheme(theme)
                showThemeDialog = false
            },
            onDismiss = { showThemeDialog = false }
        )
    }
}

@Composable
fun SettingItem(
    title: String,
    description: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.subtitle1)
            if (description != null) {
                Text(text = description, style = MaterialTheme.typography.body2, modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
}

@Composable
fun SettingItemSwitch(
    title: String,
    description: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.subtitle1)
            if (description != null) {
                Text(text = description, style = MaterialTheme.typography.body2, modifier = Modifier.padding(top = 4.dp))
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun ThemeSelectionDialog(
    currentTheme: DataStoreHelper.AppTheme,
    onThemeSelected: (DataStoreHelper.AppTheme) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select Theme") },
        text = {
            Column {
                DataStoreHelper.AppTheme.values().forEach { theme ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onThemeSelected(theme) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = (theme == currentTheme),
                            onClick = { onThemeSelected(theme) }
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(theme.name.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
                            .replace(Regex("([a-z])([A-Z])"), "$1 $2"))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
