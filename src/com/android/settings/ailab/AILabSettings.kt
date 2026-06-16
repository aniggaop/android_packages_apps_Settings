/*
 * SPDX-FileCopyrightText: 2026 kenway214
 * SPDX-License-Identifier: Apache-2.0
 */
 
package com.android.settings.ailab

import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.android.settings.R
import com.android.settingslib.spa.framework.theme.SettingsTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.animation.core.*
import android.graphics.Matrix

enum class AIFeature {
    MAIN, BG_REMOVER, UPSCALER
}

val downloadProgressMap = mutableStateMapOf<String, Float>()

val RotationEasing = CubicBezierEasing(0.46f, 0.03f, 0.52f, 0.96f)

val MaterialStarShape: Shape = object : Shape {
    override fun createOutline(
        size: androidx.compose.ui.geometry.Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val baseWidth = 865.0807f
        val baseHeight = 865.0807f
        val path = Path().apply {
            moveTo(403.3913f, 8.7356f)
            cubicTo(421.0787f, -2.9119f, 444.002f, -2.9119f, 461.6894f, 8.7356f)
            lineTo(518.743f, 46.3066f)
            cubicTo(528.2839f, 52.5895f, 539.5995f, 55.6215f, 551.0036f, 54.9508f)
            lineTo(619.1989f, 50.9402f)
            cubicTo(640.3404f, 49.6968f, 660.1926f, 61.1585f, 669.6865f, 80.0892f)
            lineTo(700.3109f, 141.1534f)
            cubicTo(705.4321f, 151.365f, 713.7157f, 159.6486f, 723.9273f, 164.7699f)
            lineTo(784.9915f, 195.3942f)
            cubicTo(803.9222f, 204.8881f, 815.3839f, 224.7403f, 814.1406f, 245.8818f)
            lineTo(810.1299f, 314.0771f)
            cubicTo(809.4593f, 325.4812f, 812.4913f, 336.7969f, 818.7742f, 346.3378f)
            lineTo(856.3451f, 403.3913f)
            cubicTo(867.9926f, 421.0787f, 867.9927f, 444.002f, 856.3452f, 461.6894f)
            lineTo(818.7742f, 518.743f)
            cubicTo(812.4913f, 528.2839f, 809.4593f, 539.5995f, 810.1299f, 551.0036f)
            lineTo(814.1406f, 619.1989f)
            cubicTo(815.3839f, 640.3404f, 803.9223f, 660.1926f, 784.9916f, 669.6865f)
            lineTo(723.9274f, 700.3109f)
            cubicTo(713.7158f, 705.4321f, 705.4321f, 713.7157f, 700.3109f, 723.9273f)
            lineTo(669.6866f, 784.9915f)
            cubicTo(660.1926f, 803.9222f, 640.3404f, 815.3839f, 619.1989f, 814.1406f)
            lineTo(551.0036f, 810.1299f)
            cubicTo(539.5995f, 809.4593f, 528.2839f, 812.4913f, 518.743f, 818.7742f)
            lineTo(461.6894f, 856.3451f)
            cubicTo(444.0021f, 867.9926f, 421.0787f, 867.9927f, 403.3914f, 856.3452f)
            lineTo(346.3378f, 818.7742f)
            cubicTo(336.7969f, 812.4913f, 325.4812f, 809.4593f, 314.0771f, 810.1299f)
            lineTo(245.8818f, 814.1406f)
            cubicTo(224.7404f, 815.3839f, 204.8882f, 803.9223f, 195.3942f, 784.9916f)
            lineTo(164.7699f, 723.9274f)
            cubicTo(159.6486f, 713.7158f, 151.365f, 705.4321f, 141.1534f, 700.3109f)
            lineTo(80.0892f, 669.6866f)
            cubicTo(61.1585f, 660.1926f, 49.6968f, 640.3404f, 50.9402f, 619.199f)
            lineTo(54.9508f, 551.0036f)
            cubicTo(55.6215f, 539.5995f, 52.5895f, 528.2839f, 46.3066f, 518.743f)
            lineTo(8.7356f, 461.6894f)
            cubicTo(-2.9119f, 444.0021f, -2.9119f, 421.0787f, 8.7356f, 403.3914f)
            lineTo(46.3066f, 346.3378f)
            cubicTo(52.5895f, 336.7969f, 55.6215f, 325.4813f, 54.9508f, 314.0771f)
            lineTo(50.9402f, 245.8818f)
            cubicTo(49.6968f, 224.7404f, 61.1585f, 204.8882f, 80.0892f, 195.3942f)
            lineTo(141.1534f, 164.7699f)
            cubicTo(151.365f, 159.6486f, 159.6486f, 151.365f, 164.7699f, 141.1534f)
            lineTo(195.3942f, 80.0892f)
            cubicTo(204.8882f, 61.1585f, 224.7403f, 49.6968f, 245.8818f, 50.9402f)
            lineTo(314.0771f, 54.9508f)
            cubicTo(325.4813f, 55.6215f, 336.7969f, 52.5895f, 346.3378f, 46.3066f)
            lineTo(403.3913f, 8.7356f)
            close()
        }
        return Outline.Generic(
            path.asAndroidPath().apply {
                transform(Matrix().apply {
                    setScale(size.width / baseWidth, size.height / baseHeight)
                })
            }.asComposePath()
        )
    }
}

