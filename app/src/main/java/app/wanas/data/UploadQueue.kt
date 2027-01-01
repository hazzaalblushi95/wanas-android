package app.wanas.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * طابور الرفع (بند ٢٨٢): بوست بميديا أو من غيرها مش قادر يطلع للنت بيتحفظ على الجهاز،
 * وبيفضل مستني لحد ما النت يرجع — وبعدها بيطلع لوحده من غير ما المستخدم يعيد الكتابة.
 *
 * قواعد البند:
 *  - الملفات بتتنقل لمكان دائم (`filesDir/upload-queue/<id>/`) وقت الإدخال، مش مسار مؤقت.
 *  - مفيش ضغط ولا تصغير: البايتات بتترفع زي ما هي.
 *  - كل عنصر بيترفع لوحده؛ فشل عنصر مبيوقفش اللي بعده.
 *  - رفع الملف الكبير قابل للاستكمال (TUS): الحالة بتتحفظ هنا، فالمحاولة الجاية بتكمّل
 *    من نفس المكان بدل ما تبدأ من الصفر.
 *  - مفيش حذف لملف غير بعد ما البوست يترفع فعلًا.
 */
object UploadQueue {

    private const val TAG = "WanasUpload"
    private const val FILE_NAME = "upload_queue.json"
    private const val DIR_NAME = "upload-queue"
    private val lock = Any()

    /** ميديا جاهزة للإدخال في الطابور: ملف محلي دائم + نوعه + نوع المحتوى. */
    data class MediaInput(
        val localPath: String,
        val kind: String,
        val mime: String,
        val name: String,
        /** نسخ 720/480 المحلية (جودة ← مسار) — الفيديو بس. */
        val renditions: List<Pair<String, String>> = emptyList(),
        /** صورة الغلاف المحلية — الفيديو بس. */
        val cover: String? = null,
    )

    private fun file(ctx: Context): File = File(ctx.applicationContext.filesDir, FILE_NAME)

    fun queueDir(ctx: Context): File = File(ctx.applicationContext.filesDir, DIR_NAME)

    private fun read(ctx: Context): MutableList<JSONObject> = synchronized(lock) {
        val out = mutableListOf<JSONObject>()
        val f = file(ctx)
        if (!f.exists()) return out
        return try {
            val arr = JSONArray(f.readText())
            for (i in 0 until arr.length()) out.add(arr.getJSONObject(i))
            out
        } catch (t: Throwable) {
            Log.w(TAG, "read failed ${t.javaClass.simpleName}: ${t.message}")
            out
        }
    }

    private fun write(ctx: Context, items: List<JSONObject>) = synchronized(lock) {
        val arr = JSONArray()
        items.forEach { arr.put(it) }
        try {
            val tmp = File(ctx.applicationContext.filesDir, "$FILE_NAME.tmp")
            tmp.writeText(arr.toString())
            if (!tmp.renameTo(file(ctx))) file(ctx).writeText(arr.toString())
        } catch (t: Throwable) {
            Log.w(TAG, "write failed ${t.javaClass.simpleName}: ${t.message}")
        }
    }

    fun size(ctx: Context): Int = synchronized(lock) { read(ctx).size }

    /** عدد الملفات اللي لسه محتاجة رفع — للعدّاد اللي بيظهر للمستخدم. */
    fun pendingFiles(ctx: Context): Int = synchronized(lock) {
        read(ctx).sumOf { item ->
            val arr = item.optJSONArray("media") ?: JSONArray()
            (0 until arr.length()).count { !arr.getJSONObject(it).optBoolean("uploaded") }
        }
    }

