package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import android.net.Uri
import android.provider.Settings
import android.util.Log
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.TorchState
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.model.DietaryProfile
import java.util.Locale
import kotlinx.coroutines.delay

private const val TAG = "CameraScannerScreen"

internal fun computeClampedZoomRatio(
    currentZoom: Float,
    scaleFactor: Float,
    minZoom: Float,
    maxZoom: Float
): Float {
    val safeMin = minZoom.coerceAtLeast(0.5f)
    val safeMax = maxZoom.coerceAtLeast(safeMin)
    val safeScale = if (scaleFactor.isFinite() && scaleFactor > 0f) scaleFactor else 1f
    val baseZoom = if (currentZoom.isFinite() && currentZoom > 0f) currentZoom else safeMin
    return (baseZoom * safeScale).coerceIn(safeMin, safeMax)
}

internal fun formatZoomRatioLabel(zoomRatio: Float): String {
    val rounded = (zoomRatio * 10f).toInt() / 10f
    return String.format(Locale.US, "%.1f×", rounded)
}

@Composable
fun CameraScannerScreen(
    onBitmapCaptured: (Bitmap) -> Unit,
    onTrySampleMenu: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    dietaryProfile: DietaryProfile = DietaryProfile(),
    onOpenDietarySettings: (() -> Unit)? = null
) {
    BackHandler(onBack = onClose)

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionDeniedOnce by remember { mutableStateOf(false) }

    // Re-check camera permission when returning from system Settings
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasCameraPermission = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.CAMERA
                ) == PackageManager.PERMISSION_GRANTED
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (!granted) permissionDeniedOnce = true
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    if (!hasCameraPermission) {
        CameraPermissionFallback(
            permissionDeniedOnce = permissionDeniedOnce,
            onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
            onOpenAppSettings = {
                val settingsIntent = Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", context.packageName, null)
                ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                try {
                    context.startActivity(settingsIntent)
                } catch (_: Exception) {
                }
            },
            onTrySampleMenu = onTrySampleMenu,
            onClose = onClose,
            modifier = modifier
        )
    } else {
        LiveMenuCameraView(
            onBitmapCaptured = onBitmapCaptured,
            onClose = onClose,
            dietaryProfile = dietaryProfile,
            onOpenDietarySettings = onOpenDietarySettings,
            modifier = modifier
        )
    }
}

@Composable
private fun CameraPermissionFallback(
    permissionDeniedOnce: Boolean,
    onRequestPermission: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onTrySampleMenu: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(28.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer)
            ) {
                Icon(
                    imageVector = Icons.Filled.CameraAlt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(34.dp)
                )
            }
            Spacer(Modifier.height(20.dp))
            Text(
                text = stringResource(R.string.camera_permission_title),
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.camera_permission_rationale),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = onRequestPermission,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("grant_camera_permission_button")
            ) {
                Text(stringResource(R.string.camera_permission_grant))
            }
            if (permissionDeniedOnce) {
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onOpenAppSettings,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_camera_settings_button")
                ) {
                    Text("Open App Settings")
                }
            }
            Spacer(Modifier.height(10.dp))
            FilledTonalButton(
                onClick = onTrySampleMenu,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("camera_fallback_sample_button")
            ) {
                Icon(Icons.Filled.RestaurantMenu, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(8.dp))
                Text(stringResource(R.string.camera_try_sample))
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = onClose,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("cancel_camera_permission_button")
            ) {
                Text(stringResource(R.string.action_back))
            }
        }
    }
}

