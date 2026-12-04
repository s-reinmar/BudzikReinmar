package com.example.ui.nightclock

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.BrightnessLow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.R
import com.example.domain.model.Alarm
import com.example.domain.scheduler.AlarmTimeCalculator
import com.example.ui.theme.DawnAmber
import com.example.ui.theme.StarlightMuted
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Pure helper computing gentle pixel-shift offsets (in dp) every 2 minutes
 * to protect AMOLED panels from static burn-in while keeping the clock centered.
 */
object NightClockShiftPattern {
    private val offsets = listOf(
        0 to 0,
        4 to -3,
        7 to 2,
        3 to 6,
        -4 to 5,
        -7 to 0,
        -5 to -4,
        1 to -6
    )

    const val SHIFT_INTERVAL_MS: Long = 2 * 60 * 1000L

    fun offsetForStep(step: Int): Pair<Int, Int> {
        val idx = ((step % offsets.size) + offsets.size) % offsets.size
        return offsets[idx]
    }

    fun clampBrightness(value: Float): Float = value.coerceIn(0.03f, 1.0f)
}

/**
 * Full-screen pure AMOLED black (#000000) Night Clock (Standby) overlay:
 * - Hides system status and navigation bars while active
 * - Shifts clock position slightly every 2 minutes for OLED burn-in protection
 * - Vertical drag adjusts per-window brightness only (never global system brightness)
 * - Double-tap or system Back closes Night Clock mode
 */
@Composable
fun NightClockOverlay(
    alarms: List<Alarm>,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val activity = remember(view) { view.context.findActivity() }

    var brightnessFraction by remember { mutableFloatStateOf(0.22f) }
    var showBrightnessHud by remember { mutableStateOf(false) }
    var lastDragTimestamp by remember { mutableLongStateOf(0L) }
    var shiftStep by remember { mutableIntStateOf(0) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    BackHandler { onDismiss() }

    // Hide system bars, keep screen awake, and restore window state on exit
    DisposableEffect(activity, view) {
        val window = activity?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val previousBehavior = controller?.systemBarsBehavior
        val previousBrightness = window?.attributes?.screenBrightness
            ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE

        if (window != null && controller != null) {
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }

        onDispose {
            if (window != null && controller != null) {
                controller.show(WindowInsetsCompat.Type.systemBars())
                if (previousBehavior != null) {
                    controller.systemBarsBehavior = previousBehavior
                }
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                val attrs = window.attributes
                attrs.screenBrightness = previousBrightness
                window.attributes = attrs
            }
        }
    }

    // Apply per-view window brightness (never touches global system brightness)
    LaunchedEffect(activity, brightnessFraction) {
        val window = activity?.window ?: return@LaunchedEffect
        val attrs = window.attributes
        attrs.screenBrightness = NightClockShiftPattern.clampBrightness(brightnessFraction)
        window.attributes = attrs
    }

    // Update live clock every second
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1_000L)
        }
    }

    // Shift clock position slightly every 2 minutes for OLED burn-in protection
    LaunchedEffect(Unit) {
        while (true) {
            delay(NightClockShiftPattern.SHIFT_INTERVAL_MS)
            shiftStep += 1
        }
    }

    // Auto-hide brightness HUD shortly after vertical drag ends
    LaunchedEffect(lastDragTimestamp) {
        if (lastDragTimestamp > 0L) {
            showBrightnessHud = true
            delay(1_800L)
            showBrightnessHud = false
        }
    }

    val (targetXInt, targetYInt) = NightClockShiftPattern.offsetForStep(shiftStep)
    val offsetX: Dp by animateDpAsState(
        targetValue = targetXInt.dp,
        animationSpec = tween(durationMillis = 1200),
        label = "night_clock_burnin_x"
    )
    val offsetY: Dp by animateDpAsState(
        targetValue = targetYInt.dp,
        animationSpec = tween(durationMillis = 1200),
        label = "night_clock_burnin_y"
    )

    val timeText = remember(nowMillis) {
        SimpleDateFormat("HH:mm", Locale("pl", "PL")).format(Date(nowMillis))
    }
    val dateText = remember(nowMillis) {
        SimpleDateFormat("EEEE, d MMMM", Locale("pl", "PL"))
            .format(Date(nowMillis))
            .replaceFirstChar { it.titlecase(Locale("pl", "PL")) }
    }
    val nextAlarm = remember(alarms, nowMillis) {
        alarms
            .filter { it.isEnabled }
            .map { alarm ->
                alarm to AlarmTimeCalculator.calculateNextSchedule(alarm, nowMillis).targetTriggerMillis
            }
            .minByOrNull { it.second }
            ?.first
    }

    val visualLuminance = (0.34f + 0.66f * brightnessFraction).coerceIn(0.30f, 1.0f)
    val primaryClockColor = DawnAmber.copy(alpha = 0.72f * visualLuminance)
    val secondaryTextColor = StarlightMuted.copy(alpha = 0.62f * visualLuminance)
    val subtleHintColor = StarlightMuted.copy(alpha = 0.34f * visualLuminance)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black) // Pure #000000 AMOLED black
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = { onDismiss() }
                )
            }
            .pointerInput(Unit) {
                detectVerticalDragGestures { change, dragAmount ->
                    change.consume()
                    val sensitivityPx = 700f
                    brightnessFraction = NightClockShiftPattern.clampBrightness(
                        brightnessFraction - (dragAmount / sensitivityPx)
                    )
                    lastDragTimestamp = System.currentTimeMillis()
                }
            }
            .testTag("night_clock_overlay")
    ) {
        // Burn-in protected central clock & next alarm block
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .offset(x = offsetX, y = offsetY)
                .padding(horizontal = 32.dp)
                .testTag("night_clock_content"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = timeText,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 84.sp,
                    lineHeight = 88.sp,
                    fontWeight = FontWeight.Light,
                    fontFeatureSettings = "tnum"
                ),
                color = primaryClockColor,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("night_clock_time")
            )

            Text(
                text = dateText,
                style = MaterialTheme.typography.titleMedium,
                color = secondaryTextColor,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.testTag("night_clock_next_alarm")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Alarm,
                    contentDescription = null,
                    tint = primaryClockColor.copy(alpha = 0.8f),
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = when {
                        nextAlarm == null -> stringResource(R.string.night_clock_no_alarm)
                        nextAlarm.label.isNotBlank() -> stringResource(
                            R.string.night_clock_next_alarm_with_label,
                            nextAlarm.formattedTime(),
                            nextAlarm.label
                        )
                        else -> stringResource(
                            R.string.night_clock_next_alarm,
                            nextAlarm.formattedTime()
                        )
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = secondaryTextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Transient brightness adjustment indicator
        AnimatedVisibility(
            visible = showBrightnessHud,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 40.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = Color(0xFF141414),
                modifier = Modifier.testTag("night_clock_brightness_hud")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.BrightnessLow,
                        contentDescription = null,
                        tint = primaryClockColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(
                            R.string.night_clock_brightness_hud,
                            (brightnessFraction * 100f).roundToInt()
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = secondaryTextColor
                    )
                }
            }
        }

        // Ultra-subtle gesture hint at bottom
        Text(
            text = stringResource(R.string.night_clock_gesture_hint),
            style = MaterialTheme.typography.labelSmall,
            color = subtleHintColor,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 24.dp, vertical = 28.dp)
                .testTag("night_clock_hint")
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
