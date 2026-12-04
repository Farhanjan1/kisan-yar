package pk.farmapp.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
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
import pk.farmapp.ui.theme.RefDarkText
import pk.farmapp.ui.theme.RefHeaderGreen
import pk.farmapp.ui.theme.RefMidGreen
import pk.farmapp.ui.theme.RefMuted
import pk.farmapp.ui.theme.RefPaleBg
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
fun AvatarCircle(name: String, size: Dp = 64.dp, fontSize: Int = 22, photoUri: String = "") {
    if (photoUri.isNotBlank()) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .border(3.dp, FarmGold, CircleShape)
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
                color = Color.White, fontSize = fontSize.sp, fontWeight = FontWeight.Bold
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
            .padding(horizontal = 16.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AvatarCircle(farmName, photoUri = photoUri)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(farmName.ifBlank { "Farm" }, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = Color.White.copy(alpha = 0.9f), fontSize = 13.sp)
        }
        if (onSearch != null) {
            IconButton(onClick = onSearch) {
                Icon(Icons.Filled.Search, contentDescription = "Search", tint = Color.White)
            }
        }
        if (onMenu != null) {
            IconButton(onClick = onMenu) {
                Icon(Icons.Filled.MoreVert, contentDescription = "Menu", tint = Color.White)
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
            .padding(horizontal = 12.dp, vertical = 10.dp),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = RefBrightGreen),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AvatarCircle(farmerName, size = 58.dp, fontSize = 20, photoUri = photoUri)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(farmerName.ifBlank { "Farmer" }, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text(farmLine, color = Color.White.copy(alpha = 0.92f), fontSize = 13.sp)
            }
            IconButton(onClick = onSettings) {
                Icon(
                    Icons.Filled.Settings,
                    contentDescription = "Settings", tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}

/**
 * Reference sub-header, screenshot 02: solid green bar, back arrow,
 * centred bold title, menu dots.
 */
@Composable
fun RefSubHeader(title: String, theme: String = "green", onBack: () -> Unit, onMenu: (() -> Unit)? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(RefMidGreen, headerGreen(theme))))
            .padding(horizontal = 8.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
        }
        Text(
            title, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f), textAlign = TextAlign.Center
        )
        if (onMenu != null) {
            IconButton(onClick = onMenu) {
                Icon(Icons.Filled.MoreVert, contentDescription = "Menu", tint = Color.White)
            }
        } else {
            Spacer(Modifier.width(48.dp))
        }
    }
}

/**
 * Reference title-pill header, screenshot 05: green bar with a white
 * rounded card holding the back arrow + title.
 */
@Composable
fun RefTitlePillHeader(title: String, theme: String = "green", onBack: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(headerGreen(theme))
            .padding(12.dp)
    ) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = RefDarkText)
                }
                Text(title, color = RefDarkText, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** Plain green title bar used on inner screens (kept name for existing call sites). */
@Composable
fun VipHeader(title: String, subtitle: String = "", theme: String = "green") {
    val primary = themePrimary(theme)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.horizontalGradient(listOf(primary, FarmGreen, primary)),
                RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp)
            )
            .padding(horizontal = 18.dp, vertical = 16.dp)
    ) {
        Column {
            Text(title, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            if (subtitle.isNotEmpty()) {
                Text(subtitle, color = Color(0xFFFFF3C4), fontSize = 14.sp)
            }
            Spacer(Modifier.height(4.dp))
            Box(
                Modifier
                    .width(56.dp)
                    .height(4.dp)
                    .background(FarmGold, RoundedCornerShape(2.dp))
            )
        }
    }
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
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        tabs.forEachIndexed { i, (label, icon) ->
            val isSel = i == selected
            Card(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onSelect(i) },
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = if (isSel) 4.dp else 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(icon, contentDescription = label, tint = if (isSel) RefHeaderGreen else RefMuted, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.height(2.dp))
                    Text(
                        label,
                        fontSize = 13.sp,
                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSel) RefHeaderGreen else RefDarkText,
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
fun CropPhotoThumb(crop: Crop, size: Dp = 104.dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFFE8F5E9), Color(0xFFC8E6C9))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        if (crop.photoUri.isNotBlank()) {
            AsyncImage(
                model = crop.photoUri,
                contentDescription = crop.name,
                modifier = Modifier.size(size).clip(RoundedCornerShape(14.dp)),
                contentScale = ContentScale.Crop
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
            .height(200.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFFE8F5E9), Color(0xFFC8E6C9))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        if (crop.photoUri.isNotBlank()) {
            AsyncImage(
                model = crop.photoUri,
                contentDescription = crop.name,
                modifier = Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(16.dp)),
                contentScale = ContentScale.Crop
            )
        } else {
            Icon(
                Icons.Filled.Grass,
                contentDescription = crop.name,
                tint = FarmGreen,
                modifier = Modifier.size(96.dp)
            )
        }
    }
}

