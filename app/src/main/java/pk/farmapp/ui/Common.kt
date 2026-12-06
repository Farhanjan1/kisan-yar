package pk.farmapp.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Grass
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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

/** Circular crop avatar for WhatsApp-style rows: the picked photo when
 *  set, otherwise the same crisp vector leaf on soft green. Unlike
 *  CropPhotoThumb (rounded 12dp square) this is a true circle, like a
 *  WhatsApp chat avatar. */
@Composable
fun CropAvatar(crop: Crop, size: Dp = 48.dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(RefSoftGreenBg),
        contentAlignment = Alignment.Center
    ) {
        if (crop.photoUri.isNotBlank()) {
            AsyncImage(
                model = crop.photoUri,
                contentDescription = crop.name,
                modifier = Modifier.size(size).clip(CircleShape),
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
        Column(Modifier.padding(LocalCardSizes.current.padDp.dp)) { content() }
    }
}

@Composable
fun RowLabelValue(label: String, value: String) {
    // Card-size aware: the label/value rows inside list cards (VipCard and
    // the Home pill cards) grow/shrink with the user's card-size setting.
    val fs = LocalCardSizes.current.labelSp
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f), fontSize = fs.sp)
        Text(value, fontWeight = FontWeight.SemiBold, fontSize = fs.sp, color = MaterialTheme.colorScheme.onSurface)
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

/**
 * Compact modern entry dialog (user-approved design v10 — the old
 * AlertDialog entry forms opened as BIG full-screen screens, user
 * complaint with real screenshots). This is a small centered floating
 * card instead: 24dp rounded corners, dimmed scrim behind (the
 * background screen stays visible), green header band with gold corner
 * accents + gold X close button, scrollable compact body, small Cancel /
 * Save buttons pinned at the bottom. Use for EVERY add/edit entry dialog
 * (Crop, Udhar, Tubewell, Reminder, Workers, Tractor, Stock, Sales,
 * Land, Family, Mandi). Save logic is unchanged — callers pass their old
 * confirmButton onClick body as [onSave].
 */
