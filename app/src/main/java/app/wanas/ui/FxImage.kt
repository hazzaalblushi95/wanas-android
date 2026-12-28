package app.wanas.ui

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix as ComposeColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import app.wanas.data.FxParams
import app.wanas.data.StoryEffects
import kotlin.math.max

/**
 * مؤثّر الصورة — نسخة Compose من `rn/components/fx-canvas.tsx`.
 *
 * الشيدر نفسه هو SkSL بتاع RN منقوش حرفيًا في [AGSL_FX] (نفس الأسماء ونفس الحساب: تموّج ·
 * جلتش بشرائح · شحذ · فاصل ألوان · مصفوفة ألوان · فينييت · حبيبات · خطوط مسح)، واليونيفورمات
 * بتيجي من [FxParams] اللي بيتحسب بنفس معادلات RN.
 *
 * أندرويد بيشغّل الشيدر من API 33 (RuntimeShader). الأجهزة الأقدم بتاخد المسار البديل:
 * مصفوفة الألوان بس (ColorMatrixColorFilter) — نفس فكرة RN لما Skia مش متاحة.
 */
const val FX_FALLBACK_MATRIX = "matrix"
const val FX_PATH_AGSL = "agsl"

/** نفس `SRC` في `fx-canvas.tsx` — الفرق الوحيد إن AGSL بيكتب `uniform` صريح لكل يونيفورم. */
const val AGSL_FX = """
uniform shader image;
uniform float2 size;
uniform float t;
uniform float4 r0;
uniform float4 r1;
uniform float4 r2;
uniform float vig;
uniform float grain;
uniform float sharp;
uniform float glitch;
uniform float ripple;
uniform float scan;
uniform float split;

float hash(float2 p) { return fract(sin(dot(p, float2(127.1, 311.7))) * 43758.5453); }

half4 main(float2 xy) {
  float2 uv = xy / size;
  float2 p = xy;
  if (ripple > 0.0) {
    float2 d = uv - float2(0.5, 0.5);
    float r = length(d);
    float w = sin(r * 38.0 - t * 4.0) * 0.014 * ripple * (1.0 - smoothstep(0.0, 0.85, r));
    p += normalize(d + float2(0.0001, 0.0001)) * w * size.x;
  }
  float tick = floor(t * 8.0);
  float band = floor(uv.y * 26.0 + tick * 3.7);
  float gl = 0.0;
  if (glitch > 0.0) { gl = step(0.84, hash(float2(band, tick))); }
  float shift = gl * (hash(float2(band, 1.0)) - 0.5) * 0.14 * size.x * glitch;
  float sp = (split + gl * 0.014 * glitch) * size.x;
  half4 c = half4(0.0, 0.0, 0.0, 1.0);
  c.r = image.eval(p + float2(shift + sp, 0.0)).r;
  c.g = image.eval(p + float2(shift, 0.0)).g;
  c.b = image.eval(p + float2(shift - sp, 0.0)).b;
  if (sharp > 0.0) {
    half4 n = image.eval(p + float2(1.5, 0.0)) + image.eval(p - float2(1.5, 0.0)) + image.eval(p + float2(0.0, 1.5)) + image.eval(p - float2(0.0, 1.5));
    c.rgb = c.rgb + (c.rgb - n.rgb * 0.25) * half(sharp);
  }
  float3 col = float3(
    dot(r0.xyz, float3(c.rgb)) + r0.w,
    dot(r1.xyz, float3(c.rgb)) + r1.w,
    dot(r2.xyz, float3(c.rgb)) + r2.w);
  if (vig > 0.0) { col *= 1.0 - vig * smoothstep(0.32, 0.95, length(uv - float2(0.5, 0.5)) * 1.35); }
  if (grain > 0.0) { col += (hash(xy + float2(tick, tick * 1.7)) - 0.5) * grain; }
  if (scan > 0.0) { col *= 1.0 - scan * 0.14 * step(0.5, fract(xy.y * 0.5)); }
  return half4(half3(clamp(col, 0.0, 1.0)), 1.0);
}
"""

/** هل الشيدر بيتبني على الجهاز ده؟ (RuntimeShader من API 33). */
val fxShaderSupported: Boolean by lazy {
    if (Build.VERSION.SDK_INT < 33) {
        false
    } else {
        runCatching { RuntimeShader(AGSL_FX) }.isSuccess
    }
}

/**
 * بيرسم [bitmap] بالتأثير [filter] بقوة [strength]. [onPath] بيقول المشغّل استخدم أنهي مسار
 * (`agsl` أو `matrix`) — الاختبار بيعتمد عليه عشان يثبت إن الشيدر نفسه هو اللي اشتغل.
 */
