package com.invincible.liquidphone

import android.Manifest
import android.app.role.RoleManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.invincible.liquidphone.ui.AppPrefs
import com.invincible.liquidphone.ui.LiquidBackdropHost
import com.invincible.liquidphone.ui.LiquidGlassSurface
import com.invincible.liquidphone.ui.LiquidPhoneTheme
import com.invincible.liquidphone.ui.LocalIosGlassPalette
import com.invincible.liquidphone.ui.WallpaperBackdrop
import com.invincible.liquidphone.ui.WallpaperBridge
import com.invincible.liquidphone.util.RootHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class OnboardingActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WallpaperBridge.enableNativeWindowBlur(this, 120)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            show(WindowInsetsCompat.Type.statusBars())
        }

        setContent {
            LiquidPhoneTheme {
                OnboardingRoot(
                    activity = this,
                    onComplete = {
                        AppPrefs.setOtaDone(this, true)
                        startActivity(
                            Intent(this, DialerActivity::class.java).apply {
                                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                        )
                        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
                        finish()
                    }
                )
            }
        }
    }
}

private data class PermRowInfo(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val granted: Boolean
)

@Composable
private fun OnboardingRoot(
    activity: ComponentActivity,
    onComplete: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalIosGlassPalette.current
    val scope = rememberCoroutineScope()
    val roleManager = remember { context.getSystemService(RoleManager::class.java) }

    // Never spawn `su` before user explicitly chooses Root mode
    var wallpaper by remember { mutableStateOf<ImageBitmap?>(null) }
    var step by remember { mutableIntStateOf(0) } // 0 = Mode, 1 = Permissions, 2 = Default Caller
    var isRootModeSelected by remember { mutableStateOf(false) }
    var isGrantingRoot by remember { mutableStateOf(false) }
    var rootError by remember { mutableStateOf<String?>(null) }
    var rootAttempted by remember { mutableStateOf(false) }
    var permRefreshTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        wallpaper = withContext(Dispatchers.IO) {
            WallpaperBridge.loadDeviceWallpaper(activity, forceRefresh = false, allowRootFallback = false)
        }
    }

    DisposableEffect(activity) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permRefreshTick++
            }
        }
        activity.lifecycle.addObserver(observer)
        onDispose { activity.lifecycle.removeObserver(observer) }
    }

    val isDefaultDialer = remember(permRefreshTick) {
        roleManager?.isRoleHeld(RoleManager.ROLE_DIALER) == true
    }
    val canDrawOverlays = remember(permRefreshTick) {
        Settings.canDrawOverlays(context)
    }

    fun isGranted(perm: String): Boolean =
        ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED

    val permissionRows = remember(permRefreshTick) {
        listOf(
            PermRowInfo(
                title = "Phone & Calls",
                subtitle = "Place, answer, and manage active calls",
                icon = Icons.Rounded.Call,
                granted = isGranted(Manifest.permission.CALL_PHONE) &&
                    isGranted(Manifest.permission.READ_PHONE_STATE) &&
                    isGranted(Manifest.permission.ANSWER_PHONE_CALLS)
            ),
            PermRowInfo(
                title = "Contacts",
                subtitle = "Caller ID, favorites, and contact cards",
                icon = Icons.Rounded.Contacts,
                granted = isGranted(Manifest.permission.READ_CONTACTS) &&
                    isGranted(Manifest.permission.WRITE_CONTACTS)
            ),
            PermRowInfo(
                title = "Call History",
                subtitle = "Display, group, and manage recents",
                icon = Icons.Rounded.History,
                granted = isGranted(Manifest.permission.READ_CALL_LOG) &&
                    isGranted(Manifest.permission.WRITE_CALL_LOG)
            ),
            PermRowInfo(
                title = "Notifications & Bluetooth",
                subtitle = "Incoming call alerts and audio routing",
                icon = Icons.Rounded.Notifications,
                granted = isGranted(Manifest.permission.POST_NOTIFICATIONS) &&
                    isGranted(Manifest.permission.BLUETOOTH_CONNECT)
            )
        )
    }

    val allRuntimeGranted = remember(permRefreshTick) {
        RootHelper.areRuntimePermissionsGranted(context)
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        permRefreshTick++
    }

    val roleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        permRefreshTick++
    }

    fun triggerRootSetup() {
        if (isGrantingRoot) return
        isRootModeSelected = true
        isGrantingRoot = true
        rootError = null
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                RootHelper.requestRootAndGrantAll(context)
            }
            isGrantingRoot = false
            rootAttempted = true
            permRefreshTick++
            if (result.rootGranted) {
                AppPrefs.setRootMode(context, true)
                // Reload wallpaper immediately now that root copy succeeded
                val wp = withContext(Dispatchers.IO) {
                    WallpaperBridge.loadDeviceWallpaper(activity, forceRefresh = true, allowRootFallback = true)
                }
                if (wp != null) wallpaper = wp
                step = if (result.failedPermissions.isEmpty() && result.roleGranted) 2 else 1
            } else {
                AppPrefs.setRootMode(context, false)
                rootError = result.error ?: "Root access was denied or unavailable."
            }
        }
    }

    LiquidBackdropHost(
        modifier = Modifier.fillMaxSize(),
        backdropContent = {
            WallpaperBackdrop(wallpaper = wallpaper, palette = palette)
        },
        foregroundContent = {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 22.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Step indicator dots
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 8.dp, bottom = 18.dp)
                ) {
                    repeat(3) { idx ->
                        val active = idx == step
                        val done = idx < step
                        Box(
                            modifier = Modifier
                                .height(6.dp)
                                .width(if (active) 24.dp else 6.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        active -> palette.accentPrimary
                                        done -> palette.accentGreen
                                        else -> palette.primaryText.copy(alpha = 0.20f)
                                    }
                                )
                        )
                    }
                }

                AnimatedContent(
                    targetState = step,
                    modifier = Modifier.weight(1f),
                    transitionSpec = {
                        val forward = targetState >= initialState
                        val slide = spring<IntOffset>(dampingRatio = 0.88f, stiffness = 420f)
                        if (forward) {
                            (slideInHorizontally(slide) { it / 5 } + fadeIn()) togetherWith
                                (slideOutHorizontally(slide) { -it / 5 } + fadeOut())
                        } else {
                            (slideInHorizontally(slide) { -it / 5 } + fadeIn()) togetherWith
                                (slideOutHorizontally(slide) { it / 5 } + fadeOut())
                        }
                    },
                    label = "onboardingStep"
                ) { currentStep ->
                    when (currentStep) {
                        0 -> ModeSelectionStep(
                            isGrantingRoot = isGrantingRoot,
                            rootError = rootError,
                            onChooseRoot = { triggerRootSetup() },
                            onChooseNonRoot = {
                                AppPrefs.setRootMode(context, false)
                                isRootModeSelected = false
                                rootError = null
                                step = 1
                            }
                        )

                        1 -> PermissionsStep(
                            isRootMode = isRootModeSelected,
                            isGrantingRoot = isGrantingRoot,
                            rootAttempted = rootAttempted,
                            permissionRows = permissionRows,
                            allRuntimeGranted = allRuntimeGranted,
                            canDrawOverlays = canDrawOverlays,
                            onRequestRootAgain = { triggerRootSetup() },
                            onRequestManualPermissions = {
                                val missing = RootHelper.missingRuntimePermissions(context)
                                if (missing.isNotEmpty()) {
                                    permLauncher.launch(missing.toTypedArray())
                                }
                            },
                            onOpenOverlaySettings = {
                                runCatching {
                                    context.startActivity(
                                        Intent(
                                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                            Uri.parse("package:${context.packageName}")
                                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }
                            },
                            onOpenFullScreenSettings = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                                    runCatching {
                                        context.startActivity(
                                            Intent(
                                                Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                                                Uri.parse("package:${context.packageName}")
                                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    }
                                }
                            },
                            onSwitchToNonRoot = {
                                AppPrefs.setRootMode(context, false)
                                isRootModeSelected = false
                            },
                            onBack = { step = 0 },
                            onNext = { step = 2 }
                        )

                        else -> DefaultDialerStep(
                            isDefaultDialer = isDefaultDialer,
                            isRootMode = isRootModeSelected,
                            onRequestDefaultDialer = {
                                if (roleManager != null) {
                                    runCatching {
                                        roleLauncher.launch(
                                            roleManager.createRequestRoleIntent(RoleManager.ROLE_DIALER)
                                        )
                                    }
                                }
                            },
                            onBack = { step = 1 },
                            onFinish = onComplete
                        )
                    }
                }
            }
        }
    )
}

