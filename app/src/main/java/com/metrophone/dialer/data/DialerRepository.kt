package com.metrophone.dialer.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.CallLog
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import com.metrophone.dialer.model.CallDirection
import com.metrophone.dialer.model.CallLogEntry
import com.metrophone.dialer.model.ContactItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class CallerIdentity(
    val name: String?,
    val photoUri: String?
)

class DialerRepository(private val context: Context) {

    fun hasCallLogPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALL_LOG) ==
            PackageManager.PERMISSION_GRANTED

    fun hasContactsPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
            PackageManager.PERMISSION_GRANTED

    fun hasCallPhonePermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) ==
            PackageManager.PERMISSION_GRANTED

    suspend fun loadCallHistory(limit: Int = 120): Pair<List<CallLogEntry>, Boolean> =
        withContext(Dispatchers.IO) {
            if (!hasCallLogPermission()) {
                return@withContext Pair(sampleCallLogs(), true)
            }

            val raw = mutableListOf<CallLogEntry>()
            val projection = arrayOf(
                CallLog.Calls._ID,
                CallLog.Calls.CACHED_NAME,
                CallLog.Calls.NUMBER,
                CallLog.Calls.DATE,
                CallLog.Calls.DURATION,
                CallLog.Calls.TYPE,
                CallLog.Calls.CACHED_PHOTO_URI
            )

            val photoCache = mutableMapOf<String, CallerIdentity>()

            try {
                context.contentResolver.query(
                    CallLog.Calls.CONTENT_URI,
                    projection,
                    null,
                    null,
                    "${CallLog.Calls.DATE} DESC"
                )?.use { cursor ->
                    val idIdx = cursor.getColumnIndex(CallLog.Calls._ID)
                    val nameIdx = cursor.getColumnIndex(CallLog.Calls.CACHED_NAME)
                    val numIdx = cursor.getColumnIndex(CallLog.Calls.NUMBER)
                    val dateIdx = cursor.getColumnIndex(CallLog.Calls.DATE)
                    val durIdx = cursor.getColumnIndex(CallLog.Calls.DURATION)
                    val typeIdx = cursor.getColumnIndex(CallLog.Calls.TYPE)
                    val photoIdx = cursor.getColumnIndex(CallLog.Calls.CACHED_PHOTO_URI)

                    var count = 0
                    while (cursor.moveToNext() && count < limit) {
                        val number = cursor.getString(numIdx).orEmpty()
                        val cachedName = cursor.getString(nameIdx)?.takeIf { it.isNotBlank() }
                        var photoUri = if (photoIdx >= 0) cursor.getString(photoIdx) else null
                        var resolvedName = cachedName

                        if ((photoUri.isNullOrBlank() || resolvedName.isNullOrBlank()) &&
                            number.isNotBlank() && hasContactsPermission()
                        ) {
                            val key = SettingsStore.normalizePhoneKey(number)
                            val lookup = photoCache.getOrPut(key) { lookupCallerSync(number) }
                            if (resolvedName.isNullOrBlank()) resolvedName = lookup.name
                            if (photoUri.isNullOrBlank()) photoUri = lookup.photoUri
                        }

                        val direction = when (cursor.getInt(typeIdx)) {
                            CallLog.Calls.INCOMING_TYPE -> CallDirection.INCOMING
                            CallLog.Calls.OUTGOING_TYPE -> CallDirection.OUTGOING
                            CallLog.Calls.MISSED_TYPE -> CallDirection.MISSED
                            CallLog.Calls.REJECTED_TYPE -> CallDirection.REJECTED
                            else -> CallDirection.INCOMING
                        }

                        raw.add(
                            CallLogEntry(
                                id = cursor.getLong(idIdx),
                                name = resolvedName,
                                number = number,
                                photoUri = photoUri,
                                timestampMillis = cursor.getLong(dateIdx),
                                durationSeconds = cursor.getLong(durIdx),
                                direction = direction,
                                count = 1
                            )
                        )
                        count++
                    }
                }
            } catch (_: SecurityException) {
                return@withContext Pair(sampleCallLogs(), true)
            }

            Pair(groupConsecutiveCalls(raw), false)
        }

    suspend fun loadContacts(): Pair<List<ContactItem>, Boolean> = withContext(Dispatchers.IO) {
        if (!hasContactsPermission()) {
            return@withContext Pair(sampleContacts(), true)
        }

        val items = mutableListOf<ContactItem>()
        val seenKeys = mutableSetOf<String>()
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
            ContactsContract.CommonDataKinds.Phone.PHOTO_URI,
            ContactsContract.CommonDataKinds.Phone.TYPE,
            ContactsContract.CommonDataKinds.Phone.LABEL,
            ContactsContract.CommonDataKinds.Phone.STARRED
        )

        try {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                null,
                null,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY} ASC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
                val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY)
                val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                val photoIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.PHOTO_URI)
                val typeIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.TYPE)
                val labelIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.LABEL)
                val starIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.STARRED)

                while (cursor.moveToNext()) {
                    val number = cursor.getString(numIdx)?.trim().orEmpty()
                    val name = cursor.getString(nameIdx)?.trim().orEmpty()
                    if (number.isEmpty() || name.isEmpty()) continue

                    val dedupKey = "${name.lowercase()}|${SettingsStore.normalizePhoneKey(number)}"
                    if (!seenKeys.add(dedupKey)) continue

                    val typeLabel = ContactsContract.CommonDataKinds.Phone.getTypeLabel(
                        context.resources,
                        cursor.getInt(typeIdx),
                        cursor.getString(labelIdx)
                    ).toString()

                    items.add(
                        ContactItem(
                            id = cursor.getLong(idIdx),
                            name = name,
                            number = number,
                            photoUri = cursor.getString(photoIdx),
                            label = typeLabel,
                            isFavorite = cursor.getInt(starIdx) == 1
                        )
                    )
                }
            }
        } catch (_: SecurityException) {
            return@withContext Pair(sampleContacts(), true)
        }

        Pair(items, false)
    }

    fun lookupCallerSync(number: String): CallerIdentity {
        if (number.isBlank() || !hasContactsPermission()) {
            return CallerIdentity(name = null, photoUri = null)
        }
        return try {
            val uri = Uri.withAppendedPath(
                ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                Uri.encode(number)
            )
            val projection = arrayOf(
                ContactsContract.PhoneLookup.DISPLAY_NAME,
                ContactsContract.PhoneLookup.PHOTO_URI
            )
            context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    CallerIdentity(
                        name = cursor.getString(0),
                        photoUri = cursor.getString(1)
                    )
                } else {
                    CallerIdentity(null, null)
                }
            } ?: CallerIdentity(null, null)
        } catch (_: Exception) {
            CallerIdentity(null, null)
        }
    }

    private fun groupConsecutiveCalls(entries: List<CallLogEntry>): List<CallLogEntry> {
        if (entries.isEmpty()) return emptyList()
        val result = mutableListOf<CallLogEntry>()
        var current = entries.first()
        for (i in 1 until entries.size) {
            val next = entries[i]
            val sameNumber = SettingsStore.normalizePhoneKey(current.number) ==
                SettingsStore.normalizePhoneKey(next.number)
            val sameDir = current.direction == next.direction
            val withinHour = (current.timestampMillis - next.timestampMillis) < 3_600_000L
            if (sameNumber && sameDir && withinHour) {
                current = current.copy(count = current.count + 1)
            } else {
                result.add(current)
                current = next
            }
        }
        result.add(current)
        return result
    }

    private fun sampleContacts(): List<ContactItem> = listOf(
        ContactItem(1, "عمر الشريف", "+20 100 555 0194", null, "محمول", true),
        ContactItem(2, "نور الهدى", "+20 102 555 0142", null, "عمل", true),
        ContactItem(3, "كريم محمود", "+20 111 555 0188", null, "محمول", true),
        ContactItem(4, "سارة حسن", "+20 122 555 0133", null, "منزل", true),
        ContactItem(5, "يوسف علي", "+20 109 555 0175", null, "محمول", false),
        ContactItem(6, "منى زكي", "+20 155 555 0161", null, "عمل", false),
        ContactItem(7, "طارق فتحي", "+20 101 555 0120", null, "محمول", false),
        ContactItem(8, "ياسمين عادل", "+20 112 555 0159", null, "محمول", false)
    )

    private fun sampleCallLogs(): List<CallLogEntry> {
        val now = System.currentTimeMillis()
        return listOf(
            CallLogEntry(101, "عمر الشريف", "+20 100 555 0194", null, now - 4 * 60_000L, 0, CallDirection.MISSED, 2),
            CallLogEntry(102, "نور الهدى", "+20 102 555 0142", null, now - 38 * 60_000L, 145, CallDirection.INCOMING, 1),
            CallLogEntry(103, "كريم محمود", "+20 111 555 0188", null, now - 2 * 3_600_000L, 62, CallDirection.OUTGOING, 1),
            CallLogEntry(104, null, "+20 127 555 0107", null, now - 5 * 3_600_000L, 0, CallDirection.MISSED, 1),
            CallLogEntry(105, "سارة حسن", "+20 122 555 0133", null, now - 22 * 3_600_000L, 312, CallDirection.OUTGOING, 3),
            CallLogEntry(106, "يوسف علي", "+20 109 555 0175", null, now - 30 * 3_600_000L, 0, CallDirection.REJECTED, 1)
        )
    }

    companion object {
        fun matchT9(query: String, contact: ContactItem): Boolean {
            if (query.isBlank()) return false
            val qDigits = SettingsStore.normalizePhoneKey(query)
            val cDigits = SettingsStore.normalizePhoneKey(contact.number)
            if (qDigits.isNotEmpty() && cDigits.contains(qDigits)) return true
            if (contact.name.contains(query, ignoreCase = true)) return true

            if (qDigits.all { it.isDigit() } && qDigits.isNotEmpty()) {
                val mapped = nameToT9(contact.name)
                return mapped.contains(qDigits)
            }
            return false
        }

        private fun nameToT9(name: String): String = buildString {
            for (ch in name.lowercase()) {
                val digit = when (ch) {
                    in "abc", 'ا', 'أ', 'إ', 'آ', 'ب', 'ت', 'ث', 'ة' -> '2'
                    in "def", 'ج', 'ح', 'خ', 'د', 'ذ' -> '3'
                    in "ghi", 'ر', 'ز', 'س', 'ش' -> '4'
                    in "jkl", 'ص', 'ض', 'ط', 'ظ' -> '5'
                    in "mno", 'ع', 'غ', 'ف', 'ق' -> '6'
                    in "pqrs", 'ك', 'ل', 'م', 'ن' -> '7'
                    in "tuv", 'ه', 'و', 'ؤ' -> '8'
                    in "wxyz", 'ي', 'ى', 'ئ', 'ء' -> '9'
                    else -> continue
                }
                append(digit)
            }
        }
    }
}
