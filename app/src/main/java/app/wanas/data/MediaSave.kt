package app.wanas.data

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Log

/**
 * «حفظ الصور تلقائيًا» — حفظ صورة واردة في معرض الهاتف تحت Pictures/wanas.
 *
 * من غير أي صلاحية على أندرويد ١٠+: التطبيق بيكتب في الـMediaStore الخاص بيه.
 * الحذف موجود عشان التست ينضّف الصورة اللي حطها.
 */
object MediaSave {

    const val TAG = "WanasMediaSave"
    const val ALBUM = "wanas"

    fun saveImage(ctx: Context, bytes: ByteArray, displayName: String): Uri? {
        if (bytes.isEmpty()) return null
        val name = if (displayName.endsWith(".png") || displayName.endsWith(".jpg")) displayName else displayName + ".png"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, name)
            put(MediaStore.Images.Media.MIME_TYPE, if (name.endsWith(".jpg")) "image/jpeg" else "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/" + ALBUM)
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        return try {
            val resolver = ctx.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return null
            resolver.openOutputStream(uri)?.use { it.write(bytes) }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val done = ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }
                resolver.update(uri, done, null, null)
            }
            Log.i(TAG, "MEDIA_SAVE ok=true name=" + name + " bytes=" + bytes.size)
            uri
        } catch (e: Exception) {
            Log.e(TAG, "MEDIA_SAVE ok=false err=" + e.message)
            null
        }
    }

    /** حذف الصورة اللي اتخزنت — للتنضيف بعد التست. */
    fun deleteImage(ctx: Context, uri: Uri): Boolean = try {
        val rows = ctx.contentResolver.delete(uri, null, null)
        Log.i(TAG, "MEDIA_SAVE_DELETE rows=" + rows)
        rows > 0
    } catch (e: Exception) {
        Log.e(TAG, "MEDIA_SAVE_DELETE err=" + e.message)
        false
    }

    /** هل الصورة دي موجودة فعلًا في المعرض؟ (تحقق بالقراءة، مش بالنية) */
    fun exists(ctx: Context, uri: Uri): Boolean = try {
        ctx.contentResolver.openInputStream(uri)?.use { true } ?: false
    } catch (e: Exception) {
        false
    }
}

/** الرسايل اللي المفروض تتحفظ تلقائيًا: صور واردة، مش متحفظة قبل كده، والتفضيل مفتوح. */
internal fun autoSaveTargets(
    messages: List<ChatMessage>,
    alreadySaved: Set<String>,
    prefOn: Boolean,
): List<ChatMessage> {
    if (!prefOn) return emptyList()
    return messages.filter { m ->
        !m.mine && m.id !in alreadySaved && (m.mediaType ?: "").startsWith("image")
    }
}
