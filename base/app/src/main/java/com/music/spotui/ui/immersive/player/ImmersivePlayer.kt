/*
 * Adapted from BitChord (https://github.com/kushagrasinghx/BitChord), GPL-3.0-or-later,
 * sharedUi/src/jvmSharedMain/kotlin/com/music/bitchord/ui/player/NowPlayingScreen.kt at edc1e6f.
 * Modified for Myspoti, 2026-10.
 *
 * Changes: only the portrait layout is taken: the artwork with its step back on pause, the move
 * of the artwork to a small header (title beside it) when the lyrics or the queue open, the
 * title row with its round glyphs, the scrubber, transport, volume and bottom rows, and the
 * sheet's drag to close. The full-bleed banner, Canvas clips, BitChord's track-swipe on the cover,
 * version switching, the lyric strip and the dock are left out. The landscape layout (cover beside
 * the controls), the Canvas behind the player (with the cover opening into it) and the swipe
 * along the cover that changes track (the mini player's) are Myspoti's own.
 */
package com.music.spotui.ui.immersive.player

import com.music.spotui.ui.components.artworkLoop

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.ui.graphics.Brush
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.spotui.ui.navigation.PlayerSheet
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.gestures.awaitVerticalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.verticalDrag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.State
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons


import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.offset
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import app.myspoti.engine.R
import com.bumptech.glide.integration.compose.ExperimentalGlideComposeApi
import com.bumptech.glide.integration.compose.GlideImage
import com.bumptech.glide.integration.compose.placeholder
import com.music.spotui.ui.components.DevicesSheet
import com.music.spotui.ui.immersive.sheets.ImmersiveSongOptionsSheet
import com.music.spotui.ui.immersive.Immersive
import com.music.spotui.ui.immersive.lyrics.ImmersiveLyricsPanel
import com.music.spotui.ui.immersive.lyrics.ImmersiveQueuePanel
import com.music.spotui.ui.look.MeshGradientBackground
import com.music.spotui.ui.look.MeshPalette
import com.music.spotui.ui.look.lerp
import com.music.spotui.ui.components.SongBlend
import com.music.spotui.ui.components.SongBlendCover
import com.music.spotui.ui.components.mixSqueeze
import com.music.spotui.ui.components.mixWave
import com.music.spotui.ui.components.titleMarquee
import com.music.spotui.ui.look.rememberArtworkColors
import com.music.spotui.ui.look.rememberPauseScale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sign

// Sizes and gaps of the portrait layout, as the player this follows has them.
private val THUMB_SIZE = 54.dp
private val HEADER_HEIGHT = 60.dp
// Covers.large is 640px: the cover is always decoded at that, whatever size the box has right now.
private const val COVER_DECODE_PX = 640
private val ART_TITLE_GAP = 20.dp
private val ART_BOX_TOP_PAD = 8.dp
private val DISMISS_STRIP_HEIGHT = 32.dp

/** The player's side margin. Scrollable panels reach back across it. */
internal val PLAYER_GUTTER = 30.dp

/**
 * How wide the player's content is ever allowed to get: a sleeve and a volume slider stretched
 * across a tablet aren't a bigger player, just a coarser one.
 */
internal val PLAYER_MAX_WIDTH = 560.dp

/** How long the sleeve takes to travel between the full player and the header. */
private const val PANEL_TRAVEL_MS = com.music.spotui.ui.immersive.motion.ImmersiveMotion.LONG_MS

private val ArtCorner = RoundedCornerShape(8.dp)
private const val HERO_FADE_FRACTION = 0.5f

/** The hero's fade, eased (smoothstep) rather than linear: no visible edge where the sharp cover ends. */
private val HERO_FADE_STEPS = 8
private fun heroFadeStops(share: Float): Array<Pair<Float, Color>> = Array(HERO_FADE_STEPS + 1) { i ->
    val t = i / HERO_FADE_STEPS.toFloat()
    val eased = t * t * (3f - 2f * t)
    t to Color.Black.copy(alpha = 1f - share * eased)
}
private const val MIX_BEAT_GROW = 0.025f

/** What the middle of the player shows. */
private object Panel {
    const val NONE = 0
    const val LYRICS = 1
    const val QUEUE = 2
}

/**
 * The sheet the player sits in, as the player sees it: dragged down from the top of the player
 * (the handle, the artwork, the credits) it follows the finger, and lets go with its speed.
 */
