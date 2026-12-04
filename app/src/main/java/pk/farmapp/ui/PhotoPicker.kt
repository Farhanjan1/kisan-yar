package pk.farmapp.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Environment
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import pk.farmapp.data.tr
import pk.farmapp.ui.theme.FarmGold
import pk.farmapp.ui.theme.RefError
import pk.farmapp.ui.theme.RefSoftGreenBg
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Photo picker — the user reported "apni photo bhi nahi laga sakta"
 * (I cannot even add my own photo). There was no picker at all for the
 * profile / farm photo, and the crop form only stored a temporary gallery
 * content URI that stops working after a restart.
 *
 * Fix: gallery + camera in all three places (profile, farm, sabzi).
 * Every picked photo is COPIED into the app's private filesDir/photos/
 * folder, so it stays saved even after the app restarts or the original
 * gallery photo is deleted. Displayed with Coil from the saved file path.
 */

/** Downscale a bitmap so its longest side is at most [maxSide] px (no-op if already smaller). */
private fun downscaleBitmap(bitmap: Bitmap, maxSide: Int = 1280): Bitmap {
    val longest = maxOf(bitmap.width, bitmap.height)
    if (longest <= maxSide) return bitmap
    val scale = maxSide.toFloat() / longest.toFloat()
    val scaled = Bitmap.createScaledBitmap(
        bitmap, (bitmap.width * scale).toInt(), (bitmap.height * scale).toInt(), true
    )
    if (scaled != bitmap) bitmap.recycle()
    return scaled
}

/** Copy a picked image (gallery content URI) into private storage, downscaled to max 1280px. Returns the saved file path, or null. */
fun Context.savePickedPhoto(uri: Uri): String? {
    return try {
        // Keep the original app's permission to the URI too, best effort.
        try {
            contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (_: Exception) { }
        val dir = File(filesDir, "photos").apply { if (!exists()) mkdirs() }
        val out = File(dir, "photo_${UUID.randomUUID()}.jpg")
        val bitmap = contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input)
        }
        if (bitmap != null) {
            // Compressed + downscaled save (Minor 11): no full-size originals kept.
            val scaled = downscaleBitmap(bitmap)
            FileOutputStream(out).use { output ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 85, output)
            }
            if (scaled != bitmap) scaled.recycle()
            bitmap.recycle()
        } else {
            contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(out).use { output -> input.copyTo(output) }
            } ?: return null
        }
        out.absolutePath
    } catch (_: Exception) { null }
}

/** Create a private file for a camera photo and return (file, FileProvider Uri). */
fun Context.createCameraPhoto(): Pair<File, Uri> {
    val dir = getExternalFilesDir(Environment.DIRECTORY_PICTURES)?.apply { if (!exists()) mkdirs() }
        ?: File(cacheDir, "photos").apply { if (!exists()) mkdirs() }
    val file = File(dir, "camera_${UUID.randomUUID()}.jpg")
    val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
    return file to uri
}

/** Delete a previously saved private photo file, best effort. */
fun deleteSavedPhoto(path: String) {
    try {
        if (path.isNotBlank()) File(path).delete()
    } catch (_: Exception) { }
}

/**
 * Photo picker row: preview + "Gallery" + "Camera" + "Remove" buttons.
 * [photoUri] is the saved private file path ("" = no photo yet).
 * [onPhotoChanged] receives the new saved path (or "" when removed).
 */
@Composable
fun PhotoPickerRow(
    lang: String,
    photoUri: String,
    onPhotoChanged: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    // Files created during THIS picker session (Minor 11): if the user picks
    // a replacement photo, the earlier session file is an orphan — delete it.
    // A cancelled camera shot also leaves its (empty) file behind — deleted below.
    var sessionFiles by remember { mutableStateOf(listOf<String>()) }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val saved = context.savePickedPhoto(uri)
            if (saved != null) {
                sessionFiles.filter { it != saved }.forEach { deleteSavedPhoto(it) }
                sessionFiles = listOf(saved)
                onPhotoChanged(saved)
            } else Toast.makeText(context, "Photo save nahi hui", Toast.LENGTH_SHORT).show()
        }
    }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok && pendingCameraFile != null) {
            val saved = pendingCameraFile!!.absolutePath
            sessionFiles.filter { it != saved }.forEach { deleteSavedPhoto(it) }
            sessionFiles = listOf(saved)
            onPhotoChanged(saved)
        } else {
            // Cancelled camera shot: delete the temp file created for it.
            pendingCameraFile?.let { deleteSavedPhoto(it.absolutePath) }
        }
        pendingCameraFile = null
        pendingCameraUri = null
    }
    val cameraPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            val (file, uri) = context.createCameraPhoto()
            pendingCameraFile = file
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        } else {
            Toast.makeText(context, "Camera ki permission dein", Toast.LENGTH_SHORT).show()
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        // Preview of the currently saved photo, if any.
        if (photoUri.isNotBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(RefSoftGreenBg),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = photoUri,
                    contentDescription = tr(lang, "photo"),
                    modifier = Modifier.fillMaxWidth().height(140.dp).clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop,
                    placeholder = rememberVectorPainter(Icons.Filled.Image),
                    error = rememberVectorPainter(Icons.Filled.Image)
                )
            }
            Spacer(Modifier.height(6.dp))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { galleryLauncher.launch("image/*") },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(tr(lang, "gallery"), fontSize = 13.sp)
            }
            OutlinedButton(
                onClick = {
                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                        val (file, uri) = context.createCameraPhoto()
                        pendingCameraFile = file
                        pendingCameraUri = uri
                        cameraLauncher.launch(uri)
                    } else {
                        cameraPermLauncher.launch(Manifest.permission.CAMERA)
                    }
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Filled.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(tr(lang, "camera"), fontSize = 13.sp)
            }
            if (photoUri.isNotBlank()) {
                OutlinedButton(
                    onClick = {
                        deleteSavedPhoto(photoUri)
                        onPhotoChanged("")
                    }
                ) { Icon(Icons.Filled.Delete, contentDescription = tr(lang, "delete"), modifier = Modifier.size(18.dp), tint = RefError) }
            }
        }
        if (pendingCameraUri != null) {
            Text(tr(lang, "photo") + "…", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f), fontSize = 12.sp)
        }
    }
}

/** Circular avatar: the user's own photo when set, otherwise initials. */
@Composable
fun PhotoAvatar(name: String, photoUri: String, size: Dp = 56.dp, fontSize: Int = 18) {
    if (photoUri.isNotBlank()) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .border(3.dp, FarmGold, CircleShape)
                .background(RefSoftGreenBg),
            contentAlignment = Alignment.Center
        ) {
            AsyncImage(
                model = photoUri,
                contentDescription = name,
                modifier = Modifier.size(size).clip(CircleShape),
                contentScale = ContentScale.Crop,
                placeholder = rememberVectorPainter(Icons.Filled.Person),
                error = rememberVectorPainter(Icons.Filled.Person)
            )
        }
    } else {
        AvatarCircle(name, size = size, fontSize = fontSize)
    }
}
