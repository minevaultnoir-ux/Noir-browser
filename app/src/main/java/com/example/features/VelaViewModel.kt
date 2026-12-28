package com.example.features

import android.app.Application
import android.webkit.ValueCallback
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.ActiveSheet
import com.example.core.AutoClosePolicy
import com.example.core.BookmarkRecord
import com.example.core.BrowserConfig
import com.example.core.BrowserDestination
import com.example.core.DownloadItemUi
import com.example.core.DownloadRecord
import com.example.core.DownloadStatus
import com.example.core.FavoriteRecord
import com.example.core.FindBarState
import com.example.core.HistoryRecord
import com.example.core.HostPolicyRecord
import com.example.core.LibraryTab
import com.example.core.PageErrorKind
import com.example.core.PermissionKind
import com.example.core.PermissionRequestUi
import com.example.core.ReadingRecord
import com.example.core.SearchProvider
import com.example.core.SearchSuggestion
import com.example.core.SuggestionKind
import com.example.core.TabGroupRecord
import com.example.core.TabSnapshot
import com.example.core.ThemeMode
import com.example.core.UrlResolver
import com.example.core.VelaDatabase
import com.example.core.VelaRepository
import com.example.core.VelaSettings
import com.example.engine.DownloadEngine
import com.example.engine.SearchSuggest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

class VelaViewModel(app: Application) : AndroidViewModel(app) {

    private val database = VelaDatabase.get(app)
    val settings = VelaSettings(app)
    val repository = VelaRepository(database.dao(), settings)

