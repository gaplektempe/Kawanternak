package id.kawanternak.app.domain

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Klien REST ringan langsung ke Gemini API (BYO API Key milik pengguna).
 * Tidak memakai SDK pihak ketiga yang berat agar build selalu stabil di GitHub Actions.
 */
object GeminiClient {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()

    suspend fun parseNote(
        apiKey: String,
        model: String,
        systemPrompt: String,
        userText: String,
        photoFile: File? = null
    ): Result<AiParseEnvelope> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext Result.failure(IllegalStateException("API Key Gemini belum diisi di Pengaturan."))
        }
        runCatching {
            val parts = buildJsonArray {
                if (userText.isNotBlank()) {
                    add(buildJsonObject { put("text", JsonPrimitive(userText)) })
                } else {
                    add(buildJsonObject { put("text", JsonPrimitive("Extract farm records from this image.")) })
                }
                if (photoFile != null && photoFile.exists()) {
                    val jpegBytes = compressImageFile(photoFile, maxSide = 1024, quality = 75)
                    if (jpegBytes != null) {
                        val b64 = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)
                        add(
                            buildJsonObject {
                                put("inline_data", buildJsonObject {
                                    put("mime_type", JsonPrimitive("image/jpeg"))
                                    put("data", JsonPrimitive(b64))
                                })
                            }
                        )
                    }
                }
            }

            val bodyJson = buildJsonObject {
                put("system_instruction", buildJsonObject {
                    put("parts", buildJsonArray {
                        add(buildJsonObject { put("text", JsonPrimitive(systemPrompt)) })
                    })
                })
                put("contents", buildJsonArray {
                    add(buildJsonObject {
                        put("role", JsonPrimitive("user"))
                        put("parts", parts)
                    })
                })
                put("generationConfig", buildJsonObject {
                    put("responseMimeType", JsonPrimitive("application/json"))
                    put("temperature", JsonPrimitive(0.1))
                })
            }.toString()

            val safeModel = model.trim().ifBlank { "gemini-2.5-flash" }
            val url = "https://generativelanguage.googleapis.com/v1beta/models/$safeModel:generateContent?key=$apiKey"
            val req = Request.Builder()
                .url(url)
                .post(bodyJson.toRequestBody("application/json".toMediaType()))
                .build()

            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    error("HTTP ${resp.code}: ${raw.take(220)}")
                }
                val root = json.parseToJsonElement(raw).jsonObject
                val text = extractCandidateText(root)
                val cleaned = stripMarkdownFences(text)
                json.decodeFromString<AiParseEnvelope>(cleaned)
            }
        }
    }

    internal fun extractCandidateText(root: JsonObject): String {
        val candidates = root["candidates"] as? JsonArray ?: error("Respons AI kosong (tanpa candidates).")
        val first = candidates.firstOrNull()?.jsonObject ?: error("Tidak ada hasil dari AI.")
        val content = first["content"]?.jsonObject ?: error("Konten AI kosong.")
        val parts = content["parts"]?.jsonArray ?: error("Parts AI kosong.")
        return parts.firstOrNull()?.jsonObject?.get("text")?.jsonPrimitive?.contentOrNull
            ?: error("Teks JSON AI kosong.")
    }

    internal fun stripMarkdownFences(text: String): String {
        val t = text.trim()
        return if (t.startsWith("```")) {
            t.removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
        } else {
            t
        }
    }

    private fun compressImageFile(file: File, maxSide: Int, quality: Int): ByteArray? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        var sample = 1
        while (bounds.outWidth / sample > maxSide * 2 || bounds.outHeight / sample > maxSide * 2) {
            sample *= 2
        }
        val bmp = BitmapFactory.decodeFile(
            file.absolutePath,
            BitmapFactory.Options().apply { inSampleSize = sample }
        ) ?: return null
        val scale = minOf(1f, maxSide.toFloat() / maxOf(bmp.width, bmp.height).toFloat())
        val finalBmp = if (scale < 1f) {
            Bitmap.createScaledBitmap(bmp, (bmp.width * scale).toInt(), (bmp.height * scale).toInt(), true)
        } else {
            bmp
        }
        val out = ByteArrayOutputStream()
        finalBmp.compress(Bitmap.CompressFormat.JPEG, quality, out)
        if (finalBmp !== bmp) finalBmp.recycle()
        bmp.recycle()
        return out.toByteArray()
    }
}
