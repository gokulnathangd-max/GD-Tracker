package com.gdtracker.app.overlay

import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.KeyEvent
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.TextToolbar
import androidx.compose.ui.platform.TextToolbarStatus
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.gdtracker.app.data.system.PermissionHelper
import com.gdtracker.app.ui.theme.AmberContainer
import com.gdtracker.app.ui.theme.AmberWarning
import com.gdtracker.app.ui.theme.CrimsonContainer
import com.gdtracker.app.ui.theme.CrimsonUrgent
import com.gdtracker.app.ui.theme.DeepSlate
import com.gdtracker.app.ui.theme.EmeraldContainer
import com.gdtracker.app.ui.theme.EmeraldPrimary
import com.gdtracker.app.ui.theme.EmeraldSoft
import com.gdtracker.app.ui.theme.GDTrackerTheme
import com.gdtracker.app.ui.theme.SlateBorder
import com.gdtracker.app.ui.theme.SlateElevated
import com.gdtracker.app.ui.theme.SlateMuted
import com.gdtracker.app.ui.theme.SlateSurface
import com.gdtracker.app.ui.theme.TealAccent
import com.gdtracker.app.ui.theme.TextPrimary
import com.gdtracker.app.ui.theme.TextSecondary
import kotlinx.coroutines.delay

enum class PillTone {
    GENTLE,
    ACCOUNTABILITY,
    URGENT
}

data class FloatingPillPayload(
    val appName: String,
    val title: String,
    val subtitle: String,
    val tone: PillTone,
    val usagePercent: Int
)

data class HardBlockPayload(
    val packageName: String,
    val appName: String,
    val usedMillis: Long,
    val limitMillis: Long,
    val reasonTitle: String,
    val customMessage: String,
    val canEarnEmergencyUnlock: Boolean
)