    val config: StateFlow<BrowserConfig> = repository.config
    val favorites: StateFlow<List<FavoriteRecord>> = repository.favorites
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val bookmarks: StateFlow<List<BookmarkRecord>> = repository.bookmarks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val readingList: StateFlow<List<ReadingRecord>> = repository.readingList
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val history: StateFlow<List<HistoryRecord>> = repository.history
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val groups: StateFlow<List<TabGroupRecord>> = repository.groups
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val hostPolicies: StateFlow<List<HostPolicyRecord>> = repository.hostPolicies
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val downloadSpeeds = MutableStateFlow<Map<String, Long>>(emptyMap())
    val downloads: StateFlow<List<DownloadItemUi>> = combine(
        repository.downloads,
        downloadSpeeds
    ) { rows, speeds ->
        rows.map { r ->
            DownloadItemUi(
                id = r.id,
                url = r.url,
                fileName = r.fileName,
                localPath = r.localPath,
                mimeType = r.mimeType,
                totalBytes = r.totalBytes,
                downloadedBytes = r.downloadedBytes,
                speedBytesPerSec = speeds[r.id] ?: 0L,
                status = DownloadStatus.fromCode(r.status),
                createdAt = r.createdAt
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloadEngine = DownloadEngine(
        context = app,
        scope = viewModelScope,
        onPersist = { repository.upsertDownload(it) },
        onSpeedTick = { id, speed ->
            downloadSpeeds.update { current ->
                if (speed <= 0L) current - id else current + (id to speed)
            }
        },
        onBytesCommitted = { delta -> settings.addDownloadedBytes(delta) }
    )

    private val _tabs = MutableStateFlow<List<TabSnapshot>>(emptyList())
    val tabs: StateFlow<List<TabSnapshot>> = _tabs.asStateFlow()

    private val _activeTabId = MutableStateFlow<String?>(null)
    val activeTabId: StateFlow<String?> = _activeTabId.asStateFlow()

    private val _activeGroupId = MutableStateFlow(BrowserConfig.DEFAULT_GROUP_ID)
    val activeGroupId: StateFlow<String> = _activeGroupId.asStateFlow()

    private val _privateMode = MutableStateFlow(false)
    val privateMode: StateFlow<Boolean> = _privateMode.asStateFlow()

    private val _destination = MutableStateFlow(BrowserDestination.START_PAGE)
    val destination: StateFlow<BrowserDestination> = _destination.asStateFlow()

    private val _addressOverlayOpen = MutableStateFlow(false)
    val addressOverlayOpen: StateFlow<Boolean> = _addressOverlayOpen.asStateFlow()

    private val _addressDraft = MutableStateFlow("")
    val addressDraft: StateFlow<String> = _addressDraft.asStateFlow()

    private val _suggestions = MutableStateFlow<List<SearchSuggestion>>(emptyList())
    val suggestions: StateFlow<List<SearchSuggestion>> = _suggestions.asStateFlow()

    private val _toolbarVisible = MutableStateFlow(true)
    val toolbarVisible: StateFlow<Boolean> = _toolbarVisible.asStateFlow()

    private val _sheet = MutableStateFlow<ActiveSheet>(ActiveSheet.None)
    val sheet: StateFlow<ActiveSheet> = _sheet.asStateFlow()

    private val _findBar = MutableStateFlow(FindBarState())
    val findBar: StateFlow<FindBarState> = _findBar.asStateFlow()

    private val _pendingPermission = MutableStateFlow<PermissionRequestUi?>(null)
    val pendingPermission: StateFlow<PermissionRequestUi?> = _pendingPermission.asStateFlow()
    private var permissionCallback: ((Boolean) -> Unit)? = null

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _undoClosedTab = MutableStateFlow<TabSnapshot?>(null)
    val undoClosedTab: StateFlow<TabSnapshot?> = _undoClosedTab.asStateFlow()

    private val _isLocked = MutableStateFlow(false)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    var pendingFileChooser: ValueCallback<Array<android.net.Uri>>? = null

    private var onDestroyEngineTab: ((String, Boolean) -> Unit)? = null
    private var onApplySettingsAll: (() -> Unit)? = null
    private var onClearEngineData: (() -> Unit)? = null
    private var onReloadTab: ((String) -> Unit)? = null
    private var suggestJob: Job? = null
    private var initialized = false

    val activeTab: TabSnapshot?
        get() = _tabs.value.firstOrNull { it.id == _activeTabId.value }

    fun bindEngineHooks(
        destroyTab: (String, Boolean) -> Unit,
        applyAll: () -> Unit,
        clearData: () -> Unit,
        reloadTab: (String) -> Unit
    ) {
        onDestroyEngineTab = destroyTab
        onApplySettingsAll = applyAll
        onClearEngineData = clearData
        onReloadTab = reloadTab
        if (!initialized) {
            initialized = true
            _isLocked.value = settings.config.value.appLockEnabled
            restoreSession()
        }
    }

    private fun restoreSession() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.ensureDefaults()
            val saved = repository.loadSavedTabs()
            val cfg = config.value
            val cutoff = cfg.autoClosePolicy.durationMs?.let { System.currentTimeMillis() - it }

            val restored = saved.filter { rec ->
                rec.isPinned || cutoff == null || rec.lastVisitedAt >= cutoff
            }.map { rec ->
                TabSnapshot(
                    id = rec.id,
                    groupId = rec.groupId,
                    url = rec.url,
                    title = rec.title,
                    isPrivate = false,
                    isPinned = rec.isPinned,
                    desktopMode = rec.desktopMode,
                    textZoom = rec.textZoom,
                    scrollY = rec.scrollY,
                    lastVisitedAt = rec.lastVisitedAt
                )
            }

            if (restored.isEmpty()) {
                val first = TabSnapshot(id = newTabId(), groupId = BrowserConfig.DEFAULT_GROUP_ID)
                _tabs.value = listOf(first)
                _activeGroupId.value = first.groupId
                _activeTabId.value = first.id
                _destination.value = BrowserDestination.START_PAGE
                repository.saveTab(first)
                settings.setActivePointers(first.groupId, first.id)
            } else {
                _tabs.value = restored
                val targetGroup = cfg.activeGroupId.takeIf { gid -> restored.any { it.groupId == gid } }
                    ?: restored.first().groupId
                val targetTab = cfg.activeTabId?.takeIf { tid -> restored.any { it.id == tid } }
                    ?: restored.firstOrNull { it.groupId == targetGroup }?.id
                    ?: restored.first().id
                _activeGroupId.value = targetGroup
                _activeTabId.value = targetTab
                val selected = restored.firstOrNull { it.id == targetTab }
                _destination.value = if (selected != null && !selected.isStartPage) {
                    BrowserDestination.WEB_VIEW
                } else {
                    BrowserDestination.START_PAGE
                }
            }
        }
    }

    fun visibleTabs(): List<TabSnapshot> {
        val priv = _privateMode.value
        val gid = _activeGroupId.value
        return _tabs.value
            .filter { if (priv) it.isPrivate else (!it.isPrivate && it.groupId == gid) }
            .sortedWith(compareByDescending<TabSnapshot> { it.isPinned }.thenByDescending { it.lastVisitedAt })
    }

    fun openNewTab(url: String = "", title: String = "Start Page", isPrivate: Boolean = _privateMode.value) {
        val resolved = if (url.isBlank()) "" else UrlResolver.resolveInput(url, config.value.searchProvider)
        val tab = TabSnapshot(
            id = newTabId(),
            groupId = if (isPrivate) PRIVATE_GROUP_ID else _activeGroupId.value,
            url = resolved,
            title = if (resolved.isBlank()) "Start Page" else title.ifBlank { UrlResolver.displayHost(resolved) },
            isPrivate = isPrivate,
            desktopMode = config.value.desktopDefault,
            textZoom = config.value.textZoom
        )
        _privateMode.value = isPrivate
        _tabs.update { listOf(tab) + it }
        _activeTabId.value = tab.id
        _toolbarVisible.value = true
        _destination.value = if (resolved.isBlank()) BrowserDestination.START_PAGE else BrowserDestination.WEB_VIEW
        _sheet.value = ActiveSheet.None
        if (!isPrivate) {
            viewModelScope.launch(Dispatchers.IO) { repository.saveTab(tab) }
            settings.setActivePointers(_activeGroupId.value, tab.id)
        }
    }

    fun navigateInActiveTab(rawInput: String) {
        val url = UrlResolver.resolveInput(rawInput, config.value.searchProvider)
        if (url.isBlank()) return
        closeAddressOverlay()
        val current = activeTab
        if (current == null || current.isPrivate != _privateMode.value) {
            openNewTab(url = url, isPrivate = _privateMode.value)
            return
        }
        val updated = current.copy(
            url = url,
            title = UrlResolver.displayHost(url),
            isLoading = true,
            progress = 10,
            errorKind = null,
            errorMessage = "",
            lastVisitedAt = System.currentTimeMillis()
        )
        replaceTab(updated)
        _destination.value = BrowserDestination.WEB_VIEW
        _toolbarVisible.value = true
        onReloadTab?.invoke(updated.id)
    }

    fun selectTab(tabId: String) {
        val tab = _tabs.value.firstOrNull { it.id == tabId } ?: return
        _privateMode.value = tab.isPrivate
        if (!tab.isPrivate) _activeGroupId.value = tab.groupId
        _activeTabId.value = tab.id
        _toolbarVisible.value = true
        _destination.value = if (tab.isStartPage) BrowserDestination.START_PAGE else BrowserDestination.WEB_VIEW
        if (!tab.isPrivate) settings.setActivePointers(tab.groupId, tab.id)
    }

    fun switchTabByDelta(delta: Int) {
        val list = visibleTabs()
        if (list.isEmpty()) return
        val currentIdx = list.indexOfFirst { it.id == _activeTabId.value }.takeIf { it >= 0 } ?: 0
        val nextIdx = currentIdx + delta
        when {
            nextIdx in list.indices -> selectTab(list[nextIdx].id)
            delta > 0 -> openNewTab(isPrivate = _privateMode.value)
        }
    }

    fun closeTab(tabId: String, allowUndo: Boolean = true) {
        val tab = _tabs.value.firstOrNull { it.id == tabId } ?: return
        if (tab.isPinned) return
        val remaining = _tabs.value.filterNot { it.id == tabId }
        _tabs.value = remaining
        onDestroyEngineTab?.invoke(tab.id, tab.isPrivate)
        if (!tab.isPrivate) {
            viewModelScope.launch(Dispatchers.IO) { repository.removeTab(tab.id) }
            if (allowUndo) _undoClosedTab.value = tab
        }

        if (_activeTabId.value == tabId) {
            val next = visibleTabs().firstOrNull()
            if (next != null) {
                _activeTabId.value = next.id
                if (_destination.value == BrowserDestination.WEB_VIEW && next.isStartPage) {
                    _destination.value = BrowserDestination.START_PAGE
                }
            } else {
                _activeTabId.value = null
            }
        }
    }

    fun undoCloseTab() {
        val tab = _undoClosedTab.value ?: return
        _undoClosedTab.value = null
        _tabs.update { listOf(tab) + it }
        _activeTabId.value = tab.id
        _activeGroupId.value = tab.groupId
        _privateMode.value = false
        viewModelScope.launch(Dispatchers.IO) { repository.saveTab(tab) }
    }

    fun clearUndoTab() { _undoClosedTab.value = null }

    fun togglePinTab(tabId: String) {
        val tab = _tabs.value.firstOrNull { it.id == tabId } ?: return
        replaceTab(tab.copy(isPinned = !tab.isPinned))
    }

    fun closeAllUnpinnedInView() {
        val targets = visibleTabs().filterNot { it.isPinned }
        targets.forEach { closeTab(it.id, allowUndo = false) }
        _sheet.value = ActiveSheet.None
    }

    fun togglePrivateMode(enabled: Boolean) {
        if (_privateMode.value == enabled) return
        _privateMode.value = enabled
        val match = visibleTabs().firstOrNull()
        _activeTabId.value = match?.id
        _destination.value = BrowserDestination.TAB_GRID
    }

    fun selectGroup(groupId: String) {
        _privateMode.value = false
        _activeGroupId.value = groupId
        val next = visibleTabs().firstOrNull()
        _activeTabId.value = next?.id
        settings.setActivePointers(groupId, next?.id)
    }

    fun createGroup(name: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val created = repository.createGroup(name)
            _activeGroupId.value = created.id
            _privateMode.value = false
            _sheet.value = ActiveSheet.None
            settings.setActivePointers(created.id, null)
        }
    }

