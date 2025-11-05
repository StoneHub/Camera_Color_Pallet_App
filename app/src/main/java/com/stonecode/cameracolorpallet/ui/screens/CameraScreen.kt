package com.stonecode.cameracolorpallet.ui.screens

import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.palette.graphics.Palette
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

@Composable
fun CameraScreen() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val previewView = remember { PreviewView(context) }
    val imageCapture = remember { ImageCapture.Builder().build() }

    var colorPalette by remember { mutableStateOf<List<ColorInfo>?>(null) }
    var isProcessing by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val cameraProvider = suspendCoroutine<ProcessCameraProvider> { continuation ->
            ProcessCameraProvider.getInstance(context).also { future ->
                future.addListener({
                    continuation.resume(future.get())
                }, ContextCompat.getMainExecutor(context))
            }
        }

        val preview = Preview.Builder().build().also {
            it.setSurfaceProvider(previewView.surfaceProvider)
        }

        val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

        try {
            cameraProvider.unbindAll()
            cameraProvider.bindToLifecycle(
                lifecycleOwner,
                cameraSelector,
                preview,
                imageCapture
            )
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Camera preview
        AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize()
        )

        // Color palette display
        AnimatedVisibility(
            visible = colorPalette != null,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 100.dp)
        ) {
            colorPalette?.let { palette ->
                ColorPaletteCard(palette)
            }
        }

        // Capture button
        FloatingActionButton(
            onClick = {
                if (!isProcessing) {
                    isProcessing = true
                    captureAndAnalyzeImage(imageCapture) { palette ->
                        colorPalette = palette
                        isProcessing = false
                    }
                }
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp)
                .size(72.dp),
            shape = CircleShape
        ) {
            Icon(
                imageVector = Icons.Default.CameraAlt,
                contentDescription = "Capture",
                modifier = Modifier.size(32.dp)
            )
        }
    }
}

@Composable
fun ColorPaletteCard(colors: List<ColorInfo>) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Color Palette",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            colors.forEach { colorInfo ->
                ColorRow(colorInfo)
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
fun ColorRow(colorInfo: ColorInfo) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .background(colorInfo.color, RoundedCornerShape(8.dp))
                .border(1.dp, Color.Gray, RoundedCornerShape(8.dp))
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column {
            Text(
                text = colorInfo.name,
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                text = colorInfo.hex,
                style = MaterialTheme.typography.bodySmall,
                color = Color.Gray
            )
        }
    }
}

data class ColorInfo(
    val color: Color,
    val hex: String,
    val name: String
)

private fun captureAndAnalyzeImage(
    imageCapture: ImageCapture,
    onPaletteGenerated: (List<ColorInfo>) -> Unit
) {
    imageCapture.takePicture(
        ContextCompat.getMainExecutor(imageCapture.targetRotation.let { imageCapture } as android.content.Context),
        object : ImageCapture.OnImageCapturedCallback() {
            override fun onCaptureSuccess(image: ImageProxy) {
                val bitmap = imageProxyToBitmap(image)
                image.close()

                Palette.from(bitmap).generate { palette ->
                    palette?.let {
                        val colors = extractColors(it)
                        onPaletteGenerated(colors)
                    }
                }
            }

            override fun onError(exception: ImageCaptureException) {
                exception.printStackTrace()
            }
        }
    )
}

private fun imageProxyToBitmap(image: ImageProxy): Bitmap {
    val buffer = image.planes[0].buffer
    val bytes = ByteArray(buffer.remaining())
    buffer.get(bytes)

    val bitmap = android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)

    val matrix = Matrix()
    matrix.postRotate(image.imageInfo.rotationDegrees.toFloat())

    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
}

private fun extractColors(palette: Palette): List<ColorInfo> {
    val colors = mutableListOf<ColorInfo>()

    palette.vibrantSwatch?.let {
        colors.add(ColorInfo(
            color = Color(it.rgb),
            hex = "#${Integer.toHexString(it.rgb).substring(2).uppercase()}",
            name = "Vibrant"
        ))
    }

    palette.lightVibrantSwatch?.let {
        colors.add(ColorInfo(
            color = Color(it.rgb),
            hex = "#${Integer.toHexString(it.rgb).substring(2).uppercase()}",
            name = "Light Vibrant"
        ))
    }

    palette.darkVibrantSwatch?.let {
        colors.add(ColorInfo(
            color = Color(it.rgb),
            hex = "#${Integer.toHexString(it.rgb).substring(2).uppercase()}",
            name = "Dark Vibrant"
        ))
    }

    palette.mutedSwatch?.let {
        colors.add(ColorInfo(
            color = Color(it.rgb),
            hex = "#${Integer.toHexString(it.rgb).substring(2).uppercase()}",
            name = "Muted"
        ))
    }

    palette.lightMutedSwatch?.let {
        colors.add(ColorInfo(
            color = Color(it.rgb),
            hex = "#${Integer.toHexString(it.rgb).substring(2).uppercase()}",
            name = "Light Muted"
        ))
    }

    palette.darkMutedSwatch?.let {
        colors.add(ColorInfo(
            color = Color(it.rgb),
            hex = "#${Integer.toHexString(it.rgb).substring(2).uppercase()}",
            name = "Dark Muted"
        ))
    }

    return colors
}
