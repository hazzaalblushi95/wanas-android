package app.wanas.data

import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.Size
import androidx.media3.common.VideoCompositorSettings
import androidx.media3.effect.Presentation
import androidx.media3.effect.StaticOverlaySettings
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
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
 * تركيب الريميكس «فوق وتحت» — نسخة نيتيف من `composeRemix` في RN، بس من غير ffmpeg-kit
 * (اتقفل ٦ يناير ٢٠٢٥ وبايناريهاته اتشالت من Maven Central). بنستخدم **Media3 Transformer**
 * (Google، مدعوم، تشفير هاردوير MediaCodec) — وموجود أصلًا في البناء.
 *
 * نفس أرقام RN: الناتج ١٠٨٠×١٩٢٠، الأصل فوق وتصويرك تحت، والصوت من الاتنين مدمج.
 * **الأصل مايتلمسش** — بنكتب ملف جديد.
 *
 * زي `VideoPrep`: Transformer لازم يتعمل ويتشغّل على ثريد فيه Looper (الـmain).
 */
object RemixCompose {

    private const val TAG = "WanasRemixCompose"

    const val OUT_W = 1080
    const val OUT_H = 1920

    /** فيديو فوق + فيديو تحت → ملف جديد. بيرجّع الملف، أو null لو فشل. */
    suspend fun stack(context: Context, topFile: File, bottomFile: File, outFile: File): File? =
        withContext(Dispatchers.Main.immediate) {
            stackOnMain(context, topFile, bottomFile, outFile)
        }

    private suspend fun stackOnMain(
        context: Context,
        topFile: File,
        bottomFile: File,
        outFile: File,
    ): File? = suspendCancellableCoroutine { cont ->
        val top = EditedMediaItem.Builder(MediaItem.fromUri(Uri.fromFile(topFile))).build()
        val bottom = EditedMediaItem.Builder(MediaItem.fromUri(Uri.fromFile(bottomFile))).build()

        // كل تسلسل بياخد نص الإطار: الأول فوق، والتاني تحت (y موجب = لفوق)
        val compositor = object : VideoCompositorSettings {
            override fun getOutputSize(inputSizes: MutableList<Size>): Size = Size(OUT_W, OUT_H)

            override fun getOverlaySettings(inputId: Int, presentationTimeUs: Long): StaticOverlaySettings =
                if (inputId == 0) {
                    StaticOverlaySettings.Builder()
                        .setScale(1f, 0.5f)
                        .setOverlayFrameAnchor(0f, 0f)
                        .setBackgroundFrameAnchor(0f, 0.5f)
                        .build()
                } else {
                    StaticOverlaySettings.Builder()
                        .setScale(1f, 0.5f)
                        .setOverlayFrameAnchor(0f, 0f)
                        .setBackgroundFrameAnchor(0f, -0.5f)
                        .build()
                }
        }

        // مقاس الناتج: الـcompositor لوحده مش كفاية (اتقاس في ران: طلع 1920x1080 مقاس الأصل)،
        // فبنفرض الإطار 1080x1920 بتأثير على مستوى الـComposition كمان.
        val frame = Presentation.createForWidthAndHeight(
            OUT_W,
            OUT_H,
            Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP,
        )
        val composition = Composition.Builder(
            EditedMediaItemSequence.Builder(top).build(),
            EditedMediaItemSequence.Builder(bottom).build(),
        )
            .setVideoCompositorSettings(compositor)
            .setEffects(Effects(emptyList(), listOf(frame)))
            .build()

        val transformer = Transformer.Builder(context)
            .setVideoMimeType(MimeTypes.VIDEO_H264)
            .addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                    android.util.Log.i(
                        TAG,
                        "REMIX_COMPOSE done bytes=" + outFile.length() + " durationMs=" + exportResult.durationMs,
                    )
                    if (cont.isActive) cont.resume(outFile)
                }

                override fun onError(
                    composition: Composition,
                    exportResult: ExportResult,
                    exportException: ExportException,
                ) {
                    android.util.Log.w(TAG, "REMIX_COMPOSE_FAILED err=" + exportException.message)
                    runCatching { outFile.delete() }
                    if (cont.isActive) cont.resume(null)
                }
            })
            .build()

        runCatching { outFile.delete() }
        cont.invokeOnCancellation { runCatching { transformer.cancel() } }
        try {
            transformer.start(composition, outFile.absolutePath)
        } catch (t: Throwable) {
            android.util.Log.w(TAG, "REMIX_COMPOSE_THREW err=" + t.message)
            if (cont.isActive) cont.resume(null)
        }
    }
}
