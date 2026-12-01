package com.maksimowiczm.foodyou.nutritionocr.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.safeGesturesPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.core.app.ActivityCompat.shouldShowRequestPermissionRationale
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.google.accompanist.permissions.shouldShowRationale
import com.maksimowiczm.foodyou.nutritionocr.engine.MlKitNutritionOcrEngine
import com.maksimowiczm.foodyou.nutritionocr.model.ParsedNutritionLabel
import foodyou.app.generated.resources.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource

private sealed interface ScannerStep {
    data object Camera : ScannerStep

    data class Crop(
        val bitmap: Bitmap,
        val cropRect: CropRect,
    ) : ScannerStep

    data class Review(
        val bitmap: Bitmap,
        val cropRect: CropRect,
        val parsedLabel: ParsedNutritionLabel,
    ) : ScannerStep
}

@OptIn(ExperimentalPermissionsApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
actual fun NutritionLabelScannerScreen(
    onApply: (ParsedNutritionLabel) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier,
) {
    val permissionState = rememberPermissionState(Manifest.permission.CAMERA)
    val activity = LocalActivity.current
    val context = LocalContext.current
    val hapticFeedback = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val recognitionErrorText = stringResource(Res.string.neutral_ocr_error_recognition)

    var requestInSettings by remember { mutableStateOf(false) }
    var step by remember { mutableStateOf<ScannerStep>(ScannerStep.Camera) }
    var isScanning by remember { mutableStateOf(false) }

    val permissionLauncher =
        rememberLauncherForActivityResult(contract = ActivityResultContracts.RequestPermission()) {
            isGranted ->
            if (
                activity != null &&
                    !isGranted &&
                    !shouldShowRequestPermissionRationale(activity, Manifest.permission.CAMERA)
            ) {
                requestInSettings = true
            }
        }

    val photoPickerLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            if (uri != null) {
                coroutineScope.launch {
                    val bitmap = MlKitNutritionOcrEngine.decodeBitmapFromUri(context, uri)
                    if (bitmap != null) {
                        step =
                            ScannerStep.Crop(
                                bitmap = bitmap,
                                cropRect = CropRect(0.05f, 0.08f, 0.95f, 0.92f),
                            )
                    } else {
                        snackbarHostState.showSnackbar(recognitionErrorText)
                    }
                }
            }
        }

    val launchGalleryPicker = {
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    if (requestInSettings && !permissionState.status.isGranted) {
        OcrRedirectToSettingsAlertDialog(
            onDismissRequest = { requestInSettings = false },
            onConfirm = {
                redirectToSettings(context)
                requestInSettings = false
            },
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        when (val current = step) {
            ScannerStep.Camera -> {
                Box(modifier = Modifier.safeGesturesPadding().align(Alignment.TopEnd).zIndex(2f)) {
                    FilledIconButton(onClick = onClose, shapes = IconButtonDefaults.shapes()) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(Res.string.action_close),
                        )
                    }
                }

                if (permissionState.status.isGranted) {
                    CameraXCaptureView(
                        onImageCaptured = { bitmap ->
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                            step =
                                ScannerStep.Crop(
                                    bitmap = bitmap,
                                    cropRect = DefaultCameraGuideRect,
                                )
                        },
                        onPickFromGallery = launchGalleryPicker,
                        onError = { msg ->
                            coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
                        },
                    )
                } else {
                    OcrRequestCameraPermissionScreen(
                        onRequest = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                        onPickFromGallery = launchGalleryPicker,
                        shouldShowRationale = permissionState.status.shouldShowRationale,
                    )
                }
            }

            is ScannerStep.Crop -> {
                ImageCropScreen(
                    bitmap = current.bitmap,
                    initialCrop = current.cropRect,
                    isScanning = isScanning,
                    onRotate = {
                        coroutineScope.launch {
                            val rotated =
                                withContext(Dispatchers.Default) {
                                    MlKitNutritionOcrEngine.rotateBitmap(current.bitmap, 90f)
                                }
                            step =
                                ScannerStep.Crop(
                                    bitmap = rotated,
                                    cropRect = CropRect(0.06f, 0.08f, 0.94f, 0.92f),
                                )
                        }
                    },
                    onRetake = { step = ScannerStep.Camera },
                    onClose = onClose,
                    onScan = { rect ->
                        if (isScanning) return@ImageCropScreen
                        isScanning = true
                        coroutineScope.launch {
                            val cropped =
                                withContext(Dispatchers.Default) {
                                    MlKitNutritionOcrEngine.cropBitmap(
                                        bitmap = current.bitmap,
                                        leftFraction = rect.left,
                                        topFraction = rect.top,
                                        rightFraction = rect.right,
                                        bottomFraction = rect.bottom,
                                    )
                                }

                            val result =
                                runCatching { MlKitNutritionOcrEngine.recognize(cropped) }
                                    .also {
                                        if (cropped !== current.bitmap) cropped.recycle()
                                    }

                            isScanning = false
                            result
                                .onSuccess { parsed ->
                                    hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                    step =
                                        ScannerStep.Review(
                                            bitmap = current.bitmap,
                                            cropRect = rect,
                                            parsedLabel = parsed,
                                        )
                                }
                                .onFailure {
                                    snackbarHostState.showSnackbar(recognitionErrorText)
                                }
                        }
                    },
                )
            }

            is ScannerStep.Review -> {
                NutritionOcrReviewScreen(
                    parsedLabel = current.parsedLabel,
                    onApply = { confirmed ->
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                        onApply(confirmed)
                    },
                    onAdjustCrop = {
                        step =
                            ScannerStep.Crop(
                                bitmap = current.bitmap,
                                cropRect = current.cropRect,
                            )
                    },
                    onRetake = { step = ScannerStep.Camera },
                    onClose = onClose,
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 96.dp).zIndex(3f),
        )
    }
}

@Composable
private fun OcrRequestCameraPermissionScreen(
    onRequest: () -> Unit,
    onPickFromGallery: () -> Unit,
    shouldShowRationale: Boolean,
    modifier: Modifier = Modifier,
) {
    val text =
        if (shouldShowRationale) {
            stringResource(Res.string.neutral_ocr_camera_request_rationale)
        } else {
            stringResource(Res.string.neutral_ocr_camera_request)
        }

    Surface(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().safeContentPadding().padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = text,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyLarge,
            )
            Spacer(Modifier.height(20.dp))
            Button(onClick = onRequest) {
                Text(stringResource(Res.string.action_tap_to_allow_access))
            }
            Spacer(Modifier.height(12.dp))
            FilledTonalButton(onClick = onPickFromGallery) {
                Icon(imageVector = Icons.Outlined.PhotoLibrary, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(Res.string.action_pick_from_gallery))
            }
        }
    }
}

@Composable
private fun OcrRedirectToSettingsAlertDialog(
    onDismissRequest: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(Res.string.action_go_to_settings))
            }
        },
        modifier = modifier,
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(stringResource(Res.string.action_cancel))
            }
        },
        title = { Text(stringResource(Res.string.headline_permission_required)) },
        text = {
            Text(
                stringResource(
                    Res.string.neutral_barcode_scanner_camera_request_redirect_to_settings
                )
            )
        },
    )
}

private fun redirectToSettings(context: Context) {
    val intent =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
        }
    context.startActivity(intent)
}