    /** بينسخ الملف المختار لمكان دائم جوه التطبيق (من غير أي إعادة ترميز). */
    fun importUri(ctx: Context, uri: Uri, itemId: String, index: Int, mime: String, name: String): MediaInput? {
        val ext = name.substringAfterLast('.', "").lowercase().filter { it.isLetterOrDigit() }
            .ifEmpty { if (mime.startsWith("video")) "mp4" else "jpg" }
        val dir = File(queueDir(ctx), itemId).apply { mkdirs() }
        val dest = File(dir, index.toString() + "-" + System.currentTimeMillis() + "." + ext)
        return try {
            ctx.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { out -> input.copyTo(out, 256 * 1024) }
            } ?: return null
            if (dest.length() <= 0L) return null
            MediaInput(
                localPath = dest.absolutePath,
                kind = if (mime.startsWith("video")) "video" else "image",
                mime = mime,
                name = dest.name,
            )
        } catch (t: Throwable) {
            Log.w(TAG, "import failed ${t.javaClass.simpleName}: ${t.message}")
            null
        }
    }

    /** بيحط البوست في الطابور ويرجّع رقمه. */
    fun enqueue(
        ctx: Context,
        body: String,
        sharedPostId: String?,
        media: List<MediaInput> = emptyList(),
        forcedId: String? = null,
        /** مرجع ريميكس ({remix_of, remix_credit}) — بيتحط في posts.music وقت النشر. */
        remix: JSONObject? = null,
        /** المقطع الموسيقي المختار (id,title,artist,preview,artwork) — نفس posts.music في RN. */
        track: JSONObject? = null,
        /** فلتر الميديا وقوته — نفس `filter`/`strength` في posts.music عند RN. */
        filter: String? = null,
        strength: Float = 1f,
        /** بند ٢٣: ناس معيّنين + وقت الاختفاء — بيتنفذوا وقت النشر. */
        audience: List<String> = emptyList(),
        expiresAt: String? = null,
    ): String =
        synchronized(lock) {
            val items = read(ctx)
            val id = forcedId ?: ("up-" + System.currentTimeMillis())
            val mediaArr = JSONArray()
            media.forEach { m ->
                mediaArr.put(
                    JSONObject()
                        .put("local", m.localPath)
                        .put("kind", m.kind)
                        .put("mime", m.mime)
                        .put("name", m.name)
                        .put("uploaded", false)
                        .put("url", JSONObject.NULL)
                        .put("tus_url", JSONObject.NULL)
                        .put("obj", JSONObject.NULL)
                        .put("offset", 0)
                        .apply {
                            // نسخ الجودة والغلاف — بتترفع بعد الأصل، وفشلها مش بيوقف النشر
                            val rd = JSONArray()
                            m.renditions.forEach { (q, path) ->
                                rd.put(
                                    JSONObject()
                                        .put("q", q)
                                        .put("local", path)
                                        .put("uploaded", false)
                                        .put("url", JSONObject.NULL),
                                )
                            }
                            put("renditions", rd)
                            put("cover", m.cover?.let { JSONObject().put("local", it).put("uploaded", false).put("url", JSONObject.NULL) } ?: JSONObject.NULL)
                        },
                )
            }
            items.add(
                JSONObject()
                    .put("id", id)
                    .put("body", body)
                    .put("shared_post_id", sharedPostId)
                    .put("media", mediaArr)
                    .put("remix", remix ?: JSONObject.NULL)
                    .put("track", track ?: JSONObject.NULL)
                    .put("filter", filter ?: JSONObject.NULL)
                    .put("strength", strength)
                    .put("audience", if (audience.isEmpty()) JSONObject.NULL else JSONArray(audience))
                    .put("expires_at", expiresAt ?: JSONObject.NULL)
                    .put("created_at", System.currentTimeMillis())
                    .put("attempts", 0),
            )
            write(ctx, items)
            Log.i(TAG, "queued id=$id media=${media.size} pending=${items.size}")
            id
        }

    fun isOnline(ctx: Context): Boolean = try {
        val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val net = cm.activeNetwork
        val caps = net?.let { cm.getNetworkCapabilities(it) }
        caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    } catch (t: Throwable) {
        true
    }

    private fun dropLocalFiles(item: JSONObject) {
        val arr = item.optJSONArray("media") ?: return
        for (i in 0 until arr.length()) {
            val m = arr.optJSONObject(i) ?: continue
            val p = m.optString("local").orEmpty()
            if (p.isNotEmpty()) runCatching { File(p).delete() }
            // نسخ الجودة والغلاف بتتنضّف مع الأصل — مفيش ملفات بتتراكم
            val rd = m.optJSONArray("renditions")
            if (rd != null) {
                for (j in 0 until rd.length()) {
                    val rp = rd.optJSONObject(j)?.optString("local").orEmpty()
                    if (rp.isNotEmpty()) runCatching { File(rp).delete() }
                }
            }
            if (!m.isNull("cover")) {
                val cp = m.optJSONObject("cover")?.optString("local").orEmpty()
                if (cp.isNotEmpty()) runCatching { File(cp).delete() }
            }
        }
    }

    /**
     * بيحاول يرفع كل اللي في الطابور. بيرجّع عدد اللي طلع فعلًا.
     * اللي بيفشل بيفضل في الطابور (بميديا اللي اترفعت منها محفوظة) وبيزود عدد المحاولات.
     */
    fun drain(ctx: Context, client: SupabaseClient, onProgress: ((Int) -> Unit)? = null): Int {
        // شغّال واحد بس في نفس الوقت: الـworker وحلقة الواجهة بيحاولوا مع بعض،
        // واللي بيستنى على قفل أثناء رفع ميجابايتات بيقفل الشاشة. اللي يلاقي شغل ماشي يرجع.
        if (!draining.compareAndSet(false, true)) {
            Log.i(TAG, "drain already running — skipping")
            return 0
        }
        try {
            return drainInner(ctx, client, onProgress)
        } finally {
            draining.set(false)
        }
    }

    private val draining = java.util.concurrent.atomic.AtomicBoolean(false)

    private fun drainInner(ctx: Context, client: SupabaseClient, onProgress: ((Int) -> Unit)?): Int {
        if (!isOnline(ctx)) {
            Log.i(TAG, "drain skipped offline pending=${read(ctx).size}")
            return 0
        }
        val snapshot = read(ctx)
        if (snapshot.isEmpty()) return 0
        val remaining = snapshot.toMutableList()
        var done = 0
        for (item in snapshot) {
            val id = item.optString("id")
            val body = item.optString("body")
            val shared = if (item.isNull("shared_post_id")) null else item.optString("shared_post_id")
            val mediaArr = item.optJSONArray("media") ?: JSONArray()
            val uploaded = mutableListOf<PostMedia>()
            var failed = false
            for (i in 0 until mediaArr.length()) {
                val m = mediaArr.getJSONObject(i)
                if (m.optBoolean("uploaded")) {
                    uploaded.add(PostMedia(m.optString("url"), m.optString("kind")))
                    continue
                }
                val local = File(m.optString("local"))
                val st = m.optString("tus_url").takeIf { it.isNotEmpty() && it != "null" }?.let {
                    SupabaseClient.TusState(it, m.optLong("offset"), m.optString("obj"))
                }
                val res = client.uploadPostMedia(local, m.optString("mime"), st) { s ->
                    m.put("tus_url", s.uploadUrl)
                    m.put("offset", s.offset)
                    m.put("obj", s.objectName)
                    m.put("uploaded_bytes", s.offset)
                    write(ctx, remaining)
                    onProgress?.invoke(if (local.length() > 0) ((s.offset * 100) / local.length()).toInt() else 0)
                }
                if (res.ref == null) {
                    m.put("tus_url", res.state?.uploadUrl ?: JSONObject.NULL)
                    m.put("offset", res.state?.offset ?: m.optLong("offset"))
                    m.put("obj", res.state?.objectName ?: JSONObject.NULL)
                    m.put("error", res.error ?: "")
                    Log.w(TAG, "media failed id=$id idx=$i err=${res.error}")
                    failed = true
                    break
                }
                m.put("url", res.ref)
                m.put("uploaded", true)
                m.put("offset", 0)
                write(ctx, remaining)
                uploaded.add(PostMedia(res.ref, m.optString("kind")))
                // بند ٢٨٣: بعد الأصل — نسخ 720/480 والغلاف. أي فشل هنا مش بيوقف النشر.
                if (m.optString("kind") == "video") {
                    val rd = m.optJSONArray("renditions")
                    if (rd != null) {
                        for (j in 0 until rd.length()) {
                            val r = rd.getJSONObject(j)
                            if (r.optBoolean("uploaded")) continue
                            val rf = File(r.optString("local"))
                            if (!rf.exists()) continue
                            val rr = client.uploadPostMedia(rf, "video/mp4", null)
                            if (rr.ref != null) {
                                r.put("url", rr.ref)
                                r.put("uploaded", true)
                                Log.i(TAG, "rendition uploaded id=$id q=${r.optString("q")}")
                            } else {
                                Log.w(TAG, "rendition failed id=$id q=${r.optString("q")} err=${rr.error}")
                            }
                            write(ctx, remaining)
                        }
                    }
                    val cv = if (m.isNull("cover")) null else m.optJSONObject("cover")
                    if (cv != null && !cv.optBoolean("uploaded")) {
                        val cf = File(cv.optString("local"))
                        if (cf.exists()) {
                            val cr = client.uploadPostMedia(cf, "image/jpeg", null)
                            if (cr.ref != null) {
                                cv.put("url", cr.ref)
                                cv.put("uploaded", true)
                                Log.i(TAG, "cover uploaded id=$id")
                            } else {
                                Log.w(TAG, "cover failed id=$id err=${cr.error}")
                            }
                            write(ctx, remaining)
                        }
                    }
                }
            }
            // music.rd / music.vc — نفس عقد RN بالحرف
            val music = run {
                val rd = JSONObject()
                for (i in 0 until mediaArr.length()) {
                    val m = mediaArr.getJSONObject(i)
                    val r = m.optJSONArray("renditions")
                    if (r == null) continue
                    for (j in 0 until r.length()) {
                        val o = r.getJSONObject(j)
                        val u = o.optString("url")
                        if (o.optBoolean("uploaded") && u.isNotEmpty() && u != "null") rd.put(o.optString("q"), u)
                    }
                }
                val vc = (0 until mediaArr.length()).asSequence()
                    .map { mediaArr.getJSONObject(it) }
                    .mapNotNull { mm -> if (mm.isNull("cover")) null else mm.optJSONObject("cover") }
                    .firstOrNull { it.optBoolean("uploaded") }
                    ?.optString("url")
                    ?.takeIf { it.isNotEmpty() && it != "null" }
                if (rd.length() == 0 && vc == null) null
                else JSONObject().apply {
                    if (rd.length() > 0) put("rd", rd)
                    if (vc != null) put("vc", vc)
                }
            }
            if (failed) {
                item.put("attempts", item.optInt("attempts") + 1)
                write(ctx, remaining)
                continue
            }
            // منع الحفظ مرتين: لو محاولة سابقة بدأت الإدراج وماتت قبل ما تتأكد،
            // بنتأكد إن البوست مش موجود أصلًا قبل ما ننشر نسخة تانية.
            val insertingAt = item.optLong("inserting_at", 0L)
            if (insertingAt > 0L && client.postExistsSince(body, insertingAt - 5 * 60 * 1000L)) {
                Log.i(TAG, "already posted id=$id — skipping duplicate insert")
                dropLocalFiles(item)
                remaining.remove(item)
                done++
                write(ctx, remaining)
                continue
            }
            item.put("inserting_at", System.currentTimeMillis())
            write(ctx, remaining)
            // الريميكس بيروح في posts.music زي RN — من غير عمود جديد ومن غير لمس الأصل
            val remixRef = item.optJSONObject("remix")
            val trackRef = item.optJSONObject("track")
            val filterRef = item.optString("filter").takeIf { it.isNotEmpty() && it != "null" }
            val strengthRef = item.optDouble("strength", 1.0).toFloat()
            val finalMusic = run {
                var base = music
                if (trackRef != null) {
                    base = (base ?: JSONObject()).apply {
                        trackRef.keys().asSequence().forEach { k -> put(k, trackRef.opt(k)) }
                    }
                }
                if (filterRef != null) {
                    base = (base ?: JSONObject()).apply {
                        put("filter", filterRef)
                        put("strength", strengthRef.toDouble())
                    }
                }
                if (remixRef == null) base else {
                    (base ?: JSONObject()).apply {
                        remixRef.optString("remix_of").takeIf { it.isNotEmpty() }?.let { put("remix_of", it) }
                        if (remixRef.has("remix_credit")) put("remix_credit", remixRef.optString("remix_credit"))
                    }
                }
            }
            if (remixRef != null) Log.i(TAG, "remix_of=" + remixRef.optString("remix_of") + " id=$id")
            val aud = item.optJSONArray("audience")?.let { arr ->
                (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { u -> u.isNotEmpty() } }
            } ?: emptyList()
            val exp = item.optString("expires_at").takeIf { it.isNotEmpty() && it != "null" }
            val ok = client.createPost(body, shared, uploaded, finalMusic, aud, exp)
            if (ok) {
                dropLocalFiles(item)
                remaining.remove(item)
                done++
                Log.i(TAG, "drained id=$id media=${uploaded.size} ok=true")
            } else {
                item.put("attempts", item.optInt("attempts") + 1)
                Log.w(TAG, "drained id=$id post failed attempts=${item.optInt("attempts")}")
            }
            write(ctx, remaining)
        }
        Log.i(TAG, "drain done uploaded=$done pending=${remaining.size}")
        return done
    }
}
