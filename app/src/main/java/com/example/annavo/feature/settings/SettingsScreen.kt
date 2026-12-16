package com.example.annavo.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.annavo.core.design.AnnavoTheme
import com.example.annavo.core.design.ColorPalette

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    SettingsScreenContent(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        onDismissDeleteDialog = viewModel::dismissDeleteDialog
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreenContent(
    uiState: SettingsUiState,
    onEvent: (SettingsUiEvent) -> Unit = {},
    onDismissDeleteDialog: () -> Unit = {}
) {
    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            TopAppBar(
                modifier = Modifier.fillMaxWidth(),
                title = {
                    Text(
                        text = "Settings",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = ColorPalette.onSurface
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ColorPalette.surfaceContainer,
                    titleContentColor = ColorPalette.onSurface
                )
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(16.dp)
            ) {
                items(uiState.sections) { section ->
                    SettingsSection(
                        section = section,
                        onItemClick = { onEvent(SettingsUiEvent.OnItemClick(it)) }
                    )
                }
            }
        }

        if (uiState.showDeleteDialog) {
            AlertDialog(
                onDismissRequest = onDismissDeleteDialog,
                title = { Text("Delete Account?") },
                text = {
                    Text("This will permanently delete your account, saved recipes, kitchen setup, and profile data.")
                },
                confirmButton = {
                    Button(
                        onClick = { onEvent(SettingsUiEvent.DeleteAccount) },
                        colors = ButtonDefaults.buttonColors(containerColor = ColorPalette.error)
                    ) {
                        Text("Delete")
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismissDeleteDialog) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}

@Composable
fun SettingsSection(
    section: SettingsUiState.Section,
    onItemClick: (SettingsUiState.SettingItem) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (section.title.isNotEmpty()) {
            Text(
                text = section.title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = ColorPalette.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 4.dp)
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = ColorPalette.surfaceContainer)
        ) {
            Column(
                modifier = Modifier.padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                section.items.forEachIndexed { index, item ->
                    SettingItem(
                        item = item,
                        isFirst = index == 0,
                        isLast = index == section.items.lastIndex,
                        onClick = { onItemClick(item) }
                    )
                }
            }
        }
    }
}

@Composable
fun SettingItem(
    item: SettingsUiState.SettingItem,
    isFirst: Boolean,
    isLast: Boolean,
    onClick: () -> Unit
) {
    val shape = when {
        isFirst && isLast -> RoundedCornerShape(12.dp)
        isFirst -> RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)
        isLast -> RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp)
        else -> RectangleShape
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(shape)
            .clickable(onClick = onClick),
        color = ColorPalette.surfaceContainer
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (item.icon != null) {
                    Icon(
                        item.icon,
                        contentDescription = "",
                        tint = ColorPalette.onSurfaceVariant,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = item.title,
                        fontSize = 16.sp,
                        color = ColorPalette.onSurface
                    )
                    item.subtitle?.let {
                        Text(
                            text = it,
                            fontSize = 12.sp,
                            color = ColorPalette.onSurfaceVariant
                        )
                    }
                }
            }

            when (item.type) {
                SettingsUiState.SettingType.Toggle -> {
                    Switch(
                        checked = item.checked ?: false,
                        onCheckedChange = { onClick() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ColorPalette.primary,
                            checkedTrackColor = ColorPalette.primaryContainer
                        )
                    )
                }
                SettingsUiState.SettingType.Navigation -> {
                    Icon(
                        Icons.Default.ChevronRight,
                        contentDescription = "",
                        tint = ColorPalette.onSurfaceVariant,
                        modifier = Modifier.size(24.dp)
                    )
                }
                SettingsUiState.SettingType.Action -> Unit
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun SettingsScreenPreview() {
    AnnavoTheme {
        SettingsScreenContent(
            uiState = SettingsUiState(
                sections = listOf(
                    SettingsUiState.Section(
                        title = "Appearance",
                        items = listOf(
                            SettingsUiState.SettingItem(
                                id = "dark_mode",
                                title = "Dark Mode",
                                subtitle = "Use dark theme",
                                type = SettingsUiState.SettingType.Toggle,
                                checked = false
                            )
                        )
                    ),
                    SettingsUiState.Section(
                        title = "Account",
                        items = listOf(
                            SettingsUiState.SettingItem(
                                id = "profile",
                                title = "Edit Profile",
                                subtitle = "Update your personal information",
                                type = SettingsUiState.SettingType.Navigation
                            )
                        )
                    )
                )
            )
        )
    }
}
