package com.example.game.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.game.CrystalBurstEvent
import com.example.game.Strings
import com.example.game.WinState
import com.example.game.engine.LevelData
import com.example.game.engine.SimulationResult
import com.example.ui.theme.BeamWhite
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.NightBg
import com.example.ui.theme.NightBgDeep
import com.example.ui.theme.PanelBorder
import com.example.ui.theme.PanelSurface
import com.example.ui.theme.PanelSurfaceElevated
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

@Composable
fun GameScreen(
    level: LevelData,
    stateMask: Int,
    simulation: SimulationResult?,
    taps: Int,
    canUndo: Boolean,
    hintsRemaining: Int,
    usedHintThisAttempt: Boolean,
    lockedObjectIndices: Set<Int>,
    burstEvents: List<CrystalBurstEvent>,
    reducedMotion: Boolean,
    showTutorial: Boolean,
    transientMessage: String?,
    winState: WinState?,
    onCellTap: (Int, Int) -> Unit,
    onUndo: () -> Unit,
    onRestart: () -> Unit,
    onHint: () -> Unit,
    onBack: () -> Unit,
    onNextLevel: () -> Unit,
    onGoToMap: () -> Unit,
) {
    // Use tight 4dp horizontal padding on 8x8 grids so every cell is >=44dp wide even on 360px portrait!
    val boardHorizontalPad = if (level.size >= 8) 4.dp else 12.dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0E1635), NightBg, NightBgDeep)
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top HUD bar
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
                        .testTag("game_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = Strings.CD_BACK,
                        tint = TextPrimary,
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = Strings.LEVEL_HEADER_FORMAT.format(Strings.worldName(level.world), level.index),
                        style = MaterialTheme.typography.titleLarge,
                        color = BeamWhite,
                    )
                    if (usedHintThisAttempt) {
                        Text(
                            text = Strings.HINT_CAPPED_NOTICE,
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldAccent,
                        )
                    }
                }

                // Tap counter badge
                Surface(
                    color = PanelSurface,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .border(1.dp, PanelBorder, RoundedCornerShape(14.dp))
                        .testTag("tap_counter_badge"),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = Strings.TAPS_LABEL,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                        )
                        Text(
                            text = "$taps",
                            style = MaterialTheme.typography.titleMedium,
                            color = BeamWhite,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            // Optional short single-sentence tutorial banner for first level of each world
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                AnimatedVisibility(
                    visible = showTutorial && winState == null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    Surface(
                        color = PanelSurfaceElevated,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, GoldAccent.copy(alpha = 0.5f), RoundedCornerShape(14.dp)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TouchApp,
                                contentDescription = null,
                                tint = GoldAccent,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = Strings.worldTutorialHint(level.world),
                                style = MaterialTheme.typography.bodyMedium,
                                color = BeamWhite,
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = transientMessage != null && winState == null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    transientMessage?.let { msg ->
                        Surface(
                            color = PanelSurfaceElevated,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .padding(top = 8.dp)
                                .border(1.dp, PanelBorder, RoundedCornerShape(50)),
                        ) {
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.labelMedium,
                                color = GoldAccent,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }

            // Centered LTR SVG-style Canvas Puzzle Board
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = boardHorizontalPad, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                BoardCanvas(
                    level = level,
                    stateMask = stateMask,
                    simulation = simulation,
                    lockedObjectIndices = lockedObjectIndices,
                    burstEvents = burstEvents,
                    reducedMotion = reducedMotion,
                    showTutorialFinger = showTutorial && winState == null,
                    onCellTap = onCellTap,
                    modifier = Modifier.widthIn(max = 520.dp),
                )
            }

            // Bottom action bar: Undo, Restart, Hint (with count)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GameActionButton(
                    icon = Icons.AutoMirrored.Rounded.Undo,
                    label = Strings.ACTION_UNDO,
                    enabled = canUndo && winState == null,
                    onClick = onUndo,
                    tag = "undo_button",
                    modifier = Modifier.weight(1f),
                )
                GameActionButton(
                    icon = Icons.Rounded.Refresh,
                    label = Strings.ACTION_RESTART,
                    enabled = winState == null,
                    onClick = onRestart,
                    tag = "restart_button",
                    modifier = Modifier.weight(1f),
                )
                GameActionButton(
                    icon = Icons.Rounded.Lightbulb,
                    label = "${Strings.ACTION_HINT} ($hintsRemaining)",
                    enabled = winState == null,
                    highlighted = hintsRemaining > 0,
                    onClick = onHint,
                    tag = "hint_button",
                    modifier = Modifier.weight(1.2f),
                )
            }
        }

        // Animated Win Overlay
        AnimatedVisibility(
            visible = winState != null,
            enter = fadeIn(tween(240)),
            exit = fadeOut(tween(150)),
        ) {
            winState?.let { ws ->
                WinOverlay(
                    winState = ws,
                    reducedMotion = reducedMotion,
                    onNext = onNextLevel,
                    onReplay = onRestart,
                    onMap = onGoToMap,
                )
            }
        }
    }
}

