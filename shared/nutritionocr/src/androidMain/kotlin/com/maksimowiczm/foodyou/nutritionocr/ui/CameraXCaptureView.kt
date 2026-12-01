package com.maksimowiczm.foodyou.nutritionocr.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.view.MotionEvent
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.maksimowiczm.foodyou.nutritionocr.engine.MlKitNutritionOcrEngine
import foodyou.app.generated.resources.*
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import org.jetbrains.compose.resources.stringResource

internal val DefaultCameraGuideRect =
    CropRect(left = 0.08f, top = 0.18f, right = 0.92f, bottom = 0.74f)

@Composable
internal fun CameraXCaptureView(
    onImageCaptured: (Bitmap) -> Unit,
    onPickFromGallery: () -> Unit,
    onError: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val captureErrorMessage = stringResource(Res.string.neutral_ocr_error_capture)

    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var camera by remember { mutableStateOf<Camera?>(null) }
    var torchEnabled by remember { mutableStateOf(false) }
    var hasFlash by remember { mutableStateOf(false) }
    var isCapturing by remember { mutableStateOf(false) }

    val previewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    DisposableEffect(lifecycleOwner) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val mainExecutor = ContextCompat.getMainExecutor(context)

        cameraProviderFuture.addListener(
            {
                runCatching {
                    val cameraProvider = cameraProviderFuture.get()
                    val preview =
                        Preview.Builder().build().also {
                            it.surfaceProvider = previewView.surfaceProvider
                        }

                    val capture =
                        ImageCapture.Builder()
                            .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                            .build()

                    cameraProvider.unbindAll()
                    val boundCamera =
                        cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            CameraSelector.DEFAULT_BACK_CAMERA,
                            preview,
                            capture,
                        )

                    imageCapture = capture
                    camera = boundCamera
                    hasFlash = boundCamera.cameraInfo.hasFlashUnit()

                    previewView.setOnTouchListener { view, event ->
                        if (event.action == MotionEvent.ACTION_UP) {
                            val point =
                                previewView.meteringPointFactory.createPoint(event.x, event.y)
                            val action =
                                FocusMeteringAction.Builder(point)
                                    .setAutoCancelDuration(3, TimeUnit.SECONDS)
                                    .build()
                            boundCamera.cameraControl.startFocusAndMetering(action)
                            view.performClick()
                        }
                        true
                    }
                }
            },
            mainExecutor,
        )

        onDispose {
            runCatching { cameraProviderFuture.get().unbindAll() }
            cameraExecutor.shutdown()
        }
    }

    Box(modifier = modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())

        CameraFramingOverlay(guideRect = DefaultCameraGuideRect, modifier = Modifier.fillMaxSize())

        Surface(
            color = Color.Black.copy(alpha = 0.6f),
            shape = RoundedCornerShape(20.dp),
            modifier =
                Modifier.align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 64.dp, start = 24.dp, end = 24.dp),
        ) {
            Text(
                text = stringResource(Res.string.neutral_align_nutrition_table),
                color = Color.White,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }

        Row(
            modifier =
                Modifier.align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 32.dp, vertical = 28.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilledTonalIconButton(
                onClick = onPickFromGallery,
                enabled = !isCapturing,
                modifier = Modifier.size(52.dp),
                colors =
                    IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = Color.Black.copy(alpha = 0.55f),
                        contentColor = Color.White,
                    ),
            ) {
                Icon(
                    imageVector = Icons.Outlined.PhotoLibrary,
                    contentDescription = stringResource(Res.string.action_pick_from_gallery),
                )
            }

            Box(
                modifier =
                    Modifier.size(76.dp)
                        .border(width = 4.dp, color = Color.White, shape = CircleShape)
                        .padding(6.dp),
                contentAlignment = Alignment.Center,
            ) {
                IconButton(
                    onClick = {
                        val capture = imageCapture ?: return@IconButton
                        if (isCapturing) return@IconButton
                        isCapturing = true
                        capture.takePicture(
                            cameraExecutor,
                            object : ImageCapture.OnImageCapturedCallback() {
                                override fun onCaptureSuccess(image: ImageProxy) {
                                    val bitmap =
                                        try {
                                            imageProxyToRotatedBitmap(image)
                                        } finally {
                                            image.close()
                                        }

                                    ContextCompat.getMainExecutor(context).execute {
                                        isCapturing = false
                                        if (bitmap != null) {
                                            onImageCaptured(bitmap)
                                        } else {
                                            onError(captureErrorMessage)
                                        }
                                    }
                                }

                                override fun onError(exception: ImageCaptureException) {
                                    ContextCompat.getMainExecutor(context).execute {
                                        isCapturing = false
                                        onError(captureErrorMessage)
                                    }
                                }
                            },
                        )
                    },
                    enabled = !isCapturing,
                    modifier =
                        Modifier.fillMaxSize().background(Color.White, shape = CircleShape),
                ) {
                    if (isCapturing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(28.dp),
                            strokeWidth = 3.dp,
                            color = Color.Black,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = stringResource(Res.string.action_capture_photo),
                            tint = Color.Black,
                            modifier = Modifier.size(30.dp),
                        )
                    }
                }
            }

            FilledTonalIconButton(
                onClick = {
                    val cam = camera ?: return@FilledTonalIconButton
                    val next = !torchEnabled
                    cam.cameraControl.enableTorch(next)
                    torchEnabled = next
                },
                enabled = hasFlash && !isCapturing,
                modifier = Modifier.size(52.dp),
                colors =
                    IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor =
                            if (torchEnabled) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                Color.Black.copy(alpha = 0.55f)
                            },
                        contentColor =
                            if (torchEnabled) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                Color.White
                            },
                    ),
            ) {
                Icon(
                    imageVector =
                        if (torchEnabled) Icons.Default.FlashOn else Icons.Default.FlashOff,
                    contentDescription = stringResource(Res.string.action_toggle_flashlight),
                )
            }
        }
    }
}

