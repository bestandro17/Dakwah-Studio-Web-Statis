package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "DakwahAiService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

class DakwahAiService {
    private val systemPrompt = content {
        text(
            "Anda adalah seorang direktur kreatif dan copywriter konten dakwah Islam profesional di Indonesia. " +
                "Tulis dengan adab yang tinggi, hangat, empatik, mudah dipahami, bebas ujaran kebencian, " +
                "tidak mengarang dalil atau nomor ayat/hadits jika tidak yakin pasti, dan selalu menjaga prinsip visual " +
                "faceless (tanpa wajah manusia atau makhluk bernyawa) sesuai prinsip syariat."
        )
    }

    private val ideaListSchema = Schema.obj(
        properties = mapOf(
            "ideas" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Judul konten dakwah yang menarik dan relevan"),
                        "angle" to Schema.string(description = "Sudut pandang singkat konten"),
                        "hook" to Schema.string(description = "Kalimat pembuka slide 1 yang kuat"),
                        "suggestedFramework" to Schema.string(description = "Nama framework copywriting yang cocok seperti PAS, AIDA, atau Open Loop"),
                        "impactNote" to Schema.string(description = "Alasan singkat mengapa ide ini mudah disimpan/dibagikan")
                    )
                ),
                description = "Daftar 5 ide konten dakwah yang segar dan aplikatif"
            )
        )
    )

    private val scriptSchema = Schema.obj(
        properties = mapOf(
            "headline" to Schema.string(description = "Judul utama carousel"),
            "framework" to Schema.string(description = "Nama framework copywriting yang dipakai"),
            "slides" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "slideNumber" to Schema.integer(description = "Nomor urut slide mulai dari 1"),
                        "title" to Schema.string(description = "Subjudul singkat slide"),
                        "body" to Schema.string(description = "Isi narasi slide yang padat dan nyaman dibaca di layar"),
                        "visualCue" to Schema.string(description = "Arahan visual faceless singkat untuk desainer atau prompt AI")
                    )
                )
            ),
            "caption" to Schema.string(description = "Caption Instagram/Threads siap unggah"),
            "hashtags" to Schema.array(
                items = Schema.string(),
                description = "5 sampai 8 hashtag Islami yang relevan"
            ),
            "cta" to Schema.string(description = "Kalimat Call to Action penutup yang lembut")
        )
    )

    private val visualPromptSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Judul singkat konsep visual dalam Bahasa Indonesia"),
            "englishPrompt" to Schema.string(description = "Detailed English prompt for AI image generators, strictly faceless and sharia-compliant with no human faces or living beings"),
            "negativePrompt" to Schema.string(description = "English negative prompt excluding faces, portraits, humans, animals, text, and watermarks"),
            "styleNotes" to Schema.string(description = "Penjelasan gaya visual dan tips penggunaan dalam Bahasa Indonesia"),
            "lightingGuide" to Schema.string(description = "Ringkasan pencahayaan dan palet warna dalam Bahasa Indonesia"),
            "aspectRatio" to Schema.string(description = "Rasio gambar seperti 4:5 atau 9:16")
        )
    )

    private fun buildJsonModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema,
        maxTokens: Int
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        systemInstruction = systemPrompt,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            maxOutputTokens = maxTokens
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        }
    )

    private val ideaPrimary by lazy { buildJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, ideaListSchema, 4096) }
    private val ideaFallback by lazy { buildJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, ideaListSchema, 4096) }

    private val scriptPrimary by lazy { buildJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, scriptSchema, 8192) }
    private val scriptFallback by lazy { buildJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, scriptSchema, 8192) }

    private val visualPrimary by lazy { buildJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, visualPromptSchema, 4096) }
    private val visualFallback by lazy { buildJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, visualPromptSchema, 4096) }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun streamJsonWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        prompt: String
    ): String {
        suspend fun runAttempt(model: GenerativeModel): String {
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            return buffer.toString()
        }

        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { runAttempt(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model transient failure; failing over to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { runAttempt(fallback) }
    }

    suspend fun generateIdeas(
        topic: String,
        angle: String,
        tone: ContentTone,
        brandName: String
    ): List<GeneratedIdea> {
        val prompt = """
            Buatkan tepat 5 ide konten dakwah carousel/poster dalam Bahasa Indonesia.
            Topik atau kebutuhan audiens: $topic
            Sudut pandang utama: $angle
            Gaya bahasa brand "$brandName": ${tone.label} (${tone.instruction}).
            Setiap ide harus memiliki judul tajam, sudut pandang singkat, hook pembuka slide 1, rekomendasi framework copywriting, dan alasan kenapa mudah dibagikan.
        """.trimIndent()

        val rawJson = streamJsonWithFallback(ideaPrimary, ideaFallback, prompt)
        if (rawJson.isBlank()) error("Respons AI kosong. Silakan coba lagi.")

        val root = JSONObject(rawJson)
        val ideasArray = root.getJSONArray("ideas")
        return (0 until ideasArray.length()).map { index ->
            val obj = ideasArray.getJSONObject(index)
            GeneratedIdea(
                title = obj.getString("title"),
                angle = obj.optString("angle", angle),
                hook = obj.getString("hook"),
                suggestedFramework = obj.optString("suggestedFramework", "PAS"),
                impactNote = obj.optString("impactNote", "")
            )
        }
    }

    suspend fun generateCarouselScript(
        topic: String,
        framework: CopywritingFramework,
        slideCount: Int,
        tone: ContentTone,
        brandKit: BrandKit
    ): GeneratedScript {
        val prompt = """
            Buatkan naskah konten dakwah carousel siap desain dalam Bahasa Indonesia.
            Topik utama: $topic
            Framework copywriting wajib: ${framework.name} (${framework.shortDesc})
            Jumlah slide tepat: $slideCount slide
            Identitas brand: ${brandKit.studioName} (${brandKit.accountHandle})
            Gaya bahasa: ${tone.label} (${tone.instruction})
            Arahan CTA default: ${brandKit.defaultCta}
            Aturan penting:
            - Setiap slide harus ringkas, mudah dibaca di layar HP, dan memiliki visualCue yang 100% faceless (tanpa wajah manusia atau makhluk hidup).
            - Jika menyebut ayat atau hadits, hindari nomor ayat/hadits kecuali Anda 100% yakin tepat.
        """.trimIndent()

        val rawJson = streamJsonWithFallback(scriptPrimary, scriptFallback, prompt)
        if (rawJson.isBlank()) error("Respons AI kosong. Silakan coba lagi.")

        val root = JSONObject(rawJson)
        val slidesArray = root.getJSONArray("slides")
        val slides = (0 until slidesArray.length()).map { index ->
            val s = slidesArray.getJSONObject(index)
            CarouselSlide(
                slideNumber = s.optInt("slideNumber", index + 1),
                title = s.getString("title"),
                body = s.getString("body"),
                visualCue = s.optString("visualCue", "Nuansa arsitektur islami hangat tanpa wajah")
            )
        }
        val hashtagsArray = root.optJSONArray("hashtags")
        val hashtags = if (hashtagsArray != null) {
            (0 until hashtagsArray.length()).map { hashtagsArray.getString(it) }
        } else {
            emptyList()
        }

        return GeneratedScript(
            headline = root.getString("headline"),
            framework = root.optString("framework", framework.name),
            slides = slides,
            caption = root.optString("caption", ""),
            hashtags = hashtags,
            cta = root.optString("cta", brandKit.defaultCta)
        )
    }

    suspend fun generateVisualPrompt(
        sceneConcept: String,
        stylePreset: String,
        aspectRatio: String,
        lightingMood: String
    ): GeneratedVisualPrompt {
        val prompt = """
            Buatkan prompt gambar AI berbahasa Inggris berkualitas tinggi yang 100% FACELESS dan sesuai prinsip syariat (tanpa wajah, tanpa sosok manusia atau hewan, fokus pada objek, arsitektur, alam, geometri, atau cahaya).
            Konsep adegan: $sceneConcept
            Gaya visual: $stylePreset
            Pencahayaan & suasana: $lightingMood
            Rasio aspek: $aspectRatio
            Sertakan parameter komposisi, tekstur editorial, palet warna elegan (hangat/emerald/emas bila cocok), negativePrompt yang kuat, dan penjelasan gaya dalam Bahasa Indonesia.
        """.trimIndent()

        val rawJson = streamJsonWithFallback(visualPrimary, visualFallback, prompt)
        if (rawJson.isBlank()) error("Respons AI kosong. Silakan coba lagi.")

        val root = JSONObject(rawJson)
        return GeneratedVisualPrompt(
            title = root.optString("title", sceneConcept.take(60)),
            englishPrompt = root.getString("englishPrompt"),
            negativePrompt = root.optString(
                "negativePrompt",
                "human face, portrait, person, silhouette of people, animals, birds, text, watermark, signature, low quality, blurry"
            ),
            styleNotes = root.optString("styleNotes", ""),
            lightingGuide = root.optString("lightingGuide", lightingMood),
            aspectRatio = root.optString("aspectRatio", aspectRatio)
        )
    }
}
