package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BrandKit
import com.example.data.ContentTone
import com.example.data.CopywritingFramework
import com.example.data.DakwahAiService
import com.example.data.DakwahDraft
import com.example.data.DraftType
import com.example.data.GeneratedIdea
import com.example.data.GeneratedScript
import com.example.data.GeneratedVisualPrompt
import com.example.data.StudioCatalog
import com.example.data.StudioRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class StudioTab(val label: String) {
    IDEA("Ide"),
    COPYWRITER("Narasi"),
    VISUAL("Visual"),
    LIBRARY("Pustaka")
}

sealed interface GenUiState<out T> {
    data object Idle : GenUiState<Nothing>
    data object Loading : GenUiState<Nothing>
    data class Success<T>(val data: T) : GenUiState<T>
    data class Error(val message: String) : GenUiState<Nothing>
}

sealed interface LibraryUiState {
    data object Loading : LibraryUiState
    data class Success(val drafts: List<DakwahDraft>) : LibraryUiState
    data class Error(val message: String) : LibraryUiState
}

class StudioViewModel(
    private val repository: StudioRepository,
    private val aiService: DakwahAiService,
    val currentUserId: String
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(StudioTab.IDEA)
    val selectedTab: StateFlow<StudioTab> = _selectedTab.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events: SharedFlow<String> = _events.asSharedFlow()

    // Live Brand Kit from Firestore
    val brandKit: StateFlow<BrandKit> = repository.observeBrandKit(currentUserId)
        .map { it ?: BrandKit(userId = currentUserId) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing brand kit", firestoreError ?: error)
            emit(BrandKit(userId = currentUserId))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = BrandKit(userId = currentUserId)
        )

    // Live saved drafts from Firestore
    val libraryState: StateFlow<LibraryUiState> = repository.observeDrafts(currentUserId)
        .map<List<DakwahDraft>, LibraryUiState> { LibraryUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing drafts", rootError)
            emit(LibraryUiState.Error(rootError.localizedMessage ?: "Gagal memuat pustaka draf."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = LibraryUiState.Loading
        )

    // Idea Generator state
    private val _ideaTopic = MutableStateFlow("")
    val ideaTopic: StateFlow<String> = _ideaTopic.asStateFlow()

    private val _ideaInputError = MutableStateFlow<String?>(null)
    val ideaInputError: StateFlow<String?> = _ideaInputError.asStateFlow()

    private val _ideaAngle = MutableStateFlow(StudioCatalog.ideaAngles.first())
    val ideaAngle: StateFlow<String> = _ideaAngle.asStateFlow()

    private val _ideaState = MutableStateFlow<GenUiState<List<GeneratedIdea>>>(GenUiState.Idle)
    val ideaState: StateFlow<GenUiState<List<GeneratedIdea>>> = _ideaState.asStateFlow()

    // Copywriter state
    private val _scriptTopic = MutableStateFlow("")
    val scriptTopic: StateFlow<String> = _scriptTopic.asStateFlow()

    private val _scriptInputError = MutableStateFlow<String?>(null)
    val scriptInputError: StateFlow<String?> = _scriptInputError.asStateFlow()

    private val _selectedFramework = MutableStateFlow(StudioCatalog.frameworks.first())
    val selectedFramework: StateFlow<CopywritingFramework> = _selectedFramework.asStateFlow()

    private val _slideCount = MutableStateFlow(7)
    val slideCount: StateFlow<Int> = _slideCount.asStateFlow()

    private val _selectedTone = MutableStateFlow(ContentTone.HANGAT)
    val selectedTone: StateFlow<ContentTone> = _selectedTone.asStateFlow()

    private val _scriptState = MutableStateFlow<GenUiState<GeneratedScript>>(GenUiState.Idle)
    val scriptState: StateFlow<GenUiState<GeneratedScript>> = _scriptState.asStateFlow()

    // Visual Studio state
    private val _visualConcept = MutableStateFlow("")
    val visualConcept: StateFlow<String> = _visualConcept.asStateFlow()

    private val _visualStyle = MutableStateFlow(StudioCatalog.visualStyles.first())
    val visualStyle: StateFlow<String> = _visualStyle.asStateFlow()

    private val _visualRatio = MutableStateFlow(StudioCatalog.aspectRatios.first().first)
    val visualRatio: StateFlow<String> = _visualRatio.asStateFlow()

    private val _visualLighting = MutableStateFlow(StudioCatalog.lightingMoods.first())
    val visualLighting: StateFlow<String> = _visualLighting.asStateFlow()

    private val _visualState = MutableStateFlow<GenUiState<GeneratedVisualPrompt>>(GenUiState.Idle)
    val visualState: StateFlow<GenUiState<GeneratedVisualPrompt>> = _visualState.asStateFlow()

    // Navigation & form setters
    fun selectTab(tab: StudioTab) {
        _selectedTab.value = tab
    }

    fun updateIdeaTopic(value: String) {
        _ideaTopic.value = value
        if (value.isNotBlank()) _ideaInputError.value = null
    }

    fun selectIdeaAngle(angle: String) {
        _ideaAngle.value = angle
    }

    fun updateScriptTopic(value: String) {
        _scriptTopic.value = value
        if (value.isNotBlank()) _scriptInputError.value = null
    }

    fun selectFramework(framework: CopywritingFramework) {
        _selectedFramework.value = framework
    }

    fun selectSlideCount(count: Int) {
        _slideCount.value = count
    }

    fun selectTone(tone: ContentTone) {
        _selectedTone.value = tone
    }

    fun updateVisualConcept(value: String) {
        _visualConcept.value = value
    }

    fun selectVisualStyle(style: String) {
        _visualStyle.value = style
    }

    fun selectVisualRatio(ratio: String) {
        _visualRatio.value = ratio
    }

    fun selectVisualLighting(mood: String) {
        _visualLighting.value = mood
    }

    // Cross-tab workflow handoffs
    fun sendIdeaToCopywriter(idea: GeneratedIdea) {
        _scriptTopic.value = "${idea.title}\nHook: ${idea.hook}"
        val matched = StudioCatalog.frameworks.firstOrNull {
            idea.suggestedFramework.contains(it.name, ignoreCase = true) ||
                idea.suggestedFramework.contains(it.id, ignoreCase = true)
        }
        if (matched != null) _selectedFramework.value = matched
        _selectedTab.value = StudioTab.COPYWRITER
    }

    fun sendCueToVisualStudio(visualCue: String) {
        _visualConcept.value = visualCue
        _selectedTab.value = StudioTab.VISUAL
    }

    // AI generation actions
    fun generateIdeas() {
        val topic = _ideaTopic.value.trim()
        if (topic.isEmpty()) {
            _ideaInputError.value = "Tulis topik atau pilih pintasan momentum Hijriyah dulu."
            _events.tryEmit("Tulis topik atau audiens terlebih dahulu.")
            return
        }
        _ideaInputError.value = null
        viewModelScope.launch {
            _ideaState.value = GenUiState.Loading
            try {
                val activeBrand = brandKit.value
                val activeTone = ContentTone.fromRaw(activeBrand.defaultTone)
                val ideas = aiService.generateIdeas(
                    topic = topic,
                    angle = _ideaAngle.value,
                    tone = activeTone,
                    brandName = activeBrand.studioName
                )
                if (ideas.isEmpty()) {
                    _ideaState.value = GenUiState.Error("Belum ada ide yang dihasilkan. Coba topik lebih spesifik.")
                } else {
                    _ideaState.value = GenUiState.Success(ideas)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Idea generation timed out", e)
                _ideaState.value = GenUiState.Error("Waktu pembuatan ide habis. Silakan coba lagi.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Idea generation failed", e)
                _ideaState.value = GenUiState.Error(e.localizedMessage ?: "Gagal membuat ide konten.")
            }
        }
    }

    fun generateScript() {
        val topic = _scriptTopic.value.trim()
        if (topic.isEmpty()) {
            _scriptInputError.value = "Isi topik atau tekan 'Jadikan Naskah' dari tab Ide."
            _events.tryEmit("Isi topik atau tempel ide konten terlebih dahulu.")
            return
        }
        _scriptInputError.value = null
        viewModelScope.launch {
            _scriptState.value = GenUiState.Loading
            try {
                val script = aiService.generateCarouselScript(
                    topic = topic,
                    framework = _selectedFramework.value,
                    slideCount = _slideCount.value,
                    tone = _selectedTone.value,
                    brandKit = brandKit.value
                )
                _scriptState.value = GenUiState.Success(script)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Script generation timed out", e)
                _scriptState.value = GenUiState.Error("Waktu pembuatan naskah habis. Silakan coba lagi.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Script generation failed", e)
                _scriptState.value = GenUiState.Error(e.localizedMessage ?: "Gagal membuat naskah carousel.")
            }
        }
    }

    fun generateVisualPrompt() {
        val rawConcept = _visualConcept.value.trim()
        val effectiveConcept = if (rawConcept.isEmpty()) {
            "Komposisi ${_visualStyle.value} yang tenang dan estetik dengan nuansa ${_visualLighting.value}"
        } else {
            rawConcept
        }
        if (rawConcept.isEmpty()) {
            _visualConcept.value = effectiveConcept
        }
        viewModelScope.launch {
            _visualState.value = GenUiState.Loading
            try {
                val result = aiService.generateVisualPrompt(
                    sceneConcept = effectiveConcept,
                    stylePreset = _visualStyle.value,
                    aspectRatio = _visualRatio.value,
                    lightingMood = _visualLighting.value
                )
                _visualState.value = GenUiState.Success(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Visual prompt generation timed out", e)
                _visualState.value = GenUiState.Error("Waktu pembuatan prompt habis. Silakan coba lagi.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Visual prompt generation failed", e)
                _visualState.value = GenUiState.Error(e.localizedMessage ?: "Gagal membuat prompt visual.")
            }
        }
    }

    // Firestore persistence actions
    fun saveIdeaDraft(idea: GeneratedIdea) {
        viewModelScope.launch {
            val content = buildString {
                appendLine("Judul: ${idea.title}")
                appendLine("Sudut Pandang: ${idea.angle}")
                appendLine("Hook Slide 1: ${idea.hook}")
                appendLine("Rekomendasi Framework: ${idea.suggestedFramework}")
                if (idea.impactNote.isNotBlank()) {
                    appendLine("Alasan Potensial: ${idea.impactNote}")
                }
            }.trim()
            val result = repository.saveDraft(
                draftType = DraftType.IDEA,
                title = idea.title,
                category = idea.angle,
                framework = idea.suggestedFramework,
                content = content,
                promptSummary = _ideaTopic.value.trim()
            )
            result.onSuccess {
                _events.tryEmit("Ide tersimpan ke Pustaka.")
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "Gagal menyimpan ide.")
            }
        }
    }

    fun saveScriptDraft(script: GeneratedScript) {
        viewModelScope.launch {
            val result = repository.saveDraft(
                draftType = DraftType.SCRIPT,
                title = script.headline,
                category = _selectedTone.value.label,
                framework = script.framework,
                content = script.formatForCopy(brandKit.value.accountHandle),
                promptSummary = _scriptTopic.value.trim()
            )
            result.onSuccess {
                _events.tryEmit("Naskah carousel tersimpan ke Pustaka.")
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "Gagal menyimpan naskah.")
            }
        }
    }

    fun saveVisualDraft(prompt: GeneratedVisualPrompt) {
        viewModelScope.launch {
            val result = repository.saveDraft(
                draftType = DraftType.VISUAL_PROMPT,
                title = prompt.title,
                category = _visualStyle.value,
                framework = prompt.aspectRatio,
                content = prompt.formatForCopy(),
                promptSummary = _visualConcept.value.trim()
            )
            result.onSuccess {
                _events.tryEmit("Prompt visual tersimpan ke Pustaka.")
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "Gagal menyimpan prompt.")
            }
        }
    }

    fun saveBrandKit(
        studioName: String,
        accountHandle: String,
        tagline: String,
        defaultTone: ContentTone,
        defaultCta: String
    ) {
        viewModelScope.launch {
            val result = repository.saveBrandKit(
                studioName = studioName,
                accountHandle = accountHandle,
                tagline = tagline,
                defaultTone = defaultTone,
                defaultCta = defaultCta
            )
            result.onSuccess {
                _selectedTone.value = defaultTone
                _events.tryEmit("Brand Kit berhasil diperbarui.")
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "Gagal menyimpan Brand Kit.")
            }
        }
    }

    fun toggleDraftFavorite(draft: DakwahDraft) {
        if (draft.id.isBlank()) return
        viewModelScope.launch {
            repository.toggleFavorite(draft.id, !draft.favorite)
                .onFailure { err ->
                    _events.tryEmit(err.localizedMessage ?: "Gagal memperbarui favorit.")
                }
        }
    }

    fun deleteDraft(draft: DakwahDraft) {
        if (draft.id.isBlank()) return
        viewModelScope.launch {
            repository.deleteDraft(draft.id)
                .onSuccess { _events.tryEmit("Draf dihapus.") }
                .onFailure { err ->
                    _events.tryEmit(err.localizedMessage ?: "Gagal menghapus draf.")
                }
        }
    }

    private companion object {
        const val TAG = "StudioViewModel"
    }
}
