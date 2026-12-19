package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.TextAnimationCategory
import com.example.model.TextAnimationTrackTab
import com.example.model.TextInOutAnimation
import com.example.model.TextLoopAnimation
import com.example.model.TextOverlayItem
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * Renders a [TextOverlayItem] with In, Out, Loop, and Kinetic ("خطاب وحيد") animations
 * synchronized to [playheadMs] during playback or replayed immediately via [previewTrigger].
 */
@Composable
fun AnimatedOverlayItemView(
    overlay: TextOverlayItem,
    playheadMs: Long,
    isPlaying: Boolean,
    previewTrigger: Int,
    previewTab: TextAnimationTrackTab,
    isSelectedForPreview: Boolean,
    fontFamily: FontFamily = FontFamily.Default,
    modifier: Modifier = Modifier
) {
    val inAnim = TextInOutAnimation.fromId(overlay.inAnimationId)
    val outAnim = TextInOutAnimation.fromId(overlay.outAnimationId)
    val loopAnim = if (overlay.loopAnimationId != TextLoopAnimation.NONE.id) {
        TextLoopAnimation.fromId(overlay.loopAnimationId)
    } else if (overlay.animated) {
        TextLoopAnimation.PULSE
    } else {
        TextLoopAnimation.NONE
    }

    // Immediate preview progress when user taps an animation pill while paused
    val manualPreviewAnim = remember { Animatable(1f) }
    LaunchedEffect(previewTrigger, isSelectedForPreview) {
        if (previewTrigger > 0 && isSelectedForPreview && !isPlaying) {
            manualPreviewAnim.snapTo(0f)
            val dur = when (previewTab) {
                TextAnimationTrackTab.IN -> overlay.animInDurationMs.toInt().coerceIn(250, 2200)
                TextAnimationTrackTab.OUT -> overlay.animOutDurationMs.toInt().coerceIn(250, 2200)
                TextAnimationTrackTab.LOOP -> overlay.loopCycleMs.toInt().coerceIn(400, 2200)
            }
            manualPreviewAnim.animateTo(1f, animationSpec = tween(dur, easing = LinearEasing))
        } else {
            manualPreviewAnim.snapTo(1f)
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "text_loop_${overlay.id}")
    val loopPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(overlay.loopCycleMs.toInt().coerceIn(350, 2600), easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "loop_phase"
    )

    // Compute In/Out factor (0f = completely hidden / start of In, 1f = full resting state)
    val elapsedMs = (playheadMs - overlay.startMs).coerceAtLeast(0L)
    val remainingMs = (overlay.endMs - playheadMs).coerceAtLeast(0L)
    val inDur = overlay.animInDurationMs.coerceAtLeast(150L)
    val outDur = overlay.animOutDurationMs.coerceAtLeast(150L)

    val isPreviewingManually = !isPlaying && isSelectedForPreview && manualPreviewAnim.value < 0.999f

    val activeStageAnim: TextInOutAnimation
    val stageProgress: Float // 0f -> hidden/start, 1f -> fully visible
    val isOutPhase: Boolean

    if (isPreviewingManually) {
        when (previewTab) {
            TextAnimationTrackTab.IN -> {
                activeStageAnim = inAnim
                stageProgress = manualPreviewAnim.value
                isOutPhase = false
            }
            TextAnimationTrackTab.OUT -> {
                activeStageAnim = outAnim
                stageProgress = 1f - manualPreviewAnim.value
                isOutPhase = true
            }
            TextAnimationTrackTab.LOOP -> {
                activeStageAnim = TextInOutAnimation.NONE
                stageProgress = 1f
                isOutPhase = false
            }
        }
    } else if (remainingMs < outDur && outAnim != TextInOutAnimation.NONE) {
        activeStageAnim = outAnim
        stageProgress = (remainingMs.toFloat() / outDur.toFloat()).coerceIn(0f, 1f)
        isOutPhase = true
    } else if (elapsedMs < inDur && inAnim != TextInOutAnimation.NONE) {
        activeStageAnim = inAnim
        stageProgress = (elapsedMs.toFloat() / inDur.toFloat()).coerceIn(0f, 1f)
        isOutPhase = false
    } else {
        activeStageAnim = TextInOutAnimation.NONE
        stageProgress = 1f
        isOutPhase = false
    }

    val eased = easeOutCubic(stageProgress)
    val dirSign = if (isOutPhase) -1f else 1f

    var containerAlpha = 1f
    var containerScaleX = 1f
    var containerScaleY = 1f
    var containerTx = 0f
    var containerTy = 0f
    var containerRot = 0f

    // Loop modulation
    val twoPi = (2.0 * PI).toFloat()
    val sine = sin(loopPhase * twoPi)
    when (loopAnim) {
        TextLoopAnimation.NONE -> Unit
        TextLoopAnimation.PULSE -> {
            val s = 1f + 0.08f * ((sine + 1f) * 0.5f)
            containerScaleX *= s
            containerScaleY *= s
        }
        TextLoopAnimation.HEARTBEAT -> {
            val beat = when {
                loopPhase < 0.16f -> sin((loopPhase / 0.16f) * PI.toFloat()) * 0.16f
                loopPhase in 0.22f..0.38f -> sin(((loopPhase - 0.22f) / 0.16f) * PI.toFloat()) * 0.12f
                else -> 0f
            }
            containerScaleX *= (1f + beat)
            containerScaleY *= (1f + beat)
        }
        TextLoopAnimation.FLOAT -> {
            containerTy += sine * 9f
        }
        TextLoopAnimation.SWING -> {
            containerRot += sine * 7f
        }
        TextLoopAnimation.JITTER -> {
            containerTx += sin(loopPhase * twoPi * 4f) * 4f
            containerTy += sin(loopPhase * twoPi * 3f) * 3f
        }
        TextLoopAnimation.BOUNCE -> {
            val hop = abs(sine)
            containerTy -= hop * 14f
            containerScaleY *= (1f + hop * 0.06f)
        }
        TextLoopAnimation.SPIN -> {
            containerRot += loopPhase * 360f
        }
        TextLoopAnimation.NEON_BLINK -> {
            containerAlpha *= if (sin(loopPhase * twoPi * 2f) > -0.35f) 1f else 0.35f
        }
    }

    // Whole-box In/Out Basic transforms
    if (activeStageAnim.category == TextAnimationCategory.BASIC && activeStageAnim != TextInOutAnimation.NONE) {
        val inv = 1f - eased
        when (activeStageAnim) {
            TextInOutAnimation.FADE -> containerAlpha *= eased
            TextInOutAnimation.SCALE_UP -> {
                val s = 0.25f + 0.75f * eased
                containerScaleX *= s
                containerScaleY *= s
                containerAlpha *= (0.2f + 0.8f * eased)
            }
            TextInOutAnimation.SCALE_DOWN -> {
                val s = 1.65f - 0.65f * eased
                containerScaleX *= s
                containerScaleY *= s
                containerAlpha *= eased
            }
            TextInOutAnimation.SLIDE_RIGHT -> {
                containerTx -= inv * 120f * dirSign
                containerAlpha *= (0.15f + 0.85f * eased)
            }
            TextInOutAnimation.SLIDE_LEFT -> {
                containerTx += inv * 120f * dirSign
                containerAlpha *= (0.15f + 0.85f * eased)
            }
            TextInOutAnimation.SLIDE_DOWN -> {
                containerTy -= inv * 70f * dirSign
                containerAlpha *= (0.15f + 0.85f * eased)
            }
            TextInOutAnimation.SLIDE_UP -> {
                containerTy += inv * 70f * dirSign
                containerAlpha *= (0.15f + 0.85f * eased)
            }
            else -> Unit
        }
    }

    if (activeStageAnim == TextInOutAnimation.ELASTIC_EXPAND) {
        containerScaleX *= (0.15f + 0.85f * easeOutBack(stageProgress))
        containerAlpha *= (0.2f + 0.8f * eased)
    } else if (activeStageAnim == TextInOutAnimation.GLOW_SWEEP) {
        containerAlpha *= eased
        val flash = 1f + sin(stageProgress * PI.toFloat()) * 0.12f
        containerScaleX *= flash
        containerScaleY *= flash
    }

    if (overlay.templateId != null) {
        val preset = EditorTemplateCatalog.findById(overlay.templateId)
        val bannerProgress = if (activeStageAnim == TextInOutAnimation.NONE) 1f else stageProgress
        BroadcastTemplateBannerView(
            mainText = overlay.text,
            secondaryText = overlay.secondaryText,
            metaText = overlay.metaText,
            primaryBg = Color(overlay.bgColorHex),
            primaryFg = Color(overlay.colorHex),
            accentStart = Color(overlay.accentColorHex),
            accentEnd = Color(overlay.accentSecondaryHex),
            accentFg = Color(preset?.accentFgHex ?: 0xFFFFFFFF),
            progress = bannerProgress,
            fontFamily = fontFamily,
            bannerHeight = 46.dp,
            compact = false,
            modifier = modifier.graphicsLayer {
                alpha = containerAlpha.coerceIn(0f, 1f)
                scaleX = containerScaleX
                scaleY = containerScaleY
                translationX = containerTx
                translationY = containerTy
                rotationZ = containerRot
            }
        )
        return
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                alpha = containerAlpha.coerceIn(0f, 1f)
                scaleX = containerScaleX
                scaleY = containerScaleY
                translationX = containerTx
                translationY = containerTy
                rotationZ = containerRot
            }
            .clip(RoundedCornerShape(8.dp))
            .background(Color(overlay.bgColorHex))
            .padding(horizontal = 12.dp, vertical = 5.dp)
    ) {
        val overlayFontSize = overlay.fontSizeSp.coerceIn(10f, 30f).sp
        if (activeStageAnim.category == TextAnimationCategory.KINETIC &&
            activeStageAnim != TextInOutAnimation.ELASTIC_EXPAND &&
            activeStageAnim != TextInOutAnimation.GLOW_SWEEP
        ) {
            KineticTokensText(
                text = overlay.text,
                color = Color(overlay.colorHex),
                fontFamily = fontFamily,
                fontSize = overlayFontSize,
                animation = activeStageAnim,
                progress = stageProgress
            )
        } else {
            Text(
                text = overlay.text,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = fontFamily,
                    fontSize = overlayFontSize
                ),
                color = Color(overlay.colorHex),
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun KineticTokensText(
    text: String,
    color: Color,
    fontFamily: FontFamily,
    fontSize: TextUnit,
    animation: TextInOutAnimation,
    progress: Float
) {
    // Preserve Arabic ligatures by animating word tokens when Arabic letters are present,
    // and individual characters for Latin/digits/short strings.
    val hasArabic = remember(text) { text.any { it in '\u0600'..'\u06FF' } }
    val tokens = remember(text, hasArabic) {
        if (hasArabic) {
            text.split(" ").filter { it.isNotEmpty() }.mapIndexed { idx, word ->
                if (idx == 0) word else " $word"
            }
        } else {
            text.map { it.toString() }
        }
    }

    if (tokens.isEmpty()) return

    if (animation == TextInOutAnimation.TYPEWRITER) {
        val visibleCount = (progress * tokens.size).toInt().coerceIn(0, tokens.size)
        val shown = tokens.take(visibleCount).joinToString("")
        val cursor = if (progress < 0.98f && ((progress * 10f).toInt() % 2 == 0)) "|" else ""
        Text(
            text = shown + cursor,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = fontFamily,
                fontSize = fontSize
            ),
            color = color,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        return
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
        tokens.forEachIndexed { index, token ->
            val window = 0.45f
            val start = (index.toFloat() / tokens.size.coerceAtLeast(1)) * (1f - window)
            val localP = ((progress - start) / window).coerceIn(0f, 1f)

            var alpha = localP
            var sy = 1f
            var sx = 1f
            var ty = 0f

            when (animation) {
                TextInOutAnimation.LETTER_POP -> {
                    val s = 0.2f + 0.8f * easeOutBack(localP)
                    sx = s
                    sy = s
                }
                TextInOutAnimation.LETTER_DROP -> {
                    ty = (1f - easeOutCubic(localP)) * -32f
                }
                TextInOutAnimation.LETTER_BOUNCE -> {
                    val b = easeOutBack(localP)
                    ty = (1f - b) * 24f
                    sx = 0.7f + 0.3f * b
                    sy = 0.7f + 0.3f * b
                }
                TextInOutAnimation.WORD_SLIDE_UP -> {
                    ty = (1f - easeOutCubic(localP)) * 26f
                }
                TextInOutAnimation.GLITCH_FLICKER -> {
                    val flicker = if (localP < 0.65f && ((localP * 14).toInt() % 2 == 0)) 0.15f else 1f
                    alpha = localP * flicker
                    ty = if (localP < 0.8f) sin(localP * 28f) * 4f else 0f
                }
                else -> Unit
            }

            Text(
                text = token,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = fontFamily,
                    fontSize = fontSize
                ),
                color = color,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.graphicsLayer {
                    this.alpha = alpha.coerceIn(0f, 1f)
                    this.scaleX = sx
                    this.scaleY = sy
                    this.translationY = ty
                }
            )
        }
    }
}

/**
 * InShot-inspired Text Animation panel with:
 * - Speed/duration slider + instant Replay button
 * - Three tabs: دخول (In), خروج (Out), تدوير (Loop)
 * - Grouped Basic icon row & Kinetic ("خطاب وحيد") dot-preview pills
 */
@Composable
fun TextAnimationPickerSection(
    overlay: TextOverlayItem,
    activeTab: TextAnimationTrackTab,
    onSelectTab: (TextAnimationTrackTab) -> Unit,
    onUpdateOverlay: (TextOverlayItem) -> Unit,
    onReplayPreview: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentDurationMs = when (activeTab) {
        TextAnimationTrackTab.IN -> overlay.animInDurationMs
        TextAnimationTrackTab.OUT -> overlay.animOutDurationMs
        TextAnimationTrackTab.LOOP -> overlay.loopCycleMs
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Top speed/duration bar (matching clock icon + slider + replay icon in screenshot)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(horizontal = 10.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onReplayPreview,
                modifier = Modifier.testTag("text_anim_replay_btn")
            ) {
                Icon(
                    imageVector = Icons.Filled.Replay,
                    contentDescription = "إعادة عرض الحركة",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp)
                )
            }

            Slider(
                value = currentDurationMs.toFloat(),
                onValueChange = { raw ->
                    val snapped = ((raw / 50f).toInt() * 50L).coerceIn(200L, 2500L)
                    val updated = when (activeTab) {
                        TextAnimationTrackTab.IN -> overlay.copy(animInDurationMs = snapped)
                        TextAnimationTrackTab.OUT -> overlay.copy(animOutDurationMs = snapped)
                        TextAnimationTrackTab.LOOP -> overlay.copy(loopCycleMs = snapped)
                    }
                    onUpdateOverlay(updated)
                },
                valueRange = 200f..2500f,
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    inactiveTrackColor = MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("text_anim_duration_slider")
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(end = 4.dp)
            ) {
                Text(
                    text = String.format(Locale.US, "%.1fث", currentDurationMs / 1000f),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Icon(
                    imageVector = Icons.Filled.Schedule,
                    contentDescription = "مدة الحركة",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // Sub-tabs: دخول | خروج | تدوير
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextAnimationTrackTab.entries.forEach { tab ->
                val selected = activeTab == tab
                val hasActiveAnim = when (tab) {
                    TextAnimationTrackTab.IN -> overlay.inAnimationId != TextInOutAnimation.NONE.id
                    TextAnimationTrackTab.OUT -> overlay.outAnimationId != TextInOutAnimation.NONE.id
                    TextAnimationTrackTab.LOOP -> overlay.loopAnimationId != TextLoopAnimation.NONE.id
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (selected) Color.White else Color.Transparent)
                        .clickable { onSelectTab(tab) }
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .testTag("text_anim_tab_${tab.name.lowercase()}")
                ) {
                    Text(
                        text = tab.labelAr,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) Color(0xFF10131C) else Color(0xFFB0B8CC),
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    selected && hasActiveAnim -> MaterialTheme.colorScheme.primary
                                    hasActiveAnim -> MaterialTheme.colorScheme.secondary
                                    else -> Color.Transparent
                                }
                            )
                    )
                }
            }
        }

        if (activeTab == TextAnimationTrackTab.IN || activeTab == TextAnimationTrackTab.OUT) {
            val selectedId = if (activeTab == TextAnimationTrackTab.IN) {
                overlay.inAnimationId
            } else {
                overlay.outAnimationId
            }

            val applySelection: (TextInOutAnimation) -> Unit = { anim ->
                val updated = if (activeTab == TextAnimationTrackTab.IN) {
                    overlay.copy(inAnimationId = anim.id)
                } else {
                    overlay.copy(outAnimationId = anim.id)
                }
                onUpdateOverlay(updated)
                onReplayPreview()
            }

            // Section 1: الأساسي (Basic)
            Text(
                text = TextAnimationCategory.BASIC.labelAr,
                style = MaterialTheme.typography.labelMedium,
                color = Color(0xFF9AA4BD)
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val basicAnims = TextInOutAnimation.entries.filter { it.category == TextAnimationCategory.BASIC }
                items(basicAnims, key = { it.id }) { anim ->
                    val isSelected = selectedId == anim.id
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF232837))
                                .border(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) Color.White else Color(0xFF343B4F),
                                    shape = CircleShape
                                )
                                .clickable { applySelection(anim) }
                                .testTag("anim_basic_${anim.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            BasicAnimGlyph(anim = anim)
                        }
                        Text(
                            text = anim.labelAr,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = if (isSelected) Color.White else Color(0xFF8C96AE),
                            maxLines = 1
                        )
                    }
                }
            }

            // Section 2: خطاب وحيد (Kinetic word/letter animations)
            Text(
                text = TextAnimationCategory.KINETIC.labelAr,
                style = MaterialTheme.typography.labelMedium,
                color = Color(0xFF9AA4BD)
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val kineticAnims = TextInOutAnimation.entries.filter { it.category == TextAnimationCategory.KINETIC }
                items(kineticAnims, key = { it.id }) { anim ->
                    val isSelected = selectedId == anim.id
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            onClick = { applySelection(anim) },
                            shape = RoundedCornerShape(18.dp),
                            color = Color(0xFF243942),
                            border = androidx.compose.foundation.BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) Color.White else Color(0xFF35515E)
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .width(84.dp)
                                .testTag("anim_kinetic_${anim.id}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                KineticDotGlyph(anim = anim)
                            }
                        }
                        Text(
                            text = anim.labelAr,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = if (isSelected) MaterialTheme.colorScheme.secondary else Color(0xFF8C96AE),
                            maxLines = 1
                        )
                    }
                }
            }
        } else {
            // Tab 3: تدوير (Loop)
            Text(
                text = "حركات مستمرة طوال ظهور النص",
                style = MaterialTheme.typography.labelMedium,
                color = Color(0xFF9AA4BD)
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(TextLoopAnimation.entries, key = { it.id }) { loop ->
                    val isSelected = overlay.loopAnimationId == loop.id
                    Surface(
                        onClick = {
                            onUpdateOverlay(
                                overlay.copy(
                                    loopAnimationId = loop.id,
                                    animated = loop != TextLoopAnimation.NONE
                                )
                            )
                            onReplayPreview()
                        },
                        shape = RoundedCornerShape(18.dp),
                        color = if (isSelected) Color(0xFF29434E) else Color(0xFF232837),
                        border = androidx.compose.foundation.BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) Color.White else Color(0xFF343B4F)
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("anim_loop_${loop.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (loop == TextLoopAnimation.NONE) Color(0xFF6B7387)
                                        else MaterialTheme.colorScheme.secondary
                                    )
                            )
                            Text(
                                text = loop.labelAr,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isSelected) Color.White else Color(0xFFB5BED4)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BasicAnimGlyph(anim: TextInOutAnimation) {
    when (anim) {
        TextInOutAnimation.NONE -> Icon(Icons.Filled.Block, contentDescription = anim.labelAr, tint = Color.White, modifier = Modifier.size(20.dp))
        TextInOutAnimation.FADE -> Canvas(modifier = Modifier.size(18.dp)) {
            val cols = 3
            val cell = size.width / cols
            for (r in 0 until cols) {
                for (c in 0 until cols) {
                    val alpha = if ((r + c) % 2 == 0) 0.9f else 0.25f
                    drawRect(
                        color = Color.White.copy(alpha = alpha),
                        topLeft = Offset(c * cell, r * cell),
                        size = Size(cell - 1f, cell - 1f)
                    )
                }
            }
        }
        TextInOutAnimation.SCALE_UP -> Icon(Icons.Filled.OpenInFull, contentDescription = anim.labelAr, tint = Color.White, modifier = Modifier.size(20.dp))
        TextInOutAnimation.SCALE_DOWN -> Icon(Icons.Filled.CloseFullscreen, contentDescription = anim.labelAr, tint = Color.White, modifier = Modifier.size(20.dp))
        TextInOutAnimation.SLIDE_RIGHT -> Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = anim.labelAr, tint = Color.White, modifier = Modifier.size(20.dp))
        TextInOutAnimation.SLIDE_LEFT -> Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = anim.labelAr, tint = Color.White, modifier = Modifier.size(20.dp))
        TextInOutAnimation.SLIDE_DOWN -> Icon(Icons.Filled.ArrowDownward, contentDescription = anim.labelAr, tint = Color.White, modifier = Modifier.size(20.dp))
        TextInOutAnimation.SLIDE_UP -> Icon(Icons.Filled.ArrowUpward, contentDescription = anim.labelAr, tint = Color.White, modifier = Modifier.size(20.dp))
        else -> Unit
    }
}

