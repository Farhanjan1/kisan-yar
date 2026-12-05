package pk.farmapp.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Grass
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import pk.farmapp.data.Crop
import pk.farmapp.data.pkr
import pk.farmapp.data.tr
import pk.farmapp.ui.theme.FarmGold
import pk.farmapp.ui.theme.FarmGreen
import pk.farmapp.ui.theme.RefBrightGreen
import pk.farmapp.ui.theme.RefHeaderGreen
import pk.farmapp.ui.theme.RefError
import pk.farmapp.ui.theme.RefMuted
import pk.farmapp.ui.theme.RefSoftGreenBg
import pk.farmapp.ui.theme.RefSoftGreenBgDeep
import pk.farmapp.ui.theme.RefSubtitleGold
import pk.farmapp.ui.theme.RefProfitPillBg
import pk.farmapp.ui.theme.RefProfitText
import pk.farmapp.ui.theme.headerGreen
import pk.farmapp.ui.theme.themePrimary

/** Initials for the circular profile avatar (ref 01 / 04). */
fun initialsOf(name: String): String {
    val parts = name.trim().split(" ").filter { it.isNotBlank() }
    return when {
        parts.isEmpty() -> "F"
        parts.size == 1 -> parts[0].take(1).uppercase()
        else -> (parts[0].take(1) + parts[1].take(1)).uppercase()
    }
}

/**
 * Circular profile photo — the user's own picked photo when set,
 * otherwise the gold-ring / green-fill initials placeholder.
 */
@Composable
fun AvatarCircle(name: String, size: Dp = 40.dp, fontSize: Int = 14, photoUri: String = "") {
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
                placeholder = rememberVectorPainter(Icons.Filled.Grass),
                error = rememberVectorPainter(Icons.Filled.Grass)
            )
        }
    } else {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(FarmGreen)
                .border(3.dp, FarmGold, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                initialsOf(name.ifBlank { "Farm" }),
                color = MaterialTheme.colorScheme.onPrimary, fontSize = fontSize.sp, fontWeight = FontWeight.Bold
            )
        }
    }
}

/**
 * Reference header, screenshot 01: solid deep-green bar, circular profile
 * photo left, farm name + "Punjab, Pakistan • Active today", search + menu.
 */
@Composable
fun RefProfileHeader(
    farmName: String,
    subtitle: String,
    theme: String = "green",
    photoUri: String = "",
    onSearch: (() -> Unit)? = null,
    onMenu: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(headerGreen(theme))
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AvatarCircle(farmName, photoUri = photoUri)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(farmName.ifBlank { "Farm" }, color = MaterialTheme.colorScheme.onPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f), fontSize = 12.sp)
        }
        if (onSearch != null) {
            IconButton(onClick = onSearch) {
                Icon(Icons.Filled.Search, contentDescription = "Search", tint = MaterialTheme.colorScheme.onPrimary)
            }
        }
        if (onMenu != null) {
            IconButton(onClick = onMenu) {
                Icon(Icons.Filled.MoreVert, contentDescription = "Menu", tint = MaterialTheme.colorScheme.onPrimary)
            }
        }
    }
}

/**
 * Reference dashboard header card, screenshot 04: bright-green rounded card
 * with profile photo, name, farm • location, gear icon.
 */
@Composable
fun DashboardHeaderCard(
    farmerName: String,
    farmLine: String,
    theme: String = "green",
    photoUri: String = "",
    onSettings: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = RefBrightGreen),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AvatarCircle(farmerName, size = 40.dp, fontSize = 14, photoUri = photoUri)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(farmerName.ifBlank { "Farmer" }, color = MaterialTheme.colorScheme.onPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(farmLine, color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.92f), fontSize = 12.sp)
            }
            IconButton(onClick = onSettings) {
                Icon(
                    Icons.Filled.Settings,
                    contentDescription = "Settings", tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/**
 * Single shared header implementation (Minor 3): one visual style —
 * the VipHeader green gradient with gold underline — used by both
 * [VipHeader] and [RefSubHeader]. Call sites are untouched; both keep
 * their names and signatures.
 */
@Composable
private fun SharedHeader(
    title: String,
    subtitle: String = "",
    theme: String = "green",
    onBack: (() -> Unit)? = null,
    onMenu: (() -> Unit)? = null
) {
    val primary = themePrimary(theme)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.horizontalGradient(listOf(primary, FarmGreen, primary)),
                RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp)
            )
            .padding(horizontal = 8.dp, vertical = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onPrimary)
                }
            } else {
                Spacer(Modifier.width(8.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(title, color = MaterialTheme.colorScheme.onPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                if (subtitle.isNotEmpty()) {
                    Text(subtitle, color = RefSubtitleGold, fontSize = 12.sp)
                }
                Spacer(Modifier.height(2.dp))
                Box(
                    Modifier
                        .width(40.dp)
                        .height(3.dp)
                        .background(FarmGold, RoundedCornerShape(2.dp))
                )
            }
            if (onMenu != null) {
                IconButton(onClick = onMenu) {
                    Icon(Icons.Filled.MoreVert, contentDescription = "Menu", tint = MaterialTheme.colorScheme.onPrimary)
                }
            } else if (onBack != null) {
                Spacer(Modifier.width(48.dp))
            } else {
                Spacer(Modifier.width(8.dp))
            }
        }
    }
}

