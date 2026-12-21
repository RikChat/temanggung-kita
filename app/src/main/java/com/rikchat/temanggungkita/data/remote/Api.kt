package com.rikchat.temanggungkita.data.remote

import com.rikchat.temanggungkita.domain.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/** Error dari server: pesan {error:"..."} ditampilkan apa adanya. */
class ApiException(message: String, val httpCode: Int = 0) : Exception(message)

/**
 * Klien backend Temanggung Kita.
 * POST JSON ke https://chat-app-sigma-pearl.vercel.app/api/temanggung
 * dengan {"op": "...", "action": "...", ...field}. Action juga dikirim sebagai query
 * (?action=...) agar kompatibel dengan kedua gaya routing.
 */
object Api {
    private const val BASE = "https://chat-app-sigma-pearl.vercel.app/api/temanggung"

    suspend fun call(action: String, fields: JSONObject = JSONObject()): JSONObject =
        withContext(Dispatchers.IO) {
            val payload = JSONObject(fields.toString())
            // Backend dispatch lewat field "op" (terverifikasi live 21 Des 2026).
            payload.put("op", action)
            // Jangan timpa "action" yang sudah ada: pada adminAction, field action
            // berisi sub-tindakan (approve/reject/...).
            if (!payload.has("action")) payload.put("action", action)
            val conn = (URL("$BASE?action=$action").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                readTimeout = 30_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Accept", "application/json")
            }
            try {
                conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
                val code = conn.responseCode
                val text = try {
                    (if (code in 200..299) conn.inputStream else conn.errorStream)
                        ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
                } catch (e: IOException) {
                    ""
                }
                val json = try {
                    if (text.isBlank()) JSONObject() else JSONObject(text)
                } catch (e: Exception) {
                    throw ApiException("Respons server tidak terbaca (HTTP $code). Coba lagi nanti.", code)
                }
                val error = json.optString("error", "")
                if (code !in 200..299 || error.isNotBlank()) {
                    throw ApiException(
                        error.ifBlank { "Server bermasalah (HTTP $code). Coba lagi nanti." }, code
                    )
                }
                json
            } finally {
                conn.disconnect()
            }
        }

    // ---------- parsing fleksibel ----------
    private fun JSONObject.str(key: String): String {
        val v = opt(key) ?: return ""
        return if (v == JSONObject.NULL) "" else v.toString()
    }

    private fun JSONObject.bool(key: String): Boolean = when (val v = opt(key)) {
        is Boolean -> v
        is Number -> v.toInt() != 0
        is String -> v.equals("true", true) || v == "1"
        else -> false
    }

    private fun JSONObject.int(key: String): Int = when (val v = opt(key)) {
        is Number -> v.toInt()
        is String -> v.toIntOrNull() ?: 0
        is JSONArray -> v.length()
        else -> 0
    }

    private fun JSONObject.time(key: String): Long = parseTime(opt(key))

    fun parseTime(v: Any?): Long = when (v) {
        is Number -> {
            val n = v.toLong()
            if (n in 1..9_999_999_999L) n * 1000 else n // detik -> ms
        }
        is String -> {
            val asNum = v.toLongOrNull()
            if (asNum != null) parseTime(asNum) else try {
                val patterns = listOf(
                    "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", "yyyy-MM-dd'T'HH:mm:ss'Z'",
                    "yyyy-MM-dd'T'HH:mm:ss.SSSXXX", "yyyy-MM-dd'T'HH:mm:ssXXX",
                    "yyyy-MM-dd HH:mm:ss"
                )
                var result = 0L
                for (p in patterns) {
                    try {
                        val f = SimpleDateFormat(p, Locale.US)
                        f.timeZone = TimeZone.getTimeZone("UTC")
                        result = f.parse(v)?.time ?: 0L
                        if (result > 0) break
                    } catch (_: Exception) {
                    }
                }
                result
            } catch (_: Exception) {
                0L
            }
        }
        else -> 0L
    }

    private fun JSONObject.strList(key: String): List<String> = when (val v = opt(key)) {
        is JSONArray -> (0 until v.length()).mapNotNull { i ->
            when (val item = v.opt(i)) {
                is String -> item
                is JSONObject -> item.str("id").ifBlank { item.str("name") }.ifBlank { null }
                else -> item?.toString()
            }
        }.filter { it.isNotBlank() }
        is String -> v.split(",").map { it.trim() }.filter { it.isNotBlank() }
        else -> emptyList()
    }

