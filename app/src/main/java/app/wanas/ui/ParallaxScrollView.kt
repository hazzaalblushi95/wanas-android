package app.wanas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * بند ٧٠ — `ParallaxScrollView` كامل، منقول من `rn/components/parallax-scroll-view.tsx`:
 * قائمة سكرول أول عنصر فيها هيدر بارالاكس بارتفاع ٢٥٠ + مساحة الأمان فوق،
 * والمحتوى بعدها بحشوة سفلية بمساحة الأمان.
 *
 * الهيدر نفسه (الترجمة والتكبير) في [ParallaxHeader]، والرياضيات في
 * [parallaxTranslate] و[parallaxScale] — نفس interpolate بتاع RN.
 */

/** مسافة السكرول اللي بتتغذّى للهيدر: صفر في الأول، وسالبة بمقدار اللي اتسكرول. */
fun parallaxOffsetFor(firstIndex: Int, firstOffsetPx: Int, headerPx: Float): Float = when {
    firstIndex > 0 -> -headerPx
    firstOffsetPx == 0 -> 0f
    else -> -firstOffsetPx.toFloat()
}

/**
 * حاوية السكرول بالهيدر البارالاكس.
 *
 * @param header محتوى الهيدر (صورة/تدرّج/شعار).
 * @param content عناصر المحتوى بعد الهيدر.
 */
@Composable
fun ParallaxScrollView(
    modifier: Modifier = Modifier,
    headerHeight: Dp = PARALLAX_HEADER_DP.dp,
    bottomPadding: Dp = 0.dp,
    header: @Composable BoxScope.() -> Unit,
    content: LazyListScope.() -> Unit,
) {
    val c = LocalWanasColors.current
    val state = rememberLazyListState()
    val headerPx = with(LocalDensity.current) { headerHeight.toPx() }
    val offset: () -> Float = {
        parallaxOffsetFor(
            firstIndex = state.firstVisibleItemIndex,
            firstOffsetPx = state.firstVisibleItemScrollOffset,
            headerPx = headerPx,
        )
    }

    LazyColumn(
        state = state,
        modifier = modifier
            .fillMaxSize()
            .background(c.background)
            .testTag("parallax-list"),
        contentPadding = PaddingValues(bottom = bottomPadding),
    ) {
        item(key = "parallax-header-item") {
            ParallaxHeader(offset = offset, headerHeight = headerHeight, content = header)
        }
        content()
        item(key = "parallax-bottom-gap") {
            androidx.compose.foundation.layout.Spacer(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = bottomPadding),
            )
        }
    }
}