internal interface PlayerSheetDrag {
    fun drag(delta: Float)
    fun release(velocity: Float)
}

internal val LocalPlayerSheetDrag = staticCompositionLocalOf<PlayerSheetDrag?> { null }

/**
 * The downward half of a vertical drag on this element, handed to the sheet. Upward is not ours:
 * the crossing of the touch slop is left alone and nothing is consumed, so a tap, a scroll or a
 * child's own gesture keeps working.
 */
@Composable
internal fun Modifier.dragToClose(): Modifier {
    val sheet = LocalPlayerSheetDrag.current ?: return this
    val current by rememberUpdatedState(sheet)
    return pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            var pulled = 0f
            val drag = awaitVerticalTouchSlopOrCancellation(down.id) { change, overSlop ->
                if (overSlop > 0f) {
                    pulled = overSlop
                    change.consume()
                }
            }
            if (drag == null || pulled <= 0f) return@awaitEachGesture
            val velocity = VelocityTracker()
            velocity.addPointerInputChange(drag)
            current.drag(pulled)
            val finished = verticalDrag(drag.id) { change ->
                velocity.addPointerInputChange(change)
                current.drag(change.positionChange().y)
                change.consume()
            }
            current.release(if (finished) velocity.calculateVelocity().y else 0f)
        }
    }
}

/** The grab handle over the full player: a drag down closes the sheet, and so does a tap. */
@Composable
internal fun PlayerDismissStrip(tint: Color, onClose: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().height(DISMISS_STRIP_HEIGHT).dragToClose()
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClose),
        contentAlignment = Alignment.Center,
    ) {
        if (com.music.spotui.data.preferences.ImmersiveChromePref.handle) Box(Modifier.width(36.dp).height(5.dp).clip(CircleShape).background(tint.copy(alpha = 0.35f)))
    }
}

private val TRACK_SWIPE_MIN_THRESHOLD = 96.dp
private val TRACK_SWIPE_CARD_GAP = 20.dp
private val TRACK_SWIPE_FLING_VELOCITY = 900.dp
private val TRACK_SWIPE_FLING_MIN_DRAG = 36.dp

private class CoverSwipeController(private val scope: CoroutineScope) {
    val offsetX = Animatable(0f)
    val enterAlpha = Animatable(1f)
    val creditsOffsetX = Animatable(0f)
    val creditsAlpha = Animatable(1f)
    var outgoingCoverUrl by mutableStateOf<String?>(null)
    var incomingCoverUrl by mutableStateOf<String?>(null)
    var overrideCoverUrl by mutableStateOf<String?>(null)
    var spanPx: Float = 0f
    private var latestActualCoverUrl: String = ""
    private var lockedOutCovers: Set<String> = emptySet()
    private var lastRewindAtMs: Long = 0L
    private var settleJob: Job? = null

    fun onActualCoverChanged(actualUrl: String) {
        latestActualCoverUrl = actualUrl
        if (actualUrl.isBlank()) return
        if (outgoingCoverUrl != null && incomingCoverUrl.isNullOrBlank() && actualUrl != outgoingCoverUrl && actualUrl !in lockedOutCovers) {
            incomingCoverUrl = actualUrl
        }
        if (lockedOutCovers.isNotEmpty() && actualUrl !in lockedOutCovers) {
            lockedOutCovers = emptySet()
            if (outgoingCoverUrl == null) {
                overrideCoverUrl = null
            }
        } else if (overrideCoverUrl != null && actualUrl == overrideCoverUrl) {
            overrideCoverUrl = null
        }
    }

    fun dragTo(rawDelta: Float, currentSpanPx: Float) {
        settleJob?.cancel()
        outgoingCoverUrl = null
        incomingCoverUrl = null
        val limit = currentSpanPx.coerceAtLeast(1f)
        spanPx = limit
        val free = limit * 0.55f
        val damped = if (abs(rawDelta) <= free) {
            rawDelta
        } else {
            val extra = abs(rawDelta) - free
            sign(rawDelta) * (free + extra / (1f + extra / (limit * 0.65f)))
        }
        val frac = (abs(damped) / limit).coerceIn(0f, 1f)
        scope.launch {
            enterAlpha.snapTo(1f)
            offsetX.snapTo(damped)
            creditsOffsetX.snapTo(damped * 0.14f)
            creditsAlpha.snapTo(1f - 0.35f * frac)
        }
    }

