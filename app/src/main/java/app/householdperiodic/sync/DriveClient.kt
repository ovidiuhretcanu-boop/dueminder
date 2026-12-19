package app.householdperiodic.sync

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Minimal Drive v3 REST client for one file in the hidden app data folder.
 * Plain HttpURLConnection keeps the APK small; the access token comes from [GoogleAuth].
 */
class DriveClient(private val accessToken: String) {

    class AuthException(msg: String) : IOException(msg)

    data class RemoteFile(val id: String, val content: String)

    fun accountEmail(): String? {
        val body = request("GET", "$API/about?fields=user(emailAddress)")
        return Json.parseToJsonElement(body).jsonObject["user"]?.jsonObject?.get("emailAddress")?.jsonPrimitive?.content
    }

    fun findFileId(): String? {
        val q = URLEncoder.encode("name = '$FILE_NAME' and trashed = false", "UTF-8")
        val body = request("GET", "$API/files?spaces=appDataFolder&q=$q&fields=files(id)&pageSize=10")
        val files = Json.parseToJsonElement(body).jsonObject["files"]?.jsonArray ?: return null
        return files.firstOrNull()?.jsonObject?.get("id")?.jsonPrimitive?.content
    }

    fun download(): RemoteFile? {
        val id = findFileId() ?: return null
        return RemoteFile(id, request("GET", "$API/files/$id?alt=media"))
    }

    fun upload(existingId: String?, content: String) {
        if (existingId != null) {
            request("PATCH", "$UPLOAD/files/$existingId?uploadType=media", content, "application/json")
        } else {
            val boundary = "hp-boundary-${System.nanoTime()}"
            val meta = """{"name":"$FILE_NAME","parents":["appDataFolder"],"mimeType":"application/json"}"""
            val body = buildString {
                append("--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n$meta\r\n")
                append("--$boundary\r\nContent-Type: application/json\r\n\r\n$content\r\n")
                append("--$boundary--")
            }
            request("POST", "$UPLOAD/files?uploadType=multipart", body, "multipart/related; boundary=$boundary")
        }
    }

    private fun request(method: String, url: String, body: String? = null, contentType: String? = null): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            // HttpURLConnection has no PATCH; Drive accepts the override header.
            if (method == "PATCH") {
                requestMethod = "POST"
                setRequestProperty("X-HTTP-Method-Override", "PATCH")
            } else requestMethod = method
            setRequestProperty("Authorization", "Bearer $accessToken")
            connectTimeout = 15_000
            readTimeout = 30_000
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", contentType)
            }
        }
        try {
            if (body != null) conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            if (code == 401 || code == 403) throw AuthException("Drive refused access ($code)")
            if (code !in 200..299) {
                val err = conn.errorStream?.bufferedReader()?.readText().orEmpty()
                throw IOException("Drive $method failed ($code): ${err.take(300)}")
            }
            return conn.inputStream.bufferedReader().readText()
        } finally {
            conn.disconnect()
        }
    }

    companion object {
        const val FILE_NAME = "dueminder.json"
        private const val API = "https://www.googleapis.com/drive/v3"
        private const val UPLOAD = "https://www.googleapis.com/upload/drive/v3"
    }
}