/** Reference profit pill, screenshot 01: light-green pill "Profit: +PKR 4,200  ↗ +12%". */
@Composable
fun ProfitPill(profit: Long, pct: Int) {
    Row(
        modifier = Modifier
            .background(RefProfitPillBg, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "Profit: +" + pkr(profit).replace("Rs ", "PKR "),
            color = RefProfitText, fontWeight = FontWeight.Bold, fontSize = 15.sp
        )
        Spacer(Modifier.width(14.dp))
        Text("↗ +$pct%", color = RefProfitText, fontWeight = FontWeight.Bold, fontSize = 15.sp)
    }
}

/** Reference dashboard stat card, screenshot 04: icon circle, label, big amount, sub-line. */
@Composable
fun RefStatCard(label: String, amount: Long, sub: String, icon: ImageVector, iconBg: Color, subColor: Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.animateContentSize(spring(stiffness = Spring.StiffnessMediumLow)),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) { Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp)) }
            Spacer(Modifier.height(6.dp))
            Text(label, fontSize = 13.sp, color = RefMuted, textAlign = TextAlign.Center)
            Text(pkr(amount), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = RefDarkText, textAlign = TextAlign.Center)
            Text(sub, fontSize = 12.sp, color = subColor, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun StatCard(label: String, amount: Long, color: Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.animateContentSize(spring(stiffness = Spring.StiffnessMediumLow)),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(label, fontSize = 13.sp, color = Color.Gray)
            Text(pkr(amount), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = color)
        }
    }
}

@Composable
fun VipCard(onClick: (() -> Unit)? = null, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(Modifier.padding(16.dp)) { content() }
    }
}

@Composable
fun RowLabelValue(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = Color.Gray, fontSize = 15.sp)
        Text(value, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
    }
}

@Composable
fun EditDeleteRow(lang: String, onEdit: () -> Unit, onDelete: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = onEdit) { Text("✏️ " + tr(lang, "edit")) }
        OutlinedButton(onClick = onDelete) { Text("🗑️ " + tr(lang, "delete")) }
    }
}

@Composable
fun ConfirmDeleteDialog(lang: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr(lang, "confirmDelete")) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB3261E))
            ) { Text(tr(lang, "delete")) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr(lang, "cancel")) } }
    )
}

@Composable
fun Field(label: String, value: String, onChange: (String) -> Unit, number: Boolean = false) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = if (number) KeyboardOptions(keyboardType = KeyboardType.Number) else KeyboardOptions.Default,
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        shape = RoundedCornerShape(12.dp)
    )
}

@Composable
fun EmptyText(lang: String) {
    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(tr(lang, "noData"), color = Color.Gray)
    }
}

@Composable
fun GoldButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().padding(vertical = 6.dp),
        colors = ButtonDefaults.buttonColors(containerColor = FarmGold, contentColor = Color.Black),
        shape = RoundedCornerShape(14.dp)
    ) { Text(text, fontWeight = FontWeight.Bold, fontSize = 16.sp) }
}

@Composable
fun GreenButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().padding(vertical = 6.dp),
        colors = ButtonDefaults.buttonColors(containerColor = FarmGreen, contentColor = Color.White),
        shape = RoundedCornerShape(14.dp)
    ) { Text(text, fontWeight = FontWeight.Bold, fontSize = 16.sp) }
}

/** Green check circle used on the selected language pill, screenshot 05. */
@Composable
fun GreenCheckCircle() {
    Box(
        modifier = Modifier
            .size(26.dp)
            .clip(CircleShape)
            .background(RefBrightGreen),
        contentAlignment = Alignment.Center
    ) {
        Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
    }
}

/** Theme colour circle, screenshot 05 — selected one shows a white check. */
@Composable
fun ThemeColorCircle(color: Color, selected: Boolean, label: String, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(color)
                .clickable { onClick() },
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
            }
        }
        if (label.isNotEmpty()) {
            Text(label, fontSize = 12.sp, color = RefDarkText, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
        }
    }
}
