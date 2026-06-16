/*
 * SPDX-FileCopyrightText: 2026 kenway214
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.ailab

import android.app.Activity
import android.app.WallpaperManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.android.settings.R
import com.android.settings.lockscreen.SystemUtilsNew
import com.android.settingslib.spa.framework.theme.SettingsTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

class AILabDepthActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            SettingsTheme {
                AIAutoDepthScreen(onFinished = { finish() })
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AIAutoDepthScreen(onFinished: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedModel by remember { mutableStateOf(AVAILABLE_MODELS.first()) }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var isProcessing by remember { mutableStateOf(false) }
    var showModelSheet by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("Ready") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedImageUri = uri
            showModelSheet = true
        } else if (!isProcessing) {
            onFinished()
        }
    }

    // Launch picker immediately on start
    LaunchedEffect(Unit) {
        if (selectedImageUri == null && !isProcessing && !showModelSheet) {
            imagePicker.launch("image/*")
        }
    }

    val startProcessing = { model: AIModel ->
        val uri = selectedImageUri
        if (uri != null) {
            val extension = model.url.substringAfterLast(".", "onnx")
            val modelFile = File(context.getExternalFilesDir("ai_models"), "${model.id}.$extension")
            
            if (modelFile.exists()) {
                showModelSheet = false
                isProcessing = true
                scope.launch(Dispatchers.Default) {
                    try {
                        // 1. Get Screen Dimensions
                        val wm = WallpaperManager.getInstance(context)
                        val metrics = context.resources.displayMetrics
                        val screenWidth = metrics.widthPixels
                        val screenHeight = metrics.heightPixels

                        // 2. Load and Center-Crop
                        withContext(Dispatchers.Main) { statusText = "Optimizing image..." }
                        val sourceBitmap = decodeUriToBitmap(context, uri)
                        if (sourceBitmap == null) {
                            withContext(Dispatchers.Main) {
                                errorText = "Failed to load image"
                                isProcessing = false
                            }
                            return@launch
                        }

                        val croppedBitmap = centerCropAndScale(sourceBitmap, screenWidth, screenHeight)
                        sourceBitmap.recycle()

                        // 3. Remove background FIRST (before wallpaper set triggers theme change)
                        withContext(Dispatchers.Main) { statusText = "AI is extracting subject..." }
                        val resultBitmap = AIUtils.removeBackground(croppedBitmap, modelFile.absolutePath, model.trainedSize)
                        if (resultBitmap == null) {
                            withContext(Dispatchers.Main) {
                                errorText = "AI extraction failed"
                                isProcessing = false
                            }
                            return@launch
                        }

                        // 4. Save subject
                        val featurePath = "depthwallpaper"
                        val filePrefix = "DEPTH_WALLPAPER_SUBJECT"
                        val directory = File("/sdcard/ASCP/$featurePath")
                        if (!directory.exists()) directory.mkdirs()

                        directory.listFiles()?.forEach { file ->
                            if (file.name.startsWith(filePrefix)) file.delete()
                        }

                        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
                        val outputFile = File(directory, "${filePrefix}_${timeStamp}.png")
                        FileOutputStream(outputFile).use { out ->
                            resultBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                        }

                        // 5. Apply Wallpaper (Home + Lock)
                        withContext(Dispatchers.Main) { statusText = "Applying wallpaper..." }
                        wm.setBitmap(croppedBitmap, null, true, WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK)

                        // 6. Enable Depth Effect
                        val resolver = context.contentResolver
                        Settings.System.putString(resolver, "depth_wallpaper_subject_image_uri", outputFile.absolutePath)
                        Settings.System.putInt(resolver, "depth_wallpaper_enabled", 1)
                        Settings.System.putInt(resolver, "depth_wallpaper_opacity", 100)
                        Settings.System.putInt(resolver, "depth_wallpaper_offset_x", 0)
                        Settings.System.putInt(resolver, "depth_wallpaper_offset_y", 0)

                        // 7. Kick system refresh
                        context.sendBroadcast(Intent(Intent.ACTION_WALLPAPER_CHANGED))

                        withContext(Dispatchers.Main) {
                            Toast.makeText(context, "Depth Wallpaper Applied!", Toast.LENGTH_SHORT).show()
                            SystemUtilsNew.restartSystemUI(context)
                            onFinished()
                        }

                        resultBitmap.recycle()
                        croppedBitmap.recycle()

                    } catch (e: Exception) {
                        Log.e("AILabDepth", "Auto Depth failed", e)
                        withContext(Dispatchers.Main) {
                            errorText = "Error: ${e.localizedMessage ?: "Unknown error"}"
                            isProcessing = false
                        }
                    }
                }
            } else {
                Toast.makeText(context, "Please download this model in AI Lab first", Toast.LENGTH_SHORT).show()
            }
        }
    }

    if (showModelSheet) {
        ModalBottomSheet(
            onDismissRequest = { if (!isProcessing) onFinished() },
            sheetState = rememberModalBottomSheetState(),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            ModelSelectionContent(
                selectedModel = selectedModel,
                filterType = "Remove BG",
                onModelSelect = {
                    selectedModel = it
                    startProcessing(it)
                },
                onDownloadModel = { downloadModel(context, it) {} },
                onDeleteModel = { model ->
                    val extension = model.url.substringAfterLast(".", "onnx")
                    val file = File(context.getExternalFilesDir("ai_models"), "${model.id}.$extension")
                    if (file.exists()) {
                        file.delete()
                        Toast.makeText(context, "Model deleted", Toast.LENGTH_SHORT).show()
                    }
                }
            )
        }
    }

    Box(
        modifier = Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.surfaceBright))
        ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(32.dp)
        ) {
            if (isProcessing || errorText != null) {
                Surface(
                    modifier = Modifier.size(120.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isProcessing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(80.dp),
                                color = MaterialTheme.colorScheme.primary,
                                strokeWidth = 6.dp
                            )
                        }
                        Icon(
                            if (errorText != null) Icons.Default.Close else Icons.Default.AutoAwesome,
                            null,
                            modifier = Modifier.size(48.dp),
                            tint = if (errorText != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Spacer(Modifier.height(32.dp))

                Text(
                    text = if (errorText != null) "Failed" else "Applying Depth Effect",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    text = errorText ?: statusText,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (errorText != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                if (errorText != null) {
                    Spacer(Modifier.height(32.dp))
                    Button(onClick = onFinished) { Text("Dismiss") }
                }
            }
        }
    }
}

private fun centerCropAndScale(source: Bitmap, targetWidth: Int, targetHeight: Int): Bitmap {
    val sourceWidth = source.width
    val sourceHeight = source.height

    val sourceRatio = sourceWidth.toFloat() / sourceHeight
    val targetRatio = targetWidth.toFloat() / targetHeight

    var finalWidth = sourceWidth
    var finalHeight = sourceHeight
    var xOffset = 0
    var yOffset = 0

    if (sourceRatio > targetRatio) {
        finalWidth = (sourceHeight * targetRatio).toInt()
        xOffset = (sourceWidth - finalWidth) / 2
    } else {
        finalHeight = (sourceWidth / targetRatio).toInt()
        yOffset = (sourceHeight - finalHeight) / 2
    }

    val cropped = Bitmap.createBitmap(source, xOffset, yOffset, finalWidth, finalHeight)
    return Bitmap.createScaledBitmap(cropped, targetWidth, targetHeight, true).also {
        if (cropped != source) cropped.recycle()
    }
}

private fun decodeUriToBitmap(context: Context, uri: Uri): Bitmap? {
    return try {
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it)
        }
    } catch (e: Exception) {
        null
    }
}
