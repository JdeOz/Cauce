package com.tioben08.cue.presentation.onboarding

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PictureInPicture
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tioben08.cue.domain.permissions.MissingPermission
import com.tioben08.cue.presentation.permissions.HyperOsPermissionsViewModel
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.tioben08.cue.R

@Composable
fun OnboardingFlow(
    onComplete: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    val step by viewModel.step.collectAsState()
    val totalSteps = OnboardingStep.values().size
    val isFirst = step == OnboardingStep.Welcome
    val isLast = step == OnboardingStep.StartSmall

    // Sistema back retrocede al slide anterior; en Welcome no hace nada (deja al sistema)
    BackHandler(enabled = !isFirst) { viewModel.goBack() }

    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.fillMaxSize()) {

            // Header: Back a la izquierda (si no es el primero) + Saltar a la derecha (si no es el último)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!isFirst) {
                    androidx.compose.material3.IconButton(onClick = { viewModel.goBack() }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Atrás",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    Spacer(Modifier.width(48.dp))
                }
                if (!isLast) {
                    TextButton(onClick = { viewModel.finish(onComplete) }) {
                        Text(
                            "Saltar",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                } else {
                    Spacer(Modifier.width(48.dp))
                }
            }

            // Slide con animación direccional (avanza ⇢ entra desde derecha; retrocede ⇠ entra desde izquierda)
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        val goingForward = targetState.ordinal > initialState.ordinal
                        val enterSlide = if (goingForward) {
                            slideInHorizontally(animationSpec = tween(280)) { fullWidth -> fullWidth }
                        } else {
                            slideInHorizontally(animationSpec = tween(280)) { fullWidth -> -fullWidth }
                        }
                        val exitSlide = if (goingForward) {
                            slideOutHorizontally(animationSpec = tween(280)) { fullWidth -> -fullWidth }
                        } else {
                            slideOutHorizontally(animationSpec = tween(280)) { fullWidth -> fullWidth }
                        }
                        (enterSlide + fadeIn(animationSpec = tween(180))) togetherWith
                            (exitSlide + fadeOut(animationSpec = tween(180)))
                    },
                    label = "onboarding-slide",
                ) { currentStep ->
                    when (currentStep) {
                        OnboardingStep.Welcome -> WelcomeSlide(onNext = viewModel::goNext)
                        OnboardingStep.Permissions -> PermissionsSlide(onNext = viewModel::goNext)
                        OnboardingStep.HyperOs -> HyperOsSlide(onNext = viewModel::goNext)
                        OnboardingStep.StartSmall -> StartSmallSlide(
                            onFinish = { viewModel.finish(onComplete) },
                        )
                    }
                }
            }

            // Dots
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for (i in 0 until totalSteps) {
                    Dot(active = i == step.ordinal)
                    if (i < totalSteps - 1) Spacer(Modifier.width(8.dp))
                }
            }
        }
    }
}

@Composable
private fun Dot(active: Boolean) {
    val width by animateDpAsState(if (active) 22.dp else 8.dp, label = "dot-width")
    val color by animateColorAsState(
        if (active) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.surfaceContainerHighest,
        label = "dot-color",
    )
    Box(
        modifier = Modifier
            .height(8.dp)
            .width(width)
            .clip(RoundedCornerShape(999.dp))
            .background(color),
    )
}

// ── Slides ─────────────────────────────────────────────────────────────