@Composable
fun ToolboxLoadingIndicator(
    progress: Float? = null,
    modifier: Modifier = Modifier.size(48.dp)
) {
    val infiniteTransition = rememberInfiniteTransition(label = "loading")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(1300, easing = RotationEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .rotate(rotation)
                .background(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    shape = MaterialStarShape
                )
        )
        if (progress != null) {
            val animatedProgress by animateFloatAsState(targetValue = progress, label = "progress")
            CircularProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier.fillMaxSize(0.7f),
                color = MaterialTheme.colorScheme.primary,
                strokeCap = androidx.compose.ui.graphics.StrokeCap.Round
            )
        } else {
            CircularProgressIndicator(
                modifier = Modifier.fillMaxSize(0.7f),
                color = MaterialTheme.colorScheme.primary,
                strokeCap = androidx.compose.ui.graphics.StrokeCap.Round
            )
        }
    }
}

data class AIModel(
    val id: String,
    val name: String,
    val description: String,
    val url: String,
    val type: String, // "Remove BG" or "Upscale"
    val size: String,
    val trainedSize: Int = 1024,
    val icon: androidx.compose.ui.graphics.vector.ImageVector = Icons.Default.AutoAwesome
)

val AVAILABLE_MODELS = listOf(
    // Background Removal Models
    AIModel(
        id = "inspyrenet",
        name = "InSPyReNet",
        description = "High-quality background removal with sharp edges and excellent detail preservation.",
        url = "https://huggingface.co/T8RIN/imagetoolbox-models/resolve/main/onnx/bgremove/inspyrenet.onnx",
        type = "Remove BG",
        size = "377 MB",
        trainedSize = 1024,
        icon = Icons.Default.AutoAwesome
    ),
    AIModel(
        id = "u2netp",
        name = "U2NetP",
        description = "Lightweight and fast background removal, ideal for mobile devices.",
        url = "https://huggingface.co/T8RIN/imagetoolbox-models/resolve/main/onnx/bgremove/u2netp.onnx",
        type = "Remove BG",
        size = "4.4 MB",
        trainedSize = 320,
        icon = Icons.Default.Speed
    ),
    AIModel(
        id = "isnet",
        name = "ISNet",
        description = "General-purpose background removal with good balance between speed and quality.",
        url = "https://huggingface.co/T8RIN/imagetoolbox-models/resolve/main/isnet-general-use.onnx",
        type = "Remove BG",
        size = "174 MB",
        trainedSize = 1024,
        icon = Icons.Default.Wallpaper
    ),
    AIModel(
        id = "birefnet",
        name = "BiRefNet",
        description = "Advanced background removal using high-resolution refinement.",
        url = "https://huggingface.co/T8RIN/imagetoolbox-models/resolve/main/birefnet_swin_tiny.ort",
        type = "Remove BG",
        size = "236 MB",
        trainedSize = 1024,
        icon = Icons.Default.CenterFocusStrong
    )
)

class AILabSettings : Fragment() {

    override fun onCreateView(
        inflater: android.view.LayoutInflater,
        container: android.view.ViewGroup?,
        savedInstanceState: Bundle?
    ) = ComposeView(requireContext()).apply {
        setContent {
            SettingsTheme {
                AILabRoot()
            }
        }
    }
}