@Composable
fun CompactDialog(
    lang: String,
    title: String,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(0.92f).fillMaxHeight(0.85f),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(Modifier.fillMaxSize()) {
                // Green header band with gold corner accents + gold X.
                Box(
                    modifier = Modifier.fillMaxWidth().background(RefHeaderGreen)
                ) {
                    Box(
                        Modifier.size(26.dp).offset((-13).dp, (-13).dp)
                            .background(FarmGold, CircleShape).align(Alignment.TopStart)
                    )
                    Box(
                        Modifier.size(26.dp).offset(13.dp, (-13).dp)
                            .background(FarmGold, CircleShape).align(Alignment.TopEnd)
                    )
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            title, fontWeight = FontWeight.Bold, fontSize = 18.sp,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                        // Plain clickable Box, NOT IconButton: M3 IconButton
                        // forces a 48dp minimum touch target, so this "32dp"
                        // X rendered at 48dp and made the header taller.
                        Box(
                            modifier = Modifier.size(32.dp).clip(CircleShape).background(FarmGold).clickable { onDismiss() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = tr(lang, "cancel"), tint = RefHeaderGreen, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                Box(Modifier.fillMaxWidth().height(2.dp).background(FarmGold))
                // Scrollable compact body.
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) { content() }
                // Small Cancel / Save buttons.
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text(tr(lang, "cancel"), fontSize = 14.sp)
                    }
                    Button(
                        onClick = onSave,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = FarmGreen,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) { Text(tr(lang, "save"), fontSize = 14.sp, fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

/**
 * #5: Urdu/Arabic-Indic digits (۱۲۳ / ١٢٣) — Char.isDigit() accepts them
 * but toLongOrNull()/toDoubleOrNull() parse ASCII only, so "۱۲۳" silently
 * became 0. Normalise BOTH ranges to ASCII before the isDigit() filter.
 * Both branches are explicit (each digit from its own base) so a future
 * reader never has to guess which range a branch covers.
 * PIN fields must NOT use this — a PIN is stored/compared as a string,
 * so an Urdu-digit PIN already works consistently there.
 */
fun normalizeDigits(input: String): String =
    input.map { c ->
        when (c) {
            in '۰'..'۹' -> '0' + (c - '۰') // Urdu/Farsi digits U+06F0–U+06F9
            in '٠'..'٩' -> '0' + (c - '٠') // Arabic digits U+0660–U+0669
            else -> c
        }
    }.joinToString("")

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

/**
 * Card display sizes (Settings > Size Settings, user correction build 71):
 * card size (small / normal / large) + cards per row (2/3/4/5/10), applied
 * to EVERY card/list screen — Sabziyan, Udhar Khata and all others.
 * Provided at the app root from saved settings via LocalCardSizes,
 * same pattern as LocalFormSizes. Read it in any shared card composable
 * (VipCard, RecentCropCard, crop list card); screens read the same values
 * from state.settings directly for the grid column count.
 */
data class CardSizes(val size: String = "normal", val perRow: Int = 1) {
    /** Only the user-chosen values are valid; anything else falls back to 2. */
    val perRowSafe: Int get() = if (perRow in listOf(1, 2, 3, 4, 5, 10)) perRow else 2
    /** Title font size inside list cards (sp). */
    val titleSp: Int get() = when (size) { "small" -> 14; "large" -> 18; else -> 16 }
    /** Subtitle / body font size inside list cards (sp). */
    val bodySp: Int get() = when (size) { "small" -> 11; "large" -> 13; else -> 12 }
    /** Label/value row font size inside cards (sp) — normal keeps the approved 14sp. */
    val labelSp: Int get() = when (size) { "small" -> 12; "large" -> 16; else -> 14 }
    /** Profit / accent line font size inside crop cards (sp). */
    val accentSp: Int get() = when (size) { "small" -> 13; "large" -> 16; else -> 14 }
    /** Inner padding of VipCard and list cards (dp). TEACHER FIX: the padding
     *  must shrink with density — at 10 cards per row a cell is only ~34dp
     *  wide, so the old fixed 10-18dp padding left ~6dp of content and every
     *  card rendered as an empty sliver. Dense grids use 2-8dp instead. */
    val padDp: Int get() = when {
        perRowSafe >= 10 -> 2
        perRowSafe >= 5 -> 4
        perRowSafe >= 4 -> 8
        size == "small" -> 10
        size == "large" -> 18
        else -> 14
    }
    /** Ultra-dense grid (10 per row): cards are name-only chips. */
    val tiny: Boolean get() = perRowSafe >= 10
    /** Photo thumbnail size in crop cards (dp). */
    val thumbDp: Int get() = when (size) { "small" -> 40; "large" -> 72; else -> 56 }
    /** Horizontal margin of a full-width list card (dp). In a multi-card
     *  row the row itself carries the outer margin, so cards use less. */
    val cardSideDp: Int get() = when {
        perRowSafe <= 1 -> 16
        perRowSafe <= 3 -> 8
        else -> 2
    }
    /** Dense grid: at 4+ cards per row a card shows name + key line only
     *  (no thumbnail / action buttons — they cannot fit in a narrow cell).
     *  Edit/Delete stay available from the detail screen. */
    val compact: Boolean get() = perRowSafe >= 4
}

val LocalCardSizes = compositionLocalOf { CardSizes() }

/**
 * Renders a list of cards inside a LazyColumn in rows of [perRow] cards
 * (1/2/3/4/5/10, from Settings). Each card keeps its own content; the row
 * gives every card an equal share of the width. The last row is padded
 * with spacers so its cards keep the same width as a full row.
 * Use this instead of LazyListScope.items for EVERY card/list screen.
 */
fun <T> LazyListScope.cardGridItems(
    list: List<T>,
    perRow: Int,
    key: ((T) -> Any)? = null,
    content: @Composable (T) -> Unit
) {
    val n = if (perRow in listOf(1, 2, 3, 4, 5, 10)) perRow else 2
    if (n <= 1) {
        if (key != null) items(list, key = key) { item -> content(item) }
        else items(list) { item -> content(item) }
        return
    }
    val rows = list.chunked(n)
    if (key != null) {
        items(rows, key = { row -> key(row.first()) }) { row -> CardGridRow(row, n, content) }
    } else {
        items(rows) { row -> CardGridRow(row, n, content) }
    }
}

/** One row of a card grid: equal-width cells with a small gap between them. */
@Composable
private fun <T> CardGridRow(row: List<T>, perRow: Int, content: @Composable (T) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(if (perRow >= 5) 4.dp else 8.dp)
    ) {
        row.forEach { item ->
            Box(Modifier.weight(1f)) { content(item) }
        }
        repeat(perRow - row.size) { Spacer(Modifier.weight(1f)) }
    }
}

/**
 * TEACHER FIX: a true 24dp icon button for dense grids. Material3 IconButton
 * forces a 48dp minimum touch target, so two of them can never fit in a
 * 4-5-per-row cell — that is why the Student's VipCard lists overflowed.
 * A plain clickable Box really is 24dp. Used only at 4+ cards per row;
 * at 2-3 per row the full-size buttons stay.
 */
@Composable
fun CompactIconButton(icon: ImageVector, tint: Color, onClick: () -> Unit) {
    Box(
        Modifier.size(24.dp).clip(CircleShape).clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp), tint = tint)
    }
}

/**
 * TEACHER FIX: one density-aware wrapper for EVERY VipCard list.
 * The Student only added compact branches to the crop list and the Home
 * pills; the Udhar / Tubewell / Workers / Tractor / Stock / Sales / Land /
 * Family / Mandi / Reminders / Reports / Calendar / Doctor lists kept their
 * full layout (text buttons, RowLabelValues, 48dp icon buttons) at every
 * density, so at 4-5-10 cards per row their buttons drew outside the card.
 * DensityCard fixes all of them in one place:
 *  - 2-3 per row: the original full content (buttons, all lines) unchanged.
 *  - 4-5 per row: name + ONE key line; tap opens/edits the item; only a
 *    small 24dp delete icon (plus the edit icon when onEdit is given).
 *  - 10 per row: name only + a small delete icon; tap opens/edits.
 * Edit/Delete stay reachable at every density — nothing is hidden without
 * an entry point (tap opens the item, delete icon stays on the card).
 */
@Composable
fun DensityCard(
    name: String,
    keyLine: String? = null,
    onOpen: (() -> Unit)? = null,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    fullContent: @Composable () -> Unit
) {
    val cs = LocalCardSizes.current
    VipCard(onClick = onOpen) {
        if (cs.tiny) {
            Text(name, fontWeight = FontWeight.Bold, fontSize = cs.titleSp.sp, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (onDelete != null) {
                Spacer(Modifier.height(2.dp))
                CompactIconButton(Icons.Filled.Delete, RefError) { onDelete() }
            }
        } else if (cs.compact) {
            Text(name, fontWeight = FontWeight.Bold, fontSize = cs.titleSp.sp, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (keyLine != null) {
                Text(keyLine, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f), fontSize = cs.bodySp.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (onEdit != null || onDelete != null) {
                Spacer(Modifier.height(4.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (onEdit != null) CompactIconButton(Icons.Filled.Edit, RefHeaderGreen) { onEdit() }
                    if (onDelete != null) CompactIconButton(Icons.Filled.Delete, RefError) { onDelete() }
                }
            }
        } else {
            fullContent()
        }
    }
}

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

