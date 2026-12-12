package com.jazcorona.momento.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.jazcorona.momento.MomentoApp
import com.jazcorona.momento.R
import com.jazcorona.momento.data.Duration
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun CameraScreen(app: MomentoApp, openedAt: () -> Long, launchId: Int, onOpenMoments: () -> Unit) {
    val context = LocalContext.current
    var granted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    LaunchedEffect(Unit) { if (!granted) launcher.launch(Manifest.permission.CAMERA) }

    Box(Modifier.fillMaxSize().background(MomentoColors.Carbon)) {
        if (granted) {
            CameraContent(app, openedAt, launchId, onOpenMoments)
        } else {
            Column(
                Modifier.align(Alignment.Center).padding(36.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(stringResource(R.string.momento_permission_title), color = MomentoColors.Porcelain, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.momento_permission_reason), color = MomentoColors.Mist, fontSize = 15.sp, textAlign = TextAlign.Center)
                Spacer(Modifier.height(24.dp))
                GlassPill(
                    stringResource(R.string.momento_permission_allow),
                    color = MomentoColors.Carbon,
                    background = MomentoColors.Porcelain,
                    onClick = { launcher.launch(Manifest.permission.CAMERA) },
                )
            }
        }
    }
}

@Composable
private fun CameraContent(app: MomentoApp, openedAt: () -> Long, launchId: Int, onOpenMoments: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val repo = app.repository

    var duration by remember(launchId) { mutableStateOf(app.prefs.defaultDuration) }
    var lensFacing by remember { mutableStateOf(CameraSelector.LENS_FACING_BACK) }
    var flash by remember { mutableStateOf(ImageCapture.FLASH_MODE_OFF) }
    var toast by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    val now = rememberNow()
    val all by remember { repo.observeActive(System.currentTimeMillis()) }.collectAsState(initial = emptyList())
    val latest = all.firstOrNull { it.expiresAt > now }

    val previewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.PERFORMANCE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }
    val imageCapture = remember(lensFacing) {
        ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY).build()
    }
    imageCapture.flashMode = flash

    // En modo PERFORMANCE, STREAMING puede llegar antes de la primera imagen visible: es una aproximación.
    DisposableEffect(previewView, lifecycleOwner) {
        var logged = false
        val observer = androidx.lifecycle.Observer<PreviewView.StreamState> { state ->
            if (state == PreviewView.StreamState.STREAMING && !logged) {
                logged = true
                repo.events.log("viewfinder_streaming", durationMs = SystemClock.elapsedRealtime() - openedAt())
            }
        }
        previewView.previewStreamState.observe(lifecycleOwner, observer)
        onDispose { previewView.previewStreamState.removeObserver(observer) }
    }

    DisposableEffect(lensFacing, lifecycleOwner) {
        val future = ProcessCameraProvider.getInstance(context)
        var provider: ProcessCameraProvider? = null
        future.addListener({
            provider = future.get().also { p ->
                val preview = Preview.Builder().build().also { it.surfaceProvider = previewView.surfaceProvider }
                val selector = CameraSelector.Builder().requireLensFacing(lensFacing).build()
                p.unbindAll()
                try {
                    p.bindToLifecycle(lifecycleOwner, selector, preview, imageCapture)
                } catch (e: Exception) {
                    repo.events.log("camera_bind_failed", e.javaClass.simpleName)
                    toast = context.getString(R.string.momento_camera_error)
                }
            }
        }, ContextCompat.getMainExecutor(context))
        onDispose { provider?.unbindAll() }
    }

    LaunchedEffect(toast) {
        if (toast != null) {
            delay(2600)
            toast = null
        }
    }

    fun capture() {
        if (busy) return
        busy = true
        val started = SystemClock.elapsedRealtime()
        val target = repo.newCaptureTarget()
        imageCapture.takePicture(
            ImageCapture.OutputFileOptions.Builder(target).build(),
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    scope.launch {
                        try {
                            val m = repo.commitCapture(target, duration.millis)
                            repo.events.log("capture", duration.name, SystemClock.elapsedRealtime() - started)
                            // La confirmación solo llega tras escritura + inserción.
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            toast = context.getString(R.string.momento_capture_success, expiryPhrase(context, m.expiresAt))
                        } catch (e: Exception) {
                            target.delete()
                            repo.events.log("capture_failed", e.javaClass.simpleName)
                            toast = context.getString(R.string.momento_capture_failed)
                        } finally {
                            busy = false
                        }
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    target.delete()
                    repo.events.log("capture_failed", "code_${exception.imageCaptureError}")
                    toast = context.getString(
                        if (exception.imageCaptureError == ImageCapture.ERROR_FILE_IO) R.string.momento_storage_full
                        else R.string.momento_capture_failed,
                    )
                    busy = false
                }
            },
        )
    }

    Column(Modifier.fillMaxSize()) {
        // Visor protagonista
        Box(Modifier.fillMaxWidth().weight(1f).background(Color.Black)) {
            AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())

            Row(
                Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val (flashIcon, flashLabel) = when (flash) {
                    ImageCapture.FLASH_MODE_ON -> R.drawable.ic_flash_on to R.string.momento_flash_auto
                    ImageCapture.FLASH_MODE_AUTO -> R.drawable.ic_flash_auto to R.string.momento_flash_off
                    else -> R.drawable.ic_flash_off to R.string.momento_flash_on
                }
                CircleIconButton(
                    flashIcon,
                    stringResource(flashLabel),
                    onClick = {
                        flash = when (flash) {
                            ImageCapture.FLASH_MODE_OFF -> ImageCapture.FLASH_MODE_ON
                            ImageCapture.FLASH_MODE_ON -> ImageCapture.FLASH_MODE_AUTO
                            else -> ImageCapture.FLASH_MODE_OFF
                        }
                    },
                    tint = if (flash == ImageCapture.FLASH_MODE_OFF) MomentoColors.Porcelain else MomentoColors.Sand,
                )
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    GlassPill(
                        stringResource(R.string.momento_camera_expires_in, stringResource(duration.shortLabel)),
                        icon = R.drawable.ic_clock,
                    )
                }
                CircleIconButton(R.drawable.ic_grid, stringResource(R.string.momento_camera_gallery), onClick = onOpenMoments)
            }

            Toast(toast, Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp, start = 24.dp, end = 24.dp))
        }

        // Panel inferior: dial de tiempo + controles
        Column(
            Modifier.fillMaxWidth().background(MomentoColors.Carbon).navigationBarsPadding().padding(top = 14.dp, bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            TimeDial(duration) {
                if (it != duration) {
                    duration = it
                    app.prefs.defaultDuration = it
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    repo.events.log("duration_changed", it.name)
                }
            }
            Spacer(Modifier.height(18.dp))
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 32.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(
                    Modifier.size(52.dp).clip(RoundedCornerShape(10.dp)).background(MomentoColors.Graphite)
                        .clickable(onClick = onOpenMoments)
                        .semantics { contentDescription = context.getString(R.string.momento_camera_gallery) },
                ) {
                    if (latest != null) {
                        AsyncImage(
                            model = repo.fileOf(latest),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }

                Shutter(enabled = !busy, onClick = ::capture)

                CircleIconButton(
                    R.drawable.ic_action_flip,
                    stringResource(R.string.momento_camera_switch),
                    size = 52.dp,
                    background = MomentoColors.Graphite,
                    onClick = {
                        lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK)
                            CameraSelector.LENS_FACING_FRONT else CameraSelector.LENS_FACING_BACK
                    },
                )
            }
        }
    }
}