@Composable
fun AILabRoot() {
    val activity = LocalContext.current as? android.app.Activity
    BackgroundRemoverPage(onBack = { activity?.finish() })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackgroundRemoverPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var resultBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isProcessing by remember { mutableStateOf(false) }
    var selectedModel by remember { mutableStateOf(AVAILABLE_MODELS[0]) }
    var showModelSheet by remember { mutableStateOf(false) }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            selectedImageUri = uri
            resultBitmap = null
        }
    }

    if (showModelSheet) {
        ModalBottomSheet(
            onDismissRequest = { showModelSheet = false },
            sheetState = rememberModalBottomSheetState(),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            ModelSelectionContent(
                selectedModel = selectedModel,
                filterType = "Remove BG",
                onModelSelect = {
                    selectedModel = it
                    showModelSheet = false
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

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("AI Tools", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null) }
                }
            )
        },
        bottomBar = {
            if (resultBitmap != null || selectedImageUri != null) {
                BottomAppBar(
                    actions = {
                        IconButton(onClick = { imagePicker.launch("image/*") }) {
                            Icon(Icons.Default.AddPhotoAlternate, null)
                        }
                        if (resultBitmap != null) {
                            IconButton(onClick = { saveBitmapToGallery(context, resultBitmap!!) }) {
                                Icon(Icons.Default.Save, null)
                            }
                        }
                    },
                    floatingActionButton = {
                        val selectedModelProgress = downloadProgressMap[selectedModel.id]
                        val isDownloading = selectedModelProgress != null
                        val enabled = selectedImageUri != null && !isProcessing && !isDownloading

                        FloatingActionButton(
                            onClick = {
                                if (enabled) {
                                    val extension = selectedModel.url.substringAfterLast(".", "onnx")
                                    val modelFile = File(context.getExternalFilesDir("ai_models"), "${selectedModel.id}.$extension")
                                    if (!modelFile.exists()) {
                                        downloadModel(context, selectedModel) {
                                            Toast.makeText(context, "Model downloaded!", Toast.LENGTH_SHORT).show()
                                        }
                                    } else {
                                        scope.launch {
                                            isProcessing = true
                                            val bitmap = decodeUriToBitmap(context, selectedImageUri!!)
                                            if (bitmap != null) {
                                                val result = withContext(Dispatchers.Default) {
                                                    AIUtils.removeBackground(bitmap, modelFile.absolutePath, selectedModel.trainedSize)
                                                }
                                                resultBitmap = result
                                                bitmap.recycle()
                                                Toast.makeText(context, "Background successfully removed!", Toast.LENGTH_SHORT).show()
                                            } else {
                                                Toast.makeText(context, "Failed to load image", Toast.LENGTH_SHORT).show()
                                            }
                                            isProcessing = false
                                        }
                                    }
                                }
                            },
                            containerColor = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (enabled) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                        ) {
                            if (isProcessing) {
                                ToolboxLoadingIndicator(modifier = Modifier.size(24.dp))
                            } else if (isDownloading) {
                                ToolboxLoadingIndicator(progress = selectedModelProgress, modifier = Modifier.size(24.dp))
                            } else {
                                Icon(Icons.Default.AutoFixHigh, null)
                            }
                        }
                    }
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Image Preview Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(350.dp)
                    .clickable { imagePicker.launch("image/*") },
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    if (resultBitmap != null) {
                        Image(resultBitmap!!.asImageBitmap(), null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                    } else if (selectedImageUri != null) {
                        AsyncImage(selectedImageUri!!, context, modifier = Modifier.fillMaxSize())
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.Image, null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                            Spacer(Modifier.height(8.dp))
                            Text("Tap to select image", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            // Active Model Card (Premium Style)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier
                        .padding(16.dp)
                        .fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier.size(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(selectedModel.icon, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                        }
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Active model", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(selectedModel.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                            Badge(containerColor = MaterialTheme.colorScheme.primaryContainer) {
                                Text(selectedModel.type, modifier = Modifier.padding(horizontal = 4.dp))
                            }
                            Badge(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
                                Text(selectedModel.size, modifier = Modifier.padding(horizontal = 4.dp))
                            }
                        }
                    }
                    IconButton(onClick = { showModelSheet = true }) {
                        Icon(Icons.Default.Edit, null)
                    }
                }
            }

            // Memory Info/Warning Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.1f))
            ) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Info, null, tint = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        "Processing large images may cause high memory consumption on low-end devices.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModelSelectionContent(
    selectedModel: AIModel,
    filterType: String? = null,
    onModelSelect: (AIModel) -> Unit,
    onDownloadModel: (AIModel) -> Unit,
    onDeleteModel: (AIModel) -> Unit
) {
    val context = LocalContext.current
    
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Select Model", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        
        Text("Available Models", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        
        AVAILABLE_MODELS.filter { filterType == null || it.type == filterType }.forEach { model ->
            val extension = model.url.substringAfterLast(".", "onnx")
            val isDownloaded = File(context.getExternalFilesDir("ai_models"), "${model.id}.$extension").exists()
            val progress = downloadProgressMap[model.id]
            ModelItem(
                model = model,
                isSelected = selectedModel == model,
                isDownloaded = isDownloaded,
                progress = progress,
                onSelect = { onModelSelect(model) },
                onDownload = { onDownloadModel(model) },
                onDelete = { onDeleteModel(model) }
            )
        }
        
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
fun ModelItem(
    model: AIModel, 
    isSelected: Boolean, 
    isDownloaded: Boolean, 
    progress: Float?, 
    onSelect: () -> Unit, 
    onDownload: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelect() },
        shape = RoundedCornerShape(24.dp),
        border = if (isSelected) androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceBright
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(model.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                if (progress != null) {
                    ToolboxLoadingIndicator(progress = progress, modifier = Modifier.size(24.dp))
                } else if (isDownloaded) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CheckCircle, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        IconButton(onClick = onDelete, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error)
                        }
                    }
                } else {
                    IconButton(onClick = onDownload, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.Download, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Text(model.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 4.dp))
            
            if (progress != null) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                )
                Spacer(Modifier.height(8.dp))
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Badge(containerColor = MaterialTheme.colorScheme.secondaryContainer) {
                    Text(model.type, modifier = Modifier.padding(horizontal = 4.dp))
                }
                Badge(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
                    Text(model.size, modifier = Modifier.padding(horizontal = 4.dp))
                }
            }
        }
    }
}