@Composable
private fun KineticDotGlyph(anim: TextInOutAnimation) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val count = if (anim == TextInOutAnimation.TYPEWRITER) 2 else 4
        for (i in 0 until count) {
            val yOffset = when (anim) {
                TextInOutAnimation.LETTER_POP -> if (i == 3) -4f else 0f
                TextInOutAnimation.LETTER_DROP -> (i - 1.5f) * 2f
                TextInOutAnimation.LETTER_BOUNCE -> if (i % 2 == 0) -3f else 2f
                TextInOutAnimation.WORD_SLIDE_UP -> (3 - i) * 1.6f
                else -> 0f
            }
            val dotAlpha = when (anim) {
                TextInOutAnimation.GLOW_SWEEP -> 0.35f + i * 0.2f
                TextInOutAnimation.GLITCH_FLICKER -> if (i == 1) 0.4f else 1f
                else -> 1f
            }
            val dotWidth = if (anim == TextInOutAnimation.ELASTIC_EXPAND && i in 1..2) 10.dp else 7.dp
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        translationY = yOffset
                        alpha = dotAlpha
                    }
                    .size(width = dotWidth, height = 7.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White)
            )
        }
    }
}

private fun easeOutCubic(t: Float): Float {
    val u = (1f - t.coerceIn(0f, 1f))
    return 1f - u * u * u
}

private fun easeOutBack(t: Float): Float {
    val x = t.coerceIn(0f, 1f) - 1f
    val c1 = 1.70158f
    val c3 = c1 + 1f
    return (1f + c3 * x * x * x + c1 * x * x).coerceAtLeast(0f)
}
