package app.wanas.data

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Log
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume

/**
 * بند ٢٨٣ — تجهيز الفيديو قبل النشر (نفس `makeRenditions` + الغلاف في RN):
 *
 * - نسختين 720 و480 بـMedia3 Transformer، **بدون تكبير**: لو الفيديو أصله أقصر من
 *   الهدف، النسخة دي ما بتتعملش (RN بيعمل `scale=-2:min(ih,720)` لنفس السبب).
 * - صورة غلاف من إطار حقيقي في الفيديو.
 * - **الأصل بيتفضل زي ما هو بالبايت** وبيترفع من غير أي ضغط (أمر عبدالله)؛ النسخ ملفات إضافية.
 *
 * كل حاجة هنا اختيارية: أي فشل بيرجّع اللي نجح بس، والنشر بيكمّل بالأصل.
 */
object VideoPrep {
    private const val TAG = "WanasVideo"
    private val HEIGHTS = listOf("720" to 720, "480" to 480)

    /**
     * نفس حد RN (`RD_MIN_BYTES`): الفيديوهات الصغيرة ملهاش لازمة نسخ —
     * إعادة الترميز بتطلع أكبر من الأصل، والوفر الحقيقي بيبدأ من الملفات الكبيرة.
     */
    private const val MIN_BYTES = 8L * 1024 * 1024

    data class Prepared(val renditions: List<Pair<String, String>>, val cover: String?) {
        val isEmpty: Boolean get() = renditions.isEmpty() && cover == null
    }

    /** أبعاد الفيديو بعد لفّة الدوران (فيديو الموبايل الطولي مخزّن أفقي). */
    private fun size(src: File): Pair<Int, Int>? = try {
        val mmr = MediaMetadataRetriever()
        mmr.setDataSource(src.absolutePath)
        val w = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
        val h = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
        val rot = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
        mmr.release()
        if (w <= 0 || h <= 0) null else if (rot % 180 == 90) (h to w) else (w to h)
    } catch (t: Throwable) {
        null
    }

    /**
     * Media3 Transformer لازم يتعمل ويتشغّل على ثريد فيه Looper (الـmain)،
     * وإلا بيرمي "Transformer is accessed on the wrong thread" — اتلقطت في ران 51931834223.
     */
    private suspend fun export(ctx: Context, src: File, out: File, height: Int): Boolean =
        withContext(Dispatchers.Main.immediate) { exportOnMain(ctx, src, out, height) }

    private suspend fun exportOnMain(ctx: Context, src: File, out: File, height: Int): Boolean =
        suspendCancellableCoroutine { cont ->
            val item = EditedMediaItem.Builder(MediaItem.fromUri(Uri.fromFile(src)))
                .setEffects(
                    Effects(
                        emptyList(),
                        listOf(Presentation.createForHeight(height)),
                    ),
                )
                .build()
            val transformer = Transformer.Builder(ctx)
                .setVideoMimeType(MimeTypes.VIDEO_H264)
                .addListener(object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                        if (cont.isActive) cont.resume(true)
                    }

                    override fun onError(
                        composition: Composition,
                        exportResult: ExportResult,
                        exportException: ExportException,
                    ) {
                        Log.w(TAG, "VIDEO_RENDITION_FAILED h=$height err=${exportException.message}")
                        runCatching { out.delete() }
                        if (cont.isActive) cont.resume(false)
                    }
                })
                .build()
            cont.invokeOnCancellation { runCatching { transformer.cancel() } }
            try {
                transformer.start(item, out.absolutePath)
            } catch (t: Throwable) {
                Log.w(TAG, "VIDEO_RENDITION_THREW h=$height err=${t.message}")
                if (cont.isActive) cont.resume(false)
            }
        }

    /** غلاف من إطار حقيقي — بيتجاهل الفيديو لو الإطار فاضي. */
    private fun cover(src: File, dir: File): String? = try {
        val mmr = MediaMetadataRetriever()
        mmr.setDataSource(src.absolutePath)
        val durMs = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        val at = if (durMs > 2000L) 1000L else 0L
        val frame: Bitmap? = mmr.getFrameAtTime(at * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
        mmr.release()
        if (frame == null) null else {
            val out = File(dir, "cover-" + System.currentTimeMillis() + ".jpg")
            out.outputStream().use { frame.compress(Bitmap.CompressFormat.JPEG, 85, it) }
            frame.recycle()
            if (out.length() > 0L) out.absolutePath else null
        }
    } catch (t: Throwable) {
        Log.w(TAG, "VIDEO_COVER_FAILED err=${t.message}")
        null
    }

    /**
     * بيجهّز نسخ 720/480 + الغلاف لملف فيديو محلي. بيتنده في الخلفية (IO).
     * `dir` لازم يكون جوه مجلد التطبيق عشان يتنضّف مع الطابور.
     */
    suspend fun prepare(ctx: Context, srcPath: String, dir: File): Prepared = withContext(Dispatchers.IO) {
        val src = File(srcPath)
        if (!src.exists() || src.length() <= 0L) return@withContext Prepared(emptyList(), null)
        dir.mkdirs()
        if (src.length() < MIN_BYTES) {
            Log.i(TAG, "VIDEO_RENDITION_SKIP reason=too_small bytes=" + src.length() + " min=" + MIN_BYTES)
            return@withContext Prepared(emptyList(), cover(src, dir))
        }
        val (_, srcH) = size(src) ?: return@withContext Prepared(emptyList(), null)
        val out = mutableListOf<Pair<String, String>>()
        for ((q, h) in HEIGHTS) {
            // مفيش تكبير فوق الأصل — لو الفيديو أقصر من الهدف النسخة دي ملها لازمة
            if (srcH <= h) {
                Log.i(TAG, "VIDEO_RENDITION_SKIP q=$q src_h=$srcH (no upscale)")
                continue
            }
            val dest = File(dir, "rendition-$q-" + System.currentTimeMillis() + ".mp4")
            if (export(ctx, src, dest, h) && dest.length() > 0L) out.add(q to dest.absolutePath)
        }
        val c = cover(src, dir)
        Log.i(
            TAG,
            "VIDEO_PREP_DONE src_h=" + srcH + " renditions=" + out.joinToString(",") { it.first } +
                " cover=" + (c != null),
        )
        Prepared(out, c)
    }
}
