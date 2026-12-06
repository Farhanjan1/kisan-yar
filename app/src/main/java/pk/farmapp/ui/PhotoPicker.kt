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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.ButtonDefaults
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
import com.canhub.cropper.CropImage
import com.canhub.cropper.CropImageContract
import com.canhub.cropper.CropImageContractOptions
import com.canhub.cropper.CropImageOptions
import com.canhub.cropper.CropImageView
import pk.farmapp.data.tr
import pk.farmapp.ui.theme.FarmGold
import pk.farmapp.ui.theme.RefError
import pk.farmapp.ui.theme.RefHeaderGreen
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
 *
 * Crop (user complaint, build 40): picking a photo used to save it
 * directly with no crop step. Now EVERY pick (gallery and camera) opens
 * the crop screen first: the user chooses the crop size (Square 1:1,
 * 4:3, 16:9 or Free), drags / adjusts the crop area, and only the
 * cropped image is saved. Cancelling the crop keeps the old photo.
 */

/** Crop size choices offered before picking a photo. CUSTOM uses the user's
 *  own saved ratio (Settings > Size Settings, cropCustomX : cropCustomY). */
private enum class CropRatio(val x: Int, val y: Int) {
    SQUARE(1, 1),
    R43(4, 3),
    R169(16, 9),
    FREE(0, 0),
    CUSTOM(0, 0)
}

private fun CropRatio.label(lang: String, customX: Int = 1, customY: Int = 1): String = when (this) {
    CropRatio.SQUARE -> "1:1"
    CropRatio.R43 -> "4:3"
    CropRatio.R169 -> "16:9"
    CropRatio.FREE -> tr(lang, "cropFree")
    // Custom chip shows the saved ratio with a star, e.g. "★ 3:2" — the
    // star keeps it distinct from the Square chip even when the saved
    // ratio is 1:1 (both would otherwise read "1:1").
    CropRatio.CUSTOM -> "★ $customX:$customY"
}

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
        // TEACHER FIX (OOM): NEVER decode the full-resolution bitmap.
        // A 50MP camera photo (Vivo Y29) is ~150-200MB as ARGB_8888 —
        // decoding it whole kills the process with OutOfMemoryError and
        // the app just closes (no toast, no crash dialog). So:
        // 1) read the dimensions only (inJustDecodeBounds allocates nothing),
        // 2) pick a power-of-two inSampleSize so the longest side is ≤1280px,
        // 3) decode sampled on a FRESH stream (the bounds pass consumed the first).
        // Peak bitmap is then ~5MB instead of ~200MB.
        val bounds = BitmapFactory.Options()
        contentResolver.openInputStream(uri)?.use { input ->
            bounds.inJustDecodeBounds = true
            BitmapFactory.decodeStream(input, null, bounds)
        }
        val longest = maxOf(bounds.outWidth, bounds.outHeight)
        var sample = 1
        while (longest / sample > 1280) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val bitmap = contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input, null, opts)
        }
        if (bitmap != null) {
            // Compressed + downscaled save (Minor 11): no full-size originals kept.
            val scaled = downscaleBitmap(bitmap)
            FileOutputStream(out).use { output ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 85, output)
            }
            // downscaleBitmap already recycled `bitmap` when it made a new
            // one; recycle exactly once, whichever bitmap survived.
            if (scaled != bitmap) scaled.recycle() else bitmap.recycle()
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
 * Photo picker row: crop-size selector + preview + "Gallery" + "Camera" +
 * "Remove" buttons. [photoUri] is the saved private file path ("" = no photo yet).
 * [onPhotoChanged] receives the new saved path (or "" when removed).
 * [defaultSquare] — true for the profile photo (square avatar), false for
 * sabzi / farm photos (free crop by default; the user can still pick a ratio).
 * [hidePreview] — true on the compact profile screen, which shows a small
 * circular avatar above the picker instead of the 140dp photo preview.
 * [customX]/[customY] — the user's saved custom ratio (Settings > Size
 * Settings), used when the Custom chip is selected.
 *
 * Flow: Gallery/Camera pick -> crop screen (chosen ratio, drag to adjust)
 * -> cropped image saved into filesDir/photos/. Cancelling the crop keeps
 * the old photo and saves nothing. With FREE (the default for profile
 * photos since design v10) the cropper opens unconstrained, so the user
 * can crop the photo exactly as they like.
 */