class OverlayController(private val context: Context) {

    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())

    private var pillView: ComposeView? = null
    private var pillOwner: OverlayLifecycleOwner? = null
    private var pillDismissRunnable: Runnable? = null

    private var blockingView: android.view.View? = null
    private var blockingOwner: OverlayLifecycleOwner? = null
    var activeBlockedPackage: String? = null
        private set

    fun isBlockingOverlayVisible(): Boolean = blockingView != null

    fun showFloatingPill(payload: FloatingPillPayload, durationMs: Long = 4000L) {
        if (!PermissionHelper.hasOverlayPermission(context)) return

        mainHandler.post {
            removeFloatingPillImmediate()

            val owner = OverlayLifecycleOwner().apply { performAttach() }
            val composeView = ComposeView(context).apply {
                setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
                setViewTreeLifecycleOwner(owner)
                setViewTreeSavedStateRegistryOwner(owner)
                setViewTreeViewModelStoreOwner(owner)
                setContent {
                    GDTrackerTheme {
                        FloatingPillCard(payload = payload)
                    }
                }
            }

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                y = 64
            }

            runCatching {
                windowManager.addView(composeView, params)
                pillView = composeView
                pillOwner = owner
                val dismissRunnable = Runnable { removeFloatingPillImmediate() }
                pillDismissRunnable = dismissRunnable
                mainHandler.postDelayed(dismissRunnable, durationMs)
            }.onFailure {
                owner.performDetach()
            }
        }
    }

    fun showBreathingDelayOverlay(
        packageName: String,
        appName: String,
        onProceed: () -> Unit,
        onGoBackHome: () -> Unit
    ) {
        if (!PermissionHelper.hasOverlayPermission(context)) return

        mainHandler.post {
            removeBlockingOverlayImmediate()
            activeBlockedPackage = packageName

            val owner = OverlayLifecycleOwner().apply { performAttach() }
            val composeView = ComposeView(context).apply {
                setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
                setContent {
                    GDTrackerTheme {
                        BreathingDelayScreen(
                            appName = appName,
                            onProceed = {
                                removeBlockingOverlayImmediate()
                                onProceed()
                            },
                            onGoBack = {
                                launchHomeScreen()
                                mainHandler.postDelayed({ removeBlockingOverlayImmediate() }, 250L)
                                onGoBackHome()
                            }
                        )
                    }
                }
            }
            val container = createNonDismissibleContainer(owner, composeView)

            val params = fullScreenOverlayParams()
            runCatching {
                windowManager.addView(container, params)
                blockingView = container
                blockingOwner = owner
            }.onFailure {
                activeBlockedPackage = null
                owner.performDetach()
            }
        }
    }

    fun showHardBlockOverlay(
        payload: HardBlockPayload,
        onEmergencyUnlockGranted: (String) -> Unit
    ) {
        if (!PermissionHelper.hasOverlayPermission(context)) return

        mainHandler.post {
            if (blockingView != null && activeBlockedPackage == payload.packageName) {
                return@post
            }
            removeBlockingOverlayImmediate()
            activeBlockedPackage = payload.packageName

            val owner = OverlayLifecycleOwner().apply { performAttach() }
            val composeView = ComposeView(context).apply {
                setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
                setContent {
                    GDTrackerTheme {
                        HardBlockOverlayScreen(
                            payload = payload,
                            onReturnHome = {
                                launchHomeScreen()
                                mainHandler.postDelayed({ removeBlockingOverlayImmediate() }, 250L)
                            },
                            onEmergencyUnlockCompleted = {
                                onEmergencyUnlockGranted(payload.packageName)
                                removeBlockingOverlayImmediate()
                            }
                        )
                    }
                }
            }
            val container = createNonDismissibleContainer(owner, composeView)

            val params = fullScreenOverlayParams()
            runCatching {
                windowManager.addView(container, params)
                blockingView = container
                blockingOwner = owner
            }.onFailure {
                activeBlockedPackage = null
                owner.performDetach()
            }
        }
    }

    private fun createNonDismissibleContainer(
        owner: OverlayLifecycleOwner,
        composeView: ComposeView
    ): android.widget.FrameLayout {
        return object : android.widget.FrameLayout(context) {
            override fun dispatchKeyEvent(event: KeyEvent): Boolean {
                if (event.keyCode == KeyEvent.KEYCODE_BACK) {
                    return true
                }
                return super.dispatchKeyEvent(event)
            }
        }.apply {
            setViewTreeLifecycleOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            addView(
                composeView,
                android.widget.FrameLayout.LayoutParams(
                    android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                    android.widget.FrameLayout.LayoutParams.MATCH_PARENT
                )
            )
        }
    }

    fun dismissBlockingOverlay() {
        mainHandler.post { removeBlockingOverlayImmediate() }
    }

    fun dismissAll() {
        mainHandler.post {
            removeFloatingPillImmediate()
            removeBlockingOverlayImmediate()
        }
    }

    private fun removeFloatingPillImmediate() {
        pillDismissRunnable?.let { mainHandler.removeCallbacks(it) }
        pillDismissRunnable = null
        pillView?.let { view ->
            runCatching { windowManager.removeViewImmediate(view) }
        }
        pillView = null
        pillOwner?.performDetach()
        pillOwner = null
    }

    private fun removeBlockingOverlayImmediate() {
        blockingView?.let { view ->
            runCatching { windowManager.removeViewImmediate(view) }
        }
        blockingView = null
        blockingOwner?.performDetach()
        blockingOwner = null
        activeBlockedPackage = null
    }

    private fun fullScreenOverlayParams(): WindowManager.LayoutParams {
        return WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
            @Suppress("DEPRECATION")
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        }
    }

    fun launchHomeScreen() {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(homeIntent)
    }
}