    fun parsePost(o: JSONObject): Post = Post(
        id = o.str("id"),
        authorId = o.str("authorId"),
        authorName = o.str("authorName"),
        authorUsername = o.str("authorUsername"),
        title = o.str("title"),
        body = o.str("body"),
        category = o.str("category"),
        kecamatan = o.str("kecamatan"),
        status = o.str("status"),
        urgent = o.bool("urgent"),
        photoUrl = o.str("photoUrl").ifBlank { null },
        created = o.time("created"),
        confirmStill = o.int("confirmStill"),
        confirmDone = o.int("confirmDone"),
        myConfirm = o.str("myConfirm").ifBlank { null },
        commentCount = o.int("commentCount"),
        bookmarked = o.bool("bookmarked"),
        pinned = o.bool("pinned"),
        hidden = o.bool("hidden"),
        reports = o.int("reports")
    )

    fun parseComment(o: JSONObject): Comment = Comment(
        id = o.str("id"),
        postId = o.str("postId"),
        parentId = o.str("parentId").ifBlank { null },
        depth = o.int("depth"),
        authorId = o.str("authorId"),
        authorName = o.str("authorName"),
        authorUsername = o.str("authorUsername"),
        body = o.str("body"),
        upvotes = o.int("upvotes"),
        myUpvote = o.bool("myUpvote"),
        created = o.time("created"),
        hidden = o.bool("hidden")
    )

    fun parseFacility(o: JSONObject): Facility = Facility(
        id = o.str("id"),
        name = o.str("name"),
        type = o.str("type"),
        kecamatan = o.str("kecamatan"),
        address = o.str("address"),
        hours = o.str("hours"),
        tags = o.strList("tags"),
        verified = o.bool("verified"),
        verifyOk = o.int("verifyOk"),
        verifyNo = o.int("verifyNo"),
        myVerify = if (o.has("myVerify") && !o.isNull("myVerify")) o.bool("myVerify") else null,
        created = o.time("created"),
        addedBy = o.str("addedBy")
    )

    fun parseMe(o: JSONObject): Me = Me(
        id = o.str("id"),
        username = o.str("username"),
        name = o.str("name"),
        email = o.str("email"),
        kecamatan = o.str("kecamatan"),
        bio = o.str("bio"),
        isAdmin = o.bool("isAdmin"),
        badge = o.str("badge"),
        points = o.int("points"),
        created = o.time("created"),
        bookmarks = o.strList("bookmarks"),
        favKecamatan = o.strList("favKecamatan")
    )

    fun parseNotif(o: JSONObject): Notif = Notif(
        id = o.str("id"),
        title = o.str("title").ifBlank { "Notifikasi" },
        body = o.str("body").ifBlank { o.str("text") }.ifBlank { o.str("message") },
        kind = o.str("kind").ifBlank { o.str("type") },
        postId = o.str("postId").ifBlank { null },
        read = o.bool("read") || o.bool("isRead"),
        created = o.time("created")
    )

    fun parseAdminUser(o: JSONObject): AdminUser = AdminUser(
        id = o.str("id"),
        username = o.str("username"),
        name = o.str("name"),
        email = o.str("email"),
        kecamatan = o.str("kecamatan"),
        isAdmin = o.bool("isAdmin"),
        suspended = o.bool("suspended"),
        points = o.int("points"),
        created = o.time("created")
    )

    fun postsOf(json: JSONObject): List<Post> =
        json.optJSONArray("posts")?.let { arr ->
            (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.let(::parsePost) }
        } ?: emptyList()

    fun commentsOf(json: JSONObject): List<Comment> =
        json.optJSONArray("comments")?.let { arr ->
            (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.let(::parseComment) }
        } ?: emptyList()

    fun facilitiesOf(json: JSONObject): List<Facility> =
        json.optJSONArray("facilities")?.let { arr ->
            (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.let(::parseFacility) }
        } ?: emptyList()

    fun notifsOf(json: JSONObject): List<Notif> =
        json.optJSONArray("notifications")?.let { arr ->
            (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.let(::parseNotif) }
        } ?: emptyList()

    fun usersOf(json: JSONObject): List<AdminUser> =
        json.optJSONArray("users")?.let { arr ->
            (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.let(::parseAdminUser) }
        } ?: emptyList()

    fun meOf(json: JSONObject): Me? =
        (json.optJSONObject("me") ?: json.optJSONObject("user"))?.let(::parseMe)

    fun tokenOf(json: JSONObject): String = json.optString("token", "")
}
