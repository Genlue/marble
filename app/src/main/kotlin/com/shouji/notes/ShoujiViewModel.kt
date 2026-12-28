package com.shouji.notes

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.shouji.notes.core.CloudBalance
import com.shouji.notes.core.Insight
import com.shouji.notes.core.HomeCopy
import com.shouji.notes.core.HomeCopyPresets
import com.shouji.notes.core.HomeLayout
import com.shouji.notes.core.Note
import com.shouji.notes.core.NoteFeed
import com.shouji.notes.core.NoteImage
import com.shouji.notes.core.NoteIntelligence
import com.shouji.notes.core.NoteLayout
import com.shouji.notes.core.TitleAssist
import com.shouji.notes.core.TitleEngineMode
import com.shouji.notes.core.TitleReasoning
import com.shouji.notes.core.UpdateState
import com.shouji.notes.data.BackupException
import com.shouji.notes.data.BackupManager
import com.shouji.notes.data.CloudTitleClient
import com.shouji.notes.data.CloudTitleException
import com.shouji.notes.data.ExportSummary
import com.shouji.notes.data.ImageProcessor
import com.shouji.notes.data.LocalModelException
import com.shouji.notes.data.LocalModelManager
import com.shouji.notes.data.LocalModelPausedException
import com.shouji.notes.data.LocalTitleEngine
import com.shouji.notes.data.LocationException
import com.shouji.notes.data.LocationResolver
import com.shouji.notes.data.NoteRepository
import com.shouji.notes.data.SettingsStore
import com.shouji.notes.data.ThemeMode
import com.shouji.notes.data.TitleAssistant
import com.shouji.notes.data.TitleAssistSettings
import com.shouji.notes.data.TitleAssistStore
import com.shouji.notes.data.TitleOutcome
import com.shouji.notes.data.UpdateException
import com.shouji.notes.data.UpdateManager
import com.shouji.notes.ui.util.Formatters
import java.io.File
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The top capsule's four ways to walk through the same archive. */
enum class HomeSelection(val label: String, val caption: String) {
    RANDOM("随机", "打乱顺序，随便翻翻"),
    REWIND("倒带", "从最旧到最新，按创建时间回看"),
    FAVORITES("收藏", "只看点亮红心的手记"),
    DEFAULT("默认", "全部手记，最新创建的排在最前"),
}

sealed interface ShoujiScreen {
    data object Home : ShoujiScreen
    data object Settings : ShoujiScreen
    data object Search : ShoujiScreen
    data object Composer : ShoujiScreen
    data class Detail(val noteId: String) : ShoujiScreen
}

enum class ComposerStage { EDIT, PREVIEW }

data class ComposerState(
    val noteId: String? = null,
    val createdAt: Long,
    val text: String = "",
    val images: List<NoteImage> = emptyList(),
    val manualTitle: String? = null,
    /** True while the "first step" title panel is waiting for a choice. */
    val titlePrompt: Boolean = false,
    val layoutOverride: NoteLayout? = null,
    val stage: ComposerStage = ComposerStage.EDIT,
    val isEditingPublished: Boolean = false,
    val isFavorite: Boolean = false,
    val initialSignature: String = "",
    val processingImages: Boolean = false,
    val exitPrompt: Boolean = false,
    val locationName: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val locating: Boolean = false,
    /** True while the title confirm sheet (opened before preview or from the title row) is showing. */
    val titlePromptForPreview: Boolean = false,
    val titleGenerating: Boolean = false,
    /** Latest suggestion from the local model / cloud API / built-in heuristics, kept until confirmed. */
    val titleSuggestion: String? = null,
    val titleSourceNote: String? = null,
    val titleNotice: String? = null,
    /** Content signature for which the author already confirmed or dismissed the title step. */
    val titleReviewedFor: String? = null,
) {
    val isDirty: Boolean get() = signature(text, images, locationName, manualTitle) != initialSignature
    val hasContent: Boolean get() = text.isNotBlank() || images.isNotEmpty()

    companion object {
        fun signature(
            text: String,
            images: List<NoteImage>,
            locationName: String? = null,
            manualTitle: String? = null,
        ): String =
            text.trim() + "\u0001" + images.joinToString(",") { it.id } + "\u0001" + (locationName ?: "") +
                "\u0001" + (manualTitle ?: "\u0000auto")

        fun titleSignature(text: String, images: List<NoteImage>, locationName: String?): String =
            text.trim() + "\u0001" + images.joinToString(",") { it.id } + "\u0001" + (locationName ?: "")
    }
}

data class SnackbarMessage(
    val id: Long,
    val text: String,
    val actionLabel: String? = null,
    val action: String? = null,
    val payload: String? = null,
    val isError: Boolean = false,
)

enum class BusyKind { IMPORTING, EXPORTING }

data class LocalModelUiState(
    val installed: Boolean = false,
    val installedBytes: Long = 0L,
    val pendingBytes: Long = 0L,
    val downloading: Boolean = false,
    val paused: Boolean = false,
    val fileIndex: Int = 0,
    val fileName: String = "",
    val fileDownloaded: Long = 0L,
    val fileTotal: Long = 0L,
    val totalDownloaded: Long = 0L,
    val totalBytes: Long = LocalModelManager.TOTAL_BYTES,
    val error: String? = null,
)

data class TitleAssistUiState(
    val mode: TitleEngineMode = TitleEngineMode.CLOUD_FIRST,
    val baseUrl: String = TitleAssist.DEFAULT_BASE_URL,
    val apiKey: String? = null,
    val model: String = "",
    val reasoning: TitleReasoning = TitleReasoning.NONE,
    val models: List<String> = emptyList(),
    val modelsBaseUrl: String = "",
    val modelsLoading: Boolean = false,
    val modelsError: String? = null,
    val balance: CloudBalance? = null,
    val balanceBaseUrl: String = "",
    val balanceLoading: Boolean = false,
    val balanceError: String? = null,
    val local: LocalModelUiState = LocalModelUiState(),
) {
    val hasApiKey: Boolean get() = !apiKey.isNullOrBlank()

    val cloudConfigured: Boolean get() = hasApiKey && model.isNotBlank() && baseUrl.isNotBlank()

    fun toSettings(): TitleAssistSettings = TitleAssistSettings(
        mode = mode,
        baseUrl = baseUrl,
        apiKey = apiKey,
        model = model,
        reasoning = reasoning,
        cachedModels = models,
        cachedModelsBaseUrl = modelsBaseUrl,
    )
}

