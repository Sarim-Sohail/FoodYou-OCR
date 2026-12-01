package com.maksimowiczm.foodyou.nutritionocr.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import foodyou.app.generated.resources.*
import kotlin.math.hypot
import kotlin.math.min
import org.jetbrains.compose.resources.stringResource

internal data class CropRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
)

private enum class DragTarget {
    TOP_LEFT,
    TOP_RIGHT,
    BOTTOM_LEFT,
    BOTTOM_RIGHT,
    MOVE,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ImageCropScreen(
    bitmap: Bitmap,
    initialCrop: CropRect,
    isScanning: Boolean,
    onRotate: () -> Unit,
    onRetake: () -> Unit,
    onClose: () -> Unit,
    onScan: (CropRect) -> Unit,
    modifier: Modifier = Modifier,
) {
    var cropRect by remember(bitmap, initialCrop) { mutableStateOf(initialCrop) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }

    val imageBounds =
        remember(containerSize, bitmap.width, bitmap.height) {
            if (
                containerSize.width == 0 ||
                    containerSize.height == 0 ||
                    bitmap.width == 0 ||
                    bitmap.height == 0
            ) {
                Rect.Zero
            } else {
                val scale =
                    min(
                        containerSize.width.toFloat() / bitmap.width.toFloat(),
                        containerSize.height.toFloat() / bitmap.height.toFloat(),
                    )
                val drawnWidth = bitmap.width * scale
                val drawnHeight = bitmap.height * scale
                val offsetX = (containerSize.width - drawnWidth) / 2f
                val offsetY = (containerSize.height - drawnHeight) / 2f
                Rect(offsetX, offsetY, offsetX + drawnWidth, offsetY + drawnHeight)
            }
        }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Black,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(Res.string.headline_crop_nutrition_label),
                        color = Color.White,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onClose, enabled = !isScanning) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(Res.string.action_close),
                            tint = Color.White,
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onRotate, enabled = !isScanning) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.RotateRight,
                            contentDescription = stringResource(Res.string.action_rotate),
                            tint = Color.White,
                        )
                    }
                    IconButton(
                        onClick = { cropRect = CropRect(0.02f, 0.02f, 0.98f, 0.98f) },
                        enabled = !isScanning,
                    ) {
                        Icon(
                            imageVector = Icons.Default.CropFree,
                            contentDescription = stringResource(Res.string.action_full_image),
                            tint = Color.White,
                        )
                    }
                },
                colors =
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Black,
                        titleContentColor = Color.White,
                    ),
            )
        },
        bottomBar = {
            Column(
                modifier =
                    Modifier.fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.9f))
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = onRetake,
                        enabled = !isScanning,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(Res.string.action_retake))
                    }

                    Button(
                        onClick = { onScan(cropRect) },
                        enabled = !isScanning,
                        modifier = Modifier.weight(1.4f),
                    ) {
                        if (isScanning) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(Res.string.neutral_ocr_scanning))
                        } else {
                            Icon(
                                imageVector = Icons.Default.DocumentScanner,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(Res.string.action_scan_selection))
                        }
                    }
                }
            }
        },
    ) { paddingValues ->
        Box(
            modifier =
                Modifier.fillMaxSize()
                    .padding(paddingValues)
                    .background(Color.Black)
                    .onSizeChanged { containerSize = it }
        ) {
            Image(
                bitmap = imageBitmap,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )

            if (imageBounds != Rect.Zero) {
                var activeTarget by remember { mutableStateOf<DragTarget?>(null) }

                Canvas(
                    modifier =
                        Modifier.fillMaxSize()
                            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                            .pointerInput(imageBounds, isScanning) {
                                if (isScanning) return@pointerInput
                                val handleTouchRadius = 48.dp.toPx()
                                val minFraction = 0.12f

                                detectDragGestures(
                                    onDragStart = { pos ->
                                        val rect = cropToScreenRect(cropRect, imageBounds)
                                        val corners =
                                            listOf(
                                                DragTarget.TOP_LEFT to rect.topLeft,
                                                DragTarget.TOP_RIGHT to Offset(rect.right, rect.top),
                                                DragTarget.BOTTOM_LEFT to
                                                    Offset(rect.left, rect.bottom),
                                                DragTarget.BOTTOM_RIGHT to rect.bottomRight,
                                            )
                                        val nearestCorner =
                                            corners.minByOrNull { (_, p) ->
                                                hypot(pos.x - p.x, pos.y - p.y)
                                            }
                                        activeTarget =
                                            when {
                                                nearestCorner != null &&
                                                    hypot(
                                                        pos.x - nearestCorner.second.x,
                                                        pos.y - nearestCorner.second.y,
                                                    ) <= handleTouchRadius -> nearestCorner.first
                                                rect.contains(pos) -> DragTarget.MOVE
                                                else -> null
                                            }
                                    },
                                    onDragEnd = { activeTarget = null },
                                    onDragCancel = { activeTarget = null },
                                    onDrag = { change, dragAmount ->
                                        val target = activeTarget ?: return@detectDragGestures
                                        change.consume()

                                        val dx = dragAmount.x / imageBounds.width
                                        val dy = dragAmount.y / imageBounds.height

                                        cropRect =
                                            when (target) {
                                                DragTarget.TOP_LEFT ->
                                                    cropRect.copy(
                                                        left =
                                                            (cropRect.left + dx).coerceIn(
                                                                0f,
                                                                cropRect.right - minFraction,
                                                            ),
                                                        top =
                                                            (cropRect.top + dy).coerceIn(
                                                                0f,
                                                                cropRect.bottom - minFraction,
                                                            ),
                                                    )

                                                DragTarget.TOP_RIGHT ->
                                                    cropRect.copy(
                                                        right =
                                                            (cropRect.right + dx).coerceIn(
                                                                cropRect.left + minFraction,
                                                                1f,
                                                            ),
                                                        top =
                                                            (cropRect.top + dy).coerceIn(
                                                                0f,
                                                                cropRect.bottom - minFraction,
                                                            ),
                                                    )

                                                DragTarget.BOTTOM_LEFT ->
                                                    cropRect.copy(
                                                        left =
                                                            (cropRect.left + dx).coerceIn(
                                                                0f,
                                                                cropRect.right - minFraction,
                                                            ),
                                                        bottom =
                                                            (cropRect.bottom + dy).coerceIn(
                                                                cropRect.top + minFraction,
                                                                1f,
                                                            ),
                                                    )

                                                DragTarget.BOTTOM_RIGHT ->
                                                    cropRect.copy(
                                                        right =
                                                            (cropRect.right + dx).coerceIn(
                                                                cropRect.left + minFraction,
                                                                1f,
                                                            ),
                                                        bottom =
                                                            (cropRect.bottom + dy).coerceIn(
                                                                cropRect.top + minFraction,
                                                                1f,
                                                            ),
                                                    )

                                                DragTarget.MOVE -> {
                                                    val width = cropRect.right - cropRect.left
                                                    val height = cropRect.bottom - cropRect.top
                                                    val newLeft =
                                                        (cropRect.left + dx).coerceIn(0f, 1f - width)
                                                    val newTop =
                                                        (cropRect.top + dy).coerceIn(0f, 1f - height)
                                                    CropRect(
                                                        left = newLeft,
                                                        top = newTop,
                                                        right = newLeft + width,
                                                        bottom = newTop + height,
                                                    )
                                                }
                                            }
                                    },
                                )
                            }
                ) {
                    val rect = cropToScreenRect(cropRect, imageBounds)

                    drawRect(color = Color.Black.copy(alpha = 0.58f))

                    drawRect(
                        color = Color.Transparent,
                        topLeft = rect.topLeft,
                        size = rect.size,
                        blendMode = BlendMode.Clear,
                    )

                    val thirdW = rect.width / 3f
                    val thirdH = rect.height / 3f
                    val gridColor = Color.White.copy(alpha = 0.28f)
                    for (i in 1..2) {
                        drawLine(
                            color = gridColor,
                            start = Offset(rect.left + thirdW * i, rect.top),
                            end = Offset(rect.left + thirdW * i, rect.bottom),
                            strokeWidth = 1.dp.toPx(),
                        )
                        drawLine(
                            color = gridColor,
                            start = Offset(rect.left, rect.top + thirdH * i),
                            end = Offset(rect.right, rect.top + thirdH * i),
                            strokeWidth = 1.dp.toPx(),
                        )
                    }

                    drawRect(
                        color = Color.White,
                        topLeft = rect.topLeft,
                        size = rect.size,
                        style = Stroke(width = 2.dp.toPx()),
                    )

                    val handleRadius = 11.dp.toPx()
                    val corners =
                        listOf(
                            rect.topLeft,
                            Offset(rect.right, rect.top),
                            Offset(rect.left, rect.bottom),
                            rect.bottomRight,
                        )
                    for (corner in corners) {
                        drawCircle(color = Color.White, radius = handleRadius, center = corner)
                        drawCircle(
                            color = Color.Black.copy(alpha = 0.35f),
                            radius = handleRadius,
                            center = corner,
                            style = Stroke(width = 1.5.dp.toPx()),
                        )
                    }
                }
            }
        }
    }
}

private fun cropToScreenRect(crop: CropRect, imageBounds: Rect): Rect =
    Rect(
        left = imageBounds.left + crop.left * imageBounds.width,
        top = imageBounds.top + crop.top * imageBounds.height,
        right = imageBounds.left + crop.right * imageBounds.width,
        bottom = imageBounds.top + crop.bottom * imageBounds.height,
    )