@Composable
private fun ModeSelectionStep(
    isGrantingRoot: Boolean,
    rootError: String?,
    onChooseRoot: () -> Unit,
    onChooseNonRoot: () -> Unit
) {
    val palette = LocalIosGlassPalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(modifier = Modifier.height(14.dp))

        Box(
            modifier = Modifier
                .size(82.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(palette.accentGreen, palette.accentPrimary)
                    )
                )
                .border(
                    BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                    RoundedCornerShape(24.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.PhoneInTalk,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(40.dp)
            )
        }

        Text(
            text = "Welcome to iOS Dialer",
            color = palette.primaryText,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.6).sp,
            textAlign = TextAlign.Center
        )

        Text(
            text = "One-time setup to configure permissions and your native Liquid Glass call screen.",
            color = palette.secondaryText,
            fontSize = 15.sp,
            lineHeight = 21.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Option 1: Root Mode
        LiquidGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            tintColor = palette.surfaceTint,
            onClick = if (isGrantingRoot) null else onChooseRoot
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(palette.accentGreen.copy(alpha = 0.20f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (isGrantingRoot) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.4.dp,
                            color = palette.accentGreen
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.AdminPanelSettings,
                            contentDescription = null,
                            tint = palette.accentGreen,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (isGrantingRoot) "Granting with Root…" else "Root Access Mode",
                        color = palette.primaryText,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Uses global mount namespace to grant all permissions, overlay & wallpaper access automatically.",
                        color = palette.secondaryText,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = palette.secondaryText
                )
            }
        }

        if (!rootError.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.accentRed.copy(alpha = 0.16f))
                    .border(0.75.dp, palette.accentRed.copy(alpha = 0.40f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "Root unavailable: $rootError. You can retry or continue in Non-Root Mode.",
                    color = palette.primaryText,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
            }
        }

        // Option 2: Non-Root Mode
        LiquidGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            tintColor = palette.surfaceTint,
            onClick = if (isGrantingRoot) null else onChooseNonRoot
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(palette.accentPrimary.copy(alpha = 0.20f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Security,
                        contentDescription = null,
                        tint = palette.accentPrimary,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Non-Root Mode",
                        color = palette.primaryText,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Manually allow standard Android permissions and set Default Phone App.",
                        color = palette.secondaryText,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = palette.secondaryText
                )
            }
        }
    }
}

