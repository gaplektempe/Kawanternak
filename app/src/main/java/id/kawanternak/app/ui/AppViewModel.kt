package id.kawanternak.app.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import id.kawanternak.app.KawanTernakApp
import id.kawanternak.app.ads.ConnectivityMonitor
import id.kawanternak.app.data.db.PendingDraftEntity
import id.kawanternak.app.data.prefs.UserSettings
import id.kawanternak.app.data.repository.CommitWarning
import id.kawanternak.app.domain.AiPromptBuilder
import id.kawanternak.app.domain.DraftCard
import id.kawanternak.app.domain.GeminiClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

data class ValidationSession(
    val sourceDraftId: String? = null,
    val rawText: String = "",
    val cards: List<DraftCard> = emptyList(),
    val warnings: List<CommitWarning> = emptyList(),
    val followUpNote: String = ""
)

class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as KawanTernakApp
    val repo = app.repository
    val prefs = app.preferences
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    val settings: StateFlow<UserSettings> = prefs.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserSettings())

    val isOnline: StateFlow<Boolean> = ConnectivityMonitor.isOnline
    val speciesAll = repo.speciesAll.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val speciesActive = repo.speciesActive.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val locations = repo.locations.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val activeUnits = repo.activeUnits.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val totalHeadCount = repo.totalHeadCount.stateIn(viewModelScope, SharingStarted.Lazily, 0)
    val cashIn30d = repo.observeCashInLast30Days().stateIn(viewModelScope, SharingStarted.Lazily, 0.0)
    val cashOut30d = repo.observeCashOutLast30Days().stateIn(viewModelScope, SharingStarted.Lazily, 0.0)
    val eggs30d = repo.observeEggsLast30Days().stateIn(viewModelScope, SharingStarted.Lazily, 0.0)
    val milk30d = repo.observeMilkLast30Days().stateIn(viewModelScope, SharingStarted.Lazily, 0.0)
    val activeWithdrawals = repo.observeActiveWithdrawals().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val feedSacks = repo.feedSacks.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val recentMovements = repo.recentMovements.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val recentCash = repo.recentCash.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val recentAudits = repo.recentAudits.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val openDrafts = repo.openDrafts.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val pendingAiCount = repo.pendingAiCount.stateIn(viewModelScope, SharingStarted.Lazily, 0)

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _validation = MutableStateFlow<ValidationSession?>(null)
    val validation: StateFlow<ValidationSession?> = _validation.asStateFlow()

    private val _prefillText = MutableStateFlow("")
    val prefillText: StateFlow<String> = _prefillText.asStateFlow()

    init {
        viewModelScope.launch {
            repo.ensureSeeded()
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun postToast(msg: String) {
        _toastMessage.value = msg
    }

    fun setPrefill(text: String) {
        _prefillText.value = text
    }

    fun completeOnboarding(
        language: String,
        currency: String,
        weightUnit: String,
        farmName: String,
        selections: Map<String, Pair<Boolean, Set<String>>>
    ) {
        viewModelScope.launch {
            prefs.saveOnboardingBasics(language, currency, weightUnit, farmName)
            repo.saveSpeciesSelection(selections)
            prefs.setOnboardingDone(true)
        }
    }

    fun updateSpeciesSelection(selections: Map<String, Pair<Boolean, Set<String>>>) {
        viewModelScope.launch {
            repo.saveSpeciesSelection(selections)
            postToast("Profil komoditas diperbarui.")
        }
    }

    fun addCustomSpecies(nameId: String, nameEn: String, unitMode: String, purposesCsv: String) {
        viewModelScope.launch {
            if (nameId.isBlank()) return@launch
            repo.addCustomSpecies(nameId, nameEn, unitMode, purposesCsv)
            postToast("Komoditas kustom ditambahkan.")
        }
    }

    fun submitToAiOrQueue(
        rawText: String,
        sourceChannel: String = "TEXT",
        photoFile: File? = null,
        existingDraftId: String? = null,
        onReadyForValidation: () -> Unit
    ) {
        viewModelScope.launch {
            val trimmed = rawText.trim()
            if (trimmed.isBlank() && photoFile == null) {
                postToast("Tulis catatan atau lampirkan foto terlebih dahulu.")
                return@launch
            }
            val currentSettings = settings.value
            val onlineNow = ConnectivityMonitor.isCurrentlyOnline(app)

            // Offline atau API Key kosong -> simpan aman ke pending_drafts!
            if (!onlineNow || currentSettings.geminiApiKey.isBlank()) {
                val msg = if (!onlineNow) {
                    "Offline: catatan disimpan ke Antrean Offline."
                } else {
                    "API Key Gemini belum diisi: catatan disimpan ke Antrean Offline."
                }
                if (existingDraftId == null) {
                    repo.savePendingDraft(trimmed, sourceChannel, photoFile?.absolutePath)
                }
                postToast(msg)
                return@launch
            }

            _busy.value = true
            try {
                val (profiles, locs, sacksAndAliases) = repo.getPromptContext()
                val systemPrompt = AiPromptBuilder.buildSystemPrompt(
                    language = currentSettings.language,
                    currency = currentSettings.currency,
                    weightUnit = currentSettings.weightUnit,
                    activeProfiles = profiles,
                    locations = locs,
                    openSacks = sacksAndAliases.first,
                    aliases = sacksAndAliases.second
                )
                val result = GeminiClient.parseNote(
                    apiKey = currentSettings.geminiApiKey,
                    model = currentSettings.geminiModel,
                    systemPrompt = systemPrompt,
                    userText = trimmed,
                    photoFile = photoFile
                )
                result.onSuccess { envelope ->
                    val draftId = existingDraftId ?: repo.savePendingDraft(
                        rawText = trimmed.ifBlank { "[Foto]" },
                        sourceChannel = sourceChannel,
                        photoPath = photoFile?.absolutePath,
                        parsedJson = json.encodeToString(envelope),
                        status = "READY_TO_VALIDATE"
                    ).id
                    if (existingDraftId != null) {
                        repo.markDraftStatus(existingDraftId, "READY_TO_VALIDATE", null, json.encodeToString(envelope))
                    }
                    val warnings = repo.evaluateWarnings(envelope.cards, currentSettings.coiWarnThreshold)
                    _validation.value = ValidationSession(
                        sourceDraftId = draftId,
                        rawText = trimmed,
                        cards = envelope.cards,
                        warnings = warnings,
                        followUpNote = envelope.followUpNote
                    )
                    onReadyForValidation()
                }.onFailure { err ->
                    if (existingDraftId == null) {
                        repo.savePendingDraft(trimmed.ifBlank { "[Foto]" }, sourceChannel, photoFile?.absolutePath)
                    } else {
                        repo.markDraftStatus(existingDraftId, "PENDING_AI", err.message)
                    }
                    postToast("Gagal memanggil AI (${err.message?.take(80)}). Tersimpan di Antrean Offline.")
                }
            } finally {
                _busy.value = false
            }
        }
    }

    fun openManualDraftForValidation(card: DraftCard, onReady: () -> Unit) {
        viewModelScope.launch {
            val warnings = repo.evaluateWarnings(listOf(card), settings.value.coiWarnThreshold)
            _validation.value = ValidationSession(
                sourceDraftId = null,
                rawText = card.summary,
                cards = listOf(card),
                warnings = warnings
            )
            onReady()
        }
    }

    fun openExistingDraft(draft: PendingDraftEntity, onReady: () -> Unit) {
        val rawJson = draft.parsedCardsJsonOpt
        if (rawJson.isNullOrBlank()) {
            submitToAiOrQueue(
                rawText = draft.rawText,
                sourceChannel = draft.sourceChannel,
                photoFile = draft.photoPathOpt?.let(::File),
                existingDraftId = draft.id,
                onReadyForValidation = onReady
            )
            return
        }
        viewModelScope.launch {
            runCatching {
                val env = json.decodeFromString<id.kawanternak.app.domain.AiParseEnvelope>(rawJson)
                val warnings = repo.evaluateWarnings(env.cards, settings.value.coiWarnThreshold)
                _validation.value = ValidationSession(
                    sourceDraftId = draft.id,
                    rawText = draft.rawText,
                    cards = env.cards,
                    warnings = warnings,
                    followUpNote = env.followUpNote
                )
                onReady()
            }.onFailure {
                postToast("Draft tidak bisa dibuka: ${it.message}")
            }
        }
    }

    fun discardPendingDraft(id: String) {
        viewModelScope.launch {
            repo.markDraftStatus(id, "DISCARDED")
            postToast("Antrean dibuang.")
        }
    }

    fun removeCardFromValidation(index: Int) {
        val s = _validation.value ?: return
        val next = s.cards.filterIndexed { i, _ -> i != index }
        _validation.value = s.copy(cards = next)
    }

    fun commitValidation(onDone: () -> Unit) {
        val s = _validation.value ?: return
        if (s.cards.isEmpty()) {
            _validation.value = null
            onDone()
            return
        }
        viewModelScope.launch {
            _busy.value = true
            try {
                repo.commitDraftCards(s.cards, s.sourceDraftId)
                _validation.value = null
                postToast("Tersimpan (${s.cards.size} kartu). Gunakan Undo jika salah.")
                onDone()
            } finally {
                _busy.value = false
            }
        }
    }

    fun cancelValidation() {
        _validation.value = null
    }

    fun undoLast() {
        viewModelScope.launch {
            repo.undoLastBatch()
                .onSuccess { postToast("Dibatalkan: $it") }
                .onFailure { postToast(it.message ?: "Gagal Undo.") }
        }
    }

    fun exportJson(onFileReady: (File) -> Unit) {
        viewModelScope.launch {
            _busy.value = true
            try {
                val f = repo.exportJsonBackup()
                postToast("Backup JSON siap: ${f.name}")
                onFileReady(f)
            } finally {
                _busy.value = false
            }
        }
    }

    fun exportCsv(onFilesReady: (List<File>) -> Unit) {
        viewModelScope.launch {
            _busy.value = true
            try {
                val files = repo.exportCsvBundle()
                postToast("${files.size} file CSV siap dibagikan.")
                onFilesReady(files)
            } finally {
                _busy.value = false
            }
        }
    }

    fun restoreBackupFromUri(uri: Uri) {
        viewModelScope.launch {
            _busy.value = true
            try {
                val raw = app.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                if (raw.isNullOrBlank()) {
                    postToast("File backup kosong atau tidak terbaca.")
                    return@launch
                }
                repo.restoreJsonBackup(raw)
                    .onSuccess { count -> postToast("Restore berhasil ($count baris dipulihkan/diperbarui).") }
                    .onFailure { err -> postToast("Restore gagal: ${err.message?.take(80)}") }
            } finally {
                _busy.value = false
            }
        }
    }

    fun saveGeminiConfig(apiKey: String, model: String) {
        viewModelScope.launch {
            prefs.updateGeminiConfig(apiKey, model)
            postToast("Konfigurasi AI tersimpan di perangkat.")
        }
    }

    fun updateLanguage(lang: String) {
        viewModelScope.launch { prefs.updateLanguage(lang) }
    }

    fun updateCoiThresholdPct(pct: Double) {
        viewModelScope.launch {
            prefs.updateCoiThreshold(pct / 100.0)
            postToast("Ambang COI diatur ke ${pct.toInt()}%.")
        }
    }
}
