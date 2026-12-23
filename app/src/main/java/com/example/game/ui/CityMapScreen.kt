package com.example.game.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.Strings
import com.example.game.data.ProgressData
import com.example.ui.theme.BeamBlue
import com.example.ui.theme.BeamGreen
import com.example.ui.theme.BeamRed
import com.example.ui.theme.BeamWhite
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.NightBg
import com.example.ui.theme.NightBgDeep
import com.example.ui.theme.PanelBorder
import com.example.ui.theme.PanelSurface
import com.example.ui.theme.PanelSurfaceElevated
import com.example.ui.theme.PortalColorA
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun CityMapScreen(
    progress: ProgressData,
    onSelectWorld: (Int) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val totalStars = progress.totalStars()
    val maxStars = ProgressData.TOTAL_WORLDS * ProgressData.MAX_WORLD_STARS

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NightBg)
    ) {
        // Atmospheric generated city skyline blended smoothly into #0B1026
        Image(
            painter = painterResource(id = R.drawable.img_city_skyline_1798010307919),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .align(Alignment.TopCenter),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(270.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            NightBg.copy(alpha = 0.25f),
                            NightBg.copy(alpha = 0.72f),
                            NightBg,
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 16.dp),
            ) {
                // Top bar: settings + stars + hints
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StatBadge(
                            icon = Icons.Rounded.Star,
                            tint = GoldAccent,
                            text = Strings.TOTAL_STARS_FORMAT.format(totalStars, maxStars),
                            tag = "total_stars_badge",
                        )
                        StatBadge(
                            icon = Icons.Rounded.Lightbulb,
                            tint = BeamWhite,
                            text = "${progress.hintsRemaining}",
                            tag = "total_hints_badge",
                        )
                    }

                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(PanelSurface.copy(alpha = 0.85f))
                            .border(1.dp, PanelBorder, CircleShape)
                            .testTag("settings_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = Strings.CD_SETTINGS,
                            tint = TextPrimary,
                        )
                    }
                }

                Spacer(Modifier.height(26.dp))

                // Hero title & story subtitle
                Text(
                    text = Strings.APP_TITLE,
                    style = MaterialTheme.typography.displayLarge,
                    color = BeamWhite,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = Strings.APP_SUBTITLE,
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextSecondary,
                )
                Spacer(Modifier.height(18.dp))
            }

            // 5 city districts arranged like a glowing power-grid skyline map
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp, top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                items(ProgressData.TOTAL_WORLDS) { idx ->
                    val world = idx + 1
                    val unlocked = progress.isWorldUnlocked(world)
                    val solved = progress.solvedCountForWorld(world)
                    val stars = progress.starsForWorld(world)
                    val isLit = solved == ProgressData.LEVELS_PER_WORLD

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        DistrictCard(
                            world = world,
                            unlocked = unlocked,
                            solvedCount = solved,
                            stars = stars,
                            isFullyLit = isLit,
                            onClick = { onSelectWorld(world) },
                        )
                        if (world < ProgressData.TOTAL_WORLDS) {
                            // Glowing vertical conduit line connecting city districts
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(18.dp)
                                    .background(
                                        if (isLit) GoldAccent.copy(alpha = 0.8f)
                                        else PanelBorder.copy(alpha = 0.65f)
                                    )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatBadge(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    text: String,
    tag: String,
) {
    Surface(
        color = PanelSurface.copy(alpha = 0.88f),
        shape = RoundedCornerShape(50),
        modifier = Modifier
            .border(1.dp, PanelBorder, RoundedCornerShape(50))
            .testTag(tag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun DistrictCard(
    world: Int,
    unlocked: Boolean,
    solvedCount: Int,
    stars: Int,
    isFullyLit: Boolean,
    onClick: () -> Unit,
) {
    val accent = when (world) {
        1 -> GoldAccent
        2 -> BeamBlue
        3 -> BeamGreen
        4 -> PortalColorA
        else -> BeamRed
    }
    val borderColor by animateColorAsState(
        targetValue = when {
            isFullyLit -> accent.copy(alpha = 0.9f)
            unlocked -> PanelBorder
            else -> PanelBorder.copy(alpha = 0.45f)
        },
        label = "district_border_$world",
    )
    val cardColor = when {
        isFullyLit -> PanelSurfaceElevated
        unlocked -> PanelSurface
        else -> NightBgDeep.copy(alpha = 0.85f)
    }

    val statusText = when {
        !unlocked -> Strings.LEVEL_LOCKED
        isFullyLit -> Strings.DISTRICT_LIT
        solvedCount > 0 -> Strings.DISTRICT_PARTIAL
        else -> Strings.DISTRICT_DARK
    }

    Surface(
        color = cardColor,
        shape = RoundedCornerShape(20.dp),
        tonalElevation = if (isFullyLit) 6.dp else 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.3.dp, borderColor, RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .clickable(enabled = unlocked, onClick = onClick)
            .testTag("world_card_$world"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Architectural district icon (lights up as buildings are solved!)
            DistrictSilhouetteIcon(
                solvedRatio = solvedCount.toFloat() / ProgressData.LEVELS_PER_WORLD,
                accentColor = accent,
                locked = !unlocked,
                modifier = Modifier.size(64.dp),
            )

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = Strings.worldName(world),
                        style = MaterialTheme.typography.titleLarge,
                        color = if (unlocked) TextPrimary else TextMuted,
                    )
                    Surface(
                        color = if (isFullyLit) accent.copy(alpha = 0.22f)
                        else PanelSurfaceElevated.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(50),
                    ) {
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelSmall,
                            color = when {
                                isFullyLit -> accent
                                unlocked -> TextSecondary
                                else -> TextMuted
                            },
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                        )
                    }
                }

                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (unlocked) Strings.worldTagline(world) else Strings.WORLD_LOCK_REQUIREMENT,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (unlocked) TextSecondary else TextMuted,
                )

                if (unlocked) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        LinearProgressIndicator(
                            progress = { solvedCount.toFloat() / ProgressData.LEVELS_PER_WORLD },
                            color = accent,
                            trackColor = NightBg,
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(RoundedCornerShape(50)),
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = GoldAccent,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "$stars/${ProgressData.MAX_WORLD_STARS}",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
                            )
                        }
                    }
                }
            }

            if (!unlocked) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = Strings.CD_LOCKED,
                    tint = TextMuted,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun DistrictSilhouetteIcon(
    solvedRatio: Float,
    accentColor: Color,
    locked: Boolean,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (locked) NightBg else NightBg.copy(alpha = 0.9f))
            .border(
                1.dp,
                if (solvedRatio >= 1f) accentColor.copy(alpha = 0.7f) else PanelBorder.copy(alpha = 0.5f),
                shape,
            ),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (solvedRatio > 0f && !locked) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accentColor.copy(alpha = 0.35f * solvedRatio), Color.Transparent),
                        center = Offset(w / 2f, h * 0.55f),
                        radius = w * 0.65f,
                    ),
                    radius = w * 0.65f,
                    center = Offset(w / 2f, h * 0.55f),
                )
            }

            val bodyColor = if (locked) Color(0xFF151C36) else Color(0xFF1E294D)
            // Three silhouetted towers
            val towers = listOf(
                Triple(w * 0.14f, h * 0.42f, w * 0.20f),
                Triple(w * 0.38f, h * 0.22f, w * 0.24f),
                Triple(w * 0.66f, h * 0.36f, w * 0.20f),
            )
            towers.forEachIndexed { idx, (tx, ty, tw) ->
                drawRoundRect(
                    color = bodyColor,
                    topLeft = Offset(tx, ty),
                    size = Size(tw, h - ty - h * 0.08f),
                    cornerRadius = CornerRadius(4f, 4f),
                )
                // Illuminated windows scaling with district completion
                val winColor = if (!locked && solvedRatio >= (idx + 1) / 4f) accentColor else Color(0xFF0E1429)
                val rows = if (idx == 1) 4 else 3
                for (r in 0 until rows) {
                    val wy = ty + h * (0.08f + r * 0.12f)
                    if (wy < h * 0.84f) {
                        drawRect(
                            color = winColor.copy(alpha = if (winColor == accentColor) 0.9f else 0.7f),
                            topLeft = Offset(tx + tw * 0.24f, wy),
                            size = Size(tw * 0.52f, h * 0.055f),
                        )
                    }
                }
            }
            // Ground horizon line
            drawRect(
                color = if (solvedRatio >= 1f) accentColor.copy(alpha = 0.8f) else PanelBorder,
                topLeft = Offset(w * 0.08f, h * 0.90f),
                size = Size(w * 0.84f, h * 0.04f),
            )
        }
    }
}
