package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class DraftType(val label: String) {
    IDEA("Ide"),
    SCRIPT("Narasi"),
    VISUAL_PROMPT("Visual");

    companion object {
        fun fromRaw(raw: String): DraftType =
            entries.firstOrNull { it.name == raw } ?: IDEA
    }
}

enum class ContentTone(val label: String, val instruction: String) {
    HANGAT("Hangat & Empati", "Nada lembut, hangat, merangkul pembaca tanpa menghakimi"),
    TEGAS_ELEGAN("Tegas & Elegan", "Nada tegas namun beradab, padat makna, dan berwibawa"),
    STORYTELLING("Storytelling", "Gaya bercerita yang dekat dengan keseharian, mengalir, dan menyentuh emosi"),
    ILMIAH_RINGAN("Ilmiah Ringan", "Berbasis hikmah dan dalil yang mudah dipahami masyarakat awam"),
    POETIK("Poetik & Teduh", "Kalimat puitis yang menenangkan hati, pendek, dan membekas");

    companion object {
        fun fromRaw(raw: String): ContentTone =
            entries.firstOrNull { it.name == raw } ?: HANGAT
    }
}

@Keep
@IgnoreExtraProperties
data class BrandKit(
    @DocumentId val id: String = "profile",
    val userId: String = "",
    val studioName: String = "Dakwah Studio",
    val accountHandle: String = "@namakonten.id",
    val tagline: String = "Pengingat harian yang menenangkan hati",
    val defaultTone: String = ContentTone.HANGAT.name,
    val defaultCta: String = "Simpan & bagikan jika bermanfaat. Follow untuk pengingat harian lainnya.",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DakwahDraft(
    @DocumentId val id: String = "",
    val userId: String = "",
    val draftType: String = DraftType.IDEA.name,
    val title: String = "",
    val category: String = "",
    val framework: String = "",
    val content: String = "",
    val promptSummary: String = "",
    val favorite: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

// Domain DTOs parsed from Gemini structured JSON responses
data class GeneratedIdea(
    val title: String,
    val angle: String,
    val hook: String,
    val suggestedFramework: String,
    val impactNote: String
)

data class CarouselSlide(
    val slideNumber: Int,
    val title: String,
    val body: String,
    val visualCue: String
)

data class GeneratedScript(
    val headline: String,
    val framework: String,
    val slides: List<CarouselSlide>,
    val caption: String,
    val hashtags: List<String>,
    val cta: String
) {
    fun formatForCopy(brandHandle: String): String = buildString {
        appendLine(headline)
        appendLine("Framework: $framework")
        appendLine()
        slides.forEach { slide ->
            appendLine("[Slide ${slide.slideNumber}] ${slide.title}")
            appendLine(slide.body)
            appendLine("Arahan visual: ${slide.visualCue}")
            appendLine()
        }
        appendLine("CTA: $cta")
        if (brandHandle.isNotBlank()) {
            appendLine("Watermark: $brandHandle")
        }
        appendLine()
        appendLine("Caption:")
        appendLine(caption)
        if (hashtags.isNotEmpty()) {
            appendLine()
            appendLine(hashtags.joinToString(" "))
        }
    }.trim()
}

data class GeneratedVisualPrompt(
    val title: String,
    val englishPrompt: String,
    val negativePrompt: String,
    val styleNotes: String,
    val lightingGuide: String,
    val aspectRatio: String
) {
    fun formatForCopy(): String = buildString {
        appendLine("PROMPT (EN):")
        appendLine(englishPrompt)
        appendLine()
        appendLine("NEGATIVE PROMPT:")
        appendLine(negativePrompt)
        appendLine()
        appendLine("Rasio: $aspectRatio | Pencahayaan: $lightingGuide")
        appendLine("Catatan Gaya: $styleNotes")
    }.trim()
}

data class CopywritingFramework(
    val id: String,
    val name: String,
    val shortDesc: String
)

object StudioCatalog {
    val ideaAngles = listOf(
        "Storytelling",
        "Kalender Hijriyah",
        "Bantahan Miskonsepsi",
        "Muhasabah Harian",
        "Fiqih Praktis",
        "Adab & Keluarga"
    )

    val hijriMoments = listOf(
        "Muhasabah Jumat",
        "Ramadhan & Sahur",
        "10 Hari Dzulhijjah",
        "Tahun Baru Hijriyah",
        "Puasa Senin-Kamis",
        "Maulid & Sirah"
    )

    // 15 proven frameworks for dakwah carousel storytelling
    val frameworks = listOf(
        CopywritingFramework("PAS", "PAS", "Problem - Agitate - Solution"),
        CopywritingFramework("AIDA", "AIDA", "Attention - Interest - Desire - Action"),
        CopywritingFramework("OPEN_LOOP", "Open Loop", "Penasaran di awal, jawaban di akhir"),
        CopywritingFramework("BAB", "BAB", "Before - After - Bridge"),
        CopywritingFramework("STORY_REFLEKTIF", "Storytelling", "Kisah nyata penuh hikmah & jeda"),
        CopywritingFramework("MISKONSEPSI", "Mitos vs Fakta", "Luruskan salah paham secara lembut"),
        CopywritingFramework("KESALAHAN_UMUM", "3 Kesalahan", "Kesalahan umum + cara memperbaiki"),
        CopywritingFramework("QA_MUHASABAH", "Q&A Muhasabah", "Tanya jawab batin yang relevan"),
        CopywritingFramework("SURAT_DIRI", "Surat untuk Diri", "Refleksi personal orang pertama"),
        CopywritingFramework("LISTICLE_AMALAN", "Daftar Amalan", "Poin praktis mudah langsung diamalkan"),
        CopywritingFramework("HOOK_KONTRAS", "Hook Kontras", "Bandingkan dua kebiasaan berbeda"),
        CopywritingFramework("DALIL_APLIKASI", "Dalil & Aksi", "Prinsip syariat ke langkah nyata"),
        CopywritingFramework("TIMELINE_HIJRIYAH", "Momentum Hijriyah", "Kaitkan waktu istimewa dengan amal"),
        CopywritingFramework("DOA_MAKNA", "Bedah Doa", "Makna lembut di balik doa pilihan"),
        CopywritingFramework("RINGKASAN_KAJIAN", "Intisari Ilmu", "Rangkum pesan besar jadi slide ringkas")
    )

    val visualStyles = listOf(
        "Arsitektur Islami",
        "Flat Lay Jurnal & Teh",
        "Lanskap Alam Tenang",
        "Geometri Mashrabiya",
        "Lentera Senja Minimalis",
        "Editorial Travertine"
    )

    val aspectRatios = listOf(
        "4:5" to "Carousel IG",
        "9:16" to "Story / Reels",
        "1:1" to "Feed Persegi",
        "16:9" to "Thumbnail / Banner"
    )

    val lightingMoods = listOf(
        "Golden Hour Hangat",
        "Fajar Lembut Berkabut",
        "Bayangan Kisi Siang",
        "Senja Tenang Emerald",
        "Cahaya Lentera Malam"
    )

    val visualScenePresets = listOf(
        "Bukit pasir tenang saat fajar",
        "Lengkungan masjid bermandikan cahaya",
        "Jurnal terbuka & teh hangat",
        "Bayangan kisi mashrabiya di dinding",
        "Lentera kuningan di beranda senja"
    )
}
