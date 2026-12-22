package com.metrophone.dialer.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.PhoneCallback
import androidx.compose.material.icons.outlined.PhoneInTalk
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrophone.dialer.model.AppLanguage
import com.metrophone.dialer.model.MetroAccent
import com.metrophone.dialer.model.UserSettings
import com.metrophone.dialer.ui.components.MetroToggleSwitch
import com.metrophone.dialer.ui.components.metroTilt
import com.metrophone.dialer.ui.theme.MetroTheme
import com.metrophone.dialer.ui.theme.MetroTypography

@Composable
fun SettingsScreen(
    settings: UserSettings,
    isDefaultDialer: Boolean,
    hasAllPermissions: Boolean,
    onBack: () -> Unit,
    onSelectAccent: (MetroAccent) -> Unit,
    onSetDarkTheme: (Boolean) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetDtmfTones: (Boolean) -> Unit,
    onSetHapticFeedback: (Boolean) -> Unit,
    onSetArabicKeypadLetters: (Boolean) -> Unit,
    onRequestDefaultDialer: () -> Unit,
    onRequestPermissions: () -> Unit,
    onSimulateIncoming: () -> Unit,
    onSimulateOutgoing: () -> Unit
) {
    val palette = MetroTheme.palette
    val strings = MetroTheme.strings
    val isArabic = settings.language == AppLanguage.ARABIC

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = strings.back,
                    tint = palette.onBackground,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = strings.settings,
                style = MetroTypography.PageTitle,
                color = palette.onBackground
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            // Section: Language & Direction
            SectionHeading(strings.sectionLanguage)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OptionTile(
                    text = strings.languageArabic,
                    selected = settings.language == AppLanguage.ARABIC,
                    onClick = { onSetLanguage(AppLanguage.ARABIC) },
                    modifier = Modifier.weight(1f)
                )
                OptionTile(
                    text = strings.languageEnglish,
                    selected = settings.language == AppLanguage.ENGLISH,
                    onClick = { onSetLanguage(AppLanguage.ENGLISH) },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Section: Background theme
            SectionHeading(strings.sectionTheme)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OptionTile(
                    text = strings.darkMode,
                    selected = settings.darkTheme,
                    onClick = { onSetDarkTheme(true) },
                    modifier = Modifier.weight(1f)
                )
                OptionTile(
                    text = strings.lightMode,
                    selected = !settings.darkTheme,
                    onClick = { onSetDarkTheme(false) },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Active accent label
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.accentColor,
                    style = MetroTypography.ItemTitle,
                    color = palette.onBackground
                )
                Text(
                    text = if (isArabic) settings.accent.nameAr else settings.accent.nameEn,
                    style = MetroTypography.SectionHeader,
                    color = palette.accent
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Authentic WP 8.1 5-column sharp color swatch grid
            val rows = MetroAccent.entries.chunked(5)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                rows.forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { swatch ->
                            val selected = swatch == settings.accent
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .metroTilt(0.92f)
                                    .background(swatch.color, RectangleShape)
                                    .border(
                                        width = if (selected) 3.dp else 0.dp,
                                        color = if (selected) palette.onBackground else Color.Transparent,
                                        shape = RectangleShape
                                    )
                                    .clickable { onSelectAccent(swatch) },
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(26.dp))

            // Section: Dialer preferences
            SectionHeading(strings.sectionDialer)
            ToggleRow(
                title = strings.dtmfTones,
                subtitle = strings.dtmfTonesDesc,
                checked = settings.dtmfTones,
                onCheckedChange = onSetDtmfTones
            )
            ToggleRow(
                title = strings.hapticFeedback,
                subtitle = strings.hapticFeedbackDesc,
                checked = settings.hapticFeedback,
                onCheckedChange = onSetHapticFeedback
            )
            ToggleRow(
                title = strings.arabicKeypadLetters,
                subtitle = strings.arabicKeypadLettersDesc,
                checked = settings.showArabicKeypadLetters,
                onCheckedChange = onSetArabicKeypadLetters
            )

            Spacer(modifier = Modifier.height(22.dp))

            // Section: System & Default Dialer
            SectionHeading(strings.sectionSystem)
            ActionSettingTile(
                title = strings.defaultDialerStatus,
                subtitle = if (isDefaultDialer) strings.defaultDialerActive else strings.defaultDialerBanner,
                highlight = isDefaultDialer,
                onClick = onRequestDefaultDialer
            )
            Spacer(modifier = Modifier.height(8.dp))
            ActionSettingTile(
                title = strings.permissionsStatus,
                subtitle = if (hasAllPermissions) strings.permissionsGranted else strings.permissionsMissing,
                highlight = hasAllPermissions,
                onClick = onRequestPermissions
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Section: Demo preview for incoming / active call UI
            SectionHeading(strings.sectionDemo)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .metroTilt(0.97f)
                    .background(palette.accent, RectangleShape)
                    .clickable(onClick = onSimulateIncoming)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.PhoneCallback,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column {
                    Text(
                        text = strings.simulateIncoming,
                        style = MetroTypography.ItemTitle,
                        color = Color.White,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = strings.simulateIncomingDesc,
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .metroTilt(0.97f)
                    .background(palette.tileSurface, RectangleShape)
                    .border(1.dp, palette.hairline, RectangleShape)
                    .clickable(onClick = onSimulateOutgoing)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.PhoneInTalk,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column {
                    Text(
                        text = strings.simulateOutgoing,
                        style = MetroTypography.ItemTitle,
                        color = palette.onBackground
                    )
                    Text(
                        text = strings.simulateOutgoingDesc,
                        fontSize = 12.sp,
                        color = palette.onBackgroundMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(36.dp))
        }
    }
}

@Composable
private fun SectionHeading(text: String) {
    val palette = MetroTheme.palette
    Text(
        text = text,
        style = MetroTypography.SectionHeader,
        color = palette.accent,
        modifier = Modifier.padding(bottom = 10.dp)
    )
}

@Composable
private fun OptionTile(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = MetroTheme.palette
    Box(
        modifier = modifier
            .height(50.dp)
            .metroTilt(0.96f)
            .background(if (selected) palette.accent else palette.tileSurface, RectangleShape)
            .border(1.dp, if (selected) palette.accent else palette.hairline, RectangleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MetroTypography.TileLabel,
            color = if (selected) Color.White else palette.onBackground,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
            maxLines = 1
        )
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = MetroTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        ) {
            Text(
                text = title,
                style = MetroTypography.ItemTitle,
                color = palette.onBackground
            )
            Text(
                text = subtitle,
                style = MetroTypography.ItemSubtitle,
                color = palette.onBackgroundMuted
            )
        }
        MetroToggleSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun ActionSettingTile(
    title: String,
    subtitle: String,
    highlight: Boolean,
    onClick: () -> Unit
) {
    val palette = MetroTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .metroTilt(0.98f)
            .background(palette.tileSurface, RectangleShape)
            .border(
                width = 1.dp,
                color = if (highlight) palette.accent else palette.hairline,
                shape = RectangleShape
            )
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MetroTypography.ItemTitle,
                color = palette.onBackground
            )
            Text(
                text = subtitle,
                style = MetroTypography.ItemSubtitle,
                color = if (highlight) palette.accent else palette.onBackgroundMuted
            )
        }
        if (highlight) {
            Icon(
                imageVector = Icons.Outlined.Check,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
