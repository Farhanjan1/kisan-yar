package pk.farmapp.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import pk.farmapp.data.tr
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

/** Copy a picked image (gallery content URI) into private storage. Returns the saved file path, or null. */
fun Context.savePickedPhoto(uri: Uri): String? {
    return try {
        // Keep the original app's permission to the URI too, best effort.
        try {
            contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (_: Exception) { }
        val dir = File(filesDir, "photos").apply { if (!exists()) mkdirs() }
        val out = File(dir, "photo_${UUID.randomUUID()}.jpg")
        contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(out).use { output -> input.copyTo(output) }
        } ?: return null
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

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val saved = context.savePickedPhoto(uri)
            if (saved != null) onPhotoChanged(saved)
            else Toast.makeText(context, "Photo save nahi hui", Toast.LENGTH_SHORT).show()
        }
    }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok && pendingCameraFile != null) {
            onPhotoChanged(pendingCameraFile!!.absolutePath)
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
                    .background(Color(0xFFE8F5E9)),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = photoUri,
                    contentDescription = tr(lang, "photo"),
                    modifier = Modifier.fillMaxWidth().height(140.dp).clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop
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
            ) { Text("🖼️ " + tr(lang, "gallery"), fontSize = 13.sp) }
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
            ) { Text("📷 " + tr(lang, "camera"), fontSize = 13.sp) }
            if (photoUri.isNotBlank()) {
                OutlinedButton(
                    onClick = {
                        deleteSavedPhoto(photoUri)
                        onPhotoChanged("")
                    }
                ) { Text("🗑️", fontSize = 13.sp) }
            }
        }
        if (pendingCameraUri != null) {
            Text(tr(lang, "photo") + "…", color = Color.Gray, fontSize = 12.sp)
        }
    }
}

/** Circular avatar: the user's own photo when set, otherwise initials. */
@Composable
fun PhotoAvatar(name: String, photoUri: String, size: Dp = 64.dp, fontSize: Int = 22) {
    if (photoUri.isNotBlank()) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .border(3.dp, Color(0xFFC9A227), CircleShape)
                .background(Color(0xFFE8F5E9)),
            contentAlignment = Alignment.Center
        ) {
            AsyncImage(
                model = photoUri,
                contentDescription = name,
                modifier = Modifier.size(size).clip(CircleShape),
                contentScale = ContentScale.Crop
            )
        }
    } else {
        AvatarCircle(name, size = size, fontSize = fontSize)
    }
}
