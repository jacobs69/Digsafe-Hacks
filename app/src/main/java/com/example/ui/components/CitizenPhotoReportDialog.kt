package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.CitizenIssueCategory
import com.example.data.ImageEncodingHelper
import com.example.data.RoadSegment
import com.example.ui.theme.MonoCodeStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Play-policy-compliant Citizen Photo Report Dialog.
 * Supports live camera capture (runtime CAMERA permission) and zero-permission Photo Picker.
 */
@Composable
fun CitizenPhotoReportDialog(
    road: RoadSegment,
    initialCategory: CitizenIssueCategory,
    defaultReporterName: String,
    projectTitleHint: String = "",
    onDismiss: () -> Unit,
    onSubmitReport: (
        road: RoadSegment,
        category: CitizenIssueCategory,
        description: String,
        reporterName: String,
        photoTag: String,
        photoBase64: String
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedCategory by remember { mutableStateOf(initialCategory) }
    var description by remember(initialCategory, projectTitleHint) {
        val prefill = when (initialCategory) {
            CitizenIssueCategory.TIMELINE_EXCEEDED ->
                if (projectTitleHint.isNotBlank()) "\"$projectTitleHint\" extended past end date."
                else "Work extended past declared date on ${road.name}."
            CitizenIssueCategory.ROAD_DAMAGED, CitizenIssueCategory.POOR_RESTORATION ->
                "Dug road not remade on ${road.name}."
            else -> ""
        }
        mutableStateOf(prefill)
    }
    var reporterName by remember { mutableStateOf(defaultReporterName.ifBlank { "Citizen" }) }
    var capturedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var savedPhotoTag by remember { mutableStateOf<String?>(null) }
    var savedPhotoBase64 by remember { mutableStateOf("") }
    var cameraNotice by remember { mutableStateOf<String?>(null) }

    suspend fun persistBitmapAsync(bmp: Bitmap): Pair<String, String> = withContext(Dispatchers.IO) {
        val base64 = ImageEncodingHelper.encodeBitmapToBase64(bmp)
        val fileName = try {
            val dir = File(context.filesDir, "citizen_photos").apply { mkdirs() }
            val name = "${road.roadCode}_${System.currentTimeMillis()}.jpg"
            val outFile = File(dir, name)
            FileOutputStream(outFile).use { fos ->
                bmp.compress(Bitmap.CompressFormat.JPEG, 78, fos)
            }
            name
        } catch (_: Exception) {
            "report_${System.currentTimeMillis()}.jpg"
        }
        fileName to base64
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            capturedBitmap = bitmap
            scope.launch {
                val (tag, b64) = persistBitmapAsync(bitmap)
                savedPhotoTag = tag
                savedPhotoBase64 = b64
                cameraNotice = if (b64.isNotBlank()) null else "Photo too large; try a closer shot."
            }
        } else {
            cameraNotice = "Cancelled."
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            cameraLauncher.launch(null)
        } else {
            cameraNotice = "Camera denied. Use Gallery."
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val bmp = ImageEncodingHelper.decodeSampledBitmapFromUriAsync(context, uri)
                if (bmp != null) {
                    capturedBitmap = bmp
                    val (tag, b64) = persistBitmapAsync(bmp)
                    savedPhotoTag = tag
                    savedPhotoBase64 = b64
                    cameraNotice = if (b64.isNotBlank()) null else "Photo too large; try another."
                } else {
                    cameraNotice = "Could not load photo."
                }
            }
        }
    }

    val quickIssues = listOf(
        CitizenIssueCategory.TIMELINE_EXCEEDED to "Extended",
        CitizenIssueCategory.ROAD_DAMAGED to "Not Remade",
        CitizenIssueCategory.POOR_RESTORATION to "Bad Patch",
        CitizenIssueCategory.MISSING_BARRICADES to "Safety"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(6.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Column {
                Text(
                    text = "PHOTO REPORT",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${road.name} · ${road.ward}",
                    style = MonoCodeStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    quickIssues.take(2).forEach { (cat, label) ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            shape = RoundedCornerShape(4.dp),
                            label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    quickIssues.drop(2).forEach { (cat, label) ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            shape = RoundedCornerShape(4.dp),
                            label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = {
                            val hasPerm = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.CAMERA
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasPerm) {
                                cameraLauncher.launch(null)
                            } else {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                        shape = RoundedCornerShape(4.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("citizen_take_photo_btn")
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = "Camera", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Camera", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            galleryLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(4.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("citizen_pick_photo_btn")
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = "Gallery", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Gallery", maxLines = 1)
                    }
                }

                if (cameraNotice != null) {
                    Text(
                        text = cameraNotice.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                capturedBitmap?.let { bmp ->
                    Surface(
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(modifier = Modifier.fillMaxWidth().height(140.dp)) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Captured photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.92f),
                                shape = RoundedCornerShape(2.dp),
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(6.dp)
                            ) {
                                Text(
                                    text = if (savedPhotoBase64.isNotBlank()) "READY FOR FIREBASE" else "ATTACHED",
                                    style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSecondary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    capturedBitmap = null
                                    savedPhotoTag = null
                                    savedPhotoBase64 = ""
                                },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp)
                                    .background(
                                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                        shape = RoundedCornerShape(4.dp)
                                    )
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Remove photo",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Note") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("photo_report_description_input")
                )

                OutlinedTextField(
                    value = reporterName,
                    onValueChange = { reporterName = it },
                    label = { Text("Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                shape = RoundedCornerShape(4.dp),
                onClick = {
                    val cleanDesc = description.trim().ifBlank { selectedCategory.label }.take(1150)
                    onSubmitReport(
                        road,
                        selectedCategory,
                        cleanDesc,
                        reporterName.trim().ifBlank { "Citizen" },
                        savedPhotoTag.orEmpty(),
                        savedPhotoBase64
                    )
                },
                modifier = Modifier.testTag("submit_photo_report_btn")
            ) {
                Text("Send")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