    fun renameGroup(groupId: String, newName: String) {
        val existing = groups.value.firstOrNull { it.id == groupId } ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repository.renameGroup(groupId, newName, existing.createdAt)
            _sheet.value = ActiveSheet.None
        }
    }

    fun deleteGroup(groupId: String) {
        val toRemove = _tabs.value.filter { !it.isPrivate && it.groupId == groupId }
        toRemove.forEach { onDestroyEngineTab?.invoke(it.id, false) }
        _tabs.update { list -> list.filterNot { !it.isPrivate && it.groupId == groupId } }
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteGroup(groupId)
            val fallback = groups.value.firstOrNull { it.id != groupId }?.id ?: BrowserConfig.DEFAULT_GROUP_ID
            _activeGroupId.value = fallback
            _activeTabId.value = visibleTabs().firstOrNull()?.id
            _sheet.value = ActiveSheet.None
        }
    }

    fun moveTabToGroup(tabId: String, groupId: String) {
        val tab = _tabs.value.firstOrNull { it.id == tabId } ?: return
        if (tab.isPrivate) return
        replaceTab(tab.copy(groupId = groupId))
        _sheet.value = ActiveSheet.None
    }

    fun openTabGrid() {
        _toolbarVisible.value = true
        _destination.value = BrowserDestination.TAB_GRID
    }

    fun openStartPage() {
        _toolbarVisible.value = true
        val current = activeTab
        if (current != null && !current.isStartPage) {
            replaceTab(current.copy(url = "", title = "Start Page", isLoading = false, errorKind = null))
        } else if (current == null) {
            openNewTab(isPrivate = _privateMode.value)
        }
        _destination.value = BrowserDestination.START_PAGE
    }

    fun openWebViewOrStart() {
        val t = activeTab
        _destination.value = if (t != null && !t.isStartPage) BrowserDestination.WEB_VIEW else BrowserDestination.START_PAGE
    }

    fun openAddressOverlay(initialText: String = "") {
        _addressDraft.value = initialText
        _addressOverlayOpen.value = true
        refreshSuggestions(initialText)
    }

    fun closeAddressOverlay() {
        _addressOverlayOpen.value = false
        _suggestions.value = emptyList()
        suggestJob?.cancel()
    }

    fun updateAddressDraft(text: String) {
        _addressDraft.value = text
        refreshSuggestions(text)
    }

    private fun refreshSuggestions(raw: String) {
        suggestJob?.cancel()
        val query = raw.trim()
        val lower = query.lowercase()
        val provider = config.value.searchProvider

        val local = mutableListOf<SearchSuggestion>()
        if (query.isNotEmpty()) {
            _tabs.value.filter { !it.isStartPage && (it.title.lowercase().contains(lower) || it.url.lowercase().contains(lower)) }
                .take(2)
                .forEach {
                    local.add(SearchSuggestion(it.title, it.domain, it.url, SuggestionKind.OPEN_TAB))
                }
            if (!_privateMode.value) {
                bookmarks.value.filter { it.title.lowercase().contains(lower) || it.url.lowercase().contains(lower) }
                    .take(2)
                    .forEach {
                        local.add(SearchSuggestion(it.title, UrlResolver.displayHost(it.url), it.url, SuggestionKind.BOOKMARK))
                    }
                history.value.filter { it.title.lowercase().contains(lower) || it.url.lowercase().contains(lower) }
                    .distinctBy { it.url }
                    .take(3)
                    .forEach {
                        local.add(SearchSuggestion(it.title, UrlResolver.displayHost(it.url), it.url, SuggestionKind.HISTORY))
                    }
            }
        }
        _suggestions.value = local

        if (query.length < 2 || _privateMode.value) return
        suggestJob = viewModelScope.launch {
            delay(180)
            val remote = SearchSuggest.fetchRemote(query)
            val merged = local + remote.map {
                SearchSuggestion(it, provider.label, UrlResolver.buildSearchUrl(it, provider), SuggestionKind.SEARCH)
            }
            _suggestions.value = merged
        }
    }

    fun showSheet(next: ActiveSheet) { _sheet.value = next }
    fun closeSheet() { _sheet.value = ActiveSheet.None }

    fun setToolbarVisible(visible: Boolean) { _toolbarVisible.value = visible }

    fun openFindBar() {
        _sheet.value = ActiveSheet.None
        _findBar.value = FindBarState(visible = true)
    }

    fun updateFindQuery(query: String) {
        _findBar.update { it.copy(query = query) }
    }

    fun updateFindResults(active: Int, total: Int) {
        _findBar.update { it.copy(activeMatch = active, totalMatches = total) }
    }

    fun closeFindBar() { _findBar.value = FindBarState(visible = false) }

    // Theme & settings
    fun setThemeMode(mode: ThemeMode) {
        settings.setThemeMode(mode)
        onApplySettingsAll?.invoke()
    }

    fun toggleDayNight(currentlyDark: Boolean) {
        settings.toggleDayNight(currentlyDark)
        onApplySettingsAll?.invoke()
    }

    fun setSearchProvider(provider: SearchProvider) = settings.setSearchProvider(provider)
    fun setAutoClosePolicy(policy: AutoClosePolicy) = settings.setAutoClosePolicy(policy)
    fun setShieldEnabled(enabled: Boolean) {
        settings.setShieldEnabled(enabled)
        onApplySettingsAll?.invoke()
    }
    fun setDesktopDefault(enabled: Boolean) {
        settings.setDesktopDefault(enabled)
        onApplySettingsAll?.invoke()
    }
    fun setTextZoom(percent: Int) {
        settings.setTextZoom(percent)
        onApplySettingsAll?.invoke()
    }
    fun setAppLockEnabled(enabled: Boolean) = settings.setAppLockEnabled(enabled)
    fun setWallpaperPath(path: String) = settings.setWallpaperPath(path)
    fun unlockApp() { _isLocked.value = false }
    fun setSpeaking(speaking: Boolean) { _isSpeaking.value = speaking }

    // Per-host policies
    fun isShieldEnabledForHost(host: String): Boolean {
        if (!config.value.shieldEnabled) return false
        val policy = hostPolicies.value.firstOrNull { it.host == host }
        return policy?.shieldDisabled != true
    }

    fun toggleShieldForHost(host: String) {
        if (host.isBlank()) return
        val existing = hostPolicies.value.firstOrNull { it.host == host } ?: HostPolicyRecord(host)
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveHostPolicy(existing.copy(shieldDisabled = !existing.shieldDisabled))
        }
        activeTab?.id?.let { onReloadTab?.invoke(it) }
    }

    fun isDesktopEnabledForHost(host: String): Boolean {
        val tabDesktop = activeTab?.desktopMode == true
        val policy = hostPolicies.value.firstOrNull { it.host == host }
        return tabDesktop || policy?.desktopSite == true || config.value.desktopDefault
    }

    fun toggleDesktopForActiveTab() {
        val tab = activeTab ?: return
        val next = !tab.desktopMode
        replaceTab(tab.copy(desktopMode = next))
        val host = UrlResolver.extractHost(tab.url)
        if (host.isNotBlank()) {
            val existing = hostPolicies.value.firstOrNull { it.host == host } ?: HostPolicyRecord(host)
            viewModelScope.launch(Dispatchers.IO) {
                repository.saveHostPolicy(existing.copy(desktopSite = next))
            }
        }
        onApplySettingsAll?.invoke()
        onReloadTab?.invoke(tab.id)
    }

    fun getZoomForHost(host: String): Int {
        val policy = hostPolicies.value.firstOrNull { it.host == host }
        return if (policy != null && policy.textZoom > 0) policy.textZoom else config.value.textZoom
    }

    fun setZoomForActiveHost(zoom: Int) {
        val clamped = zoom.coerceIn(75, 150)
        val tab = activeTab
        if (tab != null) {
            replaceTab(tab.copy(textZoom = clamped))
            val host = UrlResolver.extractHost(tab.url)
            if (host.isNotBlank()) {
                val existing = hostPolicies.value.firstOrNull { it.host == host } ?: HostPolicyRecord(host)
                viewModelScope.launch(Dispatchers.IO) {
                    repository.saveHostPolicy(existing.copy(textZoom = clamped))
                }
            }
        } else {
            settings.setTextZoom(clamped)
        }
        onApplySettingsAll?.invoke()
    }

    // Engine callbacks
    fun onEnginePageStarted(tabId: String, url: String) {
        updateTabById(tabId) {
            it.copy(url = url, isLoading = true, progress = 12, errorKind = null, errorMessage = "", lastVisitedAt = System.currentTimeMillis())
        }
    }

    fun onEnginePageFinished(tabId: String, url: String, title: String, scrollY: Int) {
        var isPriv = false
        updateTabById(tabId) {
            isPriv = it.isPrivate
            it.copy(
                url = url,
                title = title.ifBlank { UrlResolver.displayHost(url) },
                isLoading = false,
                progress = 100,
                scrollY = scrollY,
                errorKind = null
            )
        }
        if (!isPriv && UrlResolver.isSafeWebUrl(url)) {
            viewModelScope.launch(Dispatchers.IO) { repository.recordHistory(url, title) }
        }
    }

    fun onEngineProgress(tabId: String, progress: Int) {
        updateTabById(tabId) { it.copy(progress = progress, isLoading = progress < 100) }
    }

    fun onEngineTitle(tabId: String, title: String) {
        updateTabById(tabId) { it.copy(title = title) }
    }

    fun onEngineNavState(tabId: String, canGoBack: Boolean, canGoForward: Boolean) {
        updateTabById(tabId) { it.copy(canGoBack = canGoBack, canGoForward = canGoForward) }
    }

    fun onEngineError(tabId: String, isOffline: Boolean, description: String) {
        updateTabById(tabId) {
            it.copy(
                isLoading = false,
                errorKind = if (isOffline) PageErrorKind.OFFLINE else PageErrorKind.LOAD_FAILED,
                errorMessage = description
            )
        }
    }

    fun onEngineCrashed(tabId: String) {
        updateTabById(tabId) {
            it.copy(isLoading = false, errorKind = PageErrorKind.CRASHED)
        }
    }

    fun onTrackerBlocked() = settings.incrementBlockedTrackers(1L)

    // Library mutations
    fun saveFavorite(existingId: String?, title: String, url: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveFavorite(existingId, title, url, favorites.value.size)
            _sheet.value = ActiveSheet.None
        }
    }

    fun deleteFavorite(id: String) {
        viewModelScope.launch(Dispatchers.IO) { repository.deleteFavorite(id) }
    }

    fun saveCurrentBookmark(folder: String = "Bookmarks", toast: String) {
        val t = activeTab ?: return
        if (t.isStartPage) return
        viewModelScope.launch(Dispatchers.IO) { repository.saveBookmark(t.url, t.title, folder) }
        showToast(toast)
    }

    fun deleteBookmark(url: String) {
        viewModelScope.launch(Dispatchers.IO) { repository.deleteBookmark(url) }
    }

    fun saveCurrentToReadingList(toast: String) {
        val t = activeTab ?: return
        if (t.isStartPage) return
        viewModelScope.launch(Dispatchers.IO) { repository.saveReadingItem(t.url, t.title) }
        showToast(toast)
    }

    fun deleteReadingItem(url: String) {
        viewModelScope.launch(Dispatchers.IO) { repository.deleteReadingItem(url) }
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch(Dispatchers.IO) { repository.deleteHistoryItem(id) }
    }

    fun clearHistory(toast: String) {
        viewModelScope.launch(Dispatchers.IO) { repository.clearHistory() }
        showToast(toast)
    }

    fun clearAllWebsiteData(toast: String) {
        onClearEngineData?.invoke()
        viewModelScope.launch(Dispatchers.IO) { repository.clearHistory() }
        _sheet.value = ActiveSheet.None
        showToast(toast)
    }

    // Downloads
    fun startDownload(url: String, contentDisposition: String?, mimeType: String?, toast: String) {
        downloadEngine.start(url, contentDisposition, mimeType)
        showToast(toast)
    }

    fun pauseDownload(item: DownloadItemUi) = downloadEngine.pause(item.toRecord())
    fun resumeDownload(item: DownloadItemUi) = downloadEngine.resume(item.toRecord())
    fun cancelDownload(item: DownloadItemUi) = downloadEngine.cancel(item.toRecord())
    fun deleteDownload(item: DownloadItemUi) {
        downloadEngine.removeFile(item.localPath)
        viewModelScope.launch(Dispatchers.IO) { repository.deleteDownload(item.id) }
    }

    // Permission dialog
    fun requestSitePermission(host: String, kind: PermissionKind, onDecision: (Boolean) -> Unit) {
        permissionCallback?.invoke(false)
        permissionCallback = onDecision
        _pendingPermission.value = PermissionRequestUi(host, kind)
    }

    fun resolvePermission(allow: Boolean) {
        val cb = permissionCallback
        permissionCallback = null
        _pendingPermission.value = null
        cb?.invoke(allow)
    }

    fun showToast(message: String) { _toastMessage.value = message }
    fun clearToast() { _toastMessage.value = null }

    private fun replaceTab(updated: TabSnapshot) {
        _tabs.update { list -> list.map { if (it.id == updated.id) updated else it } }
        if (!updated.isPrivate) {
            viewModelScope.launch(Dispatchers.IO) { repository.saveTab(updated) }
        }
    }

    private fun updateTabById(tabId: String, transform: (TabSnapshot) -> TabSnapshot) {
        var next: TabSnapshot? = null
        _tabs.update { list ->
            list.map { item ->
                if (item.id == tabId) transform(item).also { next = it } else item
            }
        }
        next?.let { tab ->
            if (!tab.isPrivate) {
                viewModelScope.launch(Dispatchers.IO) { repository.saveTab(tab) }
            }
        }
    }

    private fun DownloadItemUi.toRecord() = DownloadRecord(
        id = id, url = url, fileName = fileName, localPath = localPath,
        mimeType = mimeType, totalBytes = totalBytes, downloadedBytes = downloadedBytes,
        status = status.code, createdAt = createdAt
    )

    private fun newTabId(): String = "tab_${UUID.randomUUID().toString().take(8)}"

    companion object {
        const val PRIVATE_GROUP_ID = "vela_private_group"
    }
}