@Composable
private fun WelcomeSlide(onNext: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.weight(1f))
        BrandMark(size = 88.dp, cornerRadius = 26.dp)
        Spacer(Modifier.height(28.dp))
        Text(
            text = "Cauce",
            style = MaterialTheme.typography.displaySmall.copy(letterSpacing = 0.5.sp()),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = buildAnnotatedString {
                append("Tus rutinas, paso a paso. Cauce te muestra siempre ")
                withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)) {
                    append("qué toca ahora")
                }
                append(" y te guía con calma — sin listas que abruman.")
            },
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
        Spacer(Modifier.weight(1f))
        PillButton(onClick = onNext, icon = Icons.AutoMirrored.Filled.ArrowForward, label = "Continuar")
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun PermissionsSlide(onNext: () -> Unit) {
    val context = LocalContext.current
    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { /* ON_RESUME en cada PermItemTile re-checa */ }

    val notifGranted = rememberNotificationsGranted(context)
    val exactAlarmGranted = rememberExactAlarmsGranted(context)

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 28.dp)) {
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Unos permisos para funcionar",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Cauce solo los usa para guiarte a tiempo. Puedes cambiarlos cuando quieras.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(28.dp))

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            PermItemTile(
                icon = Icons.Filled.Notifications,
                title = "Notificaciones",
                body = "Para avisarte con calma cuando empieza una rutina.",
                granted = notifGranted,
            )
            PermItemTile(
                icon = Icons.Filled.Alarm,
                title = "Alarmas y recordatorios",
                body = "Para disparar cada rutina a su hora, aunque la app esté cerrada.",
                granted = exactAlarmGranted,
            )
        }

        Spacer(Modifier.weight(1f))

        PillButton(
            onClick = {
                if (!notifGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                if (!exactAlarmGranted) openExactAlarmSettings(context)
                if (notifGranted && exactAlarmGranted) onNext()
            },
            icon = Icons.Filled.Check,
            label = if (notifGranted && exactAlarmGranted) "Continuar" else "Otorgar permisos",
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.Center,
        ) {
            TextButton(onClick = onNext) {
                Text(
                    "Después",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun HyperOsSlide(
    onNext: () -> Unit,
    viewModel: HyperOsPermissionsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current
    var lastTouchedUnverifiable by remember { mutableStateOf<MissingPermission?>(null) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refresh()
                // Si el user volvió de Settings tras tocar un permiso unverifiable,
                // se asume que lo configuró y se marca como acknowledged.
                lastTouchedUnverifiable?.let { perm ->
                    viewModel.acknowledgeUnverifiable(perm)
                    lastTouchedUnverifiable = null
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Solo permisos HyperOS-específicos. EXACT_ALARM y POST_NOTIFICATIONS están en el slide anterior.
    val hyperOsPerms = remember {
        listOf(
            MissingPermission.BATTERY_OPTIMIZATION,
            MissingPermission.OVERLAY,
            MissingPermission.FULL_SCREEN_INTENT,
            MissingPermission.AUTOSTART_HYPEROS,
            MissingPermission.LOCK_SCREEN_HYPEROS,
            MissingPermission.BACKGROUND_POPUP_HYPEROS,
        )
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 28.dp)) {
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Configura HyperOS",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Xiaomi hiberna las apps en segundo plano. Toca cada item para configurarlo.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(20.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(hyperOsPerms, key = { it.name }) { perm ->
                val granted = when (perm.severity) {
                    MissingPermission.Severity.CRITICAL ->
                        state.verifiable[perm] == true
                    MissingPermission.Severity.CRITICAL_UNVERIFIABLE ->
                        state.acknowledgedUnverifiable.contains(perm)
                }
                HyperOsPermTile(
                    perm = perm,
                    granted = granted,
                    onTap = {
                        if (granted) return@HyperOsPermTile
                        if (perm.severity == MissingPermission.Severity.CRITICAL_UNVERIFIABLE) {
                            lastTouchedUnverifiable = perm
                        }
                        runCatching { context.startActivity(viewModel.deepLinkFor(perm)) }
                    },
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        val allGranted = hyperOsPerms.all { perm ->
            when (perm.severity) {
                MissingPermission.Severity.CRITICAL -> state.verifiable[perm] == true
                MissingPermission.Severity.CRITICAL_UNVERIFIABLE -> state.acknowledgedUnverifiable.contains(perm)
            }
        }
        PillButton(
            onClick = onNext,
            icon = if (allGranted) Icons.Filled.Check else Icons.AutoMirrored.Filled.ArrowForward,
            label = if (allGranted) "Continuar" else "Continuar de todas formas",
        )
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun HyperOsPermTile(
    perm: MissingPermission,
    granted: Boolean,
    onTap: () -> Unit,
) {
    val icon = iconForHyperOsPerm(perm)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !granted, onClick = onTap),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (granted) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.secondaryContainer
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (granted) Icons.Filled.Check else icon,
                    contentDescription = null,
                    tint = if (granted) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = perm.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = if (granted) "Concedido"
                    else if (perm.severity == MissingPermission.Severity.CRITICAL_UNVERIFIABLE)
                        "Toca para configurar (no verificable)"
                    else "Toca para configurar",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (granted) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (!granted) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

private fun iconForHyperOsPerm(perm: MissingPermission): ImageVector = when (perm) {
    MissingPermission.BATTERY_OPTIMIZATION -> Icons.Filled.BatterySaver
    MissingPermission.OVERLAY -> Icons.Filled.Layers
    MissingPermission.FULL_SCREEN_INTENT -> Icons.Filled.Fullscreen
    MissingPermission.AUTOSTART_HYPEROS -> Icons.Filled.RestartAlt
    MissingPermission.LOCK_SCREEN_HYPEROS -> Icons.Filled.LockOpen
    MissingPermission.BACKGROUND_POPUP_HYPEROS -> Icons.Filled.PictureInPicture
    else -> Icons.Filled.Settings
}

@Composable
private fun StartSmallSlide(onFinish: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.weight(1f))
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.WbTwilight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(42.dp),
            )
        }
        Spacer(Modifier.height(26.dp))
        Text(
            text = "Empieza con poco",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(14.dp))
        Text(
            text = buildAnnotatedString {
                append("Hoy concéntrate solo en la ")
                withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)) {
                    append("rutina matutina")
                }
                append(". Cuando se sienta natural, el resto del día se irá sumando solo.")
            },
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
        Spacer(Modifier.height(22.dp))
        // Chip "Sin rachas. Sin culpa. A tu ritmo."
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                Icons.Filled.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = "Sin rachas. Sin culpa. A tu ritmo.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.weight(1f))
        PillButton(onClick = onFinish, icon = Icons.Filled.CheckCircle, label = "Entendido, empezar")
        Spacer(Modifier.height(12.dp))
    }
}

// ── Componentes reusables ──────────────────────────────────────────────

@Composable
private fun BrandMark(size: androidx.compose.ui.unit.Dp, cornerRadius: androidx.compose.ui.unit.Dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(MaterialTheme.colorScheme.primary),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Filled.AutoAwesome,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(size * 0.45f),
        )
    }
}

@Composable
private fun PillButton(onClick: () -> Unit, icon: ImageVector, label: String) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(64.dp),
        shape = RoundedCornerShape(999.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
    ) {
        Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Text(
            label,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun PermItemTile(
    icon: ImageVector,
    title: String,
    body: String,
    granted: Boolean,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (granted) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.secondaryContainer
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (granted) Icons.Filled.Check else icon,
                    contentDescription = null,
                    tint = if (granted) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(24.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (granted) "Concedido" else body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (granted) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun HyperOsItemTile(icon: ImageVector, title: String, body: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(24.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

// ── Helpers ───────────────────────────────────────────────────────────

@Composable
private fun rememberNotificationsGranted(context: Context): Boolean =
    rememberPermissionState(context) { checkNotificationsGranted(context) }

@Composable
private fun rememberExactAlarmsGranted(context: Context): Boolean =
    rememberPermissionState(context) { checkExactAlarmsGranted(context) }

@Composable
private fun rememberPermissionState(context: Context, check: () -> Boolean): Boolean {
    var granted by remember { mutableStateOf(check()) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) granted = check()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    return granted
}

private fun checkNotificationsGranted(context: Context): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
    } else {
        NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

private fun checkExactAlarmsGranted(context: Context): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() == true
    } else true

private fun openExactAlarmSettings(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }
}

// Helper para letterSpacing en sp
private fun Float.sp() = androidx.compose.ui.unit.TextUnit(this, androidx.compose.ui.unit.TextUnitType.Sp)
private fun Double.sp() = androidx.compose.ui.unit.TextUnit(this.toFloat(), androidx.compose.ui.unit.TextUnitType.Sp)

// Helper to silence unused warning
@Suppress("unused") private val _refColor = Color.Unspecified
@Suppress("unused") private val _refSunny = Icons.Filled.WbSunny
