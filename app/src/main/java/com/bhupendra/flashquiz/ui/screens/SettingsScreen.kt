package com.bhupendra.flashquiz.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Copyright
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.SettingsBrightness
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bhupendra.flashquiz.BuildConfig
import com.bhupendra.flashquiz.R
import com.bhupendra.flashquiz.data.preferences.AppThemeMode
import com.bhupendra.flashquiz.ui.theme.FlashcardTheme
import com.bhupendra.flashquiz.ui.util.ExternalLinkLauncher

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    themeMode: AppThemeMode,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onBrowserLaunchFailed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val githubUrl = stringResource(R.string.settings_github_url)
    val versionName = BuildConfig.VERSION_NAME

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val availableWidth = maxWidth
        val fontScale = LocalDensity.current.fontScale
        val stackThemeButtonContent = availableWidth < 360.dp || fontScale > 1.25f

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .testTag("settings_list"),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = stringResource(R.string.settings_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                AppearanceSectionCard(
                    selectedMode = themeMode,
                    stackButtonContent = stackThemeButtonContent,
                    onSelectThemeMode = onSelectThemeMode
                )
            }

            item {
                DeveloperInfoSectionCard(
                    versionName = versionName,
                    githubUrl = githubUrl,
                    onOpenGithub = {
                        ExternalLinkLauncher.openUrl(
                            context = context,
                            url = githubUrl,
                            onNoBrowserAvailable = onBrowserLaunchFailed
                        )
                    }
                )
            }

            item {
                AboutApplicationSectionCard(
                    versionName = versionName,
                    githubUrl = githubUrl,
                    onOpenGithub = {
                        ExternalLinkLauncher.openUrl(
                            context = context,
                            url = githubUrl,
                            onNoBrowserAvailable = onBrowserLaunchFailed
                        )
                    }
                )
            }

            item {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppearanceSectionCard(
    selectedMode: AppThemeMode,
    stackButtonContent: Boolean,
    onSelectThemeMode: (AppThemeMode) -> Unit
) {
    val activeLabel = stringResource(
        when (selectedMode) {
            AppThemeMode.LIGHT -> R.string.settings_theme_light
            AppThemeMode.DARK -> R.string.settings_theme_dark
            AppThemeMode.SYSTEM -> R.string.settings_theme_system
        }
    )

    SettingsSectionCard(
        title = stringResource(R.string.settings_section_appearance),
        icon = Icons.Outlined.Palette,
        iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
        iconTint = MaterialTheme.colorScheme.primary,
        testTag = "settings_appearance_card"
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = stringResource(R.string.settings_theme_label),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.settings_theme_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Text(
                    text = stringResource(R.string.settings_theme_active_status, activeLabel),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                        .testTag("settings_active_theme_badge")
                )
            }
        }

        val options = listOf(
            ThemeOptionUi(
                mode = AppThemeMode.LIGHT,
                shortLabelResId = R.string.settings_theme_short_light,
                fullLabelResId = R.string.settings_theme_light,
                icon = Icons.Outlined.LightMode,
                testTag = "theme_option_light"
            ),
            ThemeOptionUi(
                mode = AppThemeMode.DARK,
                shortLabelResId = R.string.settings_theme_short_dark,
                fullLabelResId = R.string.settings_theme_dark,
                icon = Icons.Outlined.DarkMode,
                testTag = "theme_option_dark"
            ),
            ThemeOptionUi(
                mode = AppThemeMode.SYSTEM,
                shortLabelResId = R.string.settings_theme_short_system,
                fullLabelResId = R.string.settings_theme_system,
                icon = Icons.Outlined.SettingsBrightness,
                testTag = "theme_option_system"
            )
        )

        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("theme_segmented_row")
        ) {
            options.forEachIndexed { index, option ->
                val isSelected = selectedMode == option.mode
                val fullLabel = stringResource(option.fullLabelResId)
                val shortLabel = stringResource(option.shortLabelResId)

                SegmentedButton(
                    selected = isSelected,
                    onClick = { onSelectThemeMode(option.mode) },
                    shape = SegmentedButtonDefaults.itemShape(
                        index = index,
                        count = options.size,
                        baseShape = RoundedCornerShape(14.dp)
                    ),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        inactiveContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    icon = {},
                    modifier = Modifier
                        .heightIn(min = if (stackButtonContent) 62.dp else 48.dp)
                        .semantics { contentDescription = fullLabel }
                        .testTag(option.testTag)
                ) {
                    if (stackButtonContent) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.padding(vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = option.icon,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = shortLabel,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = option.icon,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = shortLabel,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DeveloperInfoSectionCard(
    versionName: String,
    githubUrl: String,
    onOpenGithub: () -> Unit
) {
    SettingsSectionCard(
        title = stringResource(R.string.settings_section_developer),
        icon = Icons.Outlined.Code,
        iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
        iconTint = MaterialTheme.colorScheme.secondary,
        testTag = "settings_developer_card"
    ) {
        SettingsInfoRow(
            icon = Icons.Outlined.Apps,
            label = stringResource(R.string.settings_app_name_label),
            value = stringResource(R.string.settings_app_name)
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        SettingsInfoRow(
            icon = Icons.Outlined.PersonOutline,
            label = stringResource(R.string.settings_developer_label),
            value = stringResource(R.string.settings_developer_name)
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        SettingsInfoRow(
            icon = Icons.Outlined.Tag,
            label = stringResource(R.string.settings_version_label),
            value = versionName
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        SettingsInfoRow(
            icon = Icons.Outlined.Description,
            label = stringResource(R.string.settings_description_label),
            value = stringResource(R.string.settings_app_description)
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        SettingsLinkRow(
            title = stringResource(R.string.settings_github_label),
            subtitle = githubUrl,
            onClick = onOpenGithub,
            testTag = "settings_developer_github_link"
        )
    }
}

@Composable
private fun AboutApplicationSectionCard(
    versionName: String,
    githubUrl: String,
    onOpenGithub: () -> Unit
) {
    SettingsSectionCard(
        title = stringResource(R.string.settings_section_about),
        icon = Icons.Outlined.Info,
        iconContainerColor = FlashcardTheme.colors.successContainer,
        iconTint = FlashcardTheme.colors.success,
        testTag = "settings_about_card"
    ) {
        SettingsInfoRow(
            icon = Icons.Outlined.Apps,
            label = stringResource(R.string.settings_app_name_label),
            value = stringResource(R.string.settings_app_name)
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        SettingsInfoRow(
            icon = Icons.Outlined.Tag,
            label = stringResource(R.string.settings_version_label),
            value = versionName
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        SettingsInfoRow(
            icon = Icons.Outlined.Copyright,
            label = stringResource(R.string.settings_copyright_label),
            value = stringResource(R.string.settings_copyright_text)
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        SettingsInfoRow(
            icon = Icons.Outlined.Description,
            label = stringResource(R.string.settings_description_label),
            value = stringResource(R.string.settings_app_description)
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        SettingsLinkRow(
            title = stringResource(R.string.settings_open_source_label),
            subtitle = stringResource(R.string.settings_open_source_subtitle) + "\n" + githubUrl,
            onClick = onOpenGithub,
            testTag = "settings_about_github_link"
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    icon: ImageVector,
    iconContainerColor: Color,
    iconTint: Color,
    testTag: String,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(iconContainerColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            content()
        }
    }
}

@Composable
private fun SettingsInfoRow(
    icon: ImageVector,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(20.dp)
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun SettingsLinkRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    val actionLabel = stringResource(R.string.settings_open_repository_action)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(
                role = Role.Button,
                onClickLabel = actionLabel,
                onClick = onClick
            )
            .heightIn(min = 48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                contentDescription = actionLabel,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

private data class ThemeOptionUi(
    val mode: AppThemeMode,
    val shortLabelResId: Int,
    val fullLabelResId: Int,
    val icon: ImageVector,
    val testTag: String
)
