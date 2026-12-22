package com.metrophone.dialer.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.metrophone.dialer.model.ContactItem
import com.metrophone.dialer.ui.components.ContactAvatarTile
import com.metrophone.dialer.ui.components.metroTilt
import com.metrophone.dialer.ui.theme.MetroTheme
import com.metrophone.dialer.ui.theme.MetroTypography

@Composable
fun PeopleScreen(
    contacts: List<ContactItem>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onCall: (String) -> Unit,
    onSms: (String) -> Unit
) {
    val palette = MetroTheme.palette
    val strings = MetroTheme.strings

    val grouped = remember(contacts, searchQuery) {
        val filtered = if (searchQuery.isBlank()) {
            contacts
        } else {
            contacts.filter {
                it.name.contains(searchQuery, ignoreCase = true) ||
                    it.number.contains(searchQuery, ignoreCase = true)
            }
        }
        filtered
            .sortedBy { it.name.lowercase() }
            .groupBy { it.name.firstOrNull()?.uppercaseChar()?.toString() ?: "#" }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Sharp Metro search field
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .height(44.dp)
                .background(palette.tileSurface, RectangleShape)
                .border(1.dp, if (searchQuery.isNotEmpty()) palette.accent else palette.hairline, RectangleShape)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = palette.onBackgroundMuted,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (searchQuery.isEmpty()) {
                    Text(
                        text = strings.searchHint,
                        style = MetroTypography.ItemSubtitle,
                        color = palette.onBackgroundSubtle
                    )
                }
                BasicTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    singleLine = true,
                    textStyle = MetroTypography.ItemSubtitle.copy(color = palette.onBackground),
                    cursorBrush = SolidColor(palette.accent),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (searchQuery.isNotEmpty()) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = strings.cancel,
                    tint = palette.onBackgroundMuted,
                    modifier = Modifier
                        .size(20.dp)
                        .clickable { onSearchChange("") }
                )
            }
        }

        if (grouped.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = strings.noContacts,
                    style = MetroTypography.ItemTitle,
                    color = palette.onBackgroundMuted
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                grouped.forEach { (letter, sectionContacts) ->
                    item(key = "header_$letter") {
                        // Iconic WP 8.1 square accent letter jump tile
                        Box(
                            modifier = Modifier
                                .padding(top = 12.dp, bottom = 6.dp)
                                .size(38.dp)
                                .background(palette.accent, RectangleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = letter,
                                style = MetroTypography.ItemTitle,
                                color = androidx.compose.ui.graphics.Color.White
                            )
                        }
                    }

                    items(sectionContacts, key = { "${it.id}_${it.number}" }) { contact ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .metroTilt(0.985f)
                                .clickable { onCall(contact.number) }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ContactAvatarTile(
                                name = contact.name,
                                photoUri = contact.photoUri,
                                size = 50.dp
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
                                    text = buildString {
                                        append(contact.number)
                                        if (!contact.label.isNullOrBlank()) {
                                            append(" · ")
                                            append(contact.label)
                                        }
                                    },
                                    style = MetroTypography.ItemSubtitle,
                                    color = palette.onBackgroundMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clickable { onSms(contact.number) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Sms,
                                    contentDescription = strings.sendSms,
                                    tint = palette.onBackgroundSubtle,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clickable { onCall(contact.number) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Call,
                                    contentDescription = strings.call,
                                    tint = palette.accent,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}
