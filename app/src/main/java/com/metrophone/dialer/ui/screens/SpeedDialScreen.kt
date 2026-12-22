package com.metrophone.dialer.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.metrophone.dialer.model.ContactItem
import com.metrophone.dialer.ui.components.ContactAvatarTile
import com.metrophone.dialer.ui.components.MetroButton
import com.metrophone.dialer.ui.components.metroTilt
import com.metrophone.dialer.ui.theme.MetroTheme
import com.metrophone.dialer.ui.theme.MetroTypography

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SpeedDialScreen(
    speedDialContacts: List<ContactItem>,
    allContacts: List<ContactItem>,
    onCall: (String) -> Unit,
    onPinContact: (ContactItem) -> Unit,
    onUnpinContact: (ContactItem) -> Unit
) {
    val palette = MetroTheme.palette
    val strings = MetroTheme.strings
    var showPicker by remember { mutableStateOf(false) }
    var contactToRemove by remember { mutableStateOf<ContactItem?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(speedDialContacts, key = { "${it.id}_${it.number}" }) { contact ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .metroTilt(0.95f)
                        .combinedClickable(
                            onClick = { onCall(contact.number) },
                            onLongClick = { contactToRemove = contact }
                        )
                ) {
                    ContactAvatarTile(
                        name = contact.name,
                        photoUri = contact.photoUri,
                        size = 200.dp,
                        modifier = Modifier.fillMaxSize(),
                        useAccentFallback = true
                    )
                    // Sharp Metro bottom gradient caption overlay
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.78f)
                                    )
                                )
                            )
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Column {
                            Text(
                                text = contact.name,
                                style = MetroTypography.TileLabel,
                                color = Color.White,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = contact.label ?: contact.number,
                                fontSize = 11.sp,
                                color = Color.White.copy(alpha = 0.76f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Classic WP 8.1 '+' pin tile
            item(key = "add_tile") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .metroTilt(0.95f)
                        .background(palette.tileSurface, RectangleShape)
                        .border(1.dp, palette.hairline, RectangleShape)
                        .clickable { showPicker = true },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = strings.addSpeedDial,
                            tint = palette.onBackground,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = strings.addSpeedDial,
                            style = MetroTypography.TileLabel,
                            color = palette.onBackgroundMuted
                        )
                    }
                }
            }
        }
    }

    if (showPicker) {
        ContactPickerDialog(
            contacts = allContacts,
            onDismiss = { showPicker = false },
            onSelect = {
                onPinContact(it)
                showPicker = false
            }
        )
    }

    contactToRemove?.let { contact ->
        Dialog(
            onDismissRequest = { contactToRemove = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.surfaceElevated, RectangleShape)
                    .border(1.dp, palette.hairline, RectangleShape)
                    .padding(24.dp)
            ) {
                Text(
                    text = contact.name,
                    style = MetroTypography.ItemTitle,
                    color = palette.onBackground
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = contact.number,
                    style = MetroTypography.ItemSubtitle,
                    color = palette.onBackgroundMuted
                )
                Spacer(modifier = Modifier.height(20.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetroButton(
                        text = strings.removeSpeedDial,
                        filled = true,
                        onClick = {
                            onUnpinContact(contact)
                            contactToRemove = null
                        },
                        modifier = Modifier.weight(1f)
                    )
                    MetroButton(
                        text = strings.cancel,
                        onClick = { contactToRemove = null }
                    )
                }
            }
        }
    }
}

@Composable
private fun ContactPickerDialog(
    contacts: List<ContactItem>,
    onDismiss: () -> Unit,
    onSelect: (ContactItem) -> Unit
) {
    val palette = MetroTheme.palette
    val strings = MetroTheme.strings

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.background)
                .padding(horizontal = 20.dp, vertical = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = strings.pickContact,
                    style = MetroTypography.PageTitle,
                    color = palette.onBackground
                )
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = strings.cancel,
                        tint = palette.onBackground
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(contacts, key = { "${it.id}_${it.number}" }) { contact ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .metroTilt(0.985f)
                            .clickable { onSelect(contact) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ContactAvatarTile(
                            name = contact.name,
                            photoUri = contact.photoUri,
                            size = 48.dp
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = contact.name,
                                style = MetroTypography.ItemTitle,
                                color = palette.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = contact.number,
                                style = MetroTypography.ItemSubtitle,
                                color = palette.onBackgroundMuted
                            )
                        }
                    }
                }
            }
        }
    }
}