data class ShoujiUiState(
    val ready: Boolean = false,
    val notes: List<Note> = emptyList(),
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val homeTitle: String = HomeCopyPresets.Default.title,
    val homeSubtitle: String = HomeCopyPresets.Default.subtitle,
    val selection: HomeSelection = HomeSelection.DEFAULT,
    /** Bumped whenever the random selection is chosen again, so the shuffle changes. */
    val shuffleSeed: Int = 0,
    /** 1, 2 or 3 column waterfall on the home page. */
    val homeColumns: Int = HomeLayout.DEFAULT_COLUMNS,
    val screen: ShoujiScreen = ShoujiScreen.Home,
    val composer: ComposerState? = null,
    val snackbar: SnackbarMessage? = null,
    val busy: BusyKind? = null,
    val update: UpdateState = UpdateState.Idle,
    val titleAssist: TitleAssistUiState = TitleAssistUiState(),
) {
    val published: List<Note> get() = notes.filter { !it.isDraft }
    val drafts: List<Note> get() = notes.filter { it.isDraft }
}

class ShoujiViewModel(application: Application) : AndroidViewModel(application) {
    private val processor = ImageProcessor(application)
    private val repository = NoteRepository(application)
    private val settings = SettingsStore(application)
    private val backups = BackupManager(application, processor)
    private val locations = LocationResolver(application)
    private val updates = UpdateManager(application)
    private val titleAssistStore = TitleAssistStore(application)
    private val cloudTitles = CloudTitleClient()
    private val localModels = LocalModelManager(application)
    private val localTitles = LocalTitleEngine(localModels)
    private val titleAssistant = TitleAssistant(cloudTitles, localTitles, localModels)

    private val _uiState = MutableStateFlow(ShoujiUiState())
    val uiState: StateFlow<ShoujiUiState> = _uiState.asStateFlow()