@Composable
fun PhotoPickerRow(
    lang: String,
    photoUri: String,
    onPhotoChanged: (String) -> Unit,
    defaultSquare: Boolean = false,
    customX: Int = 1,
    customY: Int = 1,
    hidePreview: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    // Files created during THIS picker session (Minor 11): if the user picks
    // a replacement photo, the earlier session file is an orphan — delete it.
    // A cancelled camera shot also leaves its (empty) file behind — deleted below.
    var sessionFiles by remember { mutableStateOf(listOf<String>()) }
    // Crop size chosen by the user; profile photos default to square 1:1.
    var cropRatio by remember(defaultSquare) { mutableStateOf(if (defaultSquare) CropRatio.SQUARE else CropRatio.FREE) }

    /** Save a picked/cropped uri into private storage and report it. */
    fun saveAndReport(uri: Uri) {
        val saved = context.savePickedPhoto(uri)
        if (saved != null) {
            sessionFiles.filter { it != saved }.forEach { deleteSavedPhoto(it) }
            sessionFiles = listOf(saved)
            onPhotoChanged(saved)
        } else Toast.makeText(context, "Photo save nahi hui", Toast.LENGTH_SHORT).show()
    }

    /** The camera temp file is only needed until the crop finishes. */
    fun clearCameraTemp() {
        pendingCameraFile?.let { deleteSavedPhoto(it.absolutePath) }
        pendingCameraFile = null
        pendingCameraUri = null
    }

    val cropLauncher = rememberLauncherForActivityResult(CropImageContract()) { result ->
        if (result.isSuccessful) {
            val croppedUri = result.uriContent
            if (croppedUri != null) saveAndReport(croppedUri)
            else Toast.makeText(context, tr(lang, "cropFailed"), Toast.LENGTH_SHORT).show()
        } else {
            // Cancelled or failed: keep the old photo, save nothing, no crash.
            // Teacher fix: a plain cancel used to show the "crop failed"
            // toast too (CancelledResult carries a Cancellation error), which
            // wrongly tells the user the crop failed. Cancel stays silent;
            // only a real error shows the toast.
            if (result.error != null && result !is CropImage.CancelledResult) {
                Toast.makeText(context, tr(lang, "cropFailed"), Toast.LENGTH_SHORT).show()
            }
        }
        clearCameraTemp()
    }

    fun launchCrop(sourceUri: Uri) {
        // Teacher fix: CropImageOptions has NO named-arg constructor in
        // CanHub 4.3.0 (verified against the real 4.3.0 source) — it is an
        // open class with a no-arg constructor and mutable @JvmField vars.
        // The Student's CropImageOptions(guidelines = ..., ...) call would
        // NOT compile. Set the fields on a default instance instead.
        val options = CropImageOptions().apply {
            guidelines = CropImageView.Guidelines.ON
            fixAspectRatio = cropRatio != CropRatio.FREE
            if (cropRatio != CropRatio.FREE) {
                // Custom chip: the user's own saved ratio from Settings.
                aspectRatioX = if (cropRatio == CropRatio.CUSTOM) customX else cropRatio.x
                aspectRatioY = if (cropRatio == CropRatio.CUSTOM) customY else cropRatio.y
            }
            outputCompressFormat = Bitmap.CompressFormat.JPEG
            outputCompressQuality = 90
            activityTitle = tr(lang, "cropPhoto")
        }
        cropLauncher.launch(CropImageContractOptions(uri = sourceUri, cropImageOptions = options))
    }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) launchCrop(uri)
    }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok && pendingCameraUri != null) {
            launchCrop(pendingCameraUri!!)
        } else {
            // Cancelled camera shot: delete the temp file created for it.
            clearCameraTemp()
        }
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
        // Crop size selector: the user picks the size before choosing a photo.
        Text(tr(lang, "cropSize"), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CropRatio.values().forEach { ratio ->
                val selected = ratio == cropRatio
                OutlinedButton(
                    onClick = { cropRatio = ratio },
                    modifier = Modifier.weight(1f).height(32.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                    colors = if (selected) ButtonDefaults.outlinedButtonColors(
                        containerColor = RefHeaderGreen,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ) else ButtonDefaults.outlinedButtonColors()
                ) { Text(ratio.label(lang, customX, customY), fontSize = 12.sp) }
            }
        }
        Spacer(Modifier.height(8.dp))
        // Preview of the currently saved photo, if any (hidden on the
        // compact profile screen, which shows a circular avatar instead).
        if (photoUri.isNotBlank() && !hidePreview) {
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
                Text(tr(lang, "gallery"), fontSize = 12.sp)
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
                Text(tr(lang, "camera"), fontSize = 12.sp)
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