@Composable
private fun PermissionsStep(
    isRootMode: Boolean,
    isGrantingRoot: Boolean,
    rootAttempted: Boolean,
    permissionRows: List<PermRowInfo>,
    allRuntimeGranted: Boolean,
    canDrawOverlays: Boolean,
    onRequestRootAgain: () -> Unit,
    onRequestManualPermissions: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onOpenFullScreenSettings: () -> Unit,
    onSwitchToNonRoot: () -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit
) {
    val palette = LocalIosGlassPalette.current
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (isRootMode) "Root Permissions" else "Grant Permissions",
                color = palette.primaryText,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp
            )
            Text(
                text = if (isRootMode && allRuntimeGranted) {
                    "All required permissions were granted via root access."
                } else {
                    "iOS Dialer needs these permissions to show contacts, call logs, and incoming calls."
                },
                color = palette.secondaryText,
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(4.dp))

            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                tintColor = palette.surfaceTint
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    permissionRows.forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(palette.subtleFill),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = row.icon,
                                    contentDescription = null,
                                    tint = palette.accentPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = row.title,
                                    color = palette.primaryText,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = row.subtitle,
                                    color = palette.secondaryText,
                                    fontSize = 12.sp
                                )
                            }
                            Icon(
                                imageVector = if (row.granted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (row.granted) palette.accentGreen else palette.tertiaryText,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            if (!isRootMode) {
                LiquidGlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    tintColor = palette.surfaceTint
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Lock-Screen & Overlay (Optional)",
                            color = palette.primaryText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(palette.subtleFill)
                                .clickable { onOpenOverlaySettings() }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Layers, contentDescription = null, tint = palette.accentPrimary, modifier = Modifier.size(18.dp))
                                Text("Display over other apps", color = palette.primaryText, fontSize = 13.sp)
                            }
                            Text(
                                text = if (canDrawOverlays) "Allowed" else "Allow",
                                color = if (canDrawOverlays) palette.accentGreen else palette.accentPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(palette.subtleFill)
                                    .clickable { onOpenFullScreenSettings() }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.Settings, contentDescription = null, tint = palette.accentPrimary, modifier = Modifier.size(18.dp))
                                    Text("Full-screen incoming calls", color = palette.primaryText, fontSize = 13.sp)
                                }
                                Text(
                                    text = "Configure",
                                    color = palette.accentPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (!allRuntimeGranted) {
            LiquidGlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = CircleShape,
                tintColor = palette.accentPrimary,
                onClick = {
                    if (isRootMode) onRequestRootAgain() else onRequestManualPermissions()
                }
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    if (isGrantingRoot) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                    } else {
                        Text(
                            text = if (isRootMode) {
                                if (rootAttempted) "Retry Root Grant" else "Grant All via Root"
                            } else {
                                "Grant Permissions"
                            },
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            if (isRootMode) {
                TextButton(onClick = onSwitchToNonRoot) {
                    Text("Switch to Non-Root Mode", color = palette.secondaryText, fontSize = 13.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) {
                Text("Back", color = palette.secondaryText, fontSize = 15.sp)
            }
            LiquidGlassSurface(
                modifier = Modifier.height(48.dp),
                shape = CircleShape,
                tintColor = if (allRuntimeGranted) palette.accentGreen else palette.surfaceTint,
                onClick = onNext
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (allRuntimeGranted) "Continue" else "Skip for now",
                        color = if (allRuntimeGranted) Color.White else palette.primaryText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun DefaultDialerStep(
    isDefaultDialer: Boolean,
    isRootMode: Boolean,
    onRequestDefaultDialer: () -> Unit,
    onBack: () -> Unit,
    onFinish: () -> Unit
) {
    val palette = LocalIosGlassPalette.current
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.padding(top = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .background(
                        if (isDefaultDialer) palette.accentGreen.copy(alpha = 0.22f)
                        else palette.accentPrimary.copy(alpha = 0.20f)
                    )
                    .border(
                        BorderStroke(
                            1.dp,
                            if (isDefaultDialer) palette.accentGreen.copy(alpha = 0.65f)
                            else palette.accentPrimary.copy(alpha = 0.55f)
                        ),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isDefaultDialer) Icons.Rounded.CheckCircle else Icons.Rounded.Call,
                    contentDescription = null,
                    tint = if (isDefaultDialer) palette.accentGreen else palette.accentPrimary,
                    modifier = Modifier.size(38.dp)
                )
            }

            Text(
                text = "Default Phone App",
                color = palette.primaryText,
                fontSize = 27.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp
            )

            Text(
                text = if (isDefaultDialer) {
                    "iOS Dialer is set as your Default Phone App. You're all set!"
                } else {
                    "Set iOS Dialer as your default caller app to replace the stock incoming and active call screen. You can also change this anytime from Recents → Settings."
                },
                color = palette.secondaryText,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                tintColor = palette.surfaceTint,
                onClick = if (isDefaultDialer) null else onRequestDefaultDialer
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Caller Role",
                            color = palette.primaryText,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = buildString {
                                append(if (isDefaultDialer) "Active" else "Tap to set as default")
                                append(" • ")
                                append(if (isRootMode) "Root Mode" else "Non-Root Mode")
                            },
                            color = palette.secondaryText,
                            fontSize = 12.sp
                        )
                    }
                    Text(
                        text = if (isDefaultDialer) "Active" else "Set",
                        color = if (isDefaultDialer) palette.accentGreen else palette.accentPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (!isDefaultDialer) {
                LiquidGlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = CircleShape,
                    tintColor = palette.accentPrimary,
                    onClick = onRequestDefaultDialer
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "Set as Default Phone App",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            LiquidGlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = CircleShape,
                tintColor = palette.accentGreen,
                onClick = onFinish
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "Get Started",
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                TextButton(onClick = onBack) {
                    Text("Back", color = palette.secondaryText, fontSize = 14.sp)
                }
            }
        }
    }
}