    private var pendingDeleted: Note? = null
    private var snackbarCounter = 0L
    private var titleJob: Job? = null
    private var titleRequestId = 0L
    private var localDownloadJob: Job? = null
    private var cloudModelsJob: Job? = null
    private var cloudBalanceJob: Job? = null
    private var lastLocalProgressAt = 0L

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val loaded = repository.load()
            val mode = settings.themeMode()
            val copy = settings.homeCopy() ?: HomeCopyPresets.Default
            val columns = settings.homeColumns()
            val titleSettings = titleAssistStore.load()
            val referenced = loaded.flatMap { it.images }.map { it.id }.toSet()
            runCatching { processor.cleanupOrphans(referenced) }
            _uiState.update {
                it.copy(
                    ready = true,
                    notes = loaded,
                    themeMode = mode,
                    homeTitle = copy.title,
                    homeSubtitle = copy.subtitle,
                    homeColumns = columns,
                    titleAssist = it.titleAssist.copy(
                        mode = titleSettings.mode,
                        baseUrl = titleSettings.baseUrl,
                        apiKey = titleSettings.apiKey,
                        model = titleSettings.model,
                        reasoning = titleSettings.reasoning,
                        models = titleSettings.cachedModels,
                        modelsBaseUrl = titleSettings.cachedModelsBaseUrl,
                        local = localModelState(),
                    ),
                )
            }
            if (updates.shouldAutoCheck()) checkForUpdate(manual = false)
        }
    }

    fun insightFor(composer: ComposerState): Insight {
        return NoteIntelligence.analyze(
            body = composer.text,
            images = composer.images,
            hour = Formatters.hour(composer.createdAt),
            nowMillis = composer.createdAt,
        )
    }

    fun currentLayout(composer: ComposerState, insight: Insight = insightFor(composer)): NoteLayout =
        composer.layoutOverride ?: insight.layout

    fun displayTitle(composer: ComposerState, insight: Insight = insightFor(composer)): String =
        composer.manualTitle ?: insight.title

    // ---- Navigation ----------------------------------------------------------

    fun openComposer() {
        pendingDeleted = null
        val composer = ComposerState(
            createdAt = System.currentTimeMillis(),
            stage = ComposerStage.EDIT,
            initialSignature = ComposerState.signature("", emptyList(), null, null),
        )
        _uiState.update { it.copy(screen = ShoujiScreen.Composer, composer = composer) }
    }

    fun openDraft(noteId: String) = openExisting(noteId, fromPublished = false)

    fun editNote(noteId: String) = openExisting(noteId, fromPublished = true)

    private fun openExisting(noteId: String, fromPublished: Boolean) {
        val state = _uiState.value
        val note = state.notes.firstOrNull { it.id == noteId }
        if (note == null) {
            showSnackbar("这篇手记已经不在了", error = true)
            return
        }
        pendingDeleted = null
        val manualTitle = note.title.takeIf { note.titleEdited }
        val composer = ComposerState(
            noteId = note.id,
            createdAt = note.createdAt,
            text = note.body,
            images = note.images,
            manualTitle = manualTitle,
            layoutOverride = note.layout.takeIf { fromPublished || note.isDraft },
            stage = ComposerStage.EDIT,
            isEditingPublished = !note.isDraft,
            isFavorite = note.isFavorite,
            initialSignature = ComposerState.signature(note.body, note.images, note.locationName, manualTitle),
            locationName = note.locationName,
            latitude = note.latitude,
            longitude = note.longitude,
        )
        _uiState.update { it.copy(screen = ShoujiScreen.Composer, composer = composer) }
    }

    fun openDetail(noteId: String) {
        pendingDeleted = null
        _uiState.update { it.copy(screen = ShoujiScreen.Detail(noteId)) }
    }

    fun openSettings() = _uiState.update { it.copy(screen = ShoujiScreen.Settings) }

    fun openSearch() = _uiState.update { it.copy(screen = ShoujiScreen.Search) }

    fun goHome() = _uiState.update { it.copy(screen = ShoujiScreen.Home) }

    fun setSelection(selection: HomeSelection) {
        _uiState.update { state ->
            state.copy(
                selection = selection,
                // Picking 随机 again (or coming back to it) rolls a fresh shuffled order.
                shuffleSeed = if (selection == HomeSelection.RANDOM) state.shuffleSeed + 1 else state.shuffleSeed,
            )
        }
    }

    /** "换一批": a new random order without leaving the 随机 selection. */
    fun reshuffle() = setSelection(HomeSelection.RANDOM)

    fun setHomeColumns(columns: Int) {
        val safe = HomeLayout.sanitizeColumns(columns)
        settings.setHomeColumns(safe)
        _uiState.update { it.copy(homeColumns = safe) }
    }

    fun handleBack() {
        val state = _uiState.value
        when (val screen = state.screen) {
            ShoujiScreen.Home -> Unit
            ShoujiScreen.Settings, ShoujiScreen.Search -> _uiState.update { it.copy(screen = ShoujiScreen.Home) }
            is ShoujiScreen.Detail -> _uiState.update { it.copy(screen = ShoujiScreen.Home) }
            ShoujiScreen.Composer -> {
                val composer = state.composer ?: run {
                    _uiState.update { it.copy(screen = ShoujiScreen.Home) }
                    return
                }
                if (composer.exitPrompt) {
                    _uiState.update { it.copy(composer = composer.copy(exitPrompt = false)) }
                } else if (composer.stage == ComposerStage.PREVIEW) {
                    _uiState.update { it.copy(composer = composer.copy(stage = ComposerStage.EDIT)) }
                } else if (composer.isDirty && composer.hasContent) {
                    _uiState.update { it.copy(composer = composer.copy(exitPrompt = true)) }
                } else {
                    discardComposer()
                }
            }
        }
    }

    fun dismissExitPrompt() = _uiState.update { state ->
        state.copy(composer = state.composer?.copy(exitPrompt = false))
    }

    // ---- Composer ------------------------------------------------------------

    fun updateComposerText(text: String) = updateComposer { composer ->
        composer.copy(text = text.take(MAX_TEXT_LENGTH), exitPrompt = false)
    }

    fun addImages(uris: List<Uri>) {
        val state = _uiState.value
        val composer = state.composer ?: return
        if (composer.processingImages) return
        val remaining = (MAX_IMAGES - composer.images.size).coerceAtLeast(0)
        if (remaining == 0) {
            showSnackbar("一篇手记最多放 $MAX_IMAGES 张照片")
            return
        }
        val selected = uris.take(remaining)
        if (selected.isEmpty()) return
        updateComposer { it.copy(processingImages = true, exitPrompt = false) }
        viewModelScope.launch(Dispatchers.IO) {
            val imported = ArrayList<NoteImage>()
            var failed = 0
            for (uri in selected) {
                try {
                    imported.add(processor.importFromUri(uri))
                } catch (e: Throwable) {
                    android.util.Log.w("Shouji", "photo import failed for " + uri, e)
                    failed++
                }
            }
            var truncated = false
            _uiState.update { current ->
                val c = current.composer
                if (c == null) {
                    current
                } else {
                    val merged = (c.images + imported).take(MAX_IMAGES)
                    truncated = c.images.size + imported.size > MAX_IMAGES
                    current.copy(composer = c.copy(images = merged, processingImages = false))
                }
            }
            when {
                failed > 0 && imported.isNotEmpty() -> showSnackbar("已添加 ${imported.size} 张，另有 $failed 张未能读取", error = true)
                failed > 0 -> showSnackbar("照片没能读取，请换一张试试", error = true)
                uris.size > selected.size -> showSnackbar("最多放 $MAX_IMAGES 张照片，已保留前面的照片")
                truncated -> showSnackbar("最多放 $MAX_IMAGES 张照片")
            }
        }
    }

    fun removeComposerImage(index: Int) = updateComposer { composer ->
        if (index !in composer.images.indices) composer
        else composer.copy(images = composer.images.filterIndexed { i, _ -> i != index }, exitPrompt = false)
    }

    fun enterPreview() {
        val composer = _uiState.value.composer ?: return
        if (!composer.hasContent) return
        val signature = ComposerState.titleSignature(composer.text, composer.images, composer.locationName)
        if (composer.manualTitle != null || composer.titleReviewedFor == signature) {
            cancelTitleJob()
            updateComposer {
                it.copy(
                    stage = ComposerStage.PREVIEW,
                    exitPrompt = false,
                    titlePrompt = false,
                    titlePromptForPreview = false,
                    titleGenerating = false,
                )
            }
        } else {
            // Title time: only when the author is ready to confirm the note, never on create.
            openTitlePrompt(forPreview = true, generate = true)
        }
    }

    fun editComposer() = updateComposer { it.copy(stage = ComposerStage.EDIT, exitPrompt = false) }

    fun cycleLayout() = updateComposer { composer ->
        val insight = insightFor(composer)
        val variants = insight.variants
        val current = composer.layoutOverride ?: insight.layout
        val idx = variants.indexOf(current).let { if (it < 0) 0 else it }
        val next = variants[(idx + 1) % variants.size]
        composer.copy(layoutOverride = next)
    }

    fun setManualTitle(title: String?) {
        val composer = _uiState.value.composer ?: return
        if (title != null) {
            confirmTitle(title)
            return
        }
        cancelTitleJob()
        val forPreview = composer.titlePromptForPreview
        val signature = ComposerState.titleSignature(composer.text, composer.images, composer.locationName)
        updateComposer {
            it.copy(
                // null = let the built-in title logic decide.
                manualTitle = null,
                titlePrompt = false,
                titlePromptForPreview = false,
                titleGenerating = false,
                titleSuggestion = null,
                titleSourceNote = null,
                titleNotice = null,
                exitPrompt = false,
                stage = if (forPreview) ComposerStage.PREVIEW else it.stage,
                titleReviewedFor = if (forPreview) signature else it.titleReviewedFor,
            )
        }
    }

    /** Opens the title sheet from the editor / preview title row (no automatic generation). */
    fun editTitle() {
        val composer = _uiState.value.composer ?: return
        cancelTitleJob()
        updateComposer {
            it.copy(
                titlePrompt = true,
                titlePromptForPreview = false,
                titleGenerating = false,
                titleSuggestion = null,
                titleSourceNote = null,
                titleNotice = null,
                exitPrompt = false,
            )
        }
    }

    /** Confirms the title sheet. From the preview flow this also advances to the preview stage. */
    fun confirmTitle(title: String) {
        val composer = _uiState.value.composer ?: return
        cancelTitleJob()
        val clean = title.trim().take(MAX_TITLE_LENGTH)
        val forPreview = composer.titlePromptForPreview
        val signature = ComposerState.titleSignature(composer.text, composer.images, composer.locationName)
        updateComposer { c ->
            c.copy(
                manualTitle = clean,
                titlePrompt = false,
                titlePromptForPreview = false,
                titleGenerating = false,
                stage = if (forPreview) ComposerStage.PREVIEW else c.stage,
                titleReviewedFor = if (forPreview) signature else c.titleReviewedFor,
                exitPrompt = false,
            )
        }
    }

    /** Dismissing the sheet (scrim / back) continues to the preview when it was opened for confirming. */
    fun dismissTitlePrompt() {
        val composer = _uiState.value.composer ?: return
        cancelTitleJob()
        val forPreview = composer.titlePromptForPreview
        val signature = ComposerState.titleSignature(composer.text, composer.images, composer.locationName)
        updateComposer {
            it.copy(
                titlePrompt = false,
                titlePromptForPreview = false,
                titleGenerating = false,
                titleSuggestion = null,
                titleSourceNote = null,
                titleNotice = null,
                stage = if (forPreview) ComposerStage.PREVIEW else it.stage,
                titleReviewedFor = if (forPreview) signature else it.titleReviewedFor,
                exitPrompt = false,
            )
        }
    }

    private fun openTitlePrompt(forPreview: Boolean, generate: Boolean) {
        cancelTitleJob()
        updateComposer {
            it.copy(
                titlePrompt = true,
                titlePromptForPreview = forPreview,
                titleGenerating = generate,
                titleSuggestion = null,
                titleSourceNote = null,
                titleNotice = null,
                exitPrompt = false,
            )
        }
        if (generate) launchTitleSuggestion()
    }

    /** "换一题": asks the configured engine for a new suggestion for the same note. */
    fun regenerateTitle() {
        val composer = _uiState.value.composer ?: return
        if (!composer.titlePrompt || composer.titleGenerating) return
        launchTitleSuggestion()
    }

    /** "停止等待": keep the sheet open with the built-in heuristic title. */
    fun stopTitleGeneration() {
        val composer = _uiState.value.composer ?: return
        cancelTitleJob()
        val builtIn = insightFor(composer).title
        updateComposer {
            it.copy(
                titleGenerating = false,
                titleSuggestion = builtIn,
                titleSourceNote = "内置拟题",
                titleNotice = "已停止等待，先用内置标题；可以直接修改，或稍后再换一题",
            )
        }
    }

    private fun launchTitleSuggestion() {
        val snapshot = _uiState.value.composer ?: return
        cancelTitleJob()
        val requestId = ++titleRequestId
        val settings = _uiState.value.titleAssist.toSettings()
        val builtIn = insightFor(snapshot).title
        if (settings.mode == TitleEngineMode.BUILT_IN) {
            updateComposer {
                it.copy(
                    titleGenerating = false,
                    titleSuggestion = builtIn,
                    titleSourceNote = "内置拟题",
                    titleNotice = null,
                )
            }
            return
        }
        updateComposer {
            it.copy(
                titleGenerating = true,
                titleSuggestion = null,
                titleSourceNote = null,
                titleNotice = null,
            )
        }
        val filesDir = getApplication<Application>().filesDir
        val imageFiles = snapshot.images.map { File(File(filesDir, "images"), it.id + ".jpg") }
        titleJob = viewModelScope.launch {
            val outcome = try {
                titleAssistant.suggest(
                    body = snapshot.text,
                    locationName = snapshot.locationName,
                    imageFiles = imageFiles,
                    totalImages = snapshot.images.size,
                    builtInTitle = builtIn,
                    settings = settings,
                    isCancelled = { requestId != titleRequestId || !isActive },
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                TitleOutcome(builtIn, "内置拟题", "拟题失败（" + (e.message ?: "未知原因") + "），先用内置标题")
            }
            if (requestId != titleRequestId) return@launch
            _uiState.update { state ->
                val c = state.composer
                if (c == null || c.createdAt != snapshot.createdAt) {
                    state
                } else {
                    state.copy(
                        composer = c.copy(
                            titleGenerating = false,
                            titleSuggestion = outcome.title,
                            titleSourceNote = outcome.sourceLabel,
                            titleNotice = outcome.notice,
                        ),
                    )
                }
            }
        }
    }

    private fun cancelTitleJob() {
        titleRequestId++
        titleJob?.cancel()
        titleJob = null
        runCatching { localTitles.cancel() }
        cloudTitles.cancelActive()
    }

    fun setHomeCopy(title: String, subtitle: String) {
        val copy = HomeCopy(HomeCopyPresets.cleanTitle(title), HomeCopyPresets.cleanSubtitle(subtitle))
        settings.setHomeCopy(copy.title, copy.subtitle)
        _uiState.update { it.copy(homeTitle = copy.title, homeSubtitle = copy.subtitle) }
        showSnackbar("首页文字已保存")
    }

    fun locateCurrent() {
        val current = _uiState.value.composer ?: return
        if (current.locating) return
        // createdAt identifies this composer session, including brand-new notes (noteId == null).
        val sessionCreatedAt = current.createdAt
        updateComposer { it.copy(locating = true) }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val resolved = locations.locate()
                var applied = false
                _uiState.update { state ->
                    val c = state.composer
                    if (c != null && c.createdAt == sessionCreatedAt) {
                        applied = true
                        state.copy(
                            composer = c.copy(
                                locationName = resolved.name,
                                latitude = resolved.latitude,
                                longitude = resolved.longitude,
                                locating = false,
                            ),
                        )
                    } else {
                        state
                    }
                }
                if (applied) showSnackbar("已定位到 ${resolved.name}")
            } catch (e: LocationException) {
                updateComposerLocating(sessionCreatedAt, false)
                showSnackbar(e.message ?: "定位失败，请稍后再试", error = true)
            } catch (_: Throwable) {
                updateComposerLocating(sessionCreatedAt, false)
                showSnackbar("定位失败，请稍后再试", error = true)
            }
        }
    }

    private fun updateComposerLocating(sessionCreatedAt: Long, locating: Boolean) {
        _uiState.update { state ->
            val c = state.composer
            if (c != null && c.createdAt == sessionCreatedAt) state.copy(composer = c.copy(locating = locating)) else state
        }
    }

    fun clearComposerLocation() = updateComposer {
        it.copy(locationName = null, latitude = null, longitude = null, exitPrompt = false)
    }

    private fun updateComposer(transform: (ComposerState) -> ComposerState) {
        _uiState.update { state ->
            val composer = state.composer ?: return@update state
            state.copy(composer = transform(composer))
        }
    }

    private fun buildNote(composer: ComposerState, draft: Boolean, now: Long): Note {
        val insight = insightFor(composer)
        val existing = composer.noteId?.let { id -> _uiState.value.notes.firstOrNull { it.id == id } }
        return Note(
            id = existing?.id ?: newId(),
            createdAt = existing?.createdAt ?: composer.createdAt,
            updatedAt = now,
            title = displayTitle(composer, insight).take(MAX_TITLE_LENGTH),
            body = insight.body.take(MAX_TEXT_LENGTH),
            images = composer.images,
            moodKey = insight.moodKey,
            moodLabel = insight.moodLabel,
            layout = currentLayout(composer, insight),
            accent = insight.accent,
            isFavorite = existing?.isFavorite ?: composer.isFavorite,
            isDraft = draft,
            titleEdited = composer.manualTitle != null,
            locationName = composer.locationName?.trim()?.take(40)?.takeIf { it.isNotEmpty() },
            latitude = composer.latitude,
            longitude = composer.longitude,
        )
    }

    fun previewNote(composer: ComposerState): Note = buildNote(composer, draft = false, now = composer.createdAt)

    fun saveDraft() {
        val composer = _uiState.value.composer ?: return
        if (!composer.hasContent) return
        val draft = buildNote(composer, draft = true, now = System.currentTimeMillis())
        persistUpsert(draft) {
            _uiState.update { s ->
                s.copy(screen = ShoujiScreen.Home, composer = null)
            }
            showSnackbar("已存入草稿，想继续时再打开")
        }
    }

    fun publish() {
        val composer = _uiState.value.composer ?: return
        if (!composer.hasContent) return
        val wasDraft = composer.noteId?.let { id -> _uiState.value.notes.firstOrNull { it.id == id }?.isDraft } == true
        val note = buildNote(composer, draft = false, now = System.currentTimeMillis())
        persistUpsert(note) {
            _uiState.update { s -> s.copy(screen = ShoujiScreen.Detail(note.id), composer = null) }
            showSnackbar(if (wasDraft) "草稿已收进手记" else if (composer.isEditingPublished) "手记已更新" else "已收进手记")
        }
    }

    fun discardComposer() {
        _uiState.update { it.copy(screen = ShoujiScreen.Home, composer = null) }
    }

    private fun persistUpsert(note: Note, onSuccess: () -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            pendingDeleted = null
            val before = _uiState.value.notes
            // Strictly by creation time: editing, favoriting or drafting never reorders the archive.
            val updated = NoteFeed.newestFirst(before.filterNot { it.id == note.id } + note)
            try {
                repository.save(updated)
                val referenced = updated.flatMap { it.images }.map { it.id }.toSet()
                runCatching { processor.cleanupOrphans(referenced) }
                _uiState.update { it.copy(notes = updated) }
                onSuccess()
            } catch (_: Throwable) {
                showSnackbar("保存失败，请再试一次", error = true)
            }
        }
    }

    // ---- Notes ---------------------------------------------------------------

    fun toggleFavorite(noteId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val before = _uiState.value.notes
            val updated = before.map { if (it.id == noteId) it.copy(isFavorite = !it.isFavorite) else it }
            try {
                repository.save(updated)
                _uiState.update { it.copy(notes = updated) }
            } catch (_: Throwable) {
                showSnackbar("操作失败，请再试一次", error = true)
            }
        }
    }

    fun deleteNote(noteId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val before = _uiState.value.notes
            val target = before.firstOrNull { it.id == noteId } ?: return@launch
            val updated = before.filterNot { it.id == noteId }
            try {
                repository.save(updated)
                pendingDeleted = target
                _uiState.update { state ->
                    state.copy(
                        notes = updated,
                        screen = if (state.screen is ShoujiScreen.Detail && state.screen.noteId == noteId) ShoujiScreen.Home else state.screen,
                    )
                }
                showSnackbar("已删除这篇手记", actionLabel = "撤销", action = ACTION_UNDO_DELETE, payload = noteId)
            } catch (_: Throwable) {
                showSnackbar("删除失败，请再试一次", error = true)
            }
        }
    }

    fun undoDelete(noteId: String) {
        val deleted = pendingDeleted
        if (deleted == null || deleted.id != noteId) return
        pendingDeleted = null
        persistUpsert(deleted) { showSnackbar("已恢复手记") }
    }

    fun cycleNoteLayout(noteId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val before = _uiState.value.notes
            val note = before.firstOrNull { it.id == noteId } ?: return@launch
            val insight = NoteIntelligence.analyze(
                body = note.body,
                images = note.images,
                hour = Formatters.hour(note.createdAt),
                nowMillis = note.createdAt,
            )
            val idx = insight.variants.indexOf(note.layout).let { if (it < 0) 0 else it }
            val next = insight.variants[(idx + 1) % insight.variants.size]
            val updated = before.map { if (it.id == noteId) it.copy(layout = next, updatedAt = System.currentTimeMillis()) else it }
            try {
                repository.save(updated)
                _uiState.update { it.copy(notes = updated) }
                showSnackbar("换成了「${NoteIntelligence.layoutTitle(next)}」版式")
            } catch (_: Throwable) {
                showSnackbar("操作失败，请再试一次", error = true)
            }
        }
    }

    fun updateNoteTitle(noteId: String, title: String) {
        val clean = title.trim().take(MAX_TITLE_LENGTH)
        viewModelScope.launch(Dispatchers.IO) {
            val before = _uiState.value.notes
            val updated = before.map {
                if (it.id == noteId) it.copy(title = clean, titleEdited = true, updatedAt = System.currentTimeMillis()) else it
            }
            try {
                repository.save(updated)
                _uiState.update { it.copy(notes = updated) }
                showSnackbar("标题已更新")
            } catch (_: Throwable) {
                showSnackbar("保存失败，请再试一次", error = true)
            }
        }
    }

    fun useAutoTitle(noteId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val before = _uiState.value.notes
            val note = before.firstOrNull { it.id == noteId } ?: return@launch
            val suggested = NoteIntelligence.analyze(
                body = note.body,
                images = note.images,
                hour = Formatters.hour(note.createdAt),
                nowMillis = note.createdAt,
            ).title
            val updated = before.map {
                if (it.id == noteId) it.copy(title = suggested, titleEdited = false, updatedAt = System.currentTimeMillis()) else it
            }
            try {
                repository.save(updated)
                _uiState.update { it.copy(notes = updated) }
                showSnackbar("已用回内置智能拟的标题")
            } catch (_: Throwable) {
                showSnackbar("保存失败，请再试一次", error = true)
            }
        }
    }

    // ---- Settings & backup ---------------------------------------------------

    // ---- App updates ---------------------------------------------------------

    fun checkForUpdate(manual: Boolean = true) {
        val current = _uiState.value.update
        if (current is UpdateState.Checking || current is UpdateState.Downloading) {
            if (manual && current is UpdateState.Downloading) showSnackbar("更新正在下载，请稍候")
            return
        }
        if (current is UpdateState.ReadyToInstall) {
            if (manual) showSnackbar("新版本已经下载好了，可以直接安装")
            return
        }
        _uiState.update { it.copy(update = UpdateState.Checking) }
        viewModelScope.launch {
            try {
                val release = updates.fetchLatest(updates.currentVersionName)
                _uiState.update {
                    it.copy(update = if (release == null) UpdateState.UpToDate else UpdateState.Available(release))
                }
                if (manual) {
                    showSnackbar(if (release == null) "已经是最新版本" else "发现新版本 v${release.versionName}")
                }
            } catch (e: UpdateException) {
                _uiState.update { it.copy(update = UpdateState.Failed(e.message ?: "检查更新失败")) }
                if (manual) showSnackbar(e.message ?: "检查更新失败", error = true)
            } catch (_: Throwable) {
                _uiState.update { it.copy(update = UpdateState.Failed("检查更新失败，请稍后再试")) }
                if (manual) showSnackbar("检查更新失败，请稍后再试", error = true)
            }
        }
    }

    fun downloadUpdate() {
        val update = _uiState.value.update
        val release = when (update) {
            is UpdateState.Available -> update.release
            is UpdateState.Failed -> update.release
            else -> null
        } ?: return
        if (update is UpdateState.Downloading) return
        if (release.apkUrl.isNullOrBlank()) {
            showSnackbar("这个版本没有提供安装包，请到发布页查看", error = true)
            return
        }
        _uiState.update { it.copy(update = UpdateState.Downloading(release, 0L, release.apkSize)) }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val file = updates.download(release) { downloaded, total ->
                    _uiState.update { state ->
                        val current = state.update
                        if (current is UpdateState.Downloading) {
                            state.copy(update = current.copy(downloaded = downloaded, total = total))
                        } else {
                            state
                        }
                    }
                }
                val error = updates.verifyDownloadedApk(file, release)
                if (error != null) {
                    file.delete()
                    _uiState.update { it.copy(update = UpdateState.Failed(error, release)) }
                    showSnackbar(error, error = true)
                } else {
                    _uiState.update { it.copy(update = UpdateState.ReadyToInstall(release, file.absolutePath)) }
                    showSnackbar("更新已下载，点「安装更新」继续")
                }
            } catch (e: UpdateException) {
                _uiState.update { it.copy(update = UpdateState.Failed(e.message ?: "下载失败，请稍后再试", release)) }
                showSnackbar(e.message ?: "下载失败，请稍后再试", error = true)
            } catch (_: Throwable) {
                _uiState.update { it.copy(update = UpdateState.Failed("下载失败，请稍后再试", release)) }
                showSnackbar("下载失败，请稍后再试", error = true)
            }
        }
    }

    fun installDownloadedUpdate() {
        val update = _uiState.value.update as? UpdateState.ReadyToInstall ?: return
        if (!updates.canInstallPackages()) {
            showSnackbar("请先允许「安装未知应用」，再点一次安装", error = true)
            return
        }
        val file = java.io.File(update.apkPath)
        viewModelScope.launch {
            val error = withContext(Dispatchers.IO) { updates.verifyDownloadedApk(file, update.release) }
            if (error != null) {
                file.delete()
                _uiState.update { it.copy(update = UpdateState.Failed(error, update.release)) }
                showSnackbar(error, error = true)
                return@launch
            }
            val launched = runCatching {
                getApplication<Application>().startActivity(updates.installIntent(file))
            }.isSuccess
            if (!launched) showSnackbar("没有找到系统的安装程序", error = true)
        }
    }

    fun canInstallPackages(): Boolean = updates.canInstallPackages()

    fun installPermissionIntent(): Intent = updates.installPermissionIntent()

    fun openReleasePage(url: String?) {
        val target = url?.takeIf { it.startsWith("https://") } ?: UpdateManager.RELEASES_PAGE
        if (!updates.openReleasePage(target)) showSnackbar("没有找到可以打开链接的应用", error = true)
    }

    // ---- Settings & backup ---------------------------------------------------

    fun setThemeMode(mode: ThemeMode) {
        settings.setThemeMode(mode)
        _uiState.update { it.copy(themeMode = mode) }
    }

    // ---- Title assistant: cloud API & local model ---------------------------

    private fun localModelState(): LocalModelUiState {
        val installed = localModels.isDownloaded()
        return LocalModelUiState(
            installed = installed,
            installedBytes = localModels.installedBytes(),
            pendingBytes = if (installed) 0L else localModels.pendingBytes(),
            totalBytes = LocalModelManager.TOTAL_BYTES,
        )
    }

    fun setTitleEngineMode(mode: TitleEngineMode) {
        titleAssistStore.saveMode(mode)
        _uiState.update { it.copy(titleAssist = it.titleAssist.copy(mode = mode)) }
    }

    /**
     * Saves the cloud API settings. A blank [apiKey] keeps the stored key; [clearKey] removes it.
     * Returns false when the input is incomplete so the settings sheet can stay open.
     */
    fun saveCloudTitleConfig(
        baseUrlRaw: String,
        apiKey: String?,
        model: String,
        reasoning: TitleReasoning,
        clearKey: Boolean = false,
    ): Boolean {
        val base = TitleAssist.normalizeBaseUrl(baseUrlRaw)
        if (base == null) {
            showSnackbar("Base URL 格式不对，需要以 http:// 或 https:// 开头", error = true)
            return false
        }
        val cleanModel = model.trim()
        if (cleanModel.isEmpty()) {
            showSnackbar("请先获取并选择一个模型", error = true)
            return false
        }
        val current = _uiState.value.titleAssist
        val suppliedKey = apiKey?.trim()?.takeIf { it.isNotEmpty() }
        if (!clearKey && suppliedKey == null && current.apiKey.isNullOrBlank()) {
            showSnackbar("请填写 API Key", error = true)
            return false
        }
        titleAssistStore.saveCloud(base, suppliedKey, cleanModel, reasoning)
        if (clearKey) titleAssistStore.clearApiKey()
        val savedKey = when {
            clearKey -> null
            suppliedKey != null -> suppliedKey
            else -> current.apiKey
        }
        _uiState.update { state ->
            state.copy(
                titleAssist = state.titleAssist.copy(
                    baseUrl = base,
                    apiKey = savedKey,
                    model = cleanModel,
                    reasoning = reasoning,
                ),
            )
        }
        showSnackbar("外部 API 设置已保存")
        return true
    }

    fun fetchTitleModels(baseUrlRaw: String, apiKeyRaw: String?) {
        val base = TitleAssist.normalizeBaseUrl(baseUrlRaw)
        if (base == null) {
            showSnackbar("Base URL 格式不对，需要以 http:// 或 https:// 开头", error = true)
            return
        }
        val key = apiKeyRaw?.trim()?.takeIf { it.isNotEmpty() } ?: _uiState.value.titleAssist.apiKey
        if (key.isNullOrBlank()) {
            showSnackbar("请先填写 API Key", error = true)
            return
        }
        if (_uiState.value.titleAssist.modelsLoading) return
        _uiState.update { it.copy(titleAssist = it.titleAssist.copy(modelsLoading = true, modelsError = null)) }
        cloudModelsJob?.cancel()
        cloudModelsJob = viewModelScope.launch {
            try {
                val models = cloudTitles.fetchModels(base, key)
                titleAssistStore.saveCachedModels(base, models)
                _uiState.update { state ->
                    state.copy(
                        titleAssist = state.titleAssist.copy(
                            models = models,
                            modelsBaseUrl = base,
                            modelsLoading = false,
                            modelsError = null,
                        ),
                    )
                }
                if (models.isEmpty()) showSnackbar("接口没有返回任何模型", error = true)
                else showSnackbar("获取到 " + models.size + " 个模型，点一个来选")
            } catch (e: CancellationException) {
                throw e
            } catch (e: CloudTitleException) {
                _uiState.update { state ->
                    state.copy(titleAssist = state.titleAssist.copy(modelsLoading = false, modelsError = e.message ?: "获取模型失败"))
                }
                showSnackbar(e.message ?: "获取模型失败", error = true)
            } catch (_: Throwable) {
                _uiState.update { state ->
                    state.copy(titleAssist = state.titleAssist.copy(modelsLoading = false, modelsError = "获取模型失败，请检查网络和接口地址"))
                }
                showSnackbar("获取模型失败，请检查网络和接口地址", error = true)
            }
        }
    }

    fun fetchCloudBalance(baseUrlRaw: String, apiKeyRaw: String?) {
        val base = TitleAssist.normalizeBaseUrl(baseUrlRaw)
        if (base == null) {
            showSnackbar("Base URL 格式不对，需要以 http:// 或 https:// 开头", error = true)
            return
        }
        val key = apiKeyRaw?.trim()?.takeIf { it.isNotEmpty() } ?: _uiState.value.titleAssist.apiKey
        if (key.isNullOrBlank()) {
            showSnackbar("请先填写 API Key", error = true)
            return
        }
        if (_uiState.value.titleAssist.balanceLoading) return
        _uiState.update { it.copy(titleAssist = it.titleAssist.copy(balanceLoading = true, balanceError = null)) }
        cloudBalanceJob?.cancel()
        cloudBalanceJob = viewModelScope.launch {
            try {
                val balance = cloudTitles.fetchBalance(base, key)
                _uiState.update { state ->
                    state.copy(
                        titleAssist = state.titleAssist.copy(
                            balance = balance,
                            balanceBaseUrl = base,
                            balanceLoading = false,
                            balanceError = null,
                        ),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: CloudTitleException) {
                _uiState.update { state ->
                    state.copy(titleAssist = state.titleAssist.copy(balanceLoading = false, balanceError = e.message ?: "查询余额失败"))
                }
                showSnackbar(e.message ?: "查询余额失败", error = true)
            } catch (_: Throwable) {
                _uiState.update { state ->
                    state.copy(titleAssist = state.titleAssist.copy(balanceLoading = false, balanceError = "查询余额失败，请检查网络"))
                }
                showSnackbar("查询余额失败，请检查网络", error = true)
            }
        }
    }

    fun downloadLocalModel() {
        if (localDownloadJob?.isActive == true) return
        if (localModels.isDownloaded()) {
            _uiState.update { state -> state.copy(titleAssist = state.titleAssist.copy(local = localModelState())) }
            showSnackbar("本地模型已经下载好了")
            return
        }
        _uiState.update { state ->
            val local = state.titleAssist.local
            state.copy(
                titleAssist = state.titleAssist.copy(
                    local = local.copy(
                        downloading = true,
                        paused = false,
                        error = null,
                        pendingBytes = localModels.pendingBytes(),
                        totalBytes = LocalModelManager.TOTAL_BYTES,
                    ),
                ),
            )
        }
        lastLocalProgressAt = 0L
        localDownloadJob = viewModelScope.launch {
            try {
                localModels.download { progress ->
                    val now = SystemClock.elapsedRealtime()
                    if (now - lastLocalProgressAt >= 100 || progress.fileDownloaded >= progress.fileTotal) {
                        lastLocalProgressAt = now
                        _uiState.update { state ->
                            val current = state.titleAssist.local
                            if (current.installed) {
                                state
                            } else {
                                state.copy(
                                    titleAssist = state.titleAssist.copy(
                                        local = current.copy(
                                            downloading = true,
                                            paused = false,
                                            error = null,
                                            fileIndex = progress.fileIndex,
                                            fileName = progress.fileName,
                                            fileDownloaded = progress.fileDownloaded,
                                            fileTotal = progress.fileTotal,
                                            totalDownloaded = progress.totalDownloaded,
                                            totalBytes = progress.totalBytes,
                                        ),
                                    ),
                                )
                            }
                        }
                    }
                }
                _uiState.update { state -> state.copy(titleAssist = state.titleAssist.copy(local = localModelState())) }
                showSnackbar("本地模型下载完成 · 可以在「标题助手」里切换使用")
            } catch (e: CancellationException) {
                _uiState.update { state ->
                    state.copy(
                        titleAssist = state.titleAssist.copy(
                            local = state.titleAssist.local.copy(
                                downloading = false,
                                paused = localModels.pendingBytes() > 0L,
                                pendingBytes = localModels.pendingBytes(),
                            ),
                        ),
                    )
                }
            } catch (e: LocalModelPausedException) {
                _uiState.update { state ->
                    state.copy(
                        titleAssist = state.titleAssist.copy(
                            local = state.titleAssist.local.copy(
                                downloading = false,
                                paused = true,
                                pendingBytes = localModels.pendingBytes(),
                                error = null,
                            ),
                        ),
                    )
                }
                showSnackbar("已暂停下载，可随时继续")
            } catch (e: LocalModelException) {
                _uiState.update { state ->
                    state.copy(
                        titleAssist = state.titleAssist.copy(
                            local = state.titleAssist.local.copy(
                                downloading = false,
                                pendingBytes = localModels.pendingBytes(),
                                error = e.message ?: "下载失败",
                            ),
                        ),
                    )
                }
                showSnackbar(e.message ?: "下载失败", error = true)
            } catch (_: Throwable) {
                _uiState.update { state ->
                    state.copy(
                        titleAssist = state.titleAssist.copy(
                            local = state.titleAssist.local.copy(
                                downloading = false,
                                pendingBytes = localModels.pendingBytes(),
                                error = "下载失败，请检查网络后再试",
                            ),
                        ),
                    )
                }
                showSnackbar("下载失败，请检查网络后再试", error = true)
            }
        }
    }

    fun cancelLocalModelDownload() {
        if (_uiState.value.titleAssist.local.downloading) localModels.cancel()
    }

    fun deleteLocalModel() {
        localDownloadJob?.cancel()
        localDownloadJob = null
        localModels.cancel()
        localModels.deleteFiles()
        _uiState.update { state ->
            state.copy(titleAssist = state.titleAssist.copy(local = LocalModelUiState(totalBytes = LocalModelManager.TOTAL_BYTES)))
        }
        showSnackbar("本地模型文件已删除")
    }

    fun exportBackup(uri: Uri) {
        if (_uiState.value.busy != null) return
        val notes = _uiState.value.notes
        if (notes.isEmpty()) {
            showSnackbar("还没有可以导出的手记")
            return
        }
        _uiState.update { it.copy(busy = BusyKind.EXPORTING) }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val summary = backups.exportToUri(uri, notes)
                _uiState.update { it.copy(busy = null) }
                showSnackbar("已导出 ${summary.notes} 篇手记 · ${formatBytes(summary.bytes)}")
            } catch (e: BackupException) {
                _uiState.update { it.copy(busy = null) }
                showSnackbar(e.message ?: "导出失败，请换一个位置试试", error = true)
            } catch (_: Throwable) {
                _uiState.update { it.copy(busy = null) }
                showSnackbar("导出失败，请换一个位置试试", error = true)
            }
        }
    }

    fun importBackup(uri: Uri) {
        if (_uiState.value.busy != null) return
        _uiState.update { it.copy(busy = BusyKind.IMPORTING) }
        viewModelScope.launch(Dispatchers.IO) {
            val existing = _uiState.value.notes
            try {
                val result = backups.importFromUri(uri, existing)
                if (result.summary.added > 0) {
                    repository.save(result.notes)
                    val referenced = result.notes.flatMap { it.images }.map { it.id }.toSet()
                    runCatching { processor.cleanupOrphans(referenced) }
                    _uiState.update { it.copy(notes = result.notes) }
                }
                _uiState.update { it.copy(busy = null) }
                val s = result.summary
                val text = buildString {
                    if (s.added > 0) append("已导入 ${s.added} 篇手记") else append("没有新的手记可导入")
                    if (s.skipped > 0) append("，跳过 ${s.skipped} 篇重复手记")
                }
                showSnackbar(text)
            } catch (e: BackupException) {
                val referenced = existing.flatMap { it.images }.map { it.id }.toSet()
                runCatching { processor.cleanupOrphans(referenced) }
                _uiState.update { it.copy(busy = null) }
                showSnackbar(e.message ?: "导入失败，未修改现有手记", error = true)
            } catch (_: Throwable) {
                val referenced = existing.flatMap { it.images }.map { it.id }.toSet()
                runCatching { processor.cleanupOrphans(referenced) }
                _uiState.update { it.copy(busy = null) }
                showSnackbar("导入失败，未修改现有手记", error = true)
            }
        }
    }

    fun clearAllData() {
        if (_uiState.value.busy != null) return
        _uiState.update { it.copy(busy = BusyKind.IMPORTING) }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                repository.save(emptyList())
                pendingDeleted = null
                processor.cleanupOrphans(emptySet())
                _uiState.update {
                    it.copy(
                        notes = emptyList(),
                        busy = null,
                        screen = ShoujiScreen.Home,
                        selection = HomeSelection.DEFAULT,
                        shuffleSeed = 0,
                    )
                }
                showSnackbar("已清空本机的手记与照片")
            } catch (_: Throwable) {
                _uiState.update { it.copy(busy = null) }
                showSnackbar("清空失败，请再试一次", error = true)
            }
        }
    }

    fun noteById(id: String): Note? = _uiState.value.notes.firstOrNull { it.id == id }

    // ---- Snackbar ------------------------------------------------------------

    fun showSnackbar(
        text: String,
        error: Boolean = false,
        actionLabel: String? = null,
        action: String? = null,
        payload: String? = null,
    ) {
        snackbarCounter++
        val message = SnackbarMessage(
            id = snackbarCounter,
            text = text,
            actionLabel = actionLabel,
            action = action,
            payload = payload,
            isError = error,
        )
        _uiState.update { it.copy(snackbar = message) }
    }

    fun dismissSnackbar(id: Long) {
        _uiState.update { state ->
            if (state.snackbar?.id == id) state.copy(snackbar = null) else state
        }
    }

    fun onSnackbarAction(message: SnackbarMessage) {
        when (message.action) {
            ACTION_UNDO_DELETE -> message.payload?.let { undoDelete(it) }
        }
        dismissSnackbar(message.id)
    }

    private fun newId(): String = UUID.randomUUID().toString().replace("-", "")

    private fun formatBytes(bytes: Long): String = when {
        bytes >= 1024 * 1024 -> "%.1f MB".format(bytes / 1024.0 / 1024.0)
        bytes >= 1024 -> "${bytes / 1024} KB"
        else -> "$bytes B"
    }

    companion object {
        const val MAX_IMAGES = 9
        const val MAX_TEXT_LENGTH = 5000
        const val MAX_TITLE_LENGTH = 32
        const val ACTION_UNDO_DELETE = "undo_delete"
    }
}