    fun springBack() {
        settleJob?.cancel()
        outgoingCoverUrl = null
        incomingCoverUrl = null
        settleJob = scope.launch {
            enterAlpha.snapTo(1f)
            launch {
                creditsAlpha.animateTo(1f, tween(durationMillis = 180, easing = FastOutSlowInEasing))
            }
            launch {
                creditsOffsetX.animateTo(0f, spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow))
            }
            offsetX.animateTo(
                0f,
                spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
            )
        }
    }

    fun stepByButton(
        direction: Int,
        fallbackSpanPx: Float,
        currentCover: String,
        neighborCover: String?,
        positionMs: Long,
        trigger: () -> Unit,
    ) {
        val effectiveSpan = spanPx.takeIf { it > 1f } ?: fallbackSpanPx.coerceAtLeast(1f)
        val now = android.os.SystemClock.elapsedRealtime()
        if (direction > 0 && positionMs > 3_000L && now - lastRewindAtMs > 3_000L) {
            lastRewindAtMs = now
            settleJob?.cancel()
            outgoingCoverUrl = null
            incomingCoverUrl = null
            trigger()
            settleJob = scope.launch {
                enterAlpha.snapTo(1f)
                launch {
                    creditsOffsetX.snapTo(0f)
                    creditsOffsetX.animateTo(effectiveSpan * 0.04f, tween(85, easing = FastOutSlowInEasing))
                    creditsOffsetX.animateTo(0f, spring(dampingRatio = 0.65f, stiffness = 520f))
                }
                offsetX.snapTo(0f)
                offsetX.animateTo(effectiveSpan * 0.12f, tween(90, easing = FastOutSlowInEasing))
                offsetX.animateTo(0f, spring(dampingRatio = 0.64f, stiffness = 500f))
            }
            return
        }
        lastRewindAtMs = 0L
        val baseCover = if (outgoingCoverUrl != null) {
            incomingCoverUrl ?: overrideCoverUrl ?: latestActualCoverUrl.ifBlank { currentCover }
        } else {
            currentCover
        }
        commit(
            direction = direction,
            currentSpanPx = effectiveSpan,
            currentCover = baseCover,
            neighborCover = neighborCover,
            fromButton = true,
            trigger = trigger,
        )
    }

    fun commit(
        direction: Int,
        currentSpanPx: Float,
        currentCover: String,
        neighborCover: String?,
        fromButton: Boolean = false,
        trigger: () -> Unit,
    ) {
        settleJob?.cancel()
        val effectiveSpan = currentSpanPx.coerceAtLeast(1f)
        spanPx = effectiveSpan
        val cleanNeighbor = neighborCover?.takeIf { it.isNotBlank() && it != currentCover }
        if (currentCover.isNotBlank()) {
            lockedOutCovers = lockedOutCovers + currentCover
        }
        outgoingCoverUrl = currentCover
        incomingCoverUrl = cleanNeighbor
        val targetX = direction * effectiveSpan
        val slideMs = if (fromButton) 265 else 200
        trigger()
        settleJob = scope.launch {
            if (fromButton) {
                offsetX.snapTo(0f)
                enterAlpha.snapTo(1f)
            }
            launch {
                creditsAlpha.animateTo(0.18f, tween(durationMillis = slideMs / 2, easing = FastOutSlowInEasing))
            }
            launch {
                creditsOffsetX.animateTo(direction * effectiveSpan * 0.08f, tween(durationMillis = slideMs / 2, easing = FastOutSlowInEasing))
                creditsOffsetX.snapTo(-direction * effectiveSpan * 0.07f)
                launch {
                    creditsAlpha.animateTo(1f, tween(durationMillis = 190, easing = FastOutSlowInEasing))
                }
                creditsOffsetX.animateTo(0f, spring(dampingRatio = 0.82f, stiffness = 480f))
            }
            offsetX.animateTo(
                targetX,
                tween(durationMillis = slideMs, easing = FastOutSlowInEasing),
            )
            val landedCover = incomingCoverUrl
            outgoingCoverUrl = null
            incomingCoverUrl = null
            val actualReady = latestActualCoverUrl.isNotBlank() && latestActualCoverUrl !in lockedOutCovers
            if (actualReady) {
                lockedOutCovers = emptySet()
                overrideCoverUrl = null
                offsetX.snapTo(0f)
                enterAlpha.snapTo(1f)
            } else if (!landedCover.isNullOrBlank()) {
                overrideCoverUrl = landedCover
                offsetX.snapTo(0f)
                enterAlpha.snapTo(1f)
                delay(1_400)
                overrideCoverUrl = null
                lockedOutCovers = emptySet()
            } else {
                enterAlpha.snapTo(0f)
                offsetX.snapTo(-direction * effectiveSpan * 0.50f)
                var waited = 0
                while (lockedOutCovers.isNotEmpty() && waited < 260) {
                    delay(20)
                    waited += 20
                }
                lockedOutCovers = emptySet()
                overrideCoverUrl = null
                launch {
                    enterAlpha.animateTo(1f, tween(durationMillis = 210, easing = FastOutSlowInEasing))
                }
                offsetX.animateTo(
                    0f,
                    spring(dampingRatio = 0.82f, stiffness = 460f),
                )
            }
        }
    }
}

