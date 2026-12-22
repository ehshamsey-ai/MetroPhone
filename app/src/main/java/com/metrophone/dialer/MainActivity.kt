package com.metrophone.dialer

import android.Manifest
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.ContactsContract
import android.telecom.TelecomManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dialpad
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.metrophone.dialer.data.DialerRepository
import com.metrophone.dialer.data.DtmfTonePlayer
import com.metrophone.dialer.data.SettingsStore
import com.metrophone.dialer.model.CallLogEntry
import com.metrophone.dialer.model.ContactItem
import com.metrophone.dialer.service.CallManager
import com.metrophone.dialer.ui.components.MetroAppBar
import com.metrophone.dialer.ui.components.MetroAppBarAction
import com.metrophone.dialer.ui.components.MetroPivotHeader
import com.metrophone.dialer.ui.screens.DialpadScreen
import com.metrophone.dialer.ui.screens.HistoryScreen
import com.metrophone.dialer.ui.screens.PeopleScreen
import com.metrophone.dialer.ui.screens.SettingsScreen
import com.metrophone.dialer.ui.screens.SpeedDialScreen
import com.metrophone.dialer.ui.theme.MetroPhoneTheme
import com.metrophone.dialer.ui.theme.MetroTheme
import com.metrophone.dialer.ui.theme.MetroTypography
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private lateinit var dtmfPlayer: DtmfTonePlayer
    private lateinit var repository: DialerRepository
    private var incomingTelNumber = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        dtmfPlayer = DtmfTonePlayer()
        repository = DialerRepository(this)
        extractDialIntent(intent)

        val settingsStore = (application as MetroPhoneApp).settingsStore

        setContent {
            val settings by settingsStore.settings.collectAsState()
            val speedDialNumbers by settingsStore.speedDialNumbers.collectAsState()
            val scope = rememberCoroutineScope()
            val lifecycleOwner = LocalLifecycleOwner.current

            var showSettings by remember { mutableStateOf(false) }
            var dialNumber by remember { mutableStateOf(incomingTelNumber.value.orEmpty()) }
            var peopleQuery by remember { mutableStateOf("") }
            var callHistory by remember { mutableStateOf<List<CallLogEntry>>(emptyList()) }
            var isDemoHistory by remember { mutableStateOf(true) }
            var contacts by remember { mutableStateOf<List<ContactItem>>(emptyList()) }
            var isDefaultDialer by remember { mutableStateOf(checkDefaultDialer(this)) }
            var hasPermissions by remember { mutableStateOf(checkRequiredPermissions(this)) }

            val refreshData: () -> Unit = {
                isDefaultDialer = checkDefaultDialer(this)
                hasPermissions = checkRequiredPermissions(this)
                scope.launch {
                    val (history, demo) = repository.loadCallHistory()
                    callHistory = history
                    isDemoHistory = demo
                    val (loadedContacts, _) = repository.loadContacts()
                    contacts = loadedContacts
                }
            }

            // Update status bar icons when dark/light theme changes
            LaunchedEffect(settings.darkTheme) {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.isAppearanceLightStatusBars = !settings.darkTheme
                controller.isAppearanceLightNavigationBars = !settings.darkTheme
            }

            val permissionLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestMultiplePermissions()
            ) {
                refreshData()
            }

            val roleLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.StartActivityForResult()
            ) {
                isDefaultDialer = checkDefaultDialer(this)
            }

            val requestAllPermissions: () -> Unit = {
                val list = mutableListOf(
                    Manifest.permission.CALL_PHONE,
                    Manifest.permission.READ_PHONE_STATE,
                    Manifest.permission.READ_CALL_LOG,
                    Manifest.permission.WRITE_CALL_LOG,
                    Manifest.permission.READ_CONTACTS,
                    Manifest.permission.ANSWER_PHONE_CALLS
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    list.add(Manifest.permission.POST_NOTIFICATIONS)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    list.add(Manifest.permission.BLUETOOTH_CONNECT)
                }
                permissionLauncher.launch(list.toTypedArray())
            }

            val requestDefaultDialer: () -> Unit = {
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        val roleManager = getSystemService(RoleManager::class.java)
                        if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_DIALER)) {
                            roleLauncher.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_DIALER))
                        }
                    } else {
                        @Suppress("DEPRECATION")
                        val intent = Intent(TelecomManager.ACTION_CHANGE_DEFAULT_DIALER).apply {
                            putExtra(TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME, packageName)
                        }
                        roleLauncher.launch(intent)
                    }
                } catch (_: Exception) {
                }
            }

            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        refreshData()
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            LaunchedEffect(Unit) {
                refreshData()
            }

            // Compute Speed Dial contacts (favorites first if user hasn't customized yet)
            val speedDialContacts = remember(contacts, speedDialNumbers) {
                if (speedDialNumbers.isEmpty()) {
                    contacts.filter { it.isFavorite }.take(4)
                } else {
                    speedDialNumbers.mapNotNull { num ->
                        val key = SettingsStore.normalizePhoneKey(num)
                        contacts.firstOrNull { SettingsStore.normalizePhoneKey(it.number) == key }
                            ?: ContactItem(
                                id = key.hashCode().toLong(),
                                name = num,
                                number = num,
                                photoUri = null
                            )
                    }
                }
            }

            MetroPhoneTheme(
                accent = settings.accent,
                darkTheme = settings.darkTheme,
                language = settings.language
            ) {
                val strings = MetroTheme.strings
                val placeCall: (String) -> Unit = { rawNumber ->
                    val cleaned = rawNumber.trim()
                    if (cleaned.isNotEmpty()) {
                        placeOutgoingCall(this, cleaned, strings.cannotPlaceCall)
                    }
                }
                val openSms: (String) -> Unit = { rawNumber ->
                    try {
                        startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${rawNumber.trim()}")))
                    } catch (_: Exception) {
                    }
                }
                val saveContact: (String) -> Unit = { rawNumber ->
                    try {
                        val intent = Intent(Intent.ACTION_INSERT).apply {
                            type = ContactsContract.Contacts.CONTENT_TYPE
                            putExtra(ContactsContract.Intents.Insert.PHONE, rawNumber.trim())
                        }
                        startActivity(intent)
                    } catch (_: Exception) {
                    }
                }

                AnimatedContent(
                    targetState = showSettings,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "root_screen"
                ) { inSettings ->
                    if (inSettings) {
                        SettingsScreen(
                            settings = settings,
                            isDefaultDialer = isDefaultDialer,
                            hasAllPermissions = hasPermissions,
                            onBack = { showSettings = false },
                            onSelectAccent = { settingsStore.setAccent(it) },
                            onSetDarkTheme = { settingsStore.setDarkTheme(it) },
                            onSetLanguage = { settingsStore.setLanguage(it) },
                            onSetDtmfTones = { settingsStore.setDtmfTones(it) },
                            onSetHapticFeedback = { settingsStore.setHapticFeedback(it) },
                            onSetArabicKeypadLetters = { settingsStore.setShowArabicKeypadLetters(it) },
                            onRequestDefaultDialer = requestDefaultDialer,
                            onRequestPermissions = requestAllPermissions,
                            onSimulateIncoming = {
                                CallManager.startSimulatedCall(
                                    context = this@MainActivity,
                                    name = strings.simCallName,
                                    number = strings.simCallNumber,
                                    incoming = true
                                )
                            },
                            onSimulateOutgoing = {
                                CallManager.startSimulatedCall(
                                    context = this@MainActivity,
                                    name = strings.simCallName,
                                    number = strings.simCallNumber,
                                    incoming = false
                                )
                            }
                        )
                    } else {
                        MainPivotHub(
                            initialPage = if (incomingTelNumber.value != null) 2 else 0,
                            callHistory = callHistory,
                            isDemoHistory = isDemoHistory,
                            isDefaultDialer = isDefaultDialer,
                            speedDialContacts = speedDialContacts,
                            allContacts = contacts,
                            dialNumber = dialNumber,
                            peopleQuery = peopleQuery,
                            showArabicLetters = settings.showArabicKeypadLetters,
                            hapticEnabled = settings.hapticFeedback,
                            onPeopleQueryChange = { peopleQuery = it },
                            onDigitPress = { ch ->
                                if (settings.dtmfTones) dtmfPlayer.playDigit(ch)
                                dialNumber += ch
                            },
                            onBackspace = {
                                if (dialNumber.isNotEmpty()) dialNumber = dialNumber.dropLast(1)
                            },
                            onClear = { dialNumber = "" },
                            onCall = placeCall,
                            onSms = openSms,
                            onSaveContact = saveContact,
                            onPinContact = { settingsStore.addSpeedDial(it.number) },
                            onUnpinContact = { settingsStore.removeSpeedDial(it.number) },
                            onGrantPermissions = requestAllPermissions,
                            onSetDefaultDialer = requestDefaultDialer,
                            onOpenSettings = { showSettings = true }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractDialIntent(intent)
    }

    private fun extractDialIntent(intent: Intent?) {
        val data = intent?.data
        if (data?.scheme == "tel") {
            incomingTelNumber.value = data.schemeSpecificPart
        }
    }

    private fun placeOutgoingCall(context: Context, number: String, errorMsg: String) {
        val uri = Uri.fromParts("tel", number, null)
        val hasCallPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED

        try {
            if (hasCallPerm) {
                val tm = context.getSystemService(TelecomManager::class.java)
                if (tm != null) {
                    tm.placeCall(uri, Bundle())
                    return
                }
                context.startActivity(Intent(Intent.ACTION_CALL, uri))
            } else {
                context.startActivity(Intent(Intent.ACTION_DIAL, uri))
            }
        } catch (_: Exception) {
            try {
                context.startActivity(Intent(Intent.ACTION_DIAL, uri))
            } catch (_: Exception) {
                Toast.makeText(context, errorMsg, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun checkDefaultDialer(context: Context): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val rm = context.getSystemService(RoleManager::class.java)
                rm?.isRoleHeld(RoleManager.ROLE_DIALER) == true
            } else {
                val tm = context.getSystemService(TelecomManager::class.java)
                tm?.defaultDialerPackage == context.packageName
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun checkRequiredPermissions(context: Context): Boolean {
        val required = listOf(
            Manifest.permission.CALL_PHONE,
            Manifest.permission.READ_PHONE_STATE,
            Manifest.permission.READ_CALL_LOG,
            Manifest.permission.READ_CONTACTS
        )
        return required.all {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }
    }

    override fun onDestroy() {
        dtmfPlayer.release()
        super.onDestroy()
    }
}

@Composable
private fun MainPivotHub(
    initialPage: Int,
    callHistory: List<CallLogEntry>,
    isDemoHistory: Boolean,
    isDefaultDialer: Boolean,
    speedDialContacts: List<ContactItem>,
    allContacts: List<ContactItem>,
    dialNumber: String,
    peopleQuery: String,
    showArabicLetters: Boolean,
    hapticEnabled: Boolean,
    onPeopleQueryChange: (String) -> Unit,
    onDigitPress: (Char) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onCall: (String) -> Unit,
    onSms: (String) -> Unit,
    onSaveContact: (String) -> Unit,
    onPinContact: (ContactItem) -> Unit,
    onUnpinContact: (ContactItem) -> Unit,
    onGrantPermissions: () -> Unit,
    onSetDefaultDialer: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val palette = MetroTheme.palette
    val strings = MetroTheme.strings
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(initialPage = initialPage) { 4 }

    val pivotTitles = listOf(
        strings.pivotHistory,
        strings.pivotSpeedDial,
        strings.pivotDialpad,
        strings.pivotPeople
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // WP 8.1 App header label
        Text(
            text = strings.appTitle,
            style = MetroTypography.AppLabel,
            color = palette.onBackground,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp)
        )

        // WP 8.1 Pivot title bar
        MetroPivotHeader(
            titles = pivotTitles,
            selectedIndex = pagerState.currentPage,
            onSelect = { target ->
                scope.launch { pagerState.animateScrollToPage(target) }
            }
        )

        Spacer(modifier = Modifier.height(6.dp))

        // Main swipeable Pivot content
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) { page ->
            when (page) {
                0 -> HistoryScreen(
                    entries = callHistory,
                    isDemoData = isDemoHistory,
                    isDefaultDialer = isDefaultDialer,
                    onCall = onCall,
                    onSms = onSms,
                    onGrantPermissions = onGrantPermissions,
                    onSetDefaultDialer = onSetDefaultDialer
                )
                1 -> SpeedDialScreen(
                    speedDialContacts = speedDialContacts,
                    allContacts = allContacts,
                    onCall = onCall,
                    onPinContact = onPinContact,
                    onUnpinContact = onUnpinContact
                )
                2 -> DialpadScreen(
                    number = dialNumber,
                    contacts = allContacts,
                    showArabicLetters = showArabicLetters,
                    hapticEnabled = hapticEnabled,
                    onDigitPress = onDigitPress,
                    onBackspace = onBackspace,
                    onClear = onClear,
                    onCall = onCall,
                    onSaveContact = onSaveContact
                )
                3 -> PeopleScreen(
                    contacts = allContacts,
                    searchQuery = peopleQuery,
                    onSearchChange = onPeopleQueryChange,
                    onCall = onCall,
                    onSms = onSms
                )
            }
        }

        // Authentic WP 8.1 Bottom Application Bar
        MetroAppBar(
            actions = listOf(
                MetroAppBarAction(
                    icon = Icons.Outlined.History,
                    label = strings.pivotHistory,
                    selected = pagerState.currentPage == 0,
                    onClick = { scope.launch { pagerState.animateScrollToPage(0) } }
                ),
                MetroAppBarAction(
                    icon = Icons.Outlined.GridView,
                    label = strings.pivotSpeedDial,
                    selected = pagerState.currentPage == 1,
                    onClick = { scope.launch { pagerState.animateScrollToPage(1) } }
                ),
                MetroAppBarAction(
                    icon = Icons.Outlined.Dialpad,
                    label = strings.appBarDialpad,
                    selected = pagerState.currentPage == 2,
                    onClick = { scope.launch { pagerState.animateScrollToPage(2) } }
                ),
                MetroAppBarAction(
                    icon = Icons.Outlined.People,
                    label = strings.pivotPeople,
                    selected = pagerState.currentPage == 3,
                    onClick = { scope.launch { pagerState.animateScrollToPage(3) } }
                ),
                MetroAppBarAction(
                    icon = Icons.Outlined.Settings,
                    label = strings.appBarSettings,
                    onClick = onOpenSettings
                )
            )
        )
    }
}
