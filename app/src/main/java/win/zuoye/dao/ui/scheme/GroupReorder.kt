package win.zuoye.dao.ui.scheme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlin.math.abs
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import win.zuoye.dao.R
import win.zuoye.dao.data.SchemeGroup

private val DragHandleZoneWidth = 52.dp
private val AutoScrollEdgeZone = 56.dp
private val AutoScrollMaxSpeed = 420.dp
private val DragElevation = 6.dp
private const val DRAG_SCALE = 1.015f

private val ReorderSpring = spring<Float>(stiffness = Spring.StiffnessMediumLow)

@Stable
internal class GroupReorderState(
    private val scope: CoroutineScope,
    private val haptic: HapticFeedback,
) {
    var draggingId by mutableStateOf<Long?>(null)
        private set

    var settlingId by mutableStateOf<Long?>(null)
        private set

    var dragOffsetY by mutableFloatStateOf(0f)
        private set

    var viewportBounds: Rect = Rect.Zero
    var latestGroups: List<SchemeGroup> = emptyList()
    var onMove: (fromIndex: Int, toIndex: Int) -> Unit = { _, _ -> }

    private val settlingAnim = Animatable(0f)
    private var settlingJob: Job? = null
    private val displacedOffsets = mutableStateMapOf<Long, Animatable<Float, AnimationVector1D>>()
    private val displacedJobs = mutableMapOf<Long, Job>()
    private val itemHeights = mutableMapOf<Long, Int>()
    private val itemWindowTops = mutableMapOf<Long, Float>()

    fun isDragging(id: Long): Boolean = draggingId == id

    fun isElevated(id: Long): Boolean = draggingId == id || settlingId == id

    fun offsetY(id: Long): Float =
        when (id) {
            draggingId -> dragOffsetY
            settlingId -> settlingAnim.value
            else -> displacedOffsets[id]?.value ?: 0f
        }

    fun updateItemHeight(id: Long, height: Int) {
        if (height > 0) itemHeights[id] = height
    }

    fun updateItemWindowTop(id: Long, top: Float) {
        itemWindowTops[id] = top
    }

    fun startDrag(id: Long): Boolean {
        if (latestGroups.size <= 1 || draggingId != null) return false
        if (latestGroups.none { it.id == id }) return false

        dragOffsetY =
            if (settlingId == id) {
                settlingJob?.cancel()
                settlingId = null
                settlingAnim.value
            } else {
                0f
            }
        displacedJobs.remove(id)?.cancel()
        displacedOffsets.remove(id)
        draggingId = id
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        return true
    }

    fun dragBy(deltaY: Float) {
        val id = draggingId ?: return
        var currentIndex = latestGroups.indexOfFirst { it.id == id }
        if (currentIndex < 0) {
            cancelAll()
            return
        }

        dragOffsetY += deltaY

        while (true) {
            val draggedHeight = itemHeights[id] ?: 0
            if (draggedHeight <= 0) break

            if (dragOffsetY > 0f && currentIndex < latestGroups.lastIndex) {
                val nextGroup = latestGroups[currentIndex + 1]
                val nextHeight = itemHeights[nextGroup.id] ?: 0
                if (nextHeight > 0 && dragOffsetY > (draggedHeight + nextHeight) / 2f) {
                    dragOffsetY -= nextHeight
                    animateDisplaced(nextGroup.id, deltaOffset = draggedHeight.toFloat())
                    swap(currentIndex, currentIndex + 1)
                    currentIndex += 1
                    continue
                }
            } else if (dragOffsetY < 0f && currentIndex > 0) {
                val prevGroup = latestGroups[currentIndex - 1]
                val prevHeight = itemHeights[prevGroup.id] ?: 0
                if (prevHeight > 0 && dragOffsetY < -(draggedHeight + prevHeight) / 2f) {
                    dragOffsetY += prevHeight
                    animateDisplaced(prevGroup.id, deltaOffset = -draggedHeight.toFloat())
                    swap(currentIndex, currentIndex - 1)
                    currentIndex -= 1
                    continue
                }
            }
            break
        }

        var maxUp = 0f
        for (i in 0 until currentIndex) {
            maxUp += (itemHeights[latestGroups[i].id] ?: 0).toFloat()
        }
        var maxDown = 0f
        for (i in (currentIndex + 1) until latestGroups.size) {
            maxDown += (itemHeights[latestGroups[i].id] ?: 0).toFloat()
        }
        dragOffsetY = dragOffsetY.coerceIn(-maxUp, maxDown)
    }

    fun endDrag(id: Long) {
        if (draggingId != id) return
        val residual = dragOffsetY
        draggingId = null
        dragOffsetY = 0f

        if (abs(residual) <= 0.5f) return
        settlingJob?.cancel()
        settlingId = id
        settlingJob = scope.launch {
            try {
                settlingAnim.snapTo(residual)
                settlingAnim.animateTo(0f, ReorderSpring)
            } finally {
                if (settlingId == id) settlingId = null
            }
        }
    }

    fun computeAutoScrollVelocity(
        edgeZonePx: Float,
        maxSpeedPxPerSec: Float,
    ): Float {
        val id = draggingId ?: return 0f
        val viewport = viewportBounds
        if (viewport.isEmpty) return 0f
        val index = latestGroups.indexOfFirst { it.id == id }
        if (index < 0) return 0f
        val layoutTop = itemWindowTops[id] ?: return 0f
        val height = itemHeights[id] ?: return 0f

        val visualTop = layoutTop + dragOffsetY
        val visualBottom = visualTop + height

        val topThreshold = if (index > 0) viewport.top + edgeZonePx else viewport.top
        if (visualTop < topThreshold) {
            val fraction = ((topThreshold - visualTop) / edgeZonePx).coerceIn(0f, 1f)
            return -maxSpeedPxPerSec * fraction * fraction
        }

        val bottomThreshold =
            if (index < latestGroups.lastIndex) viewport.bottom - edgeZonePx else viewport.bottom
        if (visualBottom > bottomThreshold) {
            val fraction = ((visualBottom - bottomThreshold) / edgeZonePx).coerceIn(0f, 1f)
            return maxSpeedPxPerSec * fraction * fraction
        }

        return 0f
    }

    fun cancelAll() {
        draggingId = null
        settlingId = null
        dragOffsetY = 0f
        settlingJob?.cancel()
        displacedJobs.values.forEach { it.cancel() }
        displacedJobs.clear()
        displacedOffsets.clear()
    }

    private fun swap(fromIndex: Int, toIndex: Int) {
        val updated = latestGroups.toMutableList()
        updated.add(toIndex, updated.removeAt(fromIndex))
        latestGroups = updated
        onMove(fromIndex, toIndex)
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    private fun animateDisplaced(id: Long, deltaOffset: Float) {
        val existing = displacedOffsets[id]
        val startOffset = (existing?.value ?: 0f) + deltaOffset
        val animatable = existing ?: Animatable(startOffset).also { displacedOffsets[id] = it }
        displacedJobs[id]?.cancel()
        displacedJobs[id] = scope.launch {
            try {
                animatable.snapTo(startOffset)
                animatable.animateTo(0f, ReorderSpring)
            } finally {
                if (displacedOffsets[id] === animatable && abs(animatable.value) <= 0.5f) {
                    displacedOffsets.remove(id)
                    displacedJobs.remove(id)
                }
            }
        }
    }
}

@Composable
internal fun rememberGroupReorderState(
    groups: ImmutableList<SchemeGroup>,
    scrollState: ScrollState,
    viewportBounds: Rect,
    onMove: (fromIndex: Int, toIndex: Int) -> Unit,
): GroupReorderState {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val state = remember(scope, haptic) { GroupReorderState(scope, haptic) }
    state.latestGroups = groups
    state.viewportBounds = viewportBounds
    state.onMove = onMove

    DisposableEffect(state) { onDispose { state.cancelAll() } }

    LaunchedEffect(state.draggingId, scrollState) {
        if (state.draggingId == null) return@LaunchedEffect
        val edgeZonePx = with(density) { AutoScrollEdgeZone.toPx() }
        val maxSpeedPxPerSec = with(density) { AutoScrollMaxSpeed.toPx() }
        var lastFrameNanos = withFrameNanos { it }
        while (isActive && state.draggingId != null) {
            val frameNanos = withFrameNanos { it }
            val dtSec = ((frameNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
            lastFrameNanos = frameNanos
            val velocity = state.computeAutoScrollVelocity(edgeZonePx, maxSpeedPxPerSec)
            if (velocity != 0f) {
                val requested = velocity * dtSec
                val consumed = scrollState.scrollBy(requested)
                if (consumed != 0f) {
                    state.dragBy(consumed)
                }
            }
        }
    }

    return state
}

@Composable
internal fun Modifier.groupReorderRow(
    state: GroupReorderState,
    groupId: Long,
    index: Int,
    groupCount: Int,
    enabled: Boolean,
    elevatedBackground: Color,
    elevatedShape: Shape,
    onMove: (fromIndex: Int, toIndex: Int) -> Unit,
    handleZoneWidth: Dp = DragHandleZoneWidth,
): Modifier {
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val handleZonePx = with(density) { handleZoneWidth.toPx() }
    val moveUpLabel = stringResource(R.string.group_reorder_move_up)
    val moveDownLabel = stringResource(R.string.group_reorder_move_down)
    val isDragged = state.isDragging(groupId)
    val isElevated = state.isElevated(groupId)
    val scale by animateFloatAsState(targetValue = if (isDragged) DRAG_SCALE else 1f)
    val elevation by animateDpAsState(targetValue = if (isDragged) DragElevation else 0.dp)
    val showElevatedSurface = isElevated || elevation > 0.dp
    var rowCoordinates by remember(groupId) { mutableStateOf<LayoutCoordinates?>(null) }

    return this.semantics {
            if (enabled) {
                val actions = mutableListOf<CustomAccessibilityAction>()
                if (index > 0) {
                    actions +=
                        CustomAccessibilityAction(moveUpLabel) {
                            onMove(index, index - 1)
                            true
                        }
                }
                if (index < groupCount - 1) {
                    actions +=
                        CustomAccessibilityAction(moveDownLabel) {
                            onMove(index, index + 1)
                            true
                        }
                }
                if (actions.isNotEmpty()) {
                    customActions = actions
                }
            }
        }
        .onSizeChanged { state.updateItemHeight(groupId, it.height) }
        .onGloballyPositioned { coords ->
            rowCoordinates = coords
            state.updateItemWindowTop(groupId, coords.positionInWindow().y)
        }
        .zIndex(if (showElevatedSurface) 1f else 0f)
        .pointerInput(state, groupId, enabled, layoutDirection, handleZonePx) {
            if (!enabled) return@pointerInput
            awaitEachGesture {
                val down =
                    awaitFirstDown(
                        requireUnconsumed = false,
                        pass = PointerEventPass.Initial,
                    )
                val inHandleZone =
                    if (layoutDirection == LayoutDirection.Rtl) {
                        down.position.x >= size.width - handleZonePx
                    } else {
                        down.position.x <= handleZonePx
                    }

                var startPosition = down.position
                if (inHandleZone) {
                    down.consume()
                } else {
                    val touchSlop = viewConfiguration.touchSlop
                    val longPressTimeout = viewConfiguration.longPressTimeoutMillis
                    val timedOut =
                        withTimeoutOrNull(longPressTimeout) {
                            while (true) {
                                val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                                val change =
                                    event.changes.firstOrNull { it.id == down.id }
                                        ?: return@withTimeoutOrNull false
                                if (
                                    !change.pressed ||
                                        change.isConsumed ||
                                        event.changes.count { it.pressed } > 1
                                ) {
                                    return@withTimeoutOrNull false
                                }
                                if ((change.position - down.position).getDistance() > touchSlop) {
                                    return@withTimeoutOrNull false
                                }
                                startPosition = change.position
                            }
                        } == null
                    if (!timedOut) return@awaitEachGesture
                }

                if (!state.startDrag(groupId)) return@awaitEachGesture
                try {
                    var lastWindowY =
                        rowCoordinates?.takeIf { it.isAttached }?.localToWindow(startPosition)?.y
                    while (true) {
                        val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        change.consume()
                        if (!change.pressed) break
                        val currentWindowY =
                            rowCoordinates
                                ?.takeIf { it.isAttached }
                                ?.localToWindow(change.position)
                                ?.y
                        val deltaY =
                            if (currentWindowY != null && lastWindowY != null) {
                                currentWindowY - lastWindowY
                            } else {
                                change.positionChange().y
                            }
                        lastWindowY = currentWindowY
                        if (deltaY != 0f) {
                            state.dragBy(deltaY)
                        }
                    }
                } finally {
                    state.endDrag(groupId)
                }
            }
        }
        .graphicsLayer {
            translationY = state.offsetY(groupId)
            scaleX = scale
            scaleY = scale
            shadowElevation = elevation.toPx()
            shape = elevatedShape
            clip = false
        }
        .then(
            if (showElevatedSurface) Modifier.background(elevatedBackground, elevatedShape)
            else Modifier,
        )
}