@Composable
fun AsyncImage(uri: Uri, context: Context, modifier: Modifier) {
    val bitmap = remember(uri) {
        runCatching {
            val inputStream = context.contentResolver.openInputStream(uri)
            BitmapFactory.decodeStream(inputStream)
        }.getOrNull()
    }
    bitmap?.let {
        Image(it.asImageBitmap(), null, modifier = modifier, contentScale = ContentScale.Fit)
    }
}

fun downloadModel(context: Context, model: AIModel, onComplete: () -> Unit) {
    val extension = model.url.substringAfterLast(".", "onnx")
    val fileName = "${model.id}.$extension"
    val request = DownloadManager.Request(Uri.parse(model.url))
        .setTitle("Downloading ${model.name}")
        .setDescription("Downloading AI model for ${model.type}")
        .setDestinationInExternalFilesDir(context, "ai_models", fileName)
        .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
        .setAllowedOverMetered(true)
        .setAllowedOverRoaming(true)

    val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
    val downloadId = manager.enqueue(request)
    
    downloadProgressMap[model.id] = 0.01f // Start indicator

    val scope = (context as? androidx.lifecycle.LifecycleOwner)?.lifecycleScope ?: kotlinx.coroutines.GlobalScope
    
    scope.launch(Dispatchers.IO) {
        var downloading = true
        while (downloading) {
            val cursor = manager.query(DownloadManager.Query().setFilterById(downloadId))
            if (cursor.moveToFirst()) {
                val status = cursor.getInt(cursor.getColumnIndex(DownloadManager.COLUMN_STATUS))
                when (status) {
                    DownloadManager.STATUS_SUCCESSFUL -> {
                        downloading = false
                        withContext(Dispatchers.Main) {
                            downloadProgressMap.remove(model.id)
                            onComplete()
                        }
                    }
                    DownloadManager.STATUS_FAILED -> {
                        downloading = false
                        val reason = cursor.getInt(cursor.getColumnIndex(DownloadManager.COLUMN_REASON))
                        withContext(Dispatchers.Main) {
                            downloadProgressMap.remove(model.id)
                            Toast.makeText(context, "Download failed (Code: $reason)", Toast.LENGTH_LONG).show()
                        }
                    }
                    DownloadManager.STATUS_RUNNING, DownloadManager.STATUS_PENDING -> {
                        val total = cursor.getLong(cursor.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
                        if (total > 0) {
                            val downloaded = cursor.getLong(cursor.getColumnIndex(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
                            withContext(Dispatchers.Main) {
                                downloadProgressMap[model.id] = downloaded.toFloat() / total.toFloat()
                            }
                        }
                    }
                }
            }
            cursor.close()
            if (downloading) kotlinx.coroutines.delay(500)
        }
    }
}

fun saveBitmapToGallery(context: Context, bitmap: Bitmap) {
    val filename = "AI_Result_${System.currentTimeMillis()}.png"
    val directory = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
    val file = File(directory, filename)
    FileOutputStream(file).use { out ->
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
    }
    Toast.makeText(context, "Saved to Downloads", Toast.LENGTH_SHORT).show()
}

private fun decodeUriToBitmap(context: Context, uri: Uri): Bitmap? {
    return try {
        val inputStream = context.contentResolver.openInputStream(uri) ?: return null
        
        // Check dimensions first
        val options = android.graphics.BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        android.graphics.BitmapFactory.decodeStream(inputStream, null, options)
        inputStream.close()

        // Max dimension 2048px for stability
        val maxDim = 2048
        var sampleSize = 1
        if (options.outHeight > maxDim || options.outWidth > maxDim) {
            val halfHeight = options.outHeight / 2
            val halfWidth = options.outWidth / 2
            while (halfHeight / sampleSize >= maxDim && halfWidth / sampleSize >= maxDim) {
                sampleSize *= 2
            }
        }

        // Decode with sample size
        val finalStream = context.contentResolver.openInputStream(uri)
        val finalOptions = android.graphics.BitmapFactory.Options().apply {
            inSampleSize = sampleSize
        }
        val bitmap = android.graphics.BitmapFactory.decodeStream(finalStream, null, finalOptions)
        finalStream?.close()
        bitmap
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}