/**
 * Reference sub-header, screenshot 02: now renders the single shared
 * header style (green gradient, back arrow, title, optional menu).
 */
@Composable
fun RefSubHeader(title: String, theme: String = "green", onBack: () -> Unit, onMenu: (() -> Unit)? = null) {
    SharedHeader(title = title, theme = theme, onBack = onBack, onMenu = onMenu)
}

/** Plain green title bar used on inner screens (kept name for existing call sites). */
@Composable
fun VipHeader(title: String, subtitle: String = "", theme: String = "green") {
    SharedHeader(title = title, subtitle = subtitle, theme = theme)
}

/**
 * Reference pill tabs, screenshots 01 + 04: white rounded pills in a row,
 * icon + label; selected pill has green bold text + a green underline bar.
 */
@Composable
fun PillTabs(
    tabs: List<Pair<String, ImageVector>>,
    selected: Int,
    onSelect: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        tabs.forEachIndexed { i, (label, icon) ->
            val isSel = i == selected
            Card(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onSelect(i) },
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = if (isSel) 2.dp else 1.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(icon, contentDescription = label, tint = if (isSel) RefHeaderGreen else RefMuted, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.height(2.dp))
                    Text(
                        label,
                        fontSize = 12.sp,
                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSel) RefHeaderGreen else MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(4.dp))
                    Box(
                        Modifier
                            .width(44.dp)
                            .height(3.dp)
                            .background(if (isSel) RefHeaderGreen else Color.Transparent, RoundedCornerShape(2.dp))
                    )
                }
            }
        }
    }
}

/** Crop photo: real picked photo if present, else a crisp vector leaf on a soft green gradient (never a blurry emoji). */
@Composable
fun CropPhotoThumb(crop: Crop, size: Dp = 56.dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.verticalGradient(
                    listOf(RefSoftGreenBg, RefSoftGreenBgDeep)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        if (crop.photoUri.isNotBlank()) {
            AsyncImage(
                model = crop.photoUri,
                contentDescription = crop.name,
                modifier = Modifier.size(size).clip(RoundedCornerShape(12.dp)),
                contentScale = ContentScale.Crop,
                placeholder = rememberVectorPainter(Icons.Filled.Grass),
                error = rememberVectorPainter(Icons.Filled.Grass)
            )
        } else {
            Icon(
                Icons.Filled.Grass,
                contentDescription = crop.name,
                tint = FarmGreen,
                modifier = Modifier.size(size * 0.48f)
            )
        }
    }
}

/** Wide photo banner for the detail screen, screenshot 02. */
@Composable
fun CropPhotoBanner(crop: Crop, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(140.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.verticalGradient(
                    listOf(RefSoftGreenBg, RefSoftGreenBgDeep)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        if (crop.photoUri.isNotBlank()) {
            AsyncImage(
                model = crop.photoUri,
                contentDescription = crop.name,
                modifier = Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(12.dp)),
                contentScale = ContentScale.Crop,
                placeholder = rememberVectorPainter(Icons.Filled.Grass),
                error = rememberVectorPainter(Icons.Filled.Grass)
            )
        } else {
            Icon(
                Icons.Filled.Grass,
                contentDescription = crop.name,
                tint = FarmGreen,
                modifier = Modifier.size(40.dp)
            )
        }
    }
}

