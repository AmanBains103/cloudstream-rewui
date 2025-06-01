package com.lagradost.cloudstream3.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton // M3 RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch // M3 Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton // M3 TextButton
import androidx.compose.material3.TopAppBar // M3 TopAppBar
import androidx.compose.material3.TopAppBarDefaults
// Removed: import androidx.compose.material.* (and specific M2 imports if they were there)
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.lagradost.cloudstream3.utils.DataStoreHelper

@OptIn(ExperimentalMaterial3Api::class) // Added OptIn for M3 experimental APIs
@Composable
fun SettingsScreen(
    navController: NavHostController,
    viewModel: SettingsViewModel
) {
    val appTheme by viewModel.appTheme.collectAsState()
    val dynamicColorEnabled by viewModel.dynamicColorEnabled.collectAsState()

    var showThemeDialog by remember { mutableStateOf(false) }

    Scaffold( // M3 Scaffold
        topBar = {
            TopAppBar( // M3 TopAppBar
                title = { Text("Settings") }, // M3 Text
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) { // M3 IconButton
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back") // M3 Icon
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors( // M3 TopAppBar colors
                    containerColor = MaterialTheme.colorScheme.surface // Example color, can be primary or surfaceColorAtElevation
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background // M3 Scaffold container color
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .padding(paddingValues) // Apply paddingValues from M3 Scaffold
                .fillMaxSize()
        ) {
            item {
                SettingItem(
                    title = "Theme",
                    description = appTheme.name.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
                        .replace(Regex("([a-z])([A-Z])"), "$1 $2"),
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

            item {
                Text( // M3 Text
                    text = "Other settings (e.g., UI, Player, Subtitles) will be re-implemented here.",
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodySmall // Changed from caption to bodySmall as caption is often smaller in M3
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
            Text(text = title, style = MaterialTheme.typography.titleMedium) // M3 Text, M3 typography
            if (description != null) {
                Text(text = description, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp)) // M3 Text, M3 typography
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class) // Potentially needed if Switch uses experimental APIs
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
            Text(text = title, style = MaterialTheme.typography.titleMedium) // M3 Text
            if (description != null) {
                Text(text = description, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp)) // M3 Text
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange) // M3 Switch
    }
}

@OptIn(ExperimentalMaterial3Api::class) // AlertDialog is experimental in M3
@Composable
fun ThemeSelectionDialog(
    currentTheme: DataStoreHelper.AppTheme,
    onThemeSelected: (DataStoreHelper.AppTheme) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog( // M3 AlertDialog
        onDismissRequest = onDismiss,
        title = { Text("Select Theme") }, // M3 Text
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
                        RadioButton( // M3 RadioButton
                            selected = (theme == currentTheme),
                            onClick = { onThemeSelected(theme) }
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(theme.name.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() } // M3 Text
                            .replace(Regex("([a-z])([A-Z])"), "$1 $2"))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { // M3 TextButton
                Text("Cancel") // M3 Text
            }
        }
        // No dismissButton provided in original, can be added if needed
    )
}
