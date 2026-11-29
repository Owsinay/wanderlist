package com.wanderlist.ui.planner

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.wanderlist.R
import com.wanderlist.domain.model.Place

/**
 * Lista przystanków ze zmianą kolejności przez przytrzymanie i przeciągnięcie uchwytu.
 *
 * Podczas przeciągania kolejność jest zmieniana tylko lokalnie ([order]); po puszczeniu palca
 * wywołujemy [onMove] raz, z pozycją początkową i końcową. Przystanków jest kilka, więc wystarcza
 * zwykła Column zamiast LazyColumn. Dla czytników ekranu są akcje „Przesuń wyżej/niżej”.
 */
@Composable
internal fun ReorderableStopList(
    stops: List<Place>,
    onMove: (from: Int, to: Int) -> Unit,
    onRemove: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var order by remember(stops) { mutableStateOf(stops) }
    var draggedId by remember { mutableStateOf<Long?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val heights = remember { mutableStateMapOf<Long, Int>() }
    val currentStops by rememberUpdatedState(stops)
    val currentOnMove by rememberUpdatedState(onMove)

    fun finishDrag() {
        val id = draggedId ?: return
        val from = currentStops.indexOfFirst { it.id == id }
        val to = order.indexOfFirst { it.id == id }
        draggedId = null
        dragOffset = 0f
        if (from >= 0 && to >= 0 && from != to) currentOnMove(from, to)
    }

    Column(modifier) {
        order.forEachIndexed { index, place ->
            key(place.id) {
                val isDragged = draggedId == place.id
                val moveUp = stringResource(R.string.planner_move_up)
                val moveDown = stringResource(R.string.planner_move_down)
                ListItem(
                    modifier = Modifier
                        .onSizeChanged { heights[place.id] = it.height }
                        .zIndex(if (isDragged) 1f else 0f)
                        .graphicsLayer { translationY = if (isDragged) dragOffset else 0f }
                        .then(if (isDragged) Modifier.shadow(6.dp) else Modifier)
                        .semantics {
                            customActions = buildList {
                                if (index > 0) add(CustomAccessibilityAction(moveUp) { onMove(index, index - 1); true })
                                if (index < order.lastIndex) {
                                    add(CustomAccessibilityAction(moveDown) { onMove(index, index + 1); true })
                                }
                            }
                        },
                    colors = ListItemDefaults.colors(
                        containerColor = if (isDragged) {
                            MaterialTheme.colorScheme.surfaceContainerHighest
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                    ),
                    leadingContent = { StopNumber(index + 1) },
                    headlineContent = { Text(place.name) },
                    supportingContent = place.address?.let { { Text(it) } },
                    trailingContent = {
                        Row {
                            IconButton(onClick = { onRemove(place.id) }) {
                                Icon(
                                    Icons.Filled.Close,
                                    contentDescription = stringResource(R.string.planner_remove_stop, place.name),
                                )
                            }
                            Icon(
                                Icons.Filled.DragHandle,
                                contentDescription = stringResource(R.string.planner_drag_handle),
                                modifier = Modifier
                                    .padding(12.dp)
                                    .pointerInput(place.id) {
                                        detectDragGesturesAfterLongPress(
                                            onDragStart = {
                                                draggedId = place.id
                                                dragOffset = 0f
                                            },
                                            onDrag = { change, amount ->
                                                change.consume()
                                                dragOffset += amount.y
                                                val current = order.indexOfFirst { it.id == place.id }
                                                val height = heights[place.id]?.toFloat() ?: return@detectDragGesturesAfterLongPress
                                                if (dragOffset > height / 2 && current < order.lastIndex) {
                                                    order = order.swap(current, current + 1)
                                                    dragOffset -= height
                                                } else if (dragOffset < -height / 2 && current > 0) {
                                                    order = order.swap(current, current - 1)
                                                    dragOffset += height
                                                }
                                            },
                                            onDragEnd = ::finishDrag,
                                            onDragCancel = ::finishDrag,
                                        )
                                    },
                            )
                        }
                    },
                )
            }
        }
    }
}

private fun <T> List<T>.swap(a: Int, b: Int): List<T> = toMutableList().also {
    val tmp = it[a]
    it[a] = it[b]
    it[b] = tmp
}