@Composable
private fun CameraFramingOverlay(guideRect: CropRect, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)) {
        val frame =
            Rect(
                left = guideRect.left * size.width,
                top = guideRect.top * size.height,
                right = guideRect.right * size.width,
                bottom = guideRect.bottom * size.height,
            )

        drawRect(color = Color.Black.copy(alpha = 0.5f))

        drawRoundRect(
            color = Color.Transparent,
            topLeft = frame.topLeft,
            size = frame.size,
            cornerRadius = CornerRadius(16.dp.toPx()),
            blendMode = BlendMode.Clear,
        )

        drawRoundRect(
            color = Color.White.copy(alpha = 0.65f),
            topLeft = frame.topLeft,
            size = frame.size,
            cornerRadius = CornerRadius(16.dp.toPx()),
            style = Stroke(width = 1.5.dp.toPx()),
        )

        val cornerLen = 28.dp.toPx()
        val stroke = 4.dp.toPx()
        val accent = Color.White

        drawLine(accent, frame.topLeft, Offset(frame.left + cornerLen, frame.top), stroke, StrokeCap.Round)
        drawLine(accent, frame.topLeft, Offset(frame.left, frame.top + cornerLen), stroke, StrokeCap.Round)
        drawLine(accent, Offset(frame.right, frame.top), Offset(frame.right - cornerLen, frame.top), stroke, StrokeCap.Round)
        drawLine(accent, Offset(frame.right, frame.top), Offset(frame.right, frame.top + cornerLen), stroke, StrokeCap.Round)
        drawLine(accent, Offset(frame.left, frame.bottom), Offset(frame.left + cornerLen, frame.bottom), stroke, StrokeCap.Round)
        drawLine(accent, Offset(frame.left, frame.bottom), Offset(frame.left, frame.bottom - cornerLen), stroke, StrokeCap.Round)
        drawLine(accent, Offset(frame.right, frame.bottom), Offset(frame.right - cornerLen, frame.bottom), stroke, StrokeCap.Round)
        drawLine(accent, Offset(frame.right, frame.bottom), Offset(frame.right, frame.bottom - cornerLen), stroke, StrokeCap.Round)
    }
}

private fun imageProxyToRotatedBitmap(image: ImageProxy): Bitmap? {
    val buffer = image.planes.firstOrNull()?.buffer ?: return null
    val bytes = ByteArray(buffer.remaining())
    buffer.get(bytes)

    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    val longest = maxOf(bounds.outWidth, bounds.outHeight)
    var sampleSize = 1
    while (longest / sampleSize > 2048) {
        sampleSize *= 2
    }

    val decoded =
        BitmapFactory.decodeByteArray(
            bytes,
            0,
            bytes.size,
            BitmapFactory.Options().apply { inSampleSize = sampleSize },
        ) ?: return null

    val rotation = image.imageInfo.rotationDegrees.toFloat()
    return if (rotation != 0f) {
        MlKitNutritionOcrEngine.rotateBitmap(decoded, rotation).also {
            if (it !== decoded) decoded.recycle()
        }
    } else {
        decoded
    }
}
