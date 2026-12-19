package com.invincible.liquidphone

import android.Manifest
import android.app.role.RoleManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.graphics.BitmapFactory
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.CallLog
import android.provider.ContactsContract
import android.telecom.TelecomManager
import android.widget.Toast
import android.util.LruCache
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.CallMade
import androidx.compose.material.icons.automirrored.rounded.CallMissed
import androidx.compose.material.icons.automirrored.rounded.CallReceived
import androidx.compose.material.icons.automirrored.rounded.Message
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.invincible.liquidphone.telecom.CallController
import com.invincible.liquidphone.ui.AppPrefs
import com.invincible.liquidphone.ui.IncomingCallPrefs
import com.invincible.liquidphone.ui.IncomingCallStyle
import com.invincible.liquidphone.ui.LiquidBackdropHost
import com.invincible.liquidphone.ui.LiquidBackdropState
import com.invincible.liquidphone.ui.LiquidGlassSurface
import com.invincible.liquidphone.ui.LiquidPhoneTheme
import com.invincible.liquidphone.ui.LocalIosGlassPalette
import com.invincible.liquidphone.ui.LocalLiquidOverlayBackdrop
import com.invincible.liquidphone.ui.WallpaperBackdrop
import com.invincible.liquidphone.ui.WallpaperBridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class PhoneTab(val title: String, val icon: ImageVector) {
    KEYPAD("Keypad", Icons.Rounded.Dialpad),
    RECENTS("Recents", Icons.Rounded.History),
    CONTACTS("Contacts", Icons.Rounded.Contacts)
}

@Immutable
private data class PhoneNumberEntry(
    val number: String,
    val label: String
)

@Immutable
private data class ContactItem(
    val id: String,
    val contactId: Long = -1L,
    val lookupKey: String = "",
    val name: String,
    val numbers: List<PhoneNumberEntry>,
    val initials: String,
    val photo: ImageBitmap? = null,
    val photoUri: String? = null,
    val isFavorite: Boolean = false
) {
    val number: String get() = numbers.firstOrNull()?.number.orEmpty()
}

private object ContactPhotoCache {
    private val cache = LruCache<String, ImageBitmap>(140)

    fun get(uri: String?): ImageBitmap? {
        if (uri.isNullOrBlank()) return null
        return synchronized(cache) { cache.get(uri) }
    }

    fun load(context: Context, uri: String?): ImageBitmap? {
        if (uri.isNullOrBlank()) return null
        get(uri)?.let { return it }
        val loaded = runCatching {
            context.contentResolver.openInputStream(Uri.parse(uri))?.use { stream ->
                BitmapFactory.decodeStream(stream)?.asImageBitmap()
            }
        }.getOrNull()
        if (loaded != null) {
            synchronized(cache) { cache.put(uri, loaded) }
        }
        return loaded
    }
}

@Immutable
private data class CallHistoryEntry(
    val id: String,
    val callLogId: Long = -1L,
    val number: String,
    val callType: Int,
    val typeLabel: String,
    val dateText: String,
    val durationText: String
)

private class ContactLookupIndex(contacts: List<ContactItem>) {
    val byLowerName = HashMap<String, ContactItem>(contacts.size * 2)
    val byLast10Digits = HashMap<String, ContactItem>(contacts.size * 2)
    val byAllDigits = HashMap<String, ContactItem>(contacts.size * 2)

    init {
        for (c in contacts) {
            byLowerName.putIfAbsent(c.name.lowercase(Locale.getDefault()), c)
            for (entry in c.numbers) {
                val digits = entry.number.filter(Char::isDigit)
                if (digits.isNotEmpty()) {
                    byAllDigits.putIfAbsent(digits, c)
                    if (digits.length >= 6) {
                        byLast10Digits.putIfAbsent(digits.takeLast(10), c)
                    }
                }
            }
        }
    }

    fun matchRecent(title: String, number: String): ContactItem? {
        byLowerName[title.lowercase(Locale.getDefault())]?.let { return it }
        val digits = number.filter(Char::isDigit)
        if (digits.length >= 6) {
            byLast10Digits[digits.takeLast(10)]?.let { return it }
        }
        return null
    }

    fun matchExactDigits(digits: String): ContactItem? {
        return if (digits.length >= 3) byAllDigits[digits] else null
    }
}

private object DialerDataCache {
    @Volatile
    var contacts: List<ContactItem> = emptyList()
    @Volatile
    var recents: List<RecentItem> = emptyList()
}

@Immutable
private data class RecentItem(
    val id: String,
    val title: String,
    val number: String,
    val callType: Int,
    val typeLabel: String,
    val time: String,
    val count: Int = 1,
    val history: List<CallHistoryEntry> = emptyList()
)

private data class DialKey(val digit: Char, val sub: String)

private val dialRows = listOf(
    listOf(DialKey('1', " "), DialKey('2', "ABC"), DialKey('3', "DEF")),
    listOf(DialKey('4', "GHI"), DialKey('5', "JKL"), DialKey('6', "MNO")),
    listOf(DialKey('7', "PQRS"), DialKey('8', "TUV"), DialKey('9', "WXYZ")),
    listOf(DialKey('*', ""), DialKey('0', "+"), DialKey('#', ""))
)

class DialerActivity : ComponentActivity() {

    private var initialNumberState = mutableStateOf("")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // First thing on home launch: check one-time onboarding flag before doing any UI or I/O work
        if (!AppPrefs.isOtaDone(this)) {
            startActivity(
                Intent(this, OnboardingActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
            overridePendingTransition(0, 0)
            finish()
            return
        }

        enableEdgeToEdge()
        WallpaperBridge.enableNativeWindowBlur(this, 120)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            show(WindowInsetsCompat.Type.statusBars())
        }
        handleDialIntent(intent)
        setContent {
            LiquidPhoneTheme {
                LiquidPhoneRoot(
                    activity = this,
                    initialNumber = initialNumberState.value
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleDialIntent(intent)
    }

    private fun handleDialIntent(intent: Intent?) {
        val number = intent?.data?.schemeSpecificPart?.trim().orEmpty()
        if (number.isNotEmpty()) {
            initialNumberState.value = number
        }
    }
}

@Composable
private fun LiquidPhoneRoot(
    activity: ComponentActivity,
    initialNumber: String
) {
    val context = LocalContext.current
    val palette = LocalIosGlassPalette.current
    val roleManager = remember { context.getSystemService(RoleManager::class.java) }

    // Instant first frame: use in-memory cache only, never block main thread with disk/ContentResolver/su I/O
    var wallpaper by remember { mutableStateOf(WallpaperBridge.getMemoryCached()) }
    var isDefaultDialer by remember {
        mutableStateOf(roleManager?.isRoleHeld(RoleManager.ROLE_DIALER) == true)
    }
    var activeTab by remember { mutableStateOf(PhoneTab.RECENTS) }
    var number by remember(initialNumber) { mutableStateOf(initialNumber) }
    var contacts by remember { mutableStateOf(DialerDataCache.contacts) }
    var recents by remember { mutableStateOf(DialerDataCache.recents) }
    var selectedContact by remember { mutableStateOf<ContactItem?>(null) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showClearLogsConfirm by remember { mutableStateOf(false) }
    var incomingStyle by remember { mutableStateOf(IncomingCallPrefs.getStyle(context)) }
    var contactSearchQuery by remember { mutableStateOf("") }
    var showContactSearch by remember { mutableStateOf(false) }
    var contactSearchTrigger by remember { mutableIntStateOf(0) }
    var historyModalItem by remember { mutableStateOf<RecentItem?>(null) }
    val recentsListState = rememberLazyListState()
    val contactsListState = rememberLazyListState()
    val activeCallState by CallController.uiState.collectAsState()
    var hadActiveCall by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val contactIndex = remember(contacts) { ContactLookupIndex(contacts) }
    val favorites = remember(contacts) {
        contacts.filter { it.isFavorite }.ifEmpty { contacts.take(6) }
    }

    fun refreshDataAsync(includeContacts: Boolean = true) {
        scope.launch {
            if (includeContacts) {
                val (c, r) = coroutineScope {
                    val cJob = async(Dispatchers.IO) { loadRealContacts(context) }
                    val rJob = async(Dispatchers.IO) { loadRealCallLogs(context) }
                    cJob.await() to rJob.await()
                }
                DialerDataCache.contacts = c
                DialerDataCache.recents = r
                if (c != contacts) contacts = c
                if (r != recents) recents = r
            } else {
                val r = withContext(Dispatchers.IO) { loadRealCallLogs(context) }
                DialerDataCache.recents = r
                if (r != recents) recents = r
            }
        }
    }

    // Auto-refresh Call Logs & Contacts whenever returning from a call, adding a contact, or CallLog provider changes
    DisposableEffect(activity, context) {
        val mainHandler = Handler(Looper.getMainLooper())
        var callLogRegistered = false
        var contactsRegistered = false

        val callLogObserver = object : ContentObserver(mainHandler) {
            override fun onChange(selfChange: Boolean) {
                refreshDataAsync(includeContacts = false)
            }
        }
        val contactsObserver = object : ContentObserver(mainHandler) {
            override fun onChange(selfChange: Boolean) {
                refreshDataAsync(includeContacts = true)
            }
        }

        fun ensureObserversRegistered() {
            runCatching {
                if (!callLogRegistered &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALL_LOG) == PackageManager.PERMISSION_GRANTED
                ) {
                    context.contentResolver.registerContentObserver(CallLog.Calls.CONTENT_URI, true, callLogObserver)
                    callLogRegistered = true
                }
                if (!contactsRegistered &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
                ) {
                    context.contentResolver.registerContentObserver(ContactsContract.Contacts.CONTENT_URI, true, contactsObserver)
                    contactsRegistered = true
                }
            }
        }

        var skipInitialResumeRefresh = true
        val lifecycleObserver = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isDefaultDialer = roleManager?.isRoleHeld(RoleManager.ROLE_DIALER) == true
                ensureObserversRegistered()
                if (skipInitialResumeRefresh) {
                    skipInitialResumeRefresh = false
                } else {
                    refreshDataAsync(includeContacts = true)
                }
            }
        }
        ensureObserversRegistered()
        activity.lifecycle.addObserver(lifecycleObserver)
        onDispose {
            activity.lifecycle.removeObserver(lifecycleObserver)
            runCatching {
                if (callLogRegistered) context.contentResolver.unregisterContentObserver(callLogObserver)
                if (contactsRegistered) context.contentResolver.unregisterContentObserver(contactsObserver)
            }
        }
    }

    // Also refresh Recents shortly after any Telecom call ends (waits for Telecom to commit CallLog row)
    LaunchedEffect(activeCallState.hasCall) {
        if (activeCallState.hasCall) {
            hadActiveCall = true
        } else if (hadActiveCall) {
            hadActiveCall = false
            delay(500)
            refreshDataAsync(includeContacts = false)
        }
    }

    BackHandler(enabled = selectedContact != null || showSettingsSheet || showMoreMenu || showContactSearch || historyModalItem != null) {
        when {
            historyModalItem != null -> historyModalItem = null
            showMoreMenu -> showMoreMenu = false
            showSettingsSheet -> showSettingsSheet = false
            showContactSearch -> {
                contactSearchQuery = ""
                showContactSearch = false
            }
            else -> selectedContact = null
        }
    }

    val roleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        isDefaultDialer = roleManager?.isRoleHeld(RoleManager.ROLE_DIALER) == true
    }