@Composable
private fun rememberCoverSwipeController(actualCoverUrl: String): CoverSwipeController {
    val scope = rememberCoroutineScope()
    val controller = remember(scope) { CoverSwipeController(scope) }
    LaunchedEffect(actualCoverUrl) {
        controller.onActualCoverChanged(actualCoverUrl)
    }
    return controller
}

@Composable
private fun rememberNeighborCovers(): Pair<String?, String?> {
    val np by com.music.spotui.di.SongPlayer.nowPlaying
    val queue by com.music.spotui.di.SongPlayer.engineQueue
    val prevRaw = np.prev?.coverUri?.takeIf { it.isNotBlank() }
    val nextRaw = (queue.queued.firstOrNull()?.song?.coverUri?.takeIf { it.isNotBlank() }
        ?: queue.nextUp.firstOrNull()?.song?.coverUri?.takeIf { it.isNotBlank() }
        ?: np.next?.coverUri?.takeIf { it.isNotBlank() })
    val prev = prevRaw?.let(app.myspoti.host.android.Covers::large)
    val next = nextRaw?.let(app.myspoti.host.android.Covers::large)
    return prev to next
}

@Composable
private fun Modifier.swipeToChangeTrack(
    enabled: Boolean,
    actions: ImmersivePlayerActions,
    swipe: CoverSwipeController,
    currentCoverUrl: String,
    prevCoverUrl: String?,
    nextCoverUrl: String?,
): Modifier {
    val on by rememberUpdatedState(enabled)
    val current by rememberUpdatedState(actions)
    val curCover by rememberUpdatedState(currentCoverUrl)
    val prevCover by rememberUpdatedState(prevCoverUrl)
    val nextCover by rememberUpdatedState(nextCoverUrl)
    return pointerInput(swipe) {
        val minThreshold = TRACK_SWIPE_MIN_THRESHOLD.toPx()
        val gapPx = TRACK_SWIPE_CARD_GAP.toPx()
        val flingVel = TRACK_SWIPE_FLING_VELOCITY.toPx()
        val flingMinDrag = TRACK_SWIPE_FLING_MIN_DRAG.toPx()
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            if (!on) return@awaitEachGesture
            val slopped = awaitTouchSlopOrCancellation(down.id) { change, _ ->
                val moved = change.position - down.position
                if (abs(moved.x) > abs(moved.y)) change.consume()
            } ?: return@awaitEachGesture
            val sidePx = size.width.toFloat().coerceAtLeast(1f)
            val spanPx = sidePx + gapPx
            val threshold = maxOf(minThreshold, sidePx * 0.30f)
            val velocity = VelocityTracker()
            velocity.addPointerInputChange(down)
            velocity.addPointerInputChange(slopped)
            var dragged = (slopped.position - down.position).x
            var armedDir = 0
            swipe.dragTo(dragged, spanPx)
            val finished = drag(slopped.id) { change ->
                velocity.addPointerInputChange(change)
                dragged += change.positionChange().x
                change.consume()
                swipe.dragTo(dragged, spanPx)
                val nowDir = when {
                    dragged <= -threshold -> -1
                    dragged >= threshold -> 1
                    else -> 0
                }
                if (nowDir != armedDir) {
                    armedDir = nowDir
                    com.music.spotui.di.Haptics.tick()
                }
            }
            if (!finished) {
                swipe.springBack()
                return@awaitEachGesture
            }
            val vx = velocity.calculateVelocity().x
            val commitDir = when {
                dragged <= -threshold || (vx <= -flingVel && dragged <= -flingMinDrag) -> -1
                dragged >= threshold || (vx >= flingVel && dragged >= flingMinDrag) -> 1
                else -> 0
            }
            when (commitDir) {
                -1 -> swipe.commit(-1, spanPx, curCover, nextCover) { current.next() }
                1 -> swipe.commit(1, spanPx, curCover, prevCover) { current.swipePrevious() }
                else -> swipe.springBack()
            }
        }
    }
}