@SuppressLint("ClickableViewAccessibility")
@Composable
private fun LiveMenuCameraView(
    onBitmapCaptured: (Bitmap) -> Unit,
    onClose: () -> Unit,
    dietaryProfile: DietaryProfile,
    onOpenDietarySettings: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current

    var torchEnabled by remember { mutableStateOf(false) }
    var hasFlashUnit by remember { mutableStateOf(false) }
    var isCapturing by remember { mutableStateOf(false) }
    var isDisposed by remember { mutableStateOf(false) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var transientHint by remember { mutableStateOf<String?>(null) }

    // CameraX pinch-to-zoom & tap-to-focus state
    var zoomRatio by remember { mutableFloatStateOf(1f) }
    var minZoomRatio by remember { mutableFloatStateOf(1f) }
    var maxZoomRatio by remember { mutableFloatStateOf(1f) }
    var isZoomHudVisible by remember { mutableStateOf(false) }
    var zoomHudPulse by remember { mutableStateOf(0) }
    var focusTapOffset by remember { mutableStateOf<Offset?>(null) }

    var cameraRef by remember { mutableStateOf<Camera?>(null) }
    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()
    }
    var cameraProviderRef by remember { mutableStateOf<ProcessCameraProvider?>(null) }

    val applyZoomRatio: (Float) -> Unit = { desired ->
        val cam = cameraRef
        if (cam != null) {
            val state = cam.cameraInfo.zoomState.value
            val minZ = state?.minZoomRatio ?: minZoomRatio
            val maxZ = state?.maxZoomRatio ?: maxZoomRatio
            val clamped = desired.coerceIn(minZ, maxZ)
            cam.cameraControl.setZoomRatio(clamped)
            zoomRatio = clamped
            isZoomHudVisible = true
            zoomHudPulse++
        }
    }

    LaunchedEffect(zoomHudPulse) {
        if (zoomHudPulse > 0) {
            delay(1400L)
            isZoomHudVisible = false
        }
    }

    LaunchedEffect(focusTapOffset) {
        if (focusTapOffset != null) {
            delay(850L)
            focusTapOffset = null
        }
    }

    LaunchedEffect(transientHint) {
        if (transientHint != null) {
            delay(2200L)
            transientHint = null
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "camera_reticle")
    val reticleAlpha by infiniteTransition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "reticle_alpha"
    )
    val scanBeamFrac by infiniteTransition.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "camera_scan_beam"
    )

    DisposableEffect(Unit) {
        onDispose {
            isDisposed = true
            try {
                cameraRef?.cameraControl?.enableTorch(false)
            } catch (_: Exception) {
            }
            cameraProviderRef?.unbindAll()
        }
    }

    val zoomPresets = remember(minZoomRatio, maxZoomRatio) {
        if (maxZoomRatio <= 1.15f) {
            emptyList()
        } else {
            buildList {
                add(1f)
                if (maxZoomRatio >= 2f) add(2f)
                if (maxZoomRatio >= 3f) add(3f)
                if (maxZoomRatio >= 5f) add(5f)
            }
        }
    }

    val flashlightUnavailableMsg = stringResource(R.string.camera_flashlight_unavailable)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        AndroidView(
            factory = { ctx ->
                val previewView = PreviewView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                }

                // Native ScaleGestureDetector on PreviewView for smooth pinch-to-zoom
                val scaleGestureDetector = ScaleGestureDetector(
                    ctx,
                    object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
                        override fun onScale(detector: ScaleGestureDetector): Boolean {
                            val cam = cameraRef ?: return false
                            val state = cam.cameraInfo.zoomState.value
                            val current = state?.zoomRatio ?: zoomRatio
                            val minZ = state?.minZoomRatio ?: minZoomRatio
                            val maxZ = state?.maxZoomRatio ?: maxZoomRatio
                            if (maxZ <= minZ) return false
                            val nextZoom = computeClampedZoomRatio(
                                currentZoom = current,
                                scaleFactor = detector.scaleFactor,
                                minZoom = minZ,
                                maxZoom = maxZ
                            )
                            cam.cameraControl.setZoomRatio(nextZoom)
                            zoomRatio = nextZoom
                            isZoomHudVisible = true
                            zoomHudPulse++
                            return true
                        }
                    }
                )

                var wasScaling = false
                previewView.setOnTouchListener { view, event ->
                    scaleGestureDetector.onTouchEvent(event)
                    if (scaleGestureDetector.isInProgress) {
                        wasScaling = true
                        return@setOnTouchListener true
                    }
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN -> {
                            wasScaling = false
                            true
                        }
                        MotionEvent.ACTION_UP -> {
                            if (!wasScaling) {
                                view.performClick()
                                val cam = cameraRef
                                if (cam != null) {
                                    val point = previewView.meteringPointFactory.createPoint(event.x, event.y)
                                    val action = FocusMeteringAction.Builder(point).build()
                                    cam.cameraControl.startFocusAndMetering(action)
                                    focusTapOffset = Offset(event.x, event.y)
                                }
                            }
                            wasScaling = false
                            true
                        }
                        else -> true
                    }
                }

                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                cameraProviderFuture.addListener({
                    if (isDisposed) return@addListener
                    try {
                        val cameraProvider = cameraProviderFuture.get()
                        if (isDisposed) return@addListener
                        cameraProviderRef = cameraProvider
                        val selector = when {
                            cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) -> CameraSelector.DEFAULT_BACK_CAMERA
                            cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) -> CameraSelector.DEFAULT_FRONT_CAMERA
                            else -> null
                        }
                        if (selector == null) {
                            cameraError = "No camera sensor detected on this device. Go back and use Import Photo or Sample Menu."
                            return@addListener
                        }
                        val preview = Preview.Builder().build().also {
                            it.surfaceProvider = previewView.surfaceProvider
                        }
                        cameraProvider.unbindAll()
                        val boundCamera = cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            selector,
                            preview,
                            imageCapture
                        )
                        cameraRef = boundCamera
                        hasFlashUnit = boundCamera.cameraInfo.hasFlashUnit()

                        // Keep UI synced with live hardware TorchState and ZoomState
                        boundCamera.cameraInfo.torchState.observe(lifecycleOwner) { state ->
                            torchEnabled = state == TorchState.ON
                        }
                        boundCamera.cameraInfo.zoomState.observe(lifecycleOwner) { state ->
                            if (state != null) {
                                zoomRatio = state.zoomRatio
                                minZoomRatio = state.minZoomRatio
                                maxZoomRatio = state.maxZoomRatio
                            }
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "CameraX bind failed", e)
                        cameraError = "Camera unavailable on this device. Go back and use Import Photo or Sample Menu."
                    }
                }, ContextCompat.getMainExecutor(ctx))
                previewView
            },
            modifier = Modifier
                .fillMaxSize()
                .testTag("camera_preview_view")
        )

        // Animated framing corner brackets, scanning beam, and tap-to-focus reticle
        Canvas(modifier = Modifier.fillMaxSize()) {
            val frameWidth = size.width * 0.82f
            val frameHeight = size.height * 0.52f
            val left = (size.width - frameWidth) / 2f
            val top = (size.height - frameHeight) / 2f
            val right = left + frameWidth
            val bottom = top + frameHeight
            val cornerLen = 36.dp.toPx()
            val stroke = 3.5.dp.toPx()
            val bracketColor = Color(0xFFF3B85A).copy(alpha = reticleAlpha)

            // Top-Left
            drawLine(bracketColor, Offset(left, top), Offset(left + cornerLen, top), stroke, StrokeCap.Round)
            drawLine(bracketColor, Offset(left, top), Offset(left, top + cornerLen), stroke, StrokeCap.Round)
            // Top-Right
            drawLine(bracketColor, Offset(right, top), Offset(right - cornerLen, top), stroke, StrokeCap.Round)
            drawLine(bracketColor, Offset(right, top), Offset(right, top + cornerLen), stroke, StrokeCap.Round)
            // Bottom-Left
            drawLine(bracketColor, Offset(left, bottom), Offset(left + cornerLen, bottom), stroke, StrokeCap.Round)
            drawLine(bracketColor, Offset(left, bottom), Offset(left, bottom - cornerLen), stroke, StrokeCap.Round)
            // Bottom-Right
            drawLine(bracketColor, Offset(right, bottom), Offset(right - cornerLen, bottom), stroke, StrokeCap.Round)
            drawLine(bracketColor, Offset(right, bottom), Offset(right, bottom - cornerLen), stroke, StrokeCap.Round)

            // Subtle gold scanning sweep inside the viewfinder
            val beamY = top + frameHeight * scanBeamFrac
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, Color(0x88F3B85A), Color.Transparent),
                    startX = left + 12.dp.toPx(),
                    endX = right - 12.dp.toPx()
                ),
                start = Offset(left + 12.dp.toPx(), beamY),
                end = Offset(right - 12.dp.toPx(), beamY),
                strokeWidth = 2.dp.toPx()
            )

            // Tap-to-focus feedback ring
            focusTapOffset?.let { tap ->
                drawCircle(
                    color = Color(0xFFF3B85A),
                    radius = 30.dp.toPx(),
                    center = tap,
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }

        // Top Bar: Back + Status Pill + Live Zoom Badge
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color(0x88000000))
                    .testTag("camera_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                    tint = Color.White
                )
            }

            Surface(
                color = if (torchEnabled) Color(0xDD3A2A10) else Color(0x99000000),
                contentColor = if (torchEnabled) Color(0xFFF3B85A) else Color.White,
                border = if (torchEnabled) BorderStroke(1.dp, Color(0xFFF3B85A)) else null,
                shape = RoundedCornerShape(100.dp)
            ) {
                Text(
                    text = stringResource(
                        if (torchEnabled) R.string.camera_status_torch_on else R.string.camera_status_frame
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }

            Surface(
                onClick = { if (zoomRatio > 1.05f) applyZoomRatio(1f) },
                color = if (zoomRatio > 1.05f) Color(0xCCF3B85A) else Color(0x88000000),
                contentColor = if (zoomRatio > 1.05f) Color(0xFF1A1410) else Color.White,
                shape = RoundedCornerShape(100.dp),
                modifier = Modifier.testTag("camera_zoom_badge")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.ZoomIn,
                        contentDescription = "Current zoom level",
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = formatZoomRatioLabel(zoomRatio),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }

        // Live Pinch-to-Zoom Floating HUD pill (appears during pinch gestures)
        AnimatedVisibility(
            visible = isZoomHudVisible && cameraError == null,
            enter = fadeIn(tween(120)),
            exit = fadeOut(tween(260)),
            modifier = Modifier
                .align(Alignment.Center)
                .testTag("camera_zoom_hud")
        ) {
            Surface(
                color = Color(0xCC16120F),
                contentColor = Color(0xFFF3B85A),
                shape = RoundedCornerShape(100.dp),
                border = BorderStroke(1.dp, Color(0x88F3B85A))
            ) {
                Text(
                    text = "Zoom ${formatZoomRatioLabel(zoomRatio)}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                )
            }
        }

        // Transient status feedback pill (e.g., no flash unit on device)
        AnimatedVisibility(
            visible = transientHint != null && cameraError == null,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(250)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(top = 72.dp, start = 24.dp, end = 24.dp)
        ) {
            Surface(
                color = Color(0xDD1E1B18),
                contentColor = Color.White,
                shape = RoundedCornerShape(100.dp),
                border = BorderStroke(1.dp, Color(0x55FFFFFF))
            ) {
                Text(
                    text = transientHint.orEmpty(),
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }
        }

        if (cameraError != null) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
            ) {
                Text(
                    text = cameraError.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }

        // Bottom Controls: Active Dietary Shield Pill + Quick Zoom Presets + Shutter + Animated Flashlight FAB
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(bottom = 24.dp)
        ) {
            if (onOpenDietarySettings != null && cameraError == null) {
                val defaultShieldLabel = stringResource(R.string.camera_set_shield)
                val activeRulesSummary = remember(dietaryProfile, defaultShieldLabel) {
                    val labels = dietaryProfile.restrictions.map { it.label } + dietaryProfile.customAllergens.sorted()
                    when {
                        labels.isEmpty() -> defaultShieldLabel
                        labels.size <= 2 -> labels.joinToString(" · ")
                        else -> "${labels.take(2).joinToString(" · ")} +${labels.size - 2}"
                    }
                }
                Surface(
                    onClick = onOpenDietarySettings,
                    color = if (dietaryProfile.hasActiveRules) Color(0xCC243B2E) else Color(0x991C1917),
                    contentColor = if (dietaryProfile.hasActiveRules) Color(0xFFCFF6DF) else Color.White,
                    border = BorderStroke(
                        1.dp,
                        if (dietaryProfile.hasActiveRules) Color(0xFF7BE0A8) else Color(0x44FFFFFF)
                    ),
                    shape = RoundedCornerShape(100.dp),
                    modifier = Modifier
                        .padding(bottom = 10.dp, start = 24.dp, end = 24.dp)
                        .testTag("camera_dietary_shield_pill")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.HealthAndSafety,
                            contentDescription = "Configure dietary allergen shield",
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = activeRulesSummary,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (zoomPresets.isNotEmpty() && cameraError == null) {
                Surface(
                    color = Color(0x88000000),
                    shape = RoundedCornerShape(100.dp),
                    modifier = Modifier.padding(bottom = 10.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        zoomPresets.forEach { preset ->
                            val isSelected = kotlin.math.abs(zoomRatio - preset) < 0.35f
                            Surface(
                                onClick = { applyZoomRatio(preset) },
                                color = if (isSelected) Color(0xFFF3B85A) else Color.Transparent,
                                contentColor = if (isSelected) Color(0xFF1A1410) else Color.White,
                                shape = CircleShape,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(40.dp)
                                    .testTag("camera_zoom_preset_${preset.toInt()}x")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${preset.toInt()}×",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Text(
                text = stringResource(R.string.camera_pinch_zoom_hint),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.88f)
            )
            Spacer(Modifier.height(14.dp))

            val fabContainerColor by animateColorAsState(
                targetValue = when {
                    torchEnabled -> Color(0xFFF3B85A)
                    hasFlashUnit -> Color(0xDD23201D)
                    else -> Color(0x8823201D)
                },
                animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                label = "flashlight_fab_bg"
            )
            val fabContentColor by animateColorAsState(
                targetValue = when {
                    torchEnabled -> Color(0xFF1A1410)
                    hasFlashUnit -> Color.White
                    else -> Color.White.copy(alpha = 0.45f)
                },
                animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                label = "flashlight_fab_fg"
            )
            val torchScale by animateFloatAsState(
                targetValue = if (torchEnabled) 1.08f else 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "flashlight_fab_scale"
            )
            val torchIconRotation by animateFloatAsState(
                targetValue = if (torchEnabled) 0f else -20f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "flashlight_icon_rotation"
            )
            val torchGlowPulse by infiniteTransition.animateFloat(
                initialValue = 0.85f,
                targetValue = 1.24f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 1050, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "flashlight_glow_pulse"
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 480.dp)
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left balance spacer matching the 68.dp torch container so shutter stays dead-center
                Spacer(modifier = Modifier.width(68.dp))

                // Center Shutter Button
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(78.dp)
                        .clip(CircleShape)
                        .border(4.dp, Color.White, CircleShape)
                        .padding(6.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFC2492B))
                        .clickable(enabled = !isCapturing && cameraError == null) {
                            isCapturing = true
                            imageCapture.takePicture(
                                ContextCompat.getMainExecutor(context),
                                object : ImageCapture.OnImageCapturedCallback() {
                                    override fun onCaptureSuccess(image: ImageProxy) {
                                        val rotated = image.toRotatedBitmap()
                                        image.close()
                                        isCapturing = false
                                        if (rotated != null) {
                                            onBitmapCaptured(rotated)
                                        } else {
                                            cameraError = "Failed to capture image frame. Please try again."
                                        }
                                    }

                                    override fun onError(exception: ImageCaptureException) {
                                        Log.e(TAG, "Capture failed", exception)
                                        isCapturing = false
                                        cameraError = "Capture failed: ${exception.localizedMessage}"
                                    }
                                }
                            )
                        }
                        .testTag("camera_shutter_button")
                ) {
                    if (isCapturing) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(28.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.CameraAlt,
                            contentDescription = "Capture menu photo",
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }

                // Right Material 3 FloatingActionButton for Flashlight / Torch Toggle with Icon State Animation
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.width(68.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(66.dp)
                    ) {
                        if (torchEnabled) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val radius = (size.minDimension / 2f) * torchGlowPulse
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            Color(0x88F3B85A),
                                            Color(0x22F3B85A),
                                            Color.Transparent
                                        ),
                                        radius = radius
                                    ),
                                    radius = radius
                                )
                            }
                        }

                        FloatingActionButton(
                            onClick = {
                                val cam = cameraRef
                                if (cam == null || !cam.cameraInfo.hasFlashUnit()) {
                                    transientHint = flashlightUnavailableMsg
                                    return@FloatingActionButton
                                }
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                val next = !torchEnabled
                                torchEnabled = next
                                cam.cameraControl.enableTorch(next)
                            },
                            shape = CircleShape,
                            containerColor = fabContainerColor,
                            contentColor = fabContentColor,
                            elevation = FloatingActionButtonDefaults.elevation(
                                defaultElevation = if (torchEnabled) 8.dp else 4.dp
                            ),
                            modifier = Modifier
                                .size(56.dp)
                                .graphicsLayer {
                                    scaleX = torchScale
                                    scaleY = torchScale
                                }
                                .then(
                                    if (torchEnabled) {
                                        Modifier.border(2.dp, Color.White.copy(alpha = 0.9f), CircleShape)
                                    } else {
                                        Modifier.border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                                    }
                                )
                                .testTag("camera_torch_button")
                        ) {
                            AnimatedContent(
                                targetState = torchEnabled,
                                transitionSpec = {
                                    (scaleIn(
                                        initialScale = 0.55f,
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessMedium
                                        )
                                    ) + fadeIn(tween(180))) togetherWith
                                        (scaleOut(
                                            targetScale = 0.55f,
                                            animationSpec = tween(140)
                                        ) + fadeOut(tween(140)))
                                },
                                label = "flashlight_icon_state_transition"
                            ) { isTorchOn ->
                                Icon(
                                    imageVector = if (isTorchOn) Icons.Filled.FlashlightOn else Icons.Filled.FlashlightOff,
                                    contentDescription = when {
                                        !hasFlashUnit -> stringResource(R.string.camera_flashlight_unavailable)
                                        isTorchOn -> stringResource(R.string.camera_flashlight_on)
                                        else -> stringResource(R.string.camera_flashlight_off)
                                    },
                                    modifier = Modifier
                                        .size(25.dp)
                                        .graphicsLayer {
                                            rotationZ = torchIconRotation
                                        }
                                )
                            }
                        }
                    }

                    Text(
                        text = stringResource(
                            if (torchEnabled) R.string.camera_light_on else R.string.camera_light_off
                        ),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (torchEnabled) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (torchEnabled) Color(0xFFF3B85A) else Color.White.copy(alpha = 0.78f)
                    )
                }
            }
        }
    }
}

private fun ImageProxy.toRotatedBitmap(): Bitmap? {
    return try {
        val raw = toBitmap()
        val rotation = imageInfo.rotationDegrees
        if (rotation == 0) {
            raw
        } else {
            val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
            Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
        }
    } catch (e: Exception) {
        Log.e(TAG, "Bitmap rotation error", e)
        null
    }
}
