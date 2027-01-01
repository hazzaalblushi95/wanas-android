package app.wanas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * بند ٥٢ — مكوّن launch-screen: شاشة بداية ثابتة زي `components/launch-screen.tsx`:
 * خلفية بيضا، سطر «Built and programmed by» والاسم، علامة W على مربّع أسود بحدود مدوّرة
 * ونقطة ذهبية، كلمة WANAS، وشريط سفلي فيه حالة اختيارية ونقطة تحميل. بلا وميض.
 */
const val LAUNCH_AUTHOR = "ABD.ALLAH ZOHAIR OMARA"
const val LAUNCH_WORDMARK = "WANAS"
const val LAUNCH_BUILT_BY = "Built and programmed by"

@Composable
fun LaunchScreen(status: String? = null, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .semantics { contentDescription = "ونس بيجهزلك الونسة" }
            .testTag("launch-screen"),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                LAUNCH_BUILT_BY,
                color = Color(0xFF8A6500),
                fontSize = 11.sp,
                letterSpacing = 0.4.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("launch-built-by"),
            )
            Text(
                LAUNCH_AUTHOR,
                color = Color.Black,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.9.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 3.dp, bottom = 30.dp).testTag("launch-author"),
            )
            Box(
                modifier = Modifier
                    .size(108.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(Color.Black)
                    .testTag("launch-logo"),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "W",
                    color = Color.White,
                    fontSize = 62.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("launch-logo-letter"),
                )
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (-22).dp, y = 20.dp)
                        .size(15.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFF2C85B))
                        .testTag("launch-logo-dot"),
                )
            }
            Text(
                LAUNCH_WORDMARK,
                color = Color.Black,
                fontSize = 34.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 3.2.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 24.dp).testTag("launch-wordmark"),
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 56.dp)
                .testTag("launch-footer"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!status.isNullOrBlank()) {
                Text(
                    status,
                    color = Color(0xFF6B6B77),
                    fontSize = 11.5.sp,
                    modifier = Modifier.testTag("launch-status"),
                )
            }
            Box(
                Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFF2C85B))
                    .testTag("launch-loader-dot"),
            )
        }
    }
}