@Composable
private fun Shutter(enabled: Boolean, onClick: () -> Unit) {
    val takeLabel = stringResource(R.string.momento_camera_take)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.9f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessHigh),
        label = "shutter",
    )
    Box(
        Modifier.size(78.dp).border(3.5.dp, MomentoColors.Porcelain, CircleShape).padding(6.dp)
            .semantics { contentDescription = takeLabel; role = Role.Button },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.fillMaxSize().scale(scale).clip(CircleShape)
                .background(if (enabled) MomentoColors.Porcelain else MomentoColors.Porcelain.copy(alpha = 0.5f))
                .clickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = onClick),
        )
    }
}

/**
 * Dial de tiempo, la identidad de Momento: una escala que se desliza como el anillo de una cámara.
 * Toca un plazo o arrastra; al soltar se ajusta al más cercano.
 */
@Composable
private fun TimeDial(selected: Duration, onSelect: (Duration) -> Unit) {
    val entries = Duration.entries
    val index = entries.indexOf(selected)
    val density = LocalDensity.current

    BoxWithConstraints(Modifier.fillMaxWidth().height(58.dp)) {
        val spacingPx = with(density) { (maxWidth / 3.1f).toPx() }
        var drag by remember { mutableFloatStateOf(0f) }
        val target = -index * spacingPx
        val offset by animateFloatAsState(
            target + drag,
            spring(dampingRatio = 0.85f, stiffness = if (drag != 0f) Spring.StiffnessHigh else Spring.StiffnessMediumLow),
            label = "dial",
        )

        Box(
            Modifier.fillMaxSize().pointerInput(index) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        val next = (-(target + drag) / spacingPx).roundToInt().coerceIn(0, entries.lastIndex)
                        drag = 0f
                        onSelect(entries[next])
                    },
                    onDragCancel = { drag = 0f },
                ) { change, dx ->
                    change.consume()
                    // El total (target + drag) se queda entre el primer y el último plazo, con un poco de rebote.
                    val min = -entries.lastIndex * spacingPx - spacingPx * 0.3f - target
                    val max = spacingPx * 0.3f - target
                    drag = (drag + dx).coerceIn(min, max)
                }
            },
        ) {
            entries.forEachIndexed { i, d ->
                val x = i * spacingPx + offset
                val isSel = i == index
                val fade = (1f - abs(x) / (spacingPx * 2.2f)).coerceIn(0.25f, 1f)
                Text(
                    stringResource(d.shortLabel),
                    color = if (isSel) MomentoColors.Sand else MomentoColors.Mist,
                    fontSize = if (isSel) 16.sp else 14.sp,
                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset { IntOffset(x.roundToInt(), 0) }
                        .alpha(fade)
                        .clickable { onSelect(d) }
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                )
            }

            Canvas(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(20.dp)) {
                val center = size.width / 2
                val step = spacingPx / 10f
                val first = -40
                val last = entries.lastIndex * 10 + 40
                for (k in first..last) {
                    val x = center + k * step + offset
                    if (x < 0f || x > size.width) continue
                    val major = k % 10 == 0 && k >= 0 && k <= entries.lastIndex * 10
                    val h = if (major) size.height * 0.75f else size.height * 0.4f
                    val edgeFade = (1f - abs(x - center) / center).coerceIn(0f, 1f)
                    drawLine(
                        color = MomentoColors.Mist.copy(alpha = (if (major) 0.8f else 0.4f) * edgeFade),
                        start = Offset(x, size.height - h),
                        end = Offset(x, size.height),
                        strokeWidth = with(density) { 1.dp.toPx() },
                    )
                }
                drawLine(
                    color = MomentoColors.Sand,
                    start = Offset(center, 0f),
                    end = Offset(center, size.height),
                    strokeWidth = with(density) { 2.dp.toPx() },
                    cap = StrokeCap.Round,
                )
            }
        }
    }
}
