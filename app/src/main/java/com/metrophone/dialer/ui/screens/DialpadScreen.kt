package com.metrophone.dialer.ui.screens

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.PersonAddAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrophone.dialer.data.DialerRepository
import com.metrophone.dialer.model.ContactItem
import com.metrophone.dialer.ui.components.ContactAvatarTile
import com.metrophone.dialer.ui.components.metroTilt
import com.metrophone.dialer.ui.theme.MetroTheme
import com.metrophone.dialer.ui.theme.MetroTypography

private data class DialKey(
    val digit: String,
    val lettersEn: String,
    val lettersAr: String
)

private val DialKeys = listOf(
    DialKey("1", "", ""),
    DialKey("2", "abc", "أ ب ت ث"),
    DialKey("3", "def", "ج ح خ د"),
    DialKey("4", "ghi", "ر ز س ش"),
    DialKey("5", "jkl", "ص ض ط ظ"),
    DialKey("6", "mno", "ع غ ف ق"),
    DialKey("7", "pqrs", "ك ل م ن"),
    DialKey("8", "tuv", "ه و"),
    DialKey("9", "wxyz", "ي"),
    DialKey("*", "", ""),
    DialKey("0", "+", "+"),
    DialKey("#", "", "")
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DialpadScreen(
    number: String,
    contacts: List<ContactItem>,
    showArabicLetters: Boolean,
    hapticEnabled: Boolean,
    onDigitPress: (Char) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onCall: (String) -> Unit,
    onSaveContact: (String) -> Unit
) {
    val palette = MetroTheme.palette
    val strings = MetroTheme.strings
    val view = LocalView.current

    val matches = remember(number, contacts) {
        if (number.isBlank()) emptyList()
        else contacts.filter { DialerRepository.matchT9(number, it) }.take(6)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.Bottom
    ) {
        // Smart T9 contact suggestion strip
        AnimatedVisibility(
            visible = matches.isNotEmpty(),
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(matches, key = { "${it.id}_${it.number}" }) { contact ->
                    Row(
                        modifier = Modifier
                            .background(palette.tileSurface, RectangleShape)
                            .border(1.dp, palette.hairline, RectangleShape)
                            .metroTilt(0.97f)
                            .clickable { onCall(contact.number) }
                            .padding(end = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ContactAvatarTile(
                            name = contact.name,
                            photoUri = contact.photoUri,
                            size = 44.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = contact.name,
                                style = MetroTypography.TileLabel,
                                color = palette.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = contact.number,
                                fontSize = 11.sp,
                                color = palette.accent,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Number display bar (always LTR so phone numbers read naturally)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = number,
                    style = MetroTypography.DialNumber,
                    color = palette.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Start,
                    modifier = Modifier.weight(1f)
                )
            }

            if (number.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .metroTilt(0.92f)
                        .combinedClickable(
                            onClick = {
                                if (hapticEnabled) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                onBackspace()
                            },
                            onLongClick = {
                                if (hapticEnabled) view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                onClear()
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Backspace,
                        contentDescription = strings.delete,
                        tint = palette.onBackgroundMuted,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }

        // Crisp WP 8.1 hairline separator
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(palette.hairline)
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Always keep keypad numeric matrix LTR (1-2-3 left to right, international standard)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (row in 0 until 4) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (col in 0 until 3) {
                            val key = DialKeys[row * 3 + col]
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(66.dp)
                                    .metroTilt(0.94f)
                                    .background(palette.tileSurface, RectangleShape)
                                    .combinedClickable(
                                        onClick = {
                                            if (hapticEnabled) {
                                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                            }
                                            onDigitPress(key.digit.first())
                                        },
                                        onLongClick = if (key.digit == "0") {
                                            {
                                                if (hapticEnabled) {
                                                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                                }
                                                onDigitPress('+')
                                            }
                                        } else null
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = key.digit,
                                        style = MetroTypography.KeypadDigit,
                                        color = palette.onBackground
                                    )
                                    val sub = buildString {
                                        if (key.lettersEn.isNotEmpty()) append(key.lettersEn)
                                        if (showArabicLetters && key.lettersAr.isNotEmpty() && key.digit != "0") {
                                            if (isNotEmpty()) append(" · ")
                                            append(key.lettersAr)
                                        }
                                    }
                                    if (sub.isNotEmpty()) {
                                        Text(
                                            text = sub,
                                            style = MetroTypography.KeypadLetters,
                                            color = palette.onBackgroundMuted,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Bottom WP 8.1 Call & Save buttons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
                    .metroTilt(0.97f)
                    .background(palette.accent, RectangleShape)
                    .clickable {
                        if (hapticEnabled) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        onCall(number)
                    },
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Call,
                        contentDescription = strings.call,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.call,
                        style = MetroTypography.ButtonText,
                        color = Color.White,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            if (number.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .width(104.dp)
                        .height(54.dp)
                        .metroTilt(0.96f)
                        .background(palette.tileSurface, RectangleShape)
                        .border(1.dp, palette.hairline, RectangleShape)
                        .clickable { onSaveContact(number) },
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.PersonAddAlt,
                            contentDescription = strings.saveContact,
                            tint = palette.onBackground,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = strings.saveContact,
                            style = MetroTypography.TileLabel,
                            color = palette.onBackground
                        )
                    }
                }
            }
        }
    }
}
