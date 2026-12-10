package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DataSaverOn
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.TabletMac
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.LocalSheepWeatherPalette

@Composable
fun ProUpgradeDialog(
    isNight: Boolean,
    isDownloading: Boolean,
    onDownloadPro: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalSheepWeatherPalette.current
    val dialogBg = if (palette.isChristmas) palette.drawerBg else if (isNight) Color(0xFF0F172A) else Color(0xFFF8FAFC)
    val cardBg = if (palette.isChristmas) palette.cardBg else if (isNight) Color(0xFF162038) else Color.White
    val cardBorder = if (palette.isChristmas) palette.cardBorder else if (isNight) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.08f)
    val textColor = palette.textPrimary
    val subTextColor = palette.textSecondary

    val proObsidian = Color(0xFF0B0E14)
    val proObsidianElevated = Color(0xFF171C26)
    val proGold = Color(0xFFF59E0B)
    val proGoldLight = Color(0xFFFDE68A)

    Dialog(
        onDismissRequest = {
            if (!isDownloading) onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 460.dp)
                .testTag("pro_upgrade_dialog"),
            shape = RoundedCornerShape(26.dp),
            color = dialogBg,
            border = BorderStroke(1.dp, proGold.copy(alpha = 0.35f)),
            shadowElevation = 10.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Obsidian & Gold Hero Header Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            brush = Brush.verticalGradient(
                                listOf(proObsidian, proObsidianElevated)
                            )
                        )
                        .padding(horizontal = 20.dp, vertical = 18.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = proGold.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, proGold.copy(alpha = 0.55f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = proGoldLight,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = "FREE UPGRADE AVAILABLE",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.6.sp,
                                        color = proGoldLight
                                    )
                                }
                            }

                            IconButton(
                                onClick = { if (!isDownloading) onDismiss() },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("pro_upgrade_close_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close Pro Upgrade Offer",
                                    tint = Color(0xFFCBD5E1)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "Try Sheep Weather Pro",
                            fontSize = 21.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Install Pro side by side for free—same ad-free Aotearoa spirit, built for deeper forecasts.",
                            fontSize = 12.5.sp,
                            color = Color(0xFFD1D5DB),
                            lineHeight = 17.sp
                        )
                    }
                }

                // Features & Comparison Body
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = cardBg,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, cardBorder, RoundedCornerShape(16.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ProFeatureRow(
                                icon = Icons.Default.Radar,
                                title = "Live Weather Radar",
                                subtitle = "Animated rain, cloud & wind layers",
                                accent = proGold,
                                textColor = textColor,
                                subTextColor = subTextColor
                            )
                            ProFeatureRow(
                                icon = Icons.Default.Layers,
                                title = "Extended Deep-Dive & Themes",
                                subtitle = "72h+ breakdowns, Obsidian & Gold studio & custom widgets",
                                accent = proGold,
                                textColor = textColor,
                                subTextColor = subTextColor
                            )
                            ProFeatureRow(
                                icon = Icons.Default.TabletMac,
                                title = "Refined Tablet & Foldable UI",
                                subtitle = "Multi-pane dashboard + smart alerts",
                                accent = proGold,
                                textColor = textColor,
                                subTextColor = subTextColor
                            )
                        }
                    }

                    // Reassuring Lightweight Data-Saving Note
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isNight) Color(0xFF064E3B).copy(alpha = 0.38f) else Color(0xFFECFDF5),
                        border = BorderStroke(
                            1.dp,
                            if (isNight) Color(0xFF34D399).copy(alpha = 0.35f) else Color(0xFF059669).copy(alpha = 0.25f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.DataSaverOn,
                                contentDescription = null,
                                tint = if (isNight) Color(0xFF34D399) else Color(0xFF059669),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Or stay on this lightweight, ultra-low-data edition—you can always download Pro later in Settings.",
                                fontSize = 11.5.sp,
                                lineHeight = 15.sp,
                                color = if (isNight) Color(0xFFA7F3D0) else Color(0xFF065F46)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    // Primary Download Action
                    Button(
                        onClick = onDownloadPro,
                        enabled = !isDownloading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = proObsidian,
                            contentColor = proGoldLight
                        ),
                        border = BorderStroke(1.2.dp, proGold),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 50.dp)
                            .testTag("btn_download_pro_upgrade")
                    ) {
                        if (isDownloading) {
                            CircularProgressIndicator(
                                color = proGoldLight,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Starting Pro Download...",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.FileDownload,
                                contentDescription = null,
                                tint = proGoldLight,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Download Sheep Weather Pro (Free)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }

                    // Secondary Opt-Out Action
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !isDownloading,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, cardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("btn_dismiss_pro_upgrade")
                    ) {
                        Text(
                            text = "No thanks, stay lightweight",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = subTextColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProFeatureRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    textColor: Color,
    subTextColor: Color
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(17.dp)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = textColor
            )
            Text(
                text = subtitle,
                fontSize = 11.5.sp,
                color = subTextColor,
                lineHeight = 15.sp
            )
        }
    }
}
