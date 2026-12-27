package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.ProfileHelpers
import com.example.ui.theme.SgAccentBlue
import com.example.ui.theme.SgBgSecondary
import com.example.ui.theme.SgBorder
import com.example.ui.theme.SgPrimaryBlue
import com.example.ui.theme.SgSecondaryBlue

@Composable
fun CountryFlagBadge(
    countryName: String,
    countryCode: String = "",
    flagUrl: String = "",
    size: Dp = 40.dp,
    modifier: Modifier = Modifier
) {
    val inPreview = LocalInspectionMode.current
    val emoji = ProfileHelpers.countryFlagEmoji(countryName.ifBlank { countryCode })
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = SgBgSecondary,
        border = BorderStroke(1.dp, SgBorder),
        modifier = modifier.size(size)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            if (flagUrl.startsWith("https://") && !inPreview) {
                AsyncImage(
                    model = flagUrl,
                    contentDescription = "$countryName flag",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp))
                )
            } else if (emoji != "🏳️" && emoji != "🌍") {
                Text(
                    text = emoji,
                    fontSize = (size.value * 0.52f).sp
                )
            } else if (countryCode.isNotBlank()) {
                Text(
                    text = countryCode.uppercase().take(3),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = SgSecondaryBlue
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Flag,
                    contentDescription = null,
                    tint = SgSecondaryBlue,
                    modifier = Modifier.size(size * 0.5f)
                )
            }
        }
    }
}

@Composable
fun AssociationOrTeamLogo(
    name: String,
    shortCode: String = "",
    logoUrl: String = "",
    accentHex: String = "#00A8FF",
    size: Dp = 44.dp,
    isCircle: Boolean = true,
    modifier: Modifier = Modifier
) {
    val inPreview = LocalInspectionMode.current
    val accent = parseHexColor(accentHex, SgPrimaryBlue)
    val shape = if (isCircle) CircleShape else RoundedCornerShape(12.dp)
    Surface(
        shape = shape,
        color = accent.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
        modifier = modifier.size(size)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            if (logoUrl.startsWith("https://") && !inPreview) {
                AsyncImage(
                    model = logoUrl,
                    contentDescription = "$name logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(shape)
                )
            } else {
                val initials = shortCode.ifBlank {
                    name.split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.take(1) }
                }.uppercase().take(3).ifBlank { "SG" }
                if (initials.length <= 3 && initials != "SG") {
                    Text(
                        text = initials,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = (size.value * 0.28f).sp
                        ),
                        color = Color.White
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(size * 0.52f)
                    )
                }
            }
        }
    }
}

@Composable
fun PlayerAvatarOrDefault(
    fullName: String,
    photoUrl: String = "",
    size: Dp = 48.dp,
    modifier: Modifier = Modifier
) {
    val inPreview = LocalInspectionMode.current
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    listOf(SgAccentBlue.copy(alpha = 0.75f), SgBgSecondary)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        if (photoUrl.startsWith("https://") && !inPreview) {
            AsyncImage(
                model = photoUrl,
                contentDescription = "$fullName portrait",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(CircleShape)
            )
        } else {
            Icon(
                imageVector = Icons.Default.Person,
                contentDescription = "$fullName default avatar",
                tint = Color.White.copy(alpha = 0.88f),
                modifier = Modifier.size(size * 0.58f)
            )
        }
    }
}
