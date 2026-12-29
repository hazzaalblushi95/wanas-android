package app.wanas.ui.icons

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * أيقونات الواجهة بالاسم اللي RN بتستخدمه بالظبط.
 *
 * - [IonIcon] لأيقونات Ionicons: بترسم بمسار فيكتور، وبتتلوّن بالـtint زي RN
 *   (`<Ionicons color={...} />`). الاسم هو نفس اسم الحزمة الرسمية (ionicons@7.4.0).
 * - [ArtIcon] للرسومات المرسومة (وشوش المشاعر، أيقونات النظام، التفاعلات): ألوانها
 *   جزء منها، فمفيش tint — بترسم زي ما هي بالظبط زي RN (`<AppIcon/>`).
 *
 * الاسم الغلط مش بيرسم حاجة، وبيسجّل خطأ — والفحص الآلي (IconAuditTest) بيمنع
 * إن أي اسم مستخدم في RN يبقى مش موجود.
 */
@Composable
fun IonIcon(
    name: String,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    tint: Color = LocalContentColor.current,
    contentDescription: String? = null,
    rotation: Float = 0f,
) {
    val res = WanasIcons.ion(name) ?: run {
        MissingIcon.name = name
        return
    }
    Icon(
        painter = painterResource(res),
        contentDescription = contentDescription,
        tint = tint,
        modifier = modifier.size(size).then(if (rotation != 0f) Modifier.rotate(rotation) else Modifier),
    )
}

/** رسمة مرسومة (AppIcon/ReactionIcon) — ألوانها أصلية، مفيش tint. */
@Composable
fun ArtIcon(name: String, modifier: Modifier = Modifier, size: Dp = 24.dp, contentDescription: String? = null) {
    val res = WanasIcons.art(name) ?: run {
        MissingIcon.name = name
        return
    }
    Image(
        painter = painterResource(res),
        contentDescription = contentDescription,
        modifier = modifier.size(size),
    )
}

/** آخر اسم أيقونة مش موجود — الفحص بيقراه ويعلّم الفشل. */
object MissingIcon {
    var name: String? = null
}
