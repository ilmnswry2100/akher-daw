package com.example.game.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.game.Strings
import com.example.game.data.ProgressData
import com.example.game.engine.LevelData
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
fun LevelSelectScreen(
    world: Int,
    levels: List<LevelData>,
    progress: ProgressData,
    onSelectLevel: (String) -> Unit,
    onBack: () -> Unit,
) {
    val accent = when (world) {
        1 -> GoldAccent
        2 -> BeamBlue
        3 -> BeamGreen
        4 -> PortalColorA
        else -> BeamRed
    }
    val worldStars = progress.starsForWorld(world)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF10193C), NightBg, NightBgDeep)
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(PanelSurface)
                        .border(1.dp, PanelBorder, CircleShape)
                        .testTag("level_select_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = Strings.CD_BACK,
                        tint = TextPrimary,
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = Strings.worldName(world),
                        style = MaterialTheme.typography.headlineMedium,
                        color = BeamWhite,
                    )
                    Text(
                        text = Strings.worldTagline(world),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                }

                Surface(
                    color = PanelSurface,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.border(1.dp, PanelBorder, RoundedCornerShape(50)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = GoldAccent,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "$worldStars/${ProgressData.MAX_WORLD_STARS}",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary,
                        )
                    }
                }
            }

            // 10 illuminated/dark buildings grid
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .weight(1f),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(levels, key = { it.id }) { level ->
                    val unlocked = progress.isLevelUnlocked(level)
                    val stars = progress.bestStars[level.id] ?: 0
                    val isBoss = level.index == 10
                    BuildingLevelCard(
                        level = level,
                        unlocked = unlocked,
                        stars = stars,
                        isBoss = isBoss,
                        accent = accent,
                        onClick = { onSelectLevel(level.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun BuildingLevelCard(
    level: LevelData,
    unlocked: Boolean,
    stars: Int,
    isBoss: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    val lit = stars > 0
    val shape = RoundedCornerShape(18.dp)
    val bg = when {
        lit -> PanelSurfaceElevated
        unlocked -> PanelSurface
        else -> NightBgDeep.copy(alpha = 0.8f)
    }
    val borderColor = when {
        lit -> accent.copy(alpha = 0.85f)
        isBoss && unlocked -> GoldAccent.copy(alpha = 0.65f)
        unlocked -> PanelBorder
        else -> PanelBorder.copy(alpha = 0.35f)
    }

    Surface(
        color = bg,
        shape = shape,
        modifier = Modifier
            .fillMaxWidth()
            .height(142.dp)
            .border(1.3.dp, borderColor, shape)
            .clip(shape)
            .clickable(enabled = unlocked, onClick = onClick)
            .testTag("level_card_${level.id}"),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Subtle architectural building drawn in background
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 18.dp, bottom = 34.dp),
            ) {
                val w = size.width
                val h = size.height
                val bw = if (isBoss) w * 0.48f else w * 0.38f
                val bx = (w - bw) / 2f
                val by = if (isBoss) h * 0.08f else h * 0.16f
                val bh = h - by

                if (lit) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(accent.copy(alpha = 0.32f), Color.Transparent),
                            center = Offset(w / 2f, h * 0.45f),
                            radius = w * 0.42f,
                        ),
                        radius = w * 0.42f,
                        center = Offset(w / 2f, h * 0.45f),
                    )
                }

                // Building body
                drawRoundRect(
                    color = if (lit) Color(0xFF273664) else Color(0xFF141B35),
                    topLeft = Offset(bx, by),
                    size = Size(bw, bh),
                    cornerRadius = CornerRadius(8f, 8f),
                )
                // Roof beacon for boss level
                if (isBoss) {
                    drawCircle(
                        color = if (lit) GoldAccent else PanelBorder,
                        radius = 4.dp.toPx(),
                        center = Offset(w / 2f, by - 4.dp.toPx()),
                    )
                }
                // Lit/dark windows grid
                val cols = if (isBoss) 3 else 2
                val rows = 3
                val winW = bw / (cols * 2f + 1f)
                val winH = bh / (rows * 2f + 1f)
                for (r in 0 until rows) {
                    for (c in 0 until cols) {
                        val wx = bx + winW * (1 + c * 2)
                        val wy = by + winH * (1 + r * 2)
                        val isWinLit = lit && ((r + c) % 3 < stars)
                        drawRoundRect(
                            color = if (isWinLit) BeamWhite else Color(0xFF0D142B),
                            topLeft = Offset(wx, wy),
                            size = Size(winW, winH),
                            cornerRadius = CornerRadius(2f, 2f),
                        )
                    }
                }
            }

            // Level number badge (top start)
            Surface(
                color = if (lit) accent else PanelSurfaceElevated,
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .size(28.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "${level.index}",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (lit) NightBg else if (unlocked) TextPrimary else TextMuted,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            // Lock icon or bottom stars row
            if (!unlocked) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = Strings.CD_LOCKED,
                    tint = TextMuted,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 10.dp)
                        .size(20.dp),
                )
            } else {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    for (s in 1..3) {
                        val filled = s <= stars
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = if (filled) Strings.CD_STAR_FILLED else Strings.CD_STAR_EMPTY,
                            tint = if (filled) GoldAccent else TextMuted.copy(alpha = 0.35f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}