@Composable
private fun GameActionButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    highlighted: Boolean = false,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
) {
    val bg = when {
        !enabled -> PanelSurface.copy(alpha = 0.45f)
        highlighted -> GoldAccent.copy(alpha = 0.16f)
        else -> PanelSurface
    }
    val border = when {
        !enabled -> PanelBorder.copy(alpha = 0.35f)
        highlighted -> GoldAccent.copy(alpha = 0.7f)
        else -> PanelBorder
    }
    val contentTint = when {
        !enabled -> TextMuted
        highlighted -> GoldAccent
        else -> TextPrimary
    }

    Surface(
        onClick = onClick,
        enabled = enabled,
        color = bg,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .height(52.dp)
            .border(1.2.dp, border, RoundedCornerShape(16.dp))
            .testTag(tag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentTint,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.size(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = contentTint,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun WinOverlay(
    winState: WinState,
    reducedMotion: Boolean,
    onNext: () -> Unit,
    onReplay: () -> Unit,
    onMap: () -> Unit,
) {
    // Animate stars appearing one by one
    var visibleStars by remember(winState.level.id, winState.taps) {
        mutableIntStateOf(if (reducedMotion) winState.starsEarned else 0)
    }
    var floorsLit by remember(winState.level.id, winState.taps) {
        mutableIntStateOf(if (reducedMotion) 4 else 0)
    }

    LaunchedEffect(winState.level.id, winState.taps, reducedMotion) {
        if (reducedMotion) return@LaunchedEffect
        for (f in 1..4) {
            delay(110L)
            floorsLit = f
        }
        for (s in 1..winState.starsEarned) {
            delay(220L)
            visibleStars = s
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NightBgDeep.copy(alpha = 0.84f))
            .testTag("win_overlay"),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            color = PanelSurface,
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 380.dp)
                .padding(horizontal = 24.dp)
                .border(1.5.dp, GoldAccent.copy(alpha = 0.7f), RoundedCornerShape(28.dp)),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Animated building lighting up floor by floor
                Canvas(modifier = Modifier.size(width = 88.dp, height = 104.dp)) {
                    val w = size.width
                    val h = size.height
                    if (floorsLit > 0) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(GoldAccent.copy(alpha = 0.42f * (floorsLit / 4f)), Color.Transparent),
                                center = Offset(w / 2f, h * 0.52f),
                                radius = w * 0.72f,
                            ),
                            radius = w * 0.72f,
                            center = Offset(w / 2f, h * 0.52f),
                        )
                    }
                    // Tower silhouette
                    drawRoundRect(
                        color = Color(0xFF202E5A),
                        topLeft = Offset(w * 0.22f, h * 0.14f),
                        size = Size(w * 0.56f, h * 0.78f),
                        cornerRadius = CornerRadius(10f, 10f),
                    )
                    // Roof spire beacon
                    drawCircle(
                        color = if (floorsLit >= 4) BeamWhite else PanelBorder,
                        radius = 5.dp.toPx(),
                        center = Offset(w / 2f, h * 0.08f),
                    )
                    // 4 floors of warm windows lighting bottom-up
                    for (floor in 0 until 4) {
                        val isLit = (floor + 1) <= floorsLit
                        val wy = h * (0.72f - floor * 0.16f)
                        for (col in 0 until 2) {
                            val wx = w * (0.31f + col * 0.22f)
                            drawRoundRect(
                                color = if (isLit) BeamWhite else Color(0xFF0E152E),
                                topLeft = Offset(wx, wy),
                                size = Size(w * 0.15f, h * 0.09f),
                                cornerRadius = CornerRadius(4f, 4f),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                Text(
                    text = when {
                        winState.isFinalLevel -> Strings.WIN_ALL_DONE
                        winState.worldCompleted -> Strings.WIN_WORLD_COMPLETE
                        else -> Strings.WIN_TITLE
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    color = BeamWhite,
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(14.dp))

                // Stars popping in one by one
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    for (s in 1..3) {
                        val earned = s <= visibleStars
                        val scale by animateFloatAsState(
                            targetValue = if (earned) 1.15f else 0.9f,
                            animationSpec = if (reducedMotion) tween(0) else spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium,
                            ),
                            label = "win_star_$s",
                        )
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = if (earned) Strings.CD_STAR_FILLED else Strings.CD_STAR_EMPTY,
                            tint = if (earned) GoldAccent else TextMuted.copy(alpha = 0.28f),
                            modifier = Modifier
                                .size(if (s == 2) 52.dp else 44.dp)
                                .scale(scale),
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                Text(
                    text = Strings.WIN_TAPS_SUMMARY.format(winState.taps),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                )
                Text(
                    text = Strings.WIN_MIN_TAPS_SUMMARY.format(winState.minTaps),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )

                if (winState.earnedBonusHints > 0) {
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        color = SuccessMint.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(50),
                    ) {
                        Text(
                            text = Strings.WIN_HINT_BONUS,
                            style = MaterialTheme.typography.labelLarge,
                            color = SuccessMint,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        )
                    }
                }

                Spacer(Modifier.height(22.dp))

                if (winState.hasNextLevel && winState.nextLevelUnlocked) {
                    Button(
                        onClick = onNext,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GoldAccent,
                            contentColor = NightBg,
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("win_next_button"),
                    ) {
                        Text(
                            text = Strings.WIN_NEXT,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onReplay,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("win_replay_button"),
                    ) {
                        Text(Strings.WIN_REPLAY, color = TextPrimary)
                    }
                    OutlinedButton(
                        onClick = onMap,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("win_map_button"),
                    ) {
                        Text(Strings.WIN_MAP, color = TextPrimary)
                    }
                }
            }
        }
    }
}
