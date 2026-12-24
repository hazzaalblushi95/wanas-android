package app.wanas.data

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.File

/** حفظ الصورة في معرض الجهاز ومشاركتها — من غير أي صلاحية على أندرويد ١٠ وفوق. */
object ImageExport {

    private fun stamp(): String = System.currentTimeMillis().toString()

    fun saveToGallery(ctx: Context, bmp: Bitmap, prefix: String = "wanas-cutout"): Uri? {
        val name = "$prefix-${stamp()}.png"
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, name)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/WANAS")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = ctx.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return null
                resolver.openOutputStream(uri)?.use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                android.util.Log.i("WanasCutout", "save ok=true where=mediastore uri=$uri")
                uri
            } else {
                val dir = File(ctx.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "WANAS").apply { mkdirs() }
                val f = File(dir, name)
                f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                android.util.Log.i("WanasCutout", "save ok=true where=appdir path=${f.absolutePath}")
                Uri.fromFile(f)
            }
        } catch (t: Throwable) {
            android.util.Log.w("WanasCutout", "save ok=false ${t.javaClass.simpleName}: ${t.message}")
            null
        }
    }

    fun share(ctx: Context, bmp: Bitmap): Boolean {
        return try {
            val dir = File(ctx.cacheDir, "share").apply { mkdirs() }
            val f = File(dir, "wanas-cutout.png")
            f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", f)
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(send, "مشاركة الصورة").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            ctx.startActivity(chooser)
            android.util.Log.i("WanasCutout", "share ok=true uri=$uri")
            true
        } catch (t: Throwable) {
            android.util.Log.w("WanasCutout", "share ok=false ${t.javaClass.simpleName}: ${t.message}")
            false
        }
    }

    /** حفظ فيديو في معرض الجهاز — نفس طريق الصورة، من غير أي صلاحية على أندرويد ١٠ وفوق. */
    fun saveVideoToGallery(ctx: Context, file: File): Uri? {
        val name = "wanas-post-${stamp()}.mp4"
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, name)
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/WANAS")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
                val resolver = ctx.contentResolver
                val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return null
                resolver.openOutputStream(uri)?.use { out -> file.inputStream().use { it.copyTo(out) } }
                values.clear()
                values.put(MediaStore.Video.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                android.util.Log.i("WanasWatermark", "save vid ok=true uri=$uri at=/sdcard/Movies/WANAS/$name")
                uri
            } else {
                val dir = File(ctx.getExternalFilesDir(Environment.DIRECTORY_MOVIES), "WANAS").apply { mkdirs() }
                val f = File(dir, name)
                file.copyTo(f, overwrite = true)
                android.util.Log.i("WanasWatermark", "save vid ok=true path=${f.absolutePath}")
                Uri.fromFile(f)
            }
        } catch (t: Throwable) {
            android.util.Log.w("WanasWatermark", "save vid ok=false ${t.javaClass.simpleName}: ${t.message}")
            null
        }
    }
}
