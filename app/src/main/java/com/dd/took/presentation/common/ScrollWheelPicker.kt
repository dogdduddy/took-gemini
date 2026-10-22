package com.dd.took.presentation.common

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

// 순환 모드에서 items를 반복해 이어 붙이는 횟수. 가운데 반복 구간에서 시작하고,
// 스크롤이 멈출 때마다 가운데로 되돌리므로 어느 방향으로든 끝에 닿지 않는다.
private const val CYCLIC_REPEAT_COUNT = 1000

/**
 * @param cyclic true면 마지막 값 다음에 첫 값이 이어져 끊김 없이 돈다 (예: 59 → 00).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ScrollWheelPicker(
    items: List<String>,
    selectedIndex: Int,
    onSelectedChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    visibleCount: Int = 3,
    itemHeight: Dp = 48.dp,
    cyclic: Boolean = false,
) {
    val isCyclic = cyclic && items.isNotEmpty()
    // 순환 모드는 가상 인덱스를 쓴다. 가상 인덱스 % items.size 가 실제 인덱스.
    val virtualCount = if (isCyclic) items.size * CYCLIC_REPEAT_COUNT else items.size
    // 가운데 반복 구간에서 0번 아이템의 가상 인덱스
    val middleStart = if (isCyclic) items.size * (CYCLIC_REPEAT_COUNT / 2) else 0

    val listState = rememberLazyListState(initialFirstVisibleItemIndex = middleStart + selectedIndex)
    val halfVisible = visibleCount / 2
    val totalHeight = itemHeight * visibleCount

    val itemHeightPx = with(LocalDensity.current) { itemHeight.toPx() }
    val currentSelectedIndex by rememberUpdatedState(selectedIndex)
    val currentOnSelectedChange by rememberUpdatedState(onSelectedChange)

    // 선택선 사이(가운데 칸)에 놓인 가상 인덱스. 스크롤 중에도 갱신되어 강조 표시에 쓴다.
    val centerIndex by remember(listState, itemHeightPx) {
        derivedStateOf {
            listState.firstVisibleItemIndex +
                (listState.firstVisibleItemScrollOffset / itemHeightPx).roundToInt()
        }
    }

    fun toItemIndex(virtualIndex: Int): Int =
        if (isCyclic) virtualIndex.mod(items.size) else virtualIndex.coerceIn(0, items.lastIndex)

    // 바깥에서 선택값이 바뀐 경우에만 스크롤을 맞춘다 (스크롤로 고른 값이면 이미 제자리)
    LaunchedEffect(selectedIndex) {
        if (!listState.isScrollInProgress && toItemIndex(centerIndex) != selectedIndex) {
            listState.scrollToItem(middleStart + selectedIndex)
        }
    }

    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) return@LaunchedEffect
        // 드래그가 끝나고 플링이 시작되기 직전의 짧은 멈춤은 무시한다 (플링을 끊지 않도록)
        withFrameNanos { }
        if (listState.isScrollInProgress) return@LaunchedEffect

        val landedIndex = centerIndex
        val itemIndex = toItemIndex(landedIndex)
        // 같은 값이 보이는 가운데 반복 구간으로 조용히 되돌린다 (화면상 변화 없음)
        if (isCyclic && landedIndex != middleStart + itemIndex) {
            listState.scrollToItem(middleStart + itemIndex)
        }
        if (itemIndex != currentSelectedIndex) {
            currentOnSelectedChange(itemIndex)
        }
    }

    // 휠 내부에서 발생한 vertical 드래그/플링이 부모 ModalBottomSheet의
    // dismiss 제스처로 버블링되지 않도록 차단한다.
    val sheetDragConsumer = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset = Offset(0f, available.y)

            override suspend fun onPostFling(
                consumed: Velocity,
                available: Velocity,
            ): Velocity = Velocity(0f, available.y)
        }
    }

    Box(
        modifier = modifier
            .height(totalHeight)
            .nestedScroll(sheetDragConsumer),
        contentAlignment = Alignment.Center,
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .height(totalHeight)
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    drawRect(
                        brush = Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.3f to Color.Black,
                            0.7f to Color.Black,
                            1f to Color.Transparent,
                        ),
                        blendMode = BlendMode.DstIn,
                    )
                },
            contentPadding = PaddingValues(vertical = itemHeight * halfVisible),
            flingBehavior = rememberSnapFlingBehavior(lazyListState = listState),
        ) {
            items(virtualCount) { virtualIndex ->
                val isSelected = virtualIndex == centerIndex
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(itemHeight),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = items[toItemIndex(virtualIndex)],
                        fontSize = if (isSelected) 22.sp else 16.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSelected)
                            MaterialTheme.colorScheme.onSurface
                        else
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f),
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        // 선택 영역 위/아래 구분선
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(itemHeight),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.5.dp)
                    .align(Alignment.TopCenter)
                    .drawWithContent { drawRect(Color(0xFF4FD1C5)) }
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.5.dp)
                    .align(Alignment.BottomCenter)
                    .drawWithContent { drawRect(Color(0xFF4FD1C5)) }
            )
        }
    }
}