@Composable
fun FxImage(
    bitmap: Bitmap?,
    filter: String,
    modifier: Modifier = Modifier,
    strength: Float = 1f,
    animated: Boolean = true,
    onPath: (String) -> Unit = {},
    /** للاختبار: يجبر مسار معيّن (`agsl` أو `matrix`) عشان المسار البديل يتقاس على جهاز حديث. */
    pathOverride: String? = null,
) {
    val params = remember(filter, strength) { FxParams.of(filter, strength) }
    val matrix = remember(filter, strength) {
        StoryEffects.blendM(StoryEffects.matrix(filter) ?: StoryEffects.ID, strength)
    }
    var t by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(animated, filter) {
        if (!animated) {
            t = 0f
            return@LaunchedEffect
        }
        val start = withFrameNanos { it }
        while (true) {
            withFrameNanos { now -> t = (now - start) / 1_000_000_000f }
        }
    }
    val path = pathOverride ?: if (fxShaderSupported) FX_PATH_AGSL else FX_FALLBACK_MATRIX
    LaunchedEffect(path) { onPath(path) }
    val shader = remember(path) {
        if (path == FX_PATH_AGSL) runCatching { RuntimeShader(AGSL_FX) }.getOrNull() else null
    }

    Canvas(modifier.testTag("fx-image")) {
        val bmp = bitmap ?: return@Canvas
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        if (shader != null && Build.VERSION.SDK_INT >= 33) {
            drawIntoCanvas { c ->
                val paint = Paint(Paint.ANTI_ALIAS_FLAG)
                val img = BitmapShader(bmp, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
                img.setLocalMatrix(coverMatrix(bmp, w, h))
                applyUniforms(shader, params, if (animated) t else 0f, w, h, img)
                paint.shader = shader
                c.nativeCanvas.drawRect(0f, 0f, w, h, paint)
            }
        } else {
            // المسار البديل (أجهزة قبل 33): مصفوفة الألوان بس، برسم كومبوز نفسه
            val sc = coverScale(bmp, w, h)
            val sw = (w / sc).toInt().coerceIn(1, bmp.width)
            val sh = (h / sc).toInt().coerceIn(1, bmp.height)
            val sx = ((bmp.width - sw) / 2).coerceAtLeast(0)
            val sy = ((bmp.height - sh) / 2).coerceAtLeast(0)
            drawImage(
                image = bmp.asImageBitmap(),
                srcOffset = IntOffset(sx, sy),
                srcSize = IntSize(sw, sh),
                dstOffset = IntOffset.Zero,
                dstSize = IntSize(w.toInt(), h.toInt()),
                colorFilter = ColorFilter.colorMatrix(composeMatrix(matrix)),
            )
        }
    }
}

@RequiresApi(33)
private fun applyUniforms(
    shader: RuntimeShader,
    p: FxParams,
    t: Float,
    w: Float,
    h: Float,
    image: BitmapShader,
) {
    shader.setFloatUniform("size", w, h)
    shader.setFloatUniform("t", t)
    shader.setFloatUniform("r0", p.r0)
    shader.setFloatUniform("r1", p.r1)
    shader.setFloatUniform("r2", p.r2)
    shader.setFloatUniform("vig", p.vig)
    shader.setFloatUniform("grain", p.grain)
    shader.setFloatUniform("sharp", p.sharp)
    shader.setFloatUniform("glitch", p.glitch)
    shader.setFloatUniform("ripple", p.ripple)
    shader.setFloatUniform("scan", p.scan)
    shader.setFloatUniform("split", p.split)
    shader.setInputShader("image", image)
}

/**
 * مصفوفة RN (الإزاحة في 0..1 زي CSS) ← مصفوفة أندرويد/كومبوز (أعمدة الإزاحة في 0..255).
 * من غير التحويل ده الإزاحة ١ كانت بتتحسب 1/255، فـ`invert` طلّع أسود بدل سماوي.
 */
private fun composeMatrix(m: FloatArray): ComposeColorMatrix {
    val v = m.copyOf(20)
    for (i in intArrayOf(4, 9, 14, 19)) v[i] = v[i] * 255f
    return ComposeColorMatrix(v)
}

/** نفس `fit="cover"` في RN: الصورة بتغطي الصندوق من غير تشويه. */
private fun coverScale(bmp: Bitmap, w: Float, h: Float): Float =
    max(w / bmp.width.toFloat(), h / bmp.height.toFloat())

private fun coverMatrix(bmp: Bitmap, w: Float, h: Float): android.graphics.Matrix {
    val s = coverScale(bmp, w, h)
    return android.graphics.Matrix().apply {
        setScale(s, s)
        postTranslate((w - bmp.width * s) / 2f, (h - bmp.height * s) / 2f)
    }
}

private fun coverRect(bmp: Bitmap, w: Float, h: Float): RectF {
    val s = coverScale(bmp, w, h)
    val dw = bmp.width * s
    val dh = bmp.height * s
    val left = (w - dw) / 2f
    val top = (h - dh) / 2f
    return RectF(left, top, left + dw, top + dh)
}