    LaunchedEffect(Unit) {
        isDefaultDialer = roleManager?.isRoleHeld(RoleManager.ROLE_DIALER) == true
        // Fetch wallpaper, contacts, and call logs in parallel off the main thread
        launch(Dispatchers.IO) {
            val wp = WallpaperBridge.loadDeviceWallpaper(activity)
            withContext(Dispatchers.Main) {
                if (wp != null) wallpaper = wp
            }
        }
        launch(Dispatchers.IO) {
            val c = loadRealContacts(context)
            DialerDataCache.contacts = c
            withContext(Dispatchers.Main) {
                if (c != contacts) contacts = c
            }
        }
        launch(Dispatchers.IO) {
            val r = loadRealCallLogs(context)
            DialerDataCache.recents = r
            withContext(Dispatchers.Main) {
                if (r != recents) recents = r
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LiquidBackdropHost(
            modifier = Modifier.fillMaxSize(),
            backdropContent = {
                val selected = selectedContact
                val activePhoto by produceState<ImageBitmap?>(
                    initialValue = null,
                    key1 = selected?.id,
                    key2 = selected?.photoUri
                ) {
                    val immediate = selected?.photo ?: ContactPhotoCache.get(selected?.photoUri)
                    value = immediate
                    if (immediate == null && selected?.photoUri != null) {
                        value = withContext(Dispatchers.IO) {
                            ContactPhotoCache.load(context, selected.photoUri)
                        }
                    }
                }
                if (activePhoto != null) {
                    Image(
                        bitmap = activePhoto!!,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .blur(44.dp)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(palette.backdropVeil)
                    )
                } else {
                    WallpaperBackdrop(wallpaper = wallpaper, palette = palette)
                }
            },
            foregroundContent = {
                AnimatedContent(
                    targetState = selectedContact,
                    transitionSpec = {
                        if (targetState != null) {
                            (fadeIn(spring(stiffness = Spring.StiffnessMedium)) + slideInVertically(
                                initialOffsetY = { it / 4 },
                                animationSpec = spring(dampingRatio = 0.86f, stiffness = 380f)
                            )) togetherWith fadeOut(spring(stiffness = Spring.StiffnessMedium))
                        } else {
                            fadeIn(spring(stiffness = Spring.StiffnessMedium)) togetherWith
                                (fadeOut(spring(stiffness = Spring.StiffnessMedium)) + slideOutVertically(
                                    targetOffsetY = { it / 4 },
                                    animationSpec = spring(stiffness = Spring.StiffnessMedium)
                                ))
                        }
                    },
                    label = "contactPosterHost"
                ) { contact ->
                    if (contact == null) {
                        val contentRawLayer = rememberGraphicsLayer()
                        val contentBlurredLayer = rememberGraphicsLayer()
                        val contentBlurEffect = remember {
                            BlurEffect(
                                radiusX = 48f,
                                radiusY = 48f,
                                edgeTreatment = TileMode.Mirror
                            )
                        }
                        val overlayBackdropState = remember(contentBlurredLayer) {
                            LiquidBackdropState(contentBlurredLayer)
                        }

                        CompositionLocalProvider(LocalLiquidOverlayBackdrop provides overlayBackdropState) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .drawWithContent {
                                            contentRawLayer.record {
                                                this@drawWithContent.drawContent()
                                            }
                                            if (contentBlurredLayer.renderEffect != contentBlurEffect) {
                                                contentBlurredLayer.renderEffect = contentBlurEffect
                                            }
                                            contentBlurredLayer.record {
                                                drawLayer(contentRawLayer)
                                            }
                                            drawLayer(contentRawLayer)
                                        }
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .statusBarsPadding()
                                            .navigationBarsPadding()
                                            .padding(top = 4.dp)
                                    ) {
                                AnimatedContent(
                                    targetState = activeTab,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth(),
                                    transitionSpec = {
                                        val forward = targetState.ordinal >= initialState.ordinal
                                        val slideSpec = spring<IntOffset>(
                                            dampingRatio = 0.88f,
                                            stiffness = 420f
                                        )
                                        val fadeSpec = spring<Float>(stiffness = Spring.StiffnessMedium)
                                        if (forward) {
                                            (slideInHorizontally(slideSpec) { it / 6 } + fadeIn(fadeSpec)) togetherWith
                                                (slideOutHorizontally(slideSpec) { -it / 6 } + fadeOut(fadeSpec))
                                        } else {
                                            (slideInHorizontally(slideSpec) { -it / 6 } + fadeIn(fadeSpec)) togetherWith
                                                (slideOutHorizontally(slideSpec) { it / 6 } + fadeOut(fadeSpec))
                                        }
                                    },
                                    label = "phoneTabTransition"
                                ) { tab ->
                                    when (tab) {
                                        PhoneTab.RECENTS -> RecentsWithFavoritesSection(
                                            favorites = favorites,
                                            recents = recents,
                                            contactIndex = contactIndex,
                                            listState = recentsListState,
                                            onCall = { num ->
                                                number = num
                                                placeTelecomCall(context, num)
                                            },
                                            onEditNumber = { num ->
                                                number = num
                                                showMoreMenu = false
                                                activeTab = PhoneTab.KEYPAD
                                            },
                                            onShowHistory = { entry -> historyModalItem = entry },
                                            onSaveContact = { num -> openInsertSystemContact(context, num) },
                                            onOpenContact = { fav -> selectedContact = fav },
                                            onDeleteRecent = { item ->
                                                scope.launch(Dispatchers.IO) {
                                                    val deleted = deleteRecentCallLogGroup(context, item)
                                                    val refreshed = loadRealCallLogs(context)
                                                    withContext(Dispatchers.Main) {
                                                        recents = if (deleted) refreshed else recents.filterNot { it.id == item.id }
                                                        Toast.makeText(
                                                            context,
                                                            if (deleted) "Deleted from Recents" else "Permission needed to delete",
                                                            Toast.LENGTH_SHORT
                                                        ).show()
                                                    }
                                                }
                                            }
                                        )

                                        PhoneTab.CONTACTS -> ContactsSection(
                                            contacts = contacts,
                                            listState = contactsListState,
                                            showSearchBar = showContactSearch,
                                            query = contactSearchQuery,
                                            onQueryChange = { contactSearchQuery = it },
                                            searchTrigger = contactSearchTrigger,
                                            onSelectContact = { selected -> selectedContact = selected },
                                            onAddContact = { openInsertSystemContact(context) }
                                        )

                                        PhoneTab.KEYPAD -> DialKeypadSection(
                                            number = number,
                                            contactIndex = contactIndex,
                                            onAppend = { ch ->
                                                if (number.length < 22) number += ch
                                                if (ch != '+') playLocalDtmf(ch)
                                            },
                                            onPasteNumber = { pasted ->
                                                val filtered = pasted.filter { it in "0123456789+*#-,;() " }.trim()
                                                if (filtered.isNotEmpty()) {
                                                    number = filtered.take(22)
                                                }
                                            },
                                            onBackspace = {
                                                if (number.isNotEmpty()) number = number.dropLast(1)
                                            },
                                            onClearAll = { number = "" },
                                            onCall = { placeTelecomCall(context, number) }
                                        )
                                    }
                                }
                                }
                            }

                            // Floating 3-dot Liquid Glass context menu anchored above the floating bar
                            AnimatedVisibility(
                                visible = showMoreMenu,
                                enter = fadeIn(spring(stiffness = Spring.StiffnessMedium)) + slideInVertically(
                                    initialOffsetY = { it / 4 },
                                    animationSpec = spring(dampingRatio = 0.85f, stiffness = 420f)
                                ),
                                exit = fadeOut(spring(stiffness = Spring.StiffnessMedium)),
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .navigationBarsPadding()
                                        .padding(end = 22.dp, bottom = 88.dp)
                                ) {
                                LiquidGlassSurface(
                                    modifier = Modifier.width(228.dp),
                                    shape = RoundedCornerShape(24.dp),
                                    tintColor = if (palette.isDark) Color(0xD812141C) else Color(0xEAFFFFFF)
                                ) {
                                    Column {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    showMoreMenu = false
                                                    showSettingsSheet = true
                                                }
                                                .padding(horizontal = 16.dp, vertical = 14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Icon(Icons.Rounded.Settings, contentDescription = null, tint = palette.accentPrimary, modifier = Modifier.size(19.dp))
                                            Text("Settings", color = palette.primaryText, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                                        }
                                        HorizontalDivider(
                                            modifier = Modifier.padding(horizontal = 14.dp),
                                            thickness = 0.5.dp,
                                            color = palette.primaryText.copy(alpha = 0.10f)
                                        )
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    showMoreMenu = false
                                                    showClearLogsConfirm = true
                                                }
                                                .padding(horizontal = 16.dp, vertical = 14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Icon(Icons.Rounded.DeleteSweep, contentDescription = null, tint = palette.accentRed, modifier = Modifier.size(19.dp))
                                            Text("Clear All Call Logs", color = palette.accentRed, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                                        }
                                    }
                                }
                            }

                            // True iOS 26 Compact Floating Pill Nav Bar + Context-Aware Action Button
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .navigationBarsPadding()
                                    .padding(bottom = 12.dp)
                                    .animateContentSize(spring(dampingRatio = 0.84f, stiffness = 420f)),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LiquidGlassSurface(
                                    modifier = Modifier
                                        .width(268.dp)
                                        .height(62.dp),
                                    shape = CircleShape,
                                    tintColor = null,
                                    isFloatingPill = true
                                ) {
                                    BoxWithConstraints(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 5.dp, vertical = 5.dp)
                                    ) {
                                        val tabCount = PhoneTab.entries.size
                                        val tabWidth = maxWidth / tabCount
                                        val pillOffset by animateDpAsState(
                                            targetValue = tabWidth * activeTab.ordinal,
                                            animationSpec = spring(
                                                dampingRatio = 0.80f,
                                                stiffness = 440f
                                            ),
                                            label = "pillOffset"
                                        )

                                        Box(
                                            modifier = Modifier
                                                .offset(x = pillOffset)
                                                .width(tabWidth)
                                                .height(52.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    Brush.verticalGradient(
                                                        colors = if (palette.isDark) {
                                                            listOf(
                                                                Color(0x36FFFFFF),
                                                                Color(0x1EFFFFFF)
                                                            )
                                                        } else {
                                                            listOf(
                                                                Color(0xC8FFFFFF),
                                                                Color(0x90FFFFFF)
                                                            )
                                                        }
                                                    )
                                                )
                                                .border(
                                                    BorderStroke(
                                                        width = 0.8.dp,
                                                        brush = Brush.verticalGradient(
                                                            colors = listOf(
                                                                Color.White.copy(alpha = if (palette.isDark) 0.45f else 0.95f),
                                                                Color.White.copy(alpha = if (palette.isDark) 0.12f else 0.35f)
                                                            )
                                                        )
                                                    ),
                                                    shape = CircleShape
                                                )
                                        )

                                        Row(
                                            modifier = Modifier.fillMaxSize(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            PhoneTab.entries.forEach { tab ->
                                                val selected = tab == activeTab
                                                val itemColor by animateColorAsState(
                                                    targetValue = if (selected) palette.accentPrimary else palette.primaryText.copy(alpha = 0.72f),
                                                    animationSpec = spring(stiffness = Spring.StiffnessMedium),
                                                    label = "tabTint"
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(52.dp)
                                                        .clip(CircleShape)
                                                        .clickable {
                                                            showMoreMenu = false
                                                            if (tab != PhoneTab.CONTACTS) {
                                                                showContactSearch = false
                                                                contactSearchQuery = ""
                                                            }
                                                            activeTab = tab
                                                        },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                        Icon(
                                                            imageVector = tab.icon,
                                                            contentDescription = tab.title,
                                                            tint = itemColor,
                                                            modifier = Modifier.size(19.dp)
                                                        )
                                                        Text(
                                                            text = tab.title,
                                                            color = itemColor,
                                                            fontSize = 10.sp,
                                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // Detached circular Glass button: 3-dot Menu on Recents, Search on Contacts, hidden on Keypad
                                AnimatedVisibility(
                                    visible = activeTab != PhoneTab.KEYPAD,
                                    enter = fadeIn(spring(stiffness = Spring.StiffnessMedium)) +
                                        scaleIn(spring(dampingRatio = 0.78f, stiffness = 440f), initialScale = 0.75f),
                                    exit = fadeOut(spring(stiffness = Spring.StiffnessMedium)) +
                                        scaleOut(spring(stiffness = Spring.StiffnessMedium), targetScale = 0.75f)
                                ) {
                                    Row {
                                        Spacer(modifier = Modifier.width(10.dp))
                                        LiquidGlassSurface(
                                            modifier = Modifier.size(58.dp),
                                            shape = CircleShape,
                                            tintColor = null,
                                            isFloatingPill = true,
                                            onClick = {
                                                if (activeTab == PhoneTab.RECENTS) {
                                                    showMoreMenu = !showMoreMenu
                                                } else if (activeTab == PhoneTab.CONTACTS) {
                                                    showMoreMenu = false
                                                    if (showContactSearch) {
                                                        contactSearchQuery = ""
                                                        showContactSearch = false
                                                    } else {
                                                        showContactSearch = true
                                                        contactSearchTrigger++
                                                    }
                                                }
                                            }
                                        ) {
                                            AnimatedContent(
                                                targetState = Pair(activeTab, showContactSearch),
                                                transitionSpec = {
                                                    fadeIn(spring(stiffness = Spring.StiffnessMedium)) togetherWith
                                                        fadeOut(spring(stiffness = Spring.StiffnessMedium))
                                                },
                                                modifier = Modifier.align(Alignment.Center),
                                                label = "floatingActionIcon"
                                            ) { (tab, searchOpen) ->
                                                when (tab) {
                                                    PhoneTab.CONTACTS -> Icon(
                                                        imageVector = if (searchOpen) Icons.Rounded.Close else Icons.Rounded.Search,
                                                        contentDescription = if (searchOpen) "Close Search" else "Search Contacts",
                                                        tint = if (searchOpen || contactSearchQuery.isNotEmpty()) palette.accentPrimary else palette.primaryText,
                                                        modifier = Modifier.size(22.dp)
                                                    )
                                                    else -> Icon(
                                                        imageVector = Icons.Rounded.MoreVert,
                                                        contentDescription = "Menu",
                                                        tint = if (showMoreMenu) palette.accentPrimary else palette.primaryText,
                                                        modifier = Modifier.size(22.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Settings Sheet Overlay
                            AnimatedVisibility(
                                visible = showSettingsSheet,
                                enter = fadeIn() + slideInVertically(initialOffsetY = { it / 3 }),
                                exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 3 })
                            ) {
                                LiquidSettingsSheet(
                                    isDefaultDialer = isDefaultDialer,
                                    isDark = palette.isDark,
                                    incomingStyle = incomingStyle,
                                    onSelectIncomingStyle = { style ->
                                        incomingStyle = style
                                        IncomingCallPrefs.setStyle(context, style)
                                    },
                                    onRequestDefaultDialer = {
                                        if (roleManager != null) {
                                            roleLauncher.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_DIALER))
                                        }
                                    },
                                    onRefreshWallpaper = {
                                        scope.launch(Dispatchers.IO) {
                                            val fresh = WallpaperBridge.loadDeviceWallpaper(activity, forceRefresh = true)
                                            withContext(Dispatchers.Main) { wallpaper = fresh }
                                        }
                                        Toast.makeText(context, "Wallpaper refreshed", Toast.LENGTH_SHORT).show()
                                    },
                                    onClose = { showSettingsSheet = false }
                                )
                            }

                            // Full Call History Glass Modal for expanded recent item
                            val activeHistory = historyModalItem
                            if (activeHistory != null) {
                                LiquidCallHistorySheet(
                                    item = activeHistory,
                                    onCall = { num ->
                                        historyModalItem = null
                                        placeTelecomCall(context, num)
                                    },
                                    onEditNumber = { num ->
                                        historyModalItem = null
                                        number = num
                                        activeTab = PhoneTab.KEYPAD
                                    },
                                    onClose = { historyModalItem = null }
                                )
                            }

                            // Clear Call Logs Glass Confirmation Dialog
                            if (showClearLogsConfirm) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black.copy(alpha = 0.45f))
                                        .clickable { showClearLogsConfirm = false },
                                    contentAlignment = Alignment.Center
                                ) {
                                    LiquidGlassSurface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 32.dp),
                                        shape = RoundedCornerShape(28.dp),
                                        tintColor = palette.surfaceTint
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(22.dp),
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Text(
                                                text = "Clear All Call Logs?",
                                                color = palette.primaryText,
                                                fontSize = 18.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = "This removes all recent outgoing, incoming, and missed calls from your phone.",
                                                color = palette.secondaryText,
                                                fontSize = 13.sp
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.End
                                            ) {
                                                TextButton(onClick = { showClearLogsConfirm = false }) {
                                                    Text("Cancel", color = palette.secondaryText)
                                                }
                                                TextButton(
                                                    onClick = {
                                                        showClearLogsConfirm = false
                                                        scope.launch(Dispatchers.IO) {
                                                            val cleared = clearAllCallLogs(context)
                                                            val refreshed = loadRealCallLogs(context)
                                                            withContext(Dispatchers.Main) {
                                                                recents = refreshed
                                                                Toast.makeText(
                                                                    context,
                                                                    if (cleared) "Call logs cleared" else "Permission needed to clear call logs",
                                                                    Toast.LENGTH_SHORT
                                                                ).show()
                                                            }
                                                        }
                                                    }
                                                ) {
                                                    Text("Clear All", color = palette.accentRed, fontWeight = FontWeight.SemiBold)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        }
                    } else {
                        IosContactPosterProfile(
                            contact = contact,
                            onCallNumber = { num ->
                                selectedContact = null
                                placeTelecomCall(context, num)
                            },
                            onMessage = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(contact.number)}"))
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }
                            },
                            onOpenSystemContact = {
                                openInSystemContacts(context, contact)
                            },
                            onCopyNumber = { num ->
                                val cm = context.getSystemService(ClipboardManager::class.java)
                                cm?.setPrimaryClip(ClipData.newPlainText("Phone", num))
                                Toast.makeText(context, "Copied $num", Toast.LENGTH_SHORT).show()
                            },
                            onShare = {
                                val nums = contact.numbers.joinToString("\n") { "${it.label}: ${it.number}" }
                                val share = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, "${contact.name}\n$nums")
                                }
                                context.startActivity(
                                    Intent.createChooser(share, "Share Contact")
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            },
                            onToggleFavorite = {
                                val nextFavorite = !contact.isFavorite
                                contacts = contacts.map {
                                    if (it.id == contact.id) it.copy(isFavorite = nextFavorite) else it
                                }
                                DialerDataCache.contacts = contacts
                                selectedContact = contact.copy(isFavorite = nextFavorite)
                                scope.launch(Dispatchers.IO) {
                                    val saved = setContactFavorite(context, contact.contactId, nextFavorite)
                                    if (!saved) {
                                        withContext(Dispatchers.Main) {
                                            Toast.makeText(
                                                context,
                                                "Permission needed to save favorite",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                }
                            }
                        )
                    }
                }
            }
        )
    }
}

@Composable
private fun RecentsWithFavoritesSection(
    favorites: List<ContactItem>,
    recents: List<RecentItem>,
    contactIndex: ContactLookupIndex,
    listState: LazyListState,
    onCall: (String) -> Unit,
    onEditNumber: (String) -> Unit,
    onShowHistory: (RecentItem) -> Unit,
    onSaveContact: (String) -> Unit,
    onOpenContact: (ContactItem) -> Unit,
    onDeleteRecent: (RecentItem) -> Unit
) {
    val palette = LocalIosGlassPalette.current
    val context = LocalContext.current
    var expandedRecentId by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 94.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Card 1: Favorites Glass Card
        item(key = "favorites_card") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(palette.surfaceTint)
                    .border(
                        BorderStroke(
                            0.75.dp,
                            Brush.verticalGradient(listOf(palette.hairlineTop, palette.hairlineBottom))
                        ),
                        RoundedCornerShape(24.dp)
                    )
                    .padding(vertical = 12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = palette.accentPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Favorites",
                            color = palette.primaryText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(favorites, key = { it.id }) { fav ->
                            Column(
                                modifier = Modifier
                                    .width(66.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onOpenContact(fav) }
                                    .padding(vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                ContactAvatar(contact = fav, sizeDp = 50)
                                Spacer(modifier = Modifier.height(5.dp))
                                Text(
                                    text = fav.name,
                                    color = palette.primaryText,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }

        // Highlighted Round Glass "Recents" Chip
        item(key = "recents_chip_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 1.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    palette.accentPrimary.copy(alpha = if (palette.isDark) 0.24f else 0.18f),
                                    palette.surfaceTint
                                )
                            )
                        )
                        .border(
                            BorderStroke(
                                0.9.dp,
                                Brush.verticalGradient(
                                    colors = listOf(
                                        palette.accentPrimary.copy(alpha = 0.60f),
                                        palette.accentPrimary.copy(alpha = 0.18f)
                                    )
                                )
                            ),
                            CircleShape
                        )
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        tint = palette.accentPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Recents",
                        color = palette.primaryText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        if (recents.isEmpty()) {
            item(key = "recents_empty") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(palette.surfaceTint)
                        .border(
                            BorderStroke(
                                0.75.dp,
                                Brush.verticalGradient(listOf(palette.hairlineTop, palette.hairlineBottom))
                            ),
                            RoundedCornerShape(22.dp)
                        )
                        .padding(horizontal = 18.dp, vertical = 20.dp)
                ) {
                    Text(
                        text = "No Recent Calls",
                        color = palette.secondaryText,
                        fontSize = 14.sp
                    )
                }
            }
        }

        // Separate individual glass card for each Recent call log entry
        items(recents, key = { it.id }, contentType = { "recent" }) { item ->
            val isMissed = item.callType == CallLog.Calls.MISSED_TYPE ||
                item.callType == CallLog.Calls.REJECTED_TYPE
            val icon = when (item.callType) {
                CallLog.Calls.OUTGOING_TYPE -> Icons.AutoMirrored.Rounded.CallMade
                CallLog.Calls.MISSED_TYPE, CallLog.Calls.REJECTED_TYPE -> Icons.AutoMirrored.Rounded.CallMissed
                else -> Icons.AutoMirrored.Rounded.CallReceived
            }
            val matchedContact = remember(item.id, contactIndex) {
                contactIndex.matchRecent(item.title, item.number)
            }
            val profileTarget = remember(item.id, matchedContact) {
                matchedContact ?: ContactItem(
                    id = "recent_${item.id}",
                    name = item.title,
                    numbers = listOf(PhoneNumberEntry(item.number, "mobile")),
                    initials = item.title.trim().split(" ").filter { it.isNotEmpty() }
                        .take(2).joinToString("") { it.first().uppercaseChar().toString() }
                        .ifEmpty { "#" }
                )
            }
            val isExpanded = expandedRecentId == item.id

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(palette.surfaceTint)
                    .border(
                        BorderStroke(
                            0.75.dp,
                            Brush.verticalGradient(listOf(palette.hairlineTop, palette.hairlineBottom))
                        ),
                        RoundedCornerShape(22.dp)
                    )
                    .clickable {
                        expandedRecentId = if (isExpanded) null else item.id
                    }
                    .animateContentSize(spring(dampingRatio = 0.85f, stiffness = 420f))
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Left: Open profile ONLY if entry matches a real saved contact; no action for non-contacts
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .then(
                                    if (matchedContact != null) {
                                        Modifier.clickable { onOpenContact(matchedContact) }
                                    } else {
                                        Modifier
                                    }
                                )
                        ) {
                            ContactAvatar(contact = profileTarget, sizeDp = 42, textSizeSp = 14)
                        }

                        // Middle details (tapping anywhere on the card expands/collapses)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(vertical = 2.dp)
                        ) {
                            Text(
                                text = if (item.count > 1) "${item.title} (${item.count})" else item.title,
                                color = if (isMissed) palette.accentRed else palette.primaryText,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (isMissed) palette.accentRed else palette.secondaryText,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "${item.typeLabel} • ${item.time}",
                                    color = palette.secondaryText,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Right: Direct Call button for every recent entry
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(palette.subtleFill)
                                .border(
                                    BorderStroke(
                                        0.6.dp,
                                        Brush.verticalGradient(listOf(palette.hairlineTop, palette.hairlineBottom))
                                    ),
                                    CircleShape
                                )
                                .clickable { onCall(item.number) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Call,
                                contentDescription = "Call ${item.title}",
                                tint = palette.accentGreen,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = isExpanded,
                        enter = expandVertically(spring(dampingRatio = 0.85f, stiffness = 420f)) + fadeIn(),
                        exit = shrinkVertically(spring(stiffness = 440f)) + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Phone number + tap-to-copy row
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(palette.subtleFill)
                                    .clickable {
                                        val cm = context.getSystemService(ClipboardManager::class.java)
                                        cm?.setPrimaryClip(ClipData.newPlainText("Number", item.number))
                                        Toast.makeText(context, "Copied ${item.number}", Toast.LENGTH_SHORT).show()
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.number,
                                        color = palette.accentPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (item.count > 1) "${item.count} calls • Tap to copy" else "Tap to copy number",
                                        color = palette.secondaryText,
                                        fontSize = 11.sp
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Copy",
                                    tint = palette.accentPrimary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }

                            // Action buttons row: History, Edit before dial, Save (non-contacts), Delete
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RecentActionChip(
                                    modifier = Modifier.weight(1f),
                                    icon = Icons.Rounded.History,
                                    label = "History",
                                    tint = palette.accentPrimary,
                                    onClick = { onShowHistory(item) }
                                )

                                RecentActionChip(
                                    modifier = Modifier.weight(1f),
                                    icon = Icons.Rounded.Edit,
                                    label = "Edit",
                                    tint = palette.accentPrimary,
                                    onClick = {
                                        expandedRecentId = null
                                        onEditNumber(item.number)
                                    }
                                )

                                if (matchedContact == null && item.number.isNotBlank() && item.number != "Unknown") {
                                    RecentActionChip(
                                        modifier = Modifier.weight(1f),
                                        icon = Icons.Rounded.PersonAdd,
                                        label = "Save",
                                        tint = palette.accentGreen,
                                        onClick = { onSaveContact(item.number) }
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(palette.accentRed.copy(alpha = 0.16f))
                                        .clickable {
                                            expandedRecentId = null
                                            onDeleteRecent(item)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete Call Log",
                                        tint = palette.accentRed,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentActionChip(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    val palette = LocalIosGlassPalette.current
    Row(
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(palette.subtleFill)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(14.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            color = palette.primaryText,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun LiquidCallHistorySheet(
    item: RecentItem,
    onCall: (String) -> Unit,
    onEditNumber: (String) -> Unit,
    onClose: () -> Unit
) {
    val palette = LocalIosGlassPalette.current
    val entries = remember(item) {
        if (item.history.isNotEmpty()) {
            item.history
        } else {
            listOf(
                CallHistoryEntry(
                    id = item.id,
                    number = item.number,
                    callType = item.callType,
                    typeLabel = item.typeLabel,
                    dateText = item.time,
                    durationText = if (item.callType == CallLog.Calls.MISSED_TYPE || item.callType == CallLog.Calls.REJECTED_TYPE) item.typeLabel else "—"
                )
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable { onClose() },
        contentAlignment = Alignment.Center
    ) {
        LiquidGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .clickable(enabled = false) {},
            shape = RoundedCornerShape(28.dp),
            tintColor = if (palette.isDark) Color(0xDC12141C) else Color(0xECFFFFFF)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.title,
                            color = palette.primaryText,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${entries.size} ${if (entries.size == 1) "call" else "calls"} • ${item.number}",
                            color = palette.secondaryText,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    TextButton(onClick = onClose) {
                        Text("Done", color = palette.accentPrimary, fontWeight = FontWeight.SemiBold)
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(entries, key = { it.id }) { entry ->
                        val isMissed = entry.callType == CallLog.Calls.MISSED_TYPE ||
                            entry.callType == CallLog.Calls.REJECTED_TYPE
                        val icon = when (entry.callType) {
                            CallLog.Calls.OUTGOING_TYPE -> Icons.AutoMirrored.Rounded.CallMade
                            CallLog.Calls.MISSED_TYPE, CallLog.Calls.REJECTED_TYPE -> Icons.AutoMirrored.Rounded.CallMissed
                            else -> Icons.AutoMirrored.Rounded.CallReceived
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(palette.subtleFill)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (isMissed) palette.accentRed else palette.accentPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Column {
                                    Text(
                                        text = entry.dateText,
                                        color = if (isMissed) palette.accentRed else palette.primaryText,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "${entry.typeLabel} • ${entry.number}",
                                        color = palette.secondaryText,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            Text(
                                text = entry.durationText,
                                color = palette.secondaryText,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clip(CircleShape)
                            .background(palette.subtleFill)
                            .clickable { onEditNumber(item.number) },
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, tint = palette.accentPrimary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Edit", color = palette.primaryText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clip(CircleShape)
                            .background(palette.accentGreen.copy(alpha = 0.22f))
                            .clickable { onCall(item.number) },
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Call, contentDescription = null, tint = palette.accentGreen, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Call", color = palette.accentGreen, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ContactsSection(
    contacts: List<ContactItem>,
    listState: LazyListState,
    showSearchBar: Boolean,
    query: String,
    onQueryChange: (String) -> Unit,
    searchTrigger: Int,
    onSelectContact: (ContactItem) -> Unit,
    onAddContact: () -> Unit
) {
    val palette = LocalIosGlassPalette.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(searchTrigger, showSearchBar) {
        if (showSearchBar && searchTrigger > 0) {
            focusRequester.requestFocus()
            keyboardController?.show()
        }
    }

    val filtered = remember(contacts, query) {
        if (query.isBlank()) contacts
        else contacts.filter {
            it.name.contains(query, ignoreCase = true) ||
                it.numbers.any { n -> n.number.contains(query, ignoreCase = true) }
        }
    }

    val groupedSections = remember(filtered) {
        val buckets = LinkedHashMap<Char, MutableList<ContactItem>>()
        filtered.forEach { contact ->
            val first = contact.name.trim().firstOrNull()?.uppercaseChar() ?: '#'
            val key = if (first in 'A'..'Z') first else '#'
            buckets.getOrPut(key) { mutableListOf() } += contact
        }
        buckets.entries
            .sortedBy { if (it.key == '#') '{' else it.key }
            .map { it.key to it.value.toList() }
    }

    val sectionIndexMap = remember(groupedSections) {
        LinkedHashMap<Char, Int>().apply {
            var idx = 0
            groupedSections.forEach { (letter, _) ->
                this[letter] = idx
                idx += 2 // stickyHeader + group card item
            }
        }
    }

    val alphabet = remember { ('A'..'Z').toList() + '#' }
    var activeScrubLetter by remember { mutableStateOf<Char?>(null) }
    var railHeightPx by remember { mutableStateOf(1f) }

    fun jumpToLetter(letter: Char) {
        val target = if (sectionIndexMap.containsKey(letter)) {
            letter
        } else {
            val available = sectionIndexMap.keys.toList()
            available.firstOrNull { (if (it == '#') '{' else it) >= (if (letter == '#') '{' else letter) }
                ?: available.lastOrNull()
        } ?: return
        val itemIdx = sectionIndexMap[target] ?: return
        if (activeScrubLetter != letter) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        activeScrubLetter = letter
        scope.launch { listState.scrollToItem(itemIdx) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 18.dp, end = 6.dp, top = 8.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Contacts header row with Add Contact pill opening system/Google Contacts
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 2.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${filtered.size} Contacts",
                    color = palette.secondaryText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.surfaceTint)
                        .border(
                            BorderStroke(
                                0.75.dp,
                                Brush.verticalGradient(listOf(palette.hairlineTop, palette.hairlineBottom))
                            ),
                            CircleShape
                        )
                        .clickable { onAddContact() }
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PersonAdd,
                        contentDescription = "Add Contact",
                        tint = palette.accentPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Add Contact",
                        color = palette.primaryText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Search bar appears ONLY when user clicks the bottom-right Search button
            AnimatedVisibility(
                visible = showSearchBar,
                enter = expandVertically(spring(dampingRatio = 0.85f, stiffness = 420f)) + fadeIn(),
                exit = shrinkVertically(spring(stiffness = 440f)) + fadeOut()
            ) {
                Column(modifier = Modifier.padding(end = 12.dp)) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(palette.surfaceTint)
                            .border(
                                BorderStroke(
                                    0.75.dp,
                                    Brush.verticalGradient(listOf(palette.hairlineTop, palette.hairlineBottom))
                                ),
                                RoundedCornerShape(20.dp)
                            )
                    ) {
                        TextField(
                            value = query,
                            onValueChange = onQueryChange,
                            placeholder = { Text("Search Contacts", color = palette.tertiaryText) },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = palette.secondaryText) },
                            trailingIcon = if (query.isNotEmpty()) {
                                {
                                    IconButton(onClick = { onQueryChange("") }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = palette.secondaryText)
                                    }
                                }
                            } else null,
                            singleLine = true,
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedTextColor = palette.primaryText,
                                unfocusedTextColor = palette.primaryText,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Alphabet-grouped Contacts: sticky header (A, B, ...) + single rounded glass card per letter group
            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(end = 26.dp, bottom = 94.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                groupedSections.forEach { (letter, sectionContacts) ->
                    stickyHeader(key = "header_$letter") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (palette.isDark) Color(0xCC161A22) else Color(0xE0F2F4F8))
                                    .border(
                                        BorderStroke(
                                            0.75.dp,
                                            Brush.verticalGradient(listOf(palette.hairlineTop, palette.hairlineBottom))
                                        ),
                                        CircleShape
                                    )
                                    .padding(horizontal = 13.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = letter.toString(),
                                    color = palette.accentPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    item(key = "group_$letter", contentType = "contactGroup") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(palette.surfaceTint)
                                .border(
                                    BorderStroke(
                                        0.75.dp,
                                        Brush.verticalGradient(listOf(palette.hairlineTop, palette.hairlineBottom))
                                    ),
                                    RoundedCornerShape(22.dp)
                                )
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                sectionContacts.forEachIndexed { idx, contact ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onSelectContact(contact) }
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        ContactAvatar(contact = contact, sizeDp = 42)
                                        Text(
                                            text = contact.name,
                                            color = palette.primaryText,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (idx < sectionContacts.lastIndex) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(start = 72.dp, end = 14.dp),
                                            thickness = 0.5.dp,
                                            color = palette.primaryText.copy(alpha = 0.10f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Right-side A–Z Quick Alphabet Scrubber Pill
        if (groupedSections.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(top = 42.dp, bottom = 92.dp)
                    .width(22.dp)
                    .clip(CircleShape)
                    .background(palette.surfaceTint.copy(alpha = 0.55f))
                    .onSizeChanged { railHeightPx = it.height.toFloat().coerceAtLeast(1f) }
                    .pointerInput(sectionIndexMap) {
                        detectTapGestures { offset ->
                            val idx = ((offset.y / railHeightPx) * alphabet.size)
                                .toInt()
                                .coerceIn(0, alphabet.lastIndex)
                            jumpToLetter(alphabet[idx])
                            scope.launch {
                                delay(450)
                                activeScrubLetter = null
                            }
                        }
                    }
                    .pointerInput(sectionIndexMap) {
                        detectVerticalDragGestures(
                            onDragEnd = { activeScrubLetter = null },
                            onDragCancel = { activeScrubLetter = null },
                            onVerticalDrag = { change, _ ->
                                change.consume()
                                val idx = ((change.position.y / railHeightPx) * alphabet.size)
                                    .toInt()
                                    .coerceIn(0, alphabet.lastIndex)
                                jumpToLetter(alphabet[idx])
                            }
                        )
                    }
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                alphabet.forEach { letter ->
                    val available = sectionIndexMap.containsKey(letter)
                    val isCurrent = activeScrubLetter == letter
                    Text(
                        text = letter.toString(),
                        color = when {
                            isCurrent -> palette.accentPrimary
                            available -> palette.primaryText.copy(alpha = 0.85f)
                            else -> palette.tertiaryText.copy(alpha = 0.40f)
                        },
                        fontSize = 10.sp,
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                        lineHeight = 11.sp
                    )
                }
            }
        }

        // Floating glass indicator bubble while scrubbing A–Z
        val scrubChar = activeScrubLetter
        if (scrubChar != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 36.dp)
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(if (palette.isDark) Color(0xDC161A22) else Color(0xEEFFFFFF))
                    .border(1.dp, palette.accentPrimary.copy(alpha = 0.65f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = scrubChar.toString(),
                    color = palette.accentPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun IosContactPosterProfile(
    contact: ContactItem,
    onCallNumber: (String) -> Unit,
    onMessage: () -> Unit,
    onOpenSystemContact: () -> Unit,
    onCopyNumber: (String) -> Unit,
    onShare: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val palette = LocalIosGlassPalette.current
    val haptic = LocalHapticFeedback.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        // Centered iOS Contact Poster Avatar
        LiquidGlassSurface(
            modifier = Modifier.size(134.dp),
            shape = CircleShape,
            tintColor = palette.surfaceTint
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                ContactAvatar(contact = contact, sizeDp = 124, textSizeSp = 40)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = contact.name,
            color = palette.primaryText,
            fontSize = 34.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.6).sp,
            textAlign = TextAlign.Center
        )

        Text(
            text = if (contact.isFavorite) {
                "Favorite • ${contact.numbers.size} ${if (contact.numbers.size == 1) "Number" else "Numbers"}"
            } else {
                contact.numbers.firstOrNull()?.label ?: "Mobile"
            },
            color = palette.secondaryText,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )

        Spacer(modifier = Modifier.height(22.dp))

        // 3 iOS Quick Action Glass Pills (message, call, video) — removed mail
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PosterActionPill(
                modifier = Modifier.weight(1f),
                icon = Icons.AutoMirrored.Rounded.Message,
                label = "message",
                onClick = onMessage
            )
            PosterActionPill(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.Call,
                label = "call",
                onClick = { onCallNumber(contact.number) }
            )
            PosterActionPill(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.Videocam,
                label = "video",
                onClick = { onCallNumber(contact.number) }
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        // All Phone Numbers Glass Card (supports multiple numbers per contact)
        LiquidGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            tintColor = palette.surfaceTint
        ) {
            Column {
                contact.numbers.forEachIndexed { index, entry ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                onClick = { onCallNumber(entry.number) },
                                onLongClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onCopyNumber(entry.number)
                                }
                            )
                            .padding(horizontal = 18.dp, vertical = 13.dp)
                    ) {
                        Text(
                            text = entry.label.lowercase(),
                            color = palette.secondaryText,
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = entry.number,
                            color = palette.accentPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    if (index < contact.numbers.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            thickness = 0.5.dp,
                            color = palette.primaryText.copy(alpha = 0.10f)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // iOS Profile Action List Card (with Open in System Contacts)
        LiquidGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            tintColor = palette.surfaceTint
        ) {
            Column {
                ProfileActionRow(
                    icon = Icons.Rounded.Person,
                    label = "Open in Contacts",
                    tint = palette.accentPrimary,
                    onClick = onOpenSystemContact
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    thickness = 0.5.dp,
                    color = palette.primaryText.copy(alpha = 0.10f)
                )
                ProfileActionRow(
                    icon = Icons.Rounded.Star,
                    label = if (contact.isFavorite) "Remove from Favorites" else "Add to Favorites",
                    tint = palette.accentPrimary,
                    onClick = onToggleFavorite
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    thickness = 0.5.dp,
                    color = palette.primaryText.copy(alpha = 0.10f)
                )
                ProfileActionRow(
                    icon = Icons.Rounded.ContentCopy,
                    label = "Copy Primary Number",
                    tint = palette.accentPrimary,
                    onClick = { onCopyNumber(contact.number) }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    thickness = 0.5.dp,
                    color = palette.primaryText.copy(alpha = 0.10f)
                )
                ProfileActionRow(
                    icon = Icons.Rounded.Share,
                    label = "Share Contact",
                    tint = palette.accentPrimary,
                    onClick = onShare
                )
            }
        }
    }
}

@Composable
private fun PosterActionPill(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val palette = LocalIosGlassPalette.current
    LiquidGlassSurface(
        modifier = modifier.height(68.dp),
        shape = RoundedCornerShape(20.dp),
        tintColor = palette.surfaceTint,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = palette.accentPrimary,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = label,
                color = palette.accentPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun ProfileActionRow(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Text(text = label, color = tint, fontSize = 16.sp, fontWeight = FontWeight.Normal)
    }
}

@Composable
private fun ContactAvatar(
    contact: ContactItem,
    sizeDp: Int,
    textSizeSp: Int = 14
) {
    val palette = LocalIosGlassPalette.current
    val context = LocalContext.current
    val loadedPhoto by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = contact.id,
        key2 = contact.photoUri
    ) {
        val immediate = contact.photo ?: ContactPhotoCache.get(contact.photoUri)
        value = immediate
        if (immediate == null && contact.photoUri != null) {
            value = withContext(Dispatchers.IO) {
                ContactPhotoCache.load(context, contact.photoUri)
            }
        }
    }

    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(palette.accentContainer),
        contentAlignment = Alignment.Center
    ) {
        if (loadedPhoto != null) {
            Image(
                bitmap = loadedPhoto!!,
                contentDescription = contact.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
        } else {
            Text(
                text = contact.initials,
                color = palette.onAccentContainer,
                fontSize = textSizeSp.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DialKeypadSection(
    number: String,
    contactIndex: ContactLookupIndex,
    onAppend: (Char) -> Unit,
    onPasteNumber: (String) -> Unit,
    onBackspace: () -> Unit,
    onClearAll: () -> Unit,
    onCall: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalIosGlassPalette.current
    val haptic = LocalHapticFeedback.current
    var showClipboardMenu by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 86.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(78.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .combinedClickable(
                        onClick = { showClipboardMenu = false },
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            showClipboardMenu = !showClipboardMenu
                        }
                    )
                    .padding(vertical = 8.dp, horizontal = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = number.ifEmpty { "Enter Number" },
                    color = if (number.isEmpty()) palette.tertiaryText else palette.primaryText,
                    fontSize = if (number.length > 12) 26.sp else 35.sp,
                    fontWeight = FontWeight.Light,
                    letterSpacing = (-0.6).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                val matched = remember(number, contactIndex) {
                    contactIndex.matchExactDigits(number.filter(Char::isDigit))
                }
                if (matched != null) {
                    Text(
                        text = matched.name,
                        color = palette.accentPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            if (showClipboardMenu) {
                LiquidGlassSurface(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = (-36).dp),
                    shape = CircleShape,
                    tintColor = palette.surfaceTint
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (number.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable {
                                        val cm = context.getSystemService(ClipboardManager::class.java)
                                        cm?.setPrimaryClip(ClipData.newPlainText("Number", number))
                                        Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
                                        showClipboardMenu = false
                                    }
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = palette.accentPrimary, modifier = Modifier.size(15.dp))
                                Text("Copy", color = palette.primaryText, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable {
                                    val cm = context.getSystemService(ClipboardManager::class.java)
                                    val clipText = cm?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                                    if (clipText.isNotBlank()) {
                                        onPasteNumber(clipText)
                                    }
                                    showClipboardMenu = false
                                }
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.ContentPaste, contentDescription = null, tint = palette.accentPrimary, modifier = Modifier.size(15.dp))
                            Text("Paste", color = palette.primaryText, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            dialRows.forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    row.forEach { key ->
                        LiquidGlassSurface(
                            modifier = Modifier.size(88.dp),
                            shape = CircleShape,
                            tintColor = palette.surfaceTint,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onAppend(key.digit)
                            },
                            onLongClick = if (key.digit == '0') {
                                {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onAppend('+')
                                }
                            } else null
                        ) {
                            Column(
                                modifier = Modifier.align(Alignment.Center),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = key.digit.toString(),
                                    color = palette.primaryText,
                                    fontSize = 35.sp,
                                    fontWeight = FontWeight.Normal,
                                    lineHeight = 37.sp
                                )
                                if (key.sub.isNotEmpty()) {
                                    Text(
                                        text = key.sub,
                                        color = palette.secondaryText,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 1.2.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.width(300.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.size(64.dp))

            LiquidGlassSurface(
                modifier = Modifier.size(88.dp),
                shape = CircleShape,
                tintColor = palette.accentGreen,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onCall()
                }
            ) {
                Icon(
                    imageVector = Icons.Rounded.Call,
                    contentDescription = "Call",
                    tint = Color.White,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(36.dp)
                )
            }

            if (number.isNotEmpty()) {
                LiquidGlassSurface(
                    modifier = Modifier.size(64.dp),
                    shape = CircleShape,
                    tintColor = palette.surfaceTint,
                    onClick = onBackspace,
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onClearAll()
                    }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Backspace,
                        contentDescription = "Delete",
                        tint = palette.primaryText,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(25.dp)
                    )
                }
            } else {
                Spacer(modifier = Modifier.size(64.dp))
            }
        }
    }
}

@Composable
private fun LiquidSettingsSheet(
    isDefaultDialer: Boolean,
    isDark: Boolean,
    incomingStyle: IncomingCallStyle,
    onSelectIncomingStyle: (IncomingCallStyle) -> Unit,
    onRequestDefaultDialer: () -> Unit,
    onRefreshWallpaper: () -> Unit,
    onClose: () -> Unit
) {
    val palette = LocalIosGlassPalette.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.40f))
            .clickable { onClose() },
        contentAlignment = Alignment.Center
    ) {
        LiquidGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .clickable(enabled = false) {},
            shape = RoundedCornerShape(30.dp),
            tintColor = if (palette.isDark) Color(0xDC12141C) else Color(0xECFFFFFF)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Phone Settings",
                        color = palette.primaryText,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = onClose) {
                        Text("Done", color = palette.accentPrimary, fontWeight = FontWeight.SemiBold)
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(palette.subtleFill)
                        .clickable { if (!isDefaultDialer) onRequestDefaultDialer() }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Default Phone App", color = palette.primaryText, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        Text(
                            text = if (isDefaultDialer) "Active for Dialing & Incoming" else "Tap to enable iOS Dialer",
                            color = palette.secondaryText,
                            fontSize = 12.sp
                        )
                    }
                    Text(
                        text = if (isDefaultDialer) "Active" else "Set",
                        color = if (isDefaultDialer) palette.accentGreen else palette.accentPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(palette.subtleFill)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Incoming Call Style",
                        color = palette.primaryText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IncomingCallStyle.entries.forEach { style ->
                            val selected = style == incomingStyle
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(CircleShape)
                                    .background(
                                        if (selected) palette.accentPrimary.copy(alpha = 0.24f) else palette.backdropVeil.copy(alpha = 0.35f)
                                    )
                                    .border(
                                        width = if (selected) 1.dp else 0.5.dp,
                                        color = if (selected) palette.accentPrimary else palette.hairlineTop,
                                        shape = CircleShape
                                    )
                                    .clickable { onSelectIncomingStyle(style) }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = style.label,
                                    color = if (selected) palette.accentPrimary else palette.primaryText,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(palette.subtleFill)
                        .clickable { onRefreshWallpaper() }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Wallpaper & Dynamic Blur", color = palette.primaryText, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        Text("Mode: ${if (isDark) "Dark" else "Light"} • Material You Synced", color = palette.secondaryText, fontSize = 12.sp)
                    }
                    Text("Refresh", color = palette.accentPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

private fun clearAllCallLogs(context: Context): Boolean {
    if (ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CALL_LOG) !=
        PackageManager.PERMISSION_GRANTED
    ) {
        return false
    }
    return runCatching {
        context.contentResolver.delete(CallLog.Calls.CONTENT_URI, null, null) >= 0
    }.getOrDefault(false)
}

private fun setContactFavorite(context: Context, contactId: Long, starred: Boolean): Boolean {
    if (contactId <= 0L) return false
    if (ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CONTACTS) !=
        PackageManager.PERMISSION_GRANTED
    ) {
        return false
    }
    return runCatching {
        val values = ContentValues().apply {
            put(ContactsContract.Contacts.STARRED, if (starred) 1 else 0)
        }
        val uri = Uri.withAppendedPath(ContactsContract.Contacts.CONTENT_URI, contactId.toString())
        context.contentResolver.update(uri, values, null, null) > 0
    }.getOrDefault(false)
}

private fun deleteRecentCallLogGroup(context: Context, item: RecentItem): Boolean {
    if (ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CALL_LOG) !=
        PackageManager.PERMISSION_GRANTED
    ) {
        return false
    }
    // Fast path: delete directly by captured _IDs without re-scanning the entire CallLog table
    val directIds = item.history.mapNotNull { entry ->
        entry.callLogId.takeIf { it > 0L }?.toString()
    }.distinct()
    val idsToDelete = if (directIds.isNotEmpty()) {
        directIds
    } else {
        val targetIsMissed = item.callType == CallLog.Calls.MISSED_TYPE ||
            item.callType == CallLog.Calls.REJECTED_TYPE
        val targetKey = if (item.title != item.number) {
            item.title.lowercase(Locale.getDefault())
        } else {
            item.number.filter { it.isDigit() }.takeLast(10).ifEmpty { item.title.lowercase(Locale.getDefault()) }
        }
        val collected = mutableListOf<String>()
        runCatching {
            context.contentResolver.query(
                CallLog.Calls.CONTENT_URI,
                arrayOf(
                    CallLog.Calls._ID,
                    CallLog.Calls.CACHED_NAME,
                    CallLog.Calls.NUMBER,
                    CallLog.Calls.TYPE
                ),
                null,
                null,
                null
            )?.use { cursor ->
                while (cursor.moveToNext()) {
                    val id = cursor.getString(0).orEmpty()
                    val name = cursor.getString(1).orEmpty().trim()
                    val num = cursor.getString(2).orEmpty().trim().ifEmpty { "Unknown" }
                    val type = cursor.getInt(3)
                    val rowMissed = type == CallLog.Calls.MISSED_TYPE ||
                        type == CallLog.Calls.REJECTED_TYPE
                    val rowTitle = name.ifEmpty { num }
                    val rowKey = if (rowTitle != num) {
                        rowTitle.lowercase(Locale.getDefault())
                    } else {
                        num.filter { it.isDigit() }.takeLast(10).ifEmpty { rowTitle.lowercase(Locale.getDefault()) }
                    }
                    if (rowKey == targetKey && rowMissed == targetIsMissed && id.isNotEmpty()) {
                        collected += id
                    }
                }
            }
        }
        collected
    }
    if (idsToDelete.isEmpty()) return false
    return runCatching {
        var removed = 0
        idsToDelete.chunked(50).forEach { batch ->
            val placeholders = batch.joinToString(",") { "?" }
            removed += context.contentResolver.delete(
                CallLog.Calls.CONTENT_URI,
                "${CallLog.Calls._ID} IN ($placeholders)",
                batch.toTypedArray()
            )
        }
        removed > 0
    }.getOrDefault(false)
}

private var toneGen: ToneGenerator? = null

private fun playLocalDtmf(digit: Char) {
    val tone = when (digit) {
        '0' -> ToneGenerator.TONE_DTMF_0
        '1' -> ToneGenerator.TONE_DTMF_1
        '2' -> ToneGenerator.TONE_DTMF_2
        '3' -> ToneGenerator.TONE_DTMF_3
        '4' -> ToneGenerator.TONE_DTMF_4
        '5' -> ToneGenerator.TONE_DTMF_5
        '6' -> ToneGenerator.TONE_DTMF_6
        '7' -> ToneGenerator.TONE_DTMF_7
        '8' -> ToneGenerator.TONE_DTMF_8
        '9' -> ToneGenerator.TONE_DTMF_9
        '*' -> ToneGenerator.TONE_DTMF_S
        '#' -> ToneGenerator.TONE_DTMF_P
        else -> return
    }
    runCatching {
        if (toneGen == null) toneGen = ToneGenerator(AudioManager.STREAM_DTMF, 65)
        toneGen?.startTone(tone, 110)
    }
}

private fun placeTelecomCall(context: Context, rawNumber: String) {
    val cleaned = rawNumber.trim()
    if (cleaned.isEmpty()) return
    val uri = Uri.fromParts("tel", cleaned, null)
    val hasCallPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) ==
        PackageManager.PERMISSION_GRANTED
    if (hasCallPerm) {
        val tm = context.getSystemService(TelecomManager::class.java)
        if (tm != null) {
            runCatching {
                tm.placeCall(uri, Bundle())
                return
            }
        }
    }
    val action = if (hasCallPerm) Intent.ACTION_CALL else Intent.ACTION_DIAL
    runCatching {
        context.startActivity(
            Intent(action, Uri.parse("tel:${Uri.encode(cleaned)}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}

private fun openInsertSystemContact(context: Context, phoneNumber: String? = null) {
    val insertIntent = Intent(Intent.ACTION_INSERT, ContactsContract.Contacts.CONTENT_URI).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (!phoneNumber.isNullOrBlank()) {
            putExtra(ContactsContract.Intents.Insert.PHONE, phoneNumber)
        }
    }
    runCatching {
        context.startActivity(insertIntent)
    }.onFailure {
        runCatching {
            context.startActivity(
                Intent(ContactsContract.Intents.Insert.ACTION).apply {
                    type = ContactsContract.RawContacts.CONTENT_TYPE
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    if (!phoneNumber.isNullOrBlank()) {
                        putExtra(ContactsContract.Intents.Insert.PHONE, phoneNumber)
                    }
                }
            )
        }
    }
}

private fun openInSystemContacts(context: Context, contact: ContactItem) {
    val uri = if (contact.contactId > 0L && contact.lookupKey.isNotBlank()) {
        ContactsContract.Contacts.getLookupUri(contact.contactId, contact.lookupKey)
    } else if (contact.contactId > 0L) {
        Uri.withAppendedPath(ContactsContract.Contacts.CONTENT_URI, contact.contactId.toString())
    } else {
        ContactsContract.Contacts.CONTENT_URI
    }
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }.onFailure {
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, ContactsContract.Contacts.CONTENT_URI)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }
}

private fun loadRealContacts(context: Context): List<ContactItem> {
    if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) !=
        PackageManager.PERMISSION_GRANTED
    ) {
        return emptyList()
    }
    val grouped = LinkedHashMap<Long, ContactItem>()
    val seenNumbersPerContact = HashMap<Long, HashSet<String>>()

    runCatching {
        context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(
                ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER,
                ContactsContract.CommonDataKinds.Phone.TYPE,
                ContactsContract.CommonDataKinds.Phone.LABEL,
                ContactsContract.CommonDataKinds.Phone.PHOTO_THUMBNAIL_URI,
                ContactsContract.CommonDataKinds.Phone.STARRED
            ),
            null,
            null,
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
        )?.use { cursor ->
            while (cursor.moveToNext() && grouped.size < 2000) {
                val contactId = cursor.getLong(0)
                val lookupKey = cursor.getString(1).orEmpty()
                val name = cursor.getString(2).orEmpty().trim()
                val num = cursor.getString(3).orEmpty().trim()
                val type = cursor.getInt(4)
                val customLabel = cursor.getString(5)
                val photoUri = cursor.getString(6)
                val starred = cursor.getInt(7) == 1

                if (name.isEmpty() || num.isEmpty()) continue
                val normNum = num.filter { it.isDigit() }.takeLast(10).ifEmpty { num }
                val seenNums = seenNumbersPerContact.getOrPut(contactId) { HashSet() }
                if (!seenNums.add(normNum)) continue

                val label = ContactsContract.CommonDataKinds.Phone
                    .getTypeLabel(context.resources, type, customLabel)
                    .toString()
                    .ifBlank { "Mobile" }
                val entry = PhoneNumberEntry(number = num, label = label)

                val existing = grouped[contactId]
                if (existing != null) {
                    grouped[contactId] = existing.copy(
                        numbers = existing.numbers + entry,
                        isFavorite = existing.isFavorite || starred
                    )
                } else {
                    val initials = name.split(" ").filter { it.isNotBlank() }
                        .take(2).joinToString("") { it.first().uppercaseChar().toString() }
                        .ifEmpty { "?" }
                    grouped[contactId] = ContactItem(
                        id = contactId.toString(),
                        contactId = contactId,
                        lookupKey = lookupKey,
                        name = name,
                        numbers = listOf(entry),
                        initials = initials,
                        photoUri = photoUri,
                        isFavorite = starred
                    )
                }
            }
        }
    }
    return grouped.values.toList()
}

private fun formatCallDuration(durationSec: Long, isMissed: Boolean): String {
    if (isMissed) return "Missed"
    if (durationSec <= 0L) return "Canceled"
    val mins = durationSec / 60L
    val secs = durationSec % 60L
    return when {
        mins >= 60L -> "${mins / 60L}h ${mins % 60L}m"
        mins > 0L -> "${mins}m ${secs}s"
        else -> "${secs}s"
    }
}

private fun loadRealCallLogs(context: Context): List<RecentItem> {
    if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALL_LOG) !=
        PackageManager.PERMISSION_GRANTED
    ) {
        return emptyList()
    }
    val raw = mutableListOf<RecentItem>()
    val fmt = SimpleDateFormat("h:mm a", Locale.getDefault())
    val fullFmt = SimpleDateFormat("MMM d • h:mm a", Locale.getDefault())
    val reusableDate = Date()
    runCatching {
        context.contentResolver.query(
            CallLog.Calls.CONTENT_URI,
            arrayOf(
                CallLog.Calls._ID,
                CallLog.Calls.CACHED_NAME,
                CallLog.Calls.NUMBER,
                CallLog.Calls.TYPE,
                CallLog.Calls.DATE,
                CallLog.Calls.DURATION
            ),
            null,
            null,
            "${CallLog.Calls.DATE} DESC"
        )?.use { cursor ->
            while (cursor.moveToNext() && raw.size < 400) {
                val rawId = cursor.getLong(0)
                val name = cursor.getString(1).orEmpty().trim()
                val num = cursor.getString(2).orEmpty().trim().ifEmpty { "Unknown" }
                val type = cursor.getInt(3)
                val date = cursor.getLong(4)
                val duration = cursor.getLong(5)
                reusableDate.time = date
                val typeLabel = when (type) {
                    CallLog.Calls.OUTGOING_TYPE -> "Outgoing"
                    CallLog.Calls.MISSED_TYPE -> "Missed"
                    CallLog.Calls.REJECTED_TYPE -> "Declined"
                    else -> "Incoming"
                }
                val isMissed = type == CallLog.Calls.MISSED_TYPE ||
                    type == CallLog.Calls.REJECTED_TYPE
                val hist = CallHistoryEntry(
                    id = "${rawId}_$date",
                    callLogId = rawId,
                    number = num,
                    callType = type,
                    typeLabel = typeLabel,
                    dateText = fullFmt.format(reusableDate),
                    durationText = formatCallDuration(duration, isMissed)
                )
                raw += RecentItem(
                    id = "${rawId}_$date",
                    title = name.ifEmpty { num },
                    number = num,
                    callType = type,
                    typeLabel = typeLabel,
                    time = fmt.format(reusableDate),
                    count = 1,
                    history = listOf(hist)
                )
            }
        }
    }
    if (raw.isEmpty()) return emptyList()

    // Group repeated calls by contact name (if saved) or normalized last 10 digits + missed state
    val grouped = LinkedHashMap<String, RecentItem>()
    for (entry in raw) {
        val isMissed = entry.callType == CallLog.Calls.MISSED_TYPE ||
            entry.callType == CallLog.Calls.REJECTED_TYPE
        val callerKey = if (entry.title != entry.number) {
            entry.title.lowercase(Locale.getDefault())
        } else {
            entry.number.filter { it.isDigit() }.takeLast(10).ifEmpty { entry.title.lowercase(Locale.getDefault()) }
        }
        val key = "$callerKey|$isMissed"
        val existing = grouped[key]
        if (existing == null) {
            grouped[key] = entry
        } else {
            grouped[key] = existing.copy(
                count = existing.count + 1,
                history = existing.history + entry.history
            )
        }
    }
    return grouped.values.toList()
}