/** Reference profit pill, screenshot 01: light-green pill "Munafa: +PKR 4,200  ↗ +12%". */
@Composable
fun ProfitPill(profit: Long, pct: Int, lang: String = "ur") {
    Row(
        modifier = Modifier
            .background(RefProfitPillBg, RoundedCornerShape(8.dp))
            .padding(horizontal = 6.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            tr(lang, "profit") + ": +" + pkr(profit).replace("Rs ", "PKR "),
            color = RefProfitText, fontWeight = FontWeight.Bold, fontSize = 14.sp
        )
        Spacer(Modifier.width(8.dp))
        Text("↗ +$pct%", color = RefProfitText, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    }
}

/** Reference dashboard stat card, screenshot 04: icon circle, label, big amount, sub-line. */
@Composable
fun RefStatCard(label: String, amount: Long, sub: String, icon: ImageVector, iconBg: Color, subColor: Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.animateContentSize(spring(stiffness = Spring.StiffnessMediumLow)),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) { Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(18.dp)) }
            Spacer(Modifier.height(6.dp))
            Text(label, fontSize = 12.sp, color = RefMuted, textAlign = TextAlign.Center)
            // Amount never wraps: small "Rs" + number on one line.
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                Text("Rs ", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Text(
                    pkr(amount).removePrefix("Rs "), fontSize = 16.sp, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface, maxLines = 1
                )
            }
            Text(sub, fontSize = 12.sp, color = subColor, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun StatCard(label: String, amount: Long, color: Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.animateContentSize(spring(stiffness = Spring.StiffnessMediumLow)),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.padding(10.dp)) {
            Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
            // Amount never wraps: small "Rs" + number on one line.
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Rs ", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = color)
                Text(pkr(amount).removePrefix("Rs "), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = color, maxLines = 1)
            }
        }
    }
}

@Composable
fun VipCard(onClick: (() -> Unit)? = null, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.padding(14.dp)) { content() }
    }
}

@Composable
fun RowLabelValue(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f), fontSize = 14.sp)
        Text(value, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
    }
}


@Composable
fun ConfirmDeleteDialog(lang: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { FormTitle(tr(lang, "confirmDelete")) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = RefError)
            ) { Text(tr(lang, "delete"), fontSize = 14.sp) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr(lang, "cancel"), fontSize = 14.sp) } }
    )
}

@Composable
fun Field(label: String, value: String, onChange: (String) -> Unit, number: Boolean = false) {
    // Shared compact premium form field — sizes come from the user's saved
    // settings (Settings > Size Settings) via LocalFormSizes, provided at
    // the app root in FarmAppScreen. Defaults are the compact sizes used
    // before this feature (14sp text, 12sp label, 48dp tall).
    val sizes = LocalFormSizes.current
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label, fontSize = 12.sp) },
        textStyle = TextStyle(fontSize = sizes.textSp.sp),
        singleLine = true,
        keyboardOptions = if (number) KeyboardOptions(keyboardType = KeyboardType.Number) else KeyboardOptions.Default,
        modifier = Modifier.fillMaxWidth().height(sizes.fieldHeightDp.dp).padding(vertical = 3.dp),
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = RefHeaderGreen,
            focusedLabelColor = RefHeaderGreen,
            cursorColor = RefHeaderGreen
        )
    )
}

/**
 * Manual form sizes (user's Settings > Size Settings). Provided once at the
 * app root in FarmAppScreen from the saved settings; Field() and FormTitle()
 * read them here, so ALL 18 entry dialogs follow the user's sizes with no
 * call-site changes. The default value is the compact size used before this
 * feature existed, so anything composed outside the provider is unchanged.
 */
data class FormSizes(val titleSp: Int = 18, val textSp: Int = 14, val fieldHeightDp: Int = 48)

val LocalFormSizes = compositionLocalOf { FormSizes() }

/** Shared compact premium form style: dialog title — size from the user's saved settings. */
@Composable
fun FormTitle(text: String) {
    Text(text, fontSize = LocalFormSizes.current.titleSp.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
}

/** Shared compact premium form style: section label inside entry forms, 12sp semi-bold. */
@Composable
fun FormSectionLabel(text: String) {
    Text(text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = RefMuted)
}

@Composable
fun EmptyText(lang: String) {
    // Principal fix: empty state now has an icon + guidance, not just bare text.
    Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Filled.Inbox, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f), modifier = Modifier.size(24.dp))
        Spacer(Modifier.height(8.dp))
        Text(tr(lang, "noData"), fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
        Spacer(Modifier.height(4.dp))
        Text(tr(lang, "emptyHint"), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
    }
}

@Composable
fun GoldButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().padding(vertical = 2.dp),
        colors = ButtonDefaults.buttonColors(containerColor = FarmGold, contentColor = MaterialTheme.colorScheme.onSecondary),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(12.dp)
    ) { Text(text, fontWeight = FontWeight.Bold, fontSize = 14.sp) }
}

@Composable
fun GreenButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().padding(vertical = 2.dp),
        colors = ButtonDefaults.buttonColors(containerColor = FarmGreen, contentColor = MaterialTheme.colorScheme.onPrimary),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(12.dp)
    ) { Text(text, fontWeight = FontWeight.Bold, fontSize = 14.sp) }
}

/** Green check circle used on the selected language pill, screenshot 05. */
@Composable
fun GreenCheckCircle() {
    Box(
        modifier = Modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(RefBrightGreen),
        contentAlignment = Alignment.Center
    ) {
        Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(14.dp))
    }
}

