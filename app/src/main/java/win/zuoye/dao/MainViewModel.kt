package win.zuoye.dao

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import win.zuoye.dao.data.PlanDocument
import win.zuoye.dao.data.PlanRepository
import win.zuoye.dao.data.PlanShare
import win.zuoye.dao.data.PlanStore
import win.zuoye.dao.data.UiStyle
import win.zuoye.dao.data.withoutSchemes
import win.zuoye.dao.domain.ImportResult
import win.zuoye.dao.domain.importPlan
import win.zuoye.dao.ui.about.appVersionName
import win.zuoye.dao.update.AppUpdater
import win.zuoye.dao.update.UpdateChecker
import win.zuoye.dao.update.UpdateDownloadState
import win.zuoye.dao.update.UpdateDownloadStore
import win.zuoye.dao.update.UpdateDownloads
import win.zuoye.dao.update.UpdateInfo
import win.zuoye.dao.update.WorkManagerUpdateDownloads

@Immutable
data class MainUiState(
    val document: PlanDocument? = null,
    val corruptionBackup: String? = null,
    val updateInfo: UpdateInfo? = null,
    val showUpdateDialog: Boolean = false,
    val showUpdateInSettings: Boolean = false,
    val updateCheckInProgress: Boolean = false,
    val updateChecked: Boolean = false,
    val download: UpdateDownloadState = UpdateDownloadState.Idle,
)

sealed interface MainEvent {
    data object UpdateCheckFailed : MainEvent

    data class ImportFinished(val result: ImportResult) : MainEvent
}

/** 持有应用数据与更新流程。 */
class MainViewModel(
    private val planStore: PlanStore,
    private val updateChecker: UpdateChecker,
    private val updateDownloads: UpdateDownloads,
    private val currentVersionName: String,
) : ViewModel() {
    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val eventChannel = Channel<MainEvent>(Channel.BUFFERED)
    val events = eventChannel.receiveAsFlow()

    private var updateCheckStarted = false

    init {
        viewModelScope.launch {
            planStore.document.collect { document ->
                _uiState.update { it.copy(document = document) }
                if (!updateCheckStarted) {
                    updateCheckStarted = true
                    if (document.checkUpdatesOnLaunch) checkForUpdate(document)
                }
            }
        }
        viewModelScope.launch {
            planStore.corruptionRecovery.collect { backup ->
                _uiState.update { it.copy(corruptionBackup = backup) }
            }
        }
        viewModelScope.launch {
            UpdateDownloadStore.state.collect { state ->
                _uiState.update { it.copy(download = state) }
            }
        }
    }

    private suspend fun checkForUpdate(document: PlanDocument, showDialog: Boolean = true) {
        try {
            val update = updateChecker.checkForUpdate(currentVersionName, document.updateChannel)
            _uiState.update {
                it.copy(
                    updateInfo = update,
                    showUpdateDialog = showDialog && update != null,
                    showUpdateInSettings = false,
                    updateChecked = true,
                )
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Throwable) {
            _uiState.update { it.copy(updateChecked = true) }
            eventChannel.send(MainEvent.UpdateCheckFailed)
        }
    }

    /** About 页的「手动检查更新」；检查进行中时忽略重复点击。 */
    fun checkForUpdateNow() {
        val document = _uiState.value.document ?: return
        if (_uiState.value.updateCheckInProgress) return
        viewModelScope.launch {
            _uiState.update { it.copy(updateCheckInProgress = true) }
            try {
                checkForUpdate(document, showDialog = false)
            } finally {
                _uiState.update { it.copy(updateCheckInProgress = false) }
            }
        }
    }

    /** 关于页用 summary 展示更新，进入时把待弹的更新弹窗收掉。 */
    fun suppressUpdateDialog() {
        if (_uiState.value.showUpdateDialog) {
            _uiState.update { it.copy(showUpdateDialog = false) }
        }
    }

    fun acknowledgeCorruptionRecovery() = planStore.acknowledgeCorruptionRecovery()

    fun dismissUpdate() {
        _uiState.update { it.copy(showUpdateDialog = false, showUpdateInSettings = true) }
    }

    fun startUpdateDownload() {
        val update = _uiState.value.updateInfo ?: return
        _uiState.update { it.copy(showUpdateDialog = false, showUpdateInSettings = false) }
        updateDownloads.start(update)
    }

    fun mutate(transform: (PlanDocument) -> PlanDocument) {
        viewModelScope.launch { planStore.update(transform) }
    }

    fun saveDocument(document: PlanDocument) = mutate { document }

    fun skipOnboarding() = mutate { it.copy(onboardingDone = true) }

    fun setUiStyle(style: UiStyle) = mutate { it.copy(uiStyle = style) }

    fun setDefaultGroup(schemeId: Long, groupId: Long) {
        mutate { current ->
            if (current.activeSchemeId != schemeId) return@mutate current
            current.copy(
                schemes =
                    current.schemes
                        .map { scheme ->
                            if (scheme.id == schemeId && scheme.groups.any { it.id == groupId }) {
                                scheme.copy(defaultGroupId = groupId)
                            } else {
                                scheme
                            }
                        }
                        .toImmutableList(),
            )
        }
    }

    fun saveScheme(schemeId: Long, editedDocument: PlanDocument) {
        val editedScheme = editedDocument.schemes.firstOrNull { it.id == schemeId } ?: return
        mutate { current ->
            val exists = current.schemes.any { it.id == editedScheme.id }
            current.copy(
                templates = editedDocument.templates,
                schemes =
                    if (exists) {
                        current.schemes
                            .map { if (it.id == editedScheme.id) editedScheme else it }
                            .toImmutableList()
                    } else {
                        current.schemes.toPersistentList().adding(editedScheme)
                    },
                activeSchemeId = if (exists) current.activeSchemeId else editedScheme.id,
            )
        }
    }

    fun deleteScheme(schemeId: Long) = mutate { it.withoutSchemes(setOf(schemeId)) }

    fun importPlan(payload: PlanShare, completeOnboarding: Boolean = false) {
        viewModelScope.launch {
            var result: ImportResult? = null
            planStore.update { current ->
                val (merged, outcome) = current.importPlan(payload)
                result = outcome
                if (completeOnboarding && outcome.changed) merged.copy(onboardingDone = true)
                else merged
            }
            result?.let { eventChannel.send(MainEvent.ImportFinished(it)) }
        }
    }

    companion object {
        fun factory(context: Context): ViewModelProvider.Factory {
            val application = context.applicationContext
            val versionName = application.appVersionName().ifEmpty { "0" }
            return viewModelFactory {
                initializer {
                    MainViewModel(
                        planStore = PlanRepository.get(application),
                        updateChecker = AppUpdater,
                        updateDownloads = WorkManagerUpdateDownloads(application),
                        currentVersionName = versionName,
                    )
                }
            }
        }
    }
}