@OptIn(ExperimentalGlideComposeApi::class, ExperimentalFoundationApi::class)
@Composable
fun ImmersivePlayer(
    state: ImmersivePlayerState,
    actions: ImmersivePlayerActions,
    modifier: Modifier = Modifier,
    navController: NavController? = null,
) {
    val context = LocalContext.current
    val palette = rememberArtworkColors(state.coverUrl.takeIf { it.isNotBlank() })
    val blend = state.blend
    val outgoingPalette = remember(blend) { palette }
    val tintPalette = if (blend?.outgoingWords == true) outgoingPalette else palette
    val tint by animateColorAsState(playerTintOf(tintPalette), tween(com.music.spotui.ui.immersive.motion.ImmersiveMotion.TINT_MS), label = "playerTint")

    var panel by rememberSaveable { mutableIntStateOf(Panel.NONE) }
    var lyricsFullscreen by rememberSaveable { mutableStateOf(false) }
    val reduceMotion = com.music.spotui.ui.look.rememberReduceMotion()
    val lyricsMotionMs = if (reduceMotion) 0 else PANEL_TRAVEL_MS
    val lyricsContent = remember {
        movableContentOf<PaddingValues> { insets ->
            ImmersiveLyricsPanel(
                Modifier.fillMaxSize(), insets,
                onExpand = if (lyricsFullscreen) null else ({ lyricsFullscreen = true }),
            )
        }
    }
    var showMenu by remember { mutableStateOf(false) }
    var showDevices by remember { mutableStateOf(false) }
    var showQuality by remember { mutableStateOf(false) }
    var showNerd by remember { mutableStateOf(false) }
    val lyricsOpen = panel == Panel.LYRICS
    val queueOpen = panel == Panel.QUEUE

    val collapse = animateFloatAsState(
        targetValue = if (panel == Panel.NONE) 0f else 1f,
        animationSpec = tween(PANEL_TRAVEL_MS, easing = FastOutSlowInEasing),
        label = "playerCollapse",
    )
    val pauseScale = rememberPauseScale(state.playing)
    val volume = rememberPlayerVolume()
    val density = LocalDensity.current
    val fallbackSpanPx = with(density) { 340.dp.toPx() }
    val gapPx = with(density) { TRACK_SWIPE_CARD_GAP.toPx() }
    val coverSwipe = rememberCoverSwipeController(state.coverUrl)
    val (prevCoverUrl, nextCoverUrl) = rememberNeighborCovers()
    val shownCoverUrl = coverSwipe.outgoingCoverUrl ?: coverSwipe.overrideCoverUrl ?: state.coverUrl
    val swipeSign by remember(coverSwipe) {
        derivedStateOf {
            when {
                coverSwipe.offsetX.value < -0.5f -> -1
                coverSwipe.offsetX.value > 0.5f -> 1
                else -> 0
            }
        }
    }
    val curShownCover by rememberUpdatedState(shownCoverUrl)
    val curPrevCover by rememberUpdatedState(prevCoverUrl)
    val curNextCover by rememberUpdatedState(nextCoverUrl)
    val curActions by rememberUpdatedState(actions)
    val curPositionMs by rememberUpdatedState(state.positionMs)
    val onNextWithAnim: () -> Unit = remember(coverSwipe, fallbackSpanPx) {
        {
            coverSwipe.stepByButton(
                direction = -1,
                fallbackSpanPx = fallbackSpanPx,
                currentCover = curShownCover,
                neighborCover = curNextCover,
                positionMs = curPositionMs(),
            ) { curActions.next() }
        }
    }
    val onPreviousWithAnim: () -> Unit = remember(coverSwipe, fallbackSpanPx) {
        {
            coverSwipe.stepByButton(
                direction = 1,
                fallbackSpanPx = fallbackSpanPx,
                currentCover = curShownCover,
                neighborCover = curPrevCover,
                positionMs = curPositionMs(),
            ) { curActions.previous() }
        }
    }

    val canvasUrl = rememberImmersiveCanvas(state)
    var canvasShown by remember(canvasUrl) {
        mutableStateOf(canvasUrl != null && com.music.spotui.ui.components.CanvasPlayer.isReady(canvasUrl))
    }
    val canvasOn = canvasUrl != null && canvasShown && !state.adPlaying && panel == Panel.NONE
    val canvasOpen = remember { androidx.compose.animation.core.Animatable(if (canvasOn) 1f else 0f) }
    LaunchedEffect(Unit) { com.music.spotui.di.SongPlayer.refreshLikedIfStale() }
    LaunchedEffect(canvasOn) {
        val target = if (canvasOn) 1f else 0f
        val left = kotlin.math.abs(target - canvasOpen.value)
        val ms = if (!canvasOn && panel != Panel.NONE) PANEL_TRAVEL_MS else CANVAS_OPEN_MS
        if (left > 0f) canvasOpen.animateTo(target, tween((ms * left).toInt(), easing = FastOutSlowInEasing))
    }

    BackHandler(enabled = panel != Panel.NONE) {
        if (lyricsFullscreen) lyricsFullscreen = false else panel = Panel.NONE
    }

    val mixMotion = state.mixPulse.takeIf { panel == Panel.NONE && !canvasOn }
    BoxWithConstraints(modifier.fillMaxSize().background(Color.Black).mixWave(mixMotion, Color.White)) {
        val window = com.music.spotui.ui.components.windowSize()
        val landscape = window.playerSideBySide(maxWidth, maxHeight)
        val sidePane = window.large && maxWidth >= SIDE_PANE_MIN_WIDTH
        val playerWidth = maxWidth
        var heroTwinHeight by remember { mutableStateOf(0.dp) }
        PlayerBackdrop(palette, outgoingPalette, blend, state.coverUrl, shownCoverUrl, portrait = !landscape)
        if (!landscape && !window.large && com.music.spotui.data.preferences.ImmersivePlayerCoverPref.fullScreen) {
            HeroCoverBlur(
                url = shownCoverUrl,
                heroHeight = heroTwinHeight,
                visibility = { (1f - collapse.value) * (1f - canvasOpen.value) },
            )
        }
        if (canvasUrl != null) {
            com.music.spotui.ui.screens.CanvasVideo(
                url = canvasUrl,
                onFirstFrame = { canvasShown = true },
                playing = PlayerSheet.open.value && state.playing && !state.buffering && panel == Panel.NONE,
                modifier = Modifier.fillMaxSize().graphicsLayer {
                    val o = canvasOpen.value
                    alpha = o
                    val s = 1f + CANVAS_OPEN_ZOOM * (1f - o)
                    scaleX = s
                    scaleY = s
                },
            )
            Box(
                Modifier.fillMaxSize().graphicsLayer { alpha = canvasOpen.value * (0.55f + 0.45f * collapse.value) }
                    .background(CanvasShade),
            )
        }
        var canvasControls by remember(canvasOn, canvasUrl, com.music.spotui.data.preferences.ImmersiveChromePref.canvas) { mutableStateOf(false) }
        if (canvasOn && com.music.spotui.data.preferences.ImmersiveChromePref.canvas && !canvasControls) {
            Box(Modifier.fillMaxSize().clickable(onClickLabel = stringResource(R.string.chrome_canvas_detail)) { canvasControls = true })
        } else {
        Box(Modifier.fillMaxSize().mixSqueeze(mixMotion)) {
        CompositionLocalProvider(LocalPlayerTint provides tint) {
            if (landscape) LandscapePlayer(
                state = state,
                actions = actions,
                tint = tint,
                panel = panel,
                lyricsContent = lyricsContent,
                lyricsFullscreen = lyricsFullscreen && lyricsOpen,
                onCollapseLyrics = { lyricsFullscreen = false },
                lyricsMotionMs = lyricsMotionMs,
                pauseScale = pauseScale,
                volume = volume,
                coverSwipe = coverSwipe,
                swipeSign = swipeSign,
                shownCoverUrl = shownCoverUrl,
                prevCoverUrl = prevCoverUrl,
                nextCoverUrl = nextCoverUrl,
                gapPx = gapPx,
                onPreviousStep = onPreviousWithAnim,
                onNextStep = onNextWithAnim,
                onToggleLyrics = { lyricsFullscreen = false; panel = if (lyricsOpen) Panel.NONE else Panel.LYRICS },
                onToggleQueue = { lyricsFullscreen = false; panel = if (queueOpen) Panel.NONE else Panel.QUEUE },
                onOpenDevices = { showDevices = true },
                onMore = if (navController != null && state.song != null) ({ showMenu = true }) else null,
                onSource = { showQuality = true },
                onSourceLong = { showNerd = true },
                sidePane = sidePane,
            ) else {
                val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
                val heroMode = !window.large && com.music.spotui.data.preferences.ImmersivePlayerCoverPref.fullScreen
                Box(Modifier.fillMaxSize()) {
                Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                Box(Modifier.fillMaxWidth().zIndex(2f)) {
                    PlayerDismissStrip(tint) { actions.close() }
                }

                val lyricPreview = com.music.spotui.data.preferences.PlayerLyricsCardPref.shown && !state.adPlaying
                val stripHeight = lyricPreviewHeight()
                val titleGap = ART_TITLE_GAP + if (lyricPreview) stripHeight else 0.dp
                val blockMax = if (window.large) minOf(playerWidth - PLAYER_GUTTER * 2, PLAYER_MAX_WIDTH) +
                    ART_BOX_TOP_PAD + titleGap + HEADER_HEIGHT + 16.dp else Dp.Infinity
                Column(Modifier.weight(1f).fillMaxWidth().zIndex(1f), verticalArrangement = Arrangement.Center) {
                BoxWithConstraints(Modifier.weight(1f, fill = !window.large).heightIn(max = blockMax).fillMaxWidth()) {
                    val contentWidth = minOf(maxWidth - PLAYER_GUTTER * 2, PLAYER_MAX_WIDTH)
                    val left = (maxWidth - contentWidth) / 2
                    val fullArt = minOf(contentWidth, maxHeight - ART_BOX_TOP_PAD - titleGap - HEADER_HEIGHT - 16.dp)
                        .coerceAtLeast(THUMB_SIZE)
                    val spare = (maxHeight - ART_BOX_TOP_PAD - fullArt - titleGap - HEADER_HEIGHT - 16.dp)
                        .coerceAtLeast(0.dp)
                    val groupTop = spare / 2
                    val heroBleedTop = statusTop + DISMISS_STRIP_HEIGHT
                    val heroBottomInBox = ART_BOX_TOP_PAD + spare + fullArt + ART_TITLE_GAP * 0.65f
                    fun p() = collapse.value
                    fun artWidth(): Dp = if (heroMode) lerp(maxWidth, THUMB_SIZE, p()) else lerp(fullArt, THUMB_SIZE, p())
                    fun artHeight(): Dp = if (heroMode) lerp(heroBleedTop + heroBottomInBox, THUMB_SIZE, p()) else lerp(fullArt, THUMB_SIZE, p())
                    fun artTop(): Dp = if (heroMode) lerp(-heroBleedTop, ART_BOX_TOP_PAD, p()) else ART_BOX_TOP_PAD + lerp(groupTop, 0.dp, p())
                    fun artStart(): Dp = if (heroMode) lerp(0.dp, left, p()) else left + lerp((contentWidth - fullArt) / 2, 0.dp, p())
                    fun titleTop(): Dp = ART_BOX_TOP_PAD + lerp(spare + fullArt + titleGap, 0.dp, p())
                    fun titleStart(): Dp = lerp(0.dp, THUMB_SIZE + 12.dp, p())
                    val scrolls by remember { derivedStateOf { collapse.value < 0.01f } }

                    if (heroMode) {
                        val heroH = heroBleedTop + heroBottomInBox
                        androidx.compose.runtime.SideEffect { if (heroTwinHeight != heroH) heroTwinHeight = heroH }
                    }

                    val panelAlpha = { ((p() - 0.6f) / 0.4f).coerceIn(0f, 1f) }
                    Crossfade(
                        targetState = panel,
                        animationSpec = tween(250),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = ART_BOX_TOP_PAD + HEADER_HEIGHT)
                            .graphicsLayer { alpha = panelAlpha() },
                        label = "playerPanel",
                    ) { shown ->
                        val inset = PaddingValues(start = left, end = left, top = 12.dp, bottom = 12.dp)
                        when (shown) {
                            Panel.LYRICS -> lyricsContent(inset)
                            Panel.QUEUE -> ImmersiveQueue
 