@Composable
private fun FloatingPillCard(payload: FloatingPillPayload) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    val (accentColor, containerColor) = when (payload.tone) {
        PillTone.GENTLE -> EmeraldPrimary to EmeraldContainer
        PillTone.ACCOUNTABILITY -> AmberWarning to AmberContainer
        PillTone.URGENT -> CrimsonUrgent to CrimsonContainer
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut()
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = SlateSurface.copy(alpha = 0.96f),
                shadowElevation = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.5.dp, accentColor.copy(alpha = 0.8f), RoundedCornerShape(28.dp))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(containerColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (payload.tone == PillTone.URGENT) {
                                Icons.Rounded.Warning
                            } else {
                                Icons.Rounded.NotificationsActive
                            },
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = payload.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = accentColor.copy(alpha = 0.18f)
                            ) {
                                Text(
                                    text = "${payload.usagePercent}%",
                                    color = accentColor,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = payload.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BreathingDelayScreen(
    appName: String,
    onProceed: () -> Unit,
    onGoBack: () -> Unit
) {
    var secondsLeft by remember { mutableIntStateOf(10) }

    LaunchedEffect(Unit) {
        while (secondsLeft > 0) {
            delay(1000L)
            secondsLeft--
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "breathing")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val phaseText = if (secondsLeft > 5) "Inhale slowly..." else "Exhale mindfully..."

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(DeepSlate, Color(0xFF062C2B), DeepSlate)
                )
            )
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = EmeraldContainer.copy(alpha = 0.65f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Air,
                        contentDescription = null,
                        tint = EmeraldSoft,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Pause & Breathe",
                        color = EmeraldSoft,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            Box(
                modifier = Modifier.size(200.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        color = EmeraldPrimary.copy(alpha = 0.16f),
                        radius = (size.minDimension / 2f) * pulse
                    )
                    drawCircle(
                        color = TealAccent.copy(alpha = 0.28f),
                        radius = (size.minDimension / 2.6f) * pulse
                    )
                    drawCircle(
                        color = EmeraldPrimary.copy(alpha = 0.85f),
                        radius = (size.minDimension / 4.2f)
                    )
                }
                Text(
                    text = if (secondsLeft > 0) "${secondsLeft}s" else "Ready",
                    color = DeepSlate,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = phaseText,
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Do you really want to open $appName right now?",
                style = MaterialTheme.typography.bodyLarge,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(36.dp))

            Button(
                onClick = onGoBack,
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = DeepSlate
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                Icon(Icons.Rounded.Home, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Go Back to Focus", fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedButton(
                onClick = onProceed,
                enabled = secondsLeft == 0,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(
                    text = if (secondsLeft > 0) "Proceed to $appName (${secondsLeft}s)" else "Proceed to $appName",
                    color = if (secondsLeft == 0) TextPrimary else SlateMuted
                )
            }
        }
    }
}

private object DisabledTextToolbar : TextToolbar {
    override val status: TextToolbarStatus = TextToolbarStatus.Hidden
    override fun showMenu(
        rect: Rect,
        onCopyRequested: (() -> Unit)?,
        onPasteRequested: (() -> Unit)?,
        onCutRequested: (() -> Unit)?,
        onSelectAllRequested: (() -> Unit)?
    ) = Unit

    override fun hide() = Unit
}

@Composable
private fun HardBlockOverlayScreen(
    payload: HardBlockPayload,
    onReturnHome: () -> Unit,
    onEmergencyUnlockCompleted: () -> Unit
) {
    var showFrictionChallenge by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(DeepSlate, Color(0xFF1F1222), DeepSlate)
                )
            )
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        if (!showFrictionChallenge) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(CrimsonContainer.copy(alpha = 0.7f))
                        .border(2.dp, CrimsonUrgent, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = CrimsonUrgent,
                        modifier = Modifier.size(44.dp)
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = CrimsonContainer.copy(alpha = 0.5f)
                ) {
                    Text(
                        text = "GD TRACKER SHIELD",
                        color = CrimsonUrgent,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = payload.reasonTitle,
                    style = MaterialTheme.typography.headlineLarge,
                    textAlign = TextAlign.Center,
                    color = TextPrimary
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "${payload.appName} is currently locked",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(20.dp))

                Card(
                    colors = CardDefaults.cardColors(containerColor = SlateSurface),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Timer,
                                contentDescription = null,
                                tint = AmberWarning,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Spent today: ${formatDurationShort(payload.usedMillis)} / ${formatDurationShort(payload.limitMillis)}",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                        }
                        if (payload.customMessage.isNotBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "\"${payload.customMessage}\"",
                                style = MaterialTheme.typography.bodyLarge,
                                color = EmeraldSoft,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))

                Button(
                    onClick = onReturnHome,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldPrimary,
                        contentColor = DeepSlate
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                ) {
                    Icon(Icons.Rounded.Home, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Return to Home", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }

                if (payload.canEarnEmergencyUnlock) {
                    Spacer(modifier = Modifier.height(14.dp))
                    TextButton(onClick = { showFrictionChallenge = true }) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = AmberWarning,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Earn 5 Extra Minutes (1/day)",
                            color = AmberWarning,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        } else {
            FrictionUnlockCard(
                appName = payload.appName,
                onBack = { showFrictionChallenge = false },
                onReturnHome = onReturnHome,
                onSuccess = onEmergencyUnlockCompleted
            )
        }
    }
}

@Composable
private fun FrictionUnlockCard(
    appName: String,
    onBack: () -> Unit,
    onReturnHome: () -> Unit,
    onSuccess: () -> Unit
) {
    var mode by remember { mutableIntStateOf(0) } // 0 = Math, 1 = Typing
    val mathProblems = remember { FrictionChallenges.generateMathProblems(3) }
    val mathAnswers = remember { mutableStateListOf("", "", "") }
    var mathError by remember { mutableStateOf<String?>(null) }

    val targetStatement = remember { FrictionChallenges.pickMindfulnessStatement() }
    var typedText by remember { mutableStateOf("") }
    var typingError by remember { mutableStateOf<String?>(null) }

    Card(
        colors = CardDefaults.cardColors(containerColor = SlateSurface),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = "Emergency 5-Minute Unlock",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Complete a mindful friction task to unlock $appName for 5 extra minutes today.",
                style = MaterialTheme.typography.bodyMedium
            )

            Spacer(modifier = Modifier.height(16.dp))

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = mode == 0,
                    onClick = { mode = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    icon = { Icon(Icons.Rounded.Calculate, contentDescription = null) }
                ) {
                    Text("3 Math Problems")
                }
                SegmentedButton(
                    selected = mode == 1,
                    onClick = { mode = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    icon = { Icon(Icons.Rounded.Keyboard, contentDescription = null) }
                ) {
                    Text("Mindful Typing")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (mode == 0) {
                mathProblems.forEachIndexed { index, problem ->
                    Text(
                        text = "Problem ${index + 1}:  ${problem.expression} = ?",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = mathAnswers[index],
                        onValueChange = { input ->
                            if (input.length <= 6 && (input.isEmpty() || input == "-" || input.toIntOrNull() != null)) {
                                mathAnswers[index] = input
                                mathError = null
                            }
                        },
                        singleLine = true,
                        placeholder = { Text("Enter answer") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EmeraldPrimary,
                            unfocusedBorderColor = SlateBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }

                mathError?.let {
                    Text(text = it, color = CrimsonUrgent, style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                }

                Button(
                    onClick = {
                        val allCorrect = mathProblems.indices.all { idx ->
                            mathAnswers[idx].trim().toIntOrNull() == mathProblems[idx].answer
                        }
                        if (allCorrect) {
                            onSuccess()
                        } else {
                            mathError = "One or more answers are incorrect. Check your math carefully."
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AmberWarning,
                        contentColor = DeepSlate
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text("Verify & Unlock 5 Mins", fontWeight = FontWeight.Bold)
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SlateElevated,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = targetStatement,
                        style = MaterialTheme.typography.bodyLarge,
                        color = EmeraldSoft,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Type the statement above with zero typos (paste disabled). Words: ${FrictionChallenges.wordCount(typedText)} / ${FrictionChallenges.wordCount(targetStatement)}",
                    style = MaterialTheme.typography.labelSmall
                )
                Spacer(modifier = Modifier.height(8.dp))

                CompositionLocalProvider(LocalTextToolbar provides DisabledTextToolbar) {
                    OutlinedTextField(
                        value = typedText,
                        onValueChange = { incoming ->
                            // Reject paste / bulk insertion (>2 chars added in a single edit)
                            if (incoming.length - typedText.length <= 2) {
                                typedText = incoming
                                typingError = null
                            } else {
                                typingError = "Paste is disabled. Please type mindfully."
                            }
                        },
                        placeholder = { Text("Type statement character by character...") },
                        minLines = 3,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EmeraldPrimary,
                            unfocusedBorderColor = SlateBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                typingError?.let {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = it, color = CrimsonUrgent, style = MaterialTheme.typography.bodyMedium)
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = {
                        val expected = FrictionChallenges.normalizeForMatch(targetStatement)
                        val actual = FrictionChallenges.normalizeForMatch(typedText)
                        if (actual == expected) {
                            onSuccess()
                        } else {
                            typingError = "Text does not match exactly yet. Check spelling and punctuation."
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AmberWarning,
                        contentColor = DeepSlate
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text("Verify & Unlock 5 Mins", fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(onClick = onBack) {
                    Text("Back", color = TextSecondary)
                }
                TextButton(onClick = onReturnHome) {
                    Text("Return Home Instead", color = EmeraldPrimary)
                }
            }
        }
    }
}

fun formatDurationShort(millis: Long): String {
    val totalMinutes = (millis / 60_000L).coerceAtLeast(0L)
    val hours = totalMinutes / 60L
    val mins = totalMinutes % 60L
    return when {
        hours > 0 && mins > 0 -> "${hours}h ${mins}m"
        hours > 0 -> "${hours}h"
        totalMinutes == 0L && millis > 0L -> "${(millis / 1000L)}s"
        else -> "${mins}m"
    }
}
