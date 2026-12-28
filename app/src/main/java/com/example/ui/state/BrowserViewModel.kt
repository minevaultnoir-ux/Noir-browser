package com.example.ui.state

import android.app.Application
import android.os.Build
import android.webkit.CookieManager
import android.webkit.WebStorage
import android.webkit.WebViewDatabase
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.browser.PageErrorInfo
import com.example.browser.PasswordVault
import com.example.browser.ProfileManager
import com.example.browser.ResumableDownloader
import com.example.data.AdBlocker
import com.example.data.BookmarkEntity
import com.example.data.BrowserDatabase
import com.example.data.BrowserPreferences
import com.example.data.BrowserPrefs
import com.example.data.BrowserRepository
import com.example.data.ClosedTabEntity
import com.example.data.DownloadEntity
import com.example.data.HistoryEntity
import com.example.data.OfflinePageEntity
import com.example.data.ProjectSpaceEntity
import com.example.data.SavedPasswordEntity
import com.example.data.SavedTabEntity
import com.example.data.SearchEngine
import com.example.data.ShortcutEntity
import com.example.data.SiteSettingEntity
import com.example.data.TabGroupEntity
import com.example.data.UrlUtils
import com.example.data.UsageDailyEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

class BrowserViewModel(application: Application) : AndroidViewModel(application) {

    val repository = BrowserRepository(
        db = BrowserDatabase.getInstance(application),
        preferences = BrowserPreferences(application)
    )

    val downloader = ResumableDownloader(
        context = application,
        repository = repository,
        onToast = { msg -> showToast(msg) }
    )

    val shortcuts: StateFlow<List<ShortcutEntity>> = repository.shortcuts
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val bookmarks: StateFlow<List<BookmarkEntity>> = repository.bookmarks
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val history: StateFlow<List<HistoryEntity>> = repository.history
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val downloads: StateFlow<List<DownloadEntity>> = repository.downloads
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val spaces: StateFlow<List<ProjectSpaceEntity>> = repository.spaces
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val tabGroups: StateFlow<List<TabGroupEntity>> = repository.tabGroups
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val savedPasswords: StateFlow<List<SavedPasswordEntity>> = repository.savedPasswords
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val closedTabs: StateFlow<List<ClosedTabEntity>> = repository.closedTabs
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val offlinePages: StateFlow<List<OfflinePageEntity>> = repository.offlinePages
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val siteSettings: StateFlow<List<SiteSettingEntity>> = repository.siteSettings
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val usageDaily: StateFlow<List<UsageDailyEntity>> = repository.usageDaily
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val prefs: StateFlow<BrowserPrefs> = repository.prefs

    private val _screen = MutableStateFlow(BrowserScreen.HOME)
    val screen: StateFlow<BrowserScreen> = _screen.asStateFlow()

    private val _tabs = MutableStateFlow<List<BrowserTab>>(emptyList())
    val tabs: StateFlow<List<BrowserTab>> = _tabs.asStateFlow()

    private val _activeTabId = MutableStateFlow<String?>(null)
    val activeTabId: StateFlow<String?> = _activeTabId.asStateFlow()

    private val _activeSpaceId = MutableStateFlow(repository.prefs.value.activeSpaceId)
    val activeSpaceId: StateFlow<String> = _activeSpaceId.asStateFlow()

    private val _splitScreen = MutableStateFlow<SplitScreenState?>(null)
    val splitScreen: StateFlow<SplitScreenState?> = _splitScreen.asStateFlow()

    private val _searchOverlayOpen = MutableStateFlow(false)
    val searchOverlayOpen: StateFlow<Boolean> = _searchOverlayOpen.asStateFlow()

    private val _searchDraft = MutableStateFlow(repository.prefs.value.lastSearchDraft)
    val searchDraft: StateFlow<String> = _searchDraft.asStateFlow()

    private val _findInPage = MutableStateFlow(FindInPageState())
    val findInPage: StateFlow<FindInPageState> = _findInPage.asStateFlow()

    private val _sheet = MutableStateFlow<BrowserSheet>(BrowserSheet.None)
    val sheet: StateFlow<BrowserSheet> = _sheet.asStateFlow()

    private val _privateMode = MutableStateFlow(false)
    val privateMode: StateFlow<Boolean> = _privateMode.asStateFlow()

    private val _barsVisible = MutableStateFlow(true)
    val barsVisible: StateFlow<Boolean> = _barsVisible.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _undoCloseBanner = MutableStateFlow<UndoCloseBanner?>(null)
    val undoCloseBanner: StateFlow<UndoCloseBanner?> = _undoCloseBanner.asStateFlow()

    private val _externalAppPrompt = MutableStateFlow<ExternalAppPrompt?>(null)
    val externalAppPrompt: StateFlow<ExternalAppPrompt?> = _externalAppPrompt.asStateFlow()

    private val _safeBrowsingPrompt = MutableStateFlow<SafeBrowsingPrompt?>(null)
    val safeBrowsingPrompt: StateFlow<SafeBrowsingPrompt?> = _safeBrowsingPrompt.asStateFlow()

    private val _sitePermissionPrompt = MutableStateFlow<SitePermissionPrompt?>(null)
    val sitePermissionPrompt: StateFlow<SitePermissionPrompt?> = _sitePermissionPrompt.asStateFlow()

    private val _locationPermissionPrompt = MutableStateFlow<LocationPermissionPrompt?>(null)
    val locationPermissionPrompt: StateFlow<LocationPermissionPrompt?> = _locationPermissionPrompt.asStateFlow()

    private val _pendingPasswordSave = MutableStateFlow<PendingPasswordSave?>(null)
    val pendingPasswordSave: StateFlow<PendingPasswordSave?> = _pendingPasswordSave.asStateFlow()

    private val _vaultUnlocked = MutableStateFlow(false)
    val vaultUnlocked: StateFlow<Boolean> = _vaultUnlocked.asStateFlow()

    private val _privateUnlocked = MutableStateFlow(false)
    val privateUnlocked: StateFlow<Boolean> = _privateUnlocked.asStateFlow()

    private val _hideDistractingMode = MutableStateFlow(false)
    val hideDistractingMode: StateFlow<Boolean> = _hideDistractingMode.asStateFlow()

    private val _isSpeakingTts = MutableStateFlow(false)
    val isSpeakingTts: StateFlow<Boolean> = _isSpeakingTts.asStateFlow()

    private val _isLocked = MutableStateFlow(repository.prefs.value.appLockEnabled)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    private val _isAdBlockUpdating = MutableStateFlow(false)
    val isAdBlockUpdating: StateFlow<Boolean> = _isAdBlockUpdating.asStateFlow()

    val isMultiProfileSupported: Boolean get() = ProfileManager.isMultiProfileSupported()

    private var onDestroyTabWebView: ((String) -> Unit)? = null
    private var onSaveTabWebViewState: ((String, Boolean) -> String)? = null
    private var onDeleteTabStateFile: ((String) -> Unit)? = null
    private var onClearCacheOnly: (() -> Unit)? = null
    private var onClearAllWebViews: (() -> Unit)? = null
    private var onReloadTab: ((String) -> Unit)? = null
    private var onApplySettingsAll: (() -> Unit)? = null

    private var toastJob: Job? = null
    private var undoJob: Job? = null
    private var saveSessionJob: Job? = null
    private val pendingBytes = AtomicLong(0L)
    private val pendingAds = AtomicLong(0L)
    private val scrollPositions = ConcurrentHashMap<String, Int>()
    private val isHostForeground = MutableStateFlow(true)
    private var sessionRestored = false

    init {
        viewModelScope.launch(Dispatchers.IO) {
            AdBlocker.loadSavedFilterList(getApplication())
            repository.ensureDefaults()
            restoreSession()
        }
        viewModelScope.launch(Dispatchers.IO) {
            isHostForeground.collect { foreground ->
                if (!foreground) {
                    flushUsageStats()
                } else {
                    while (isHostForeground.value) {
                        delay(15_000L)
                        if (isHostForeground.value) flushUsageStats()
                    }
                }
            }
        }
    }

    fun setHostForeground(foreground: Boolean) {
        isHostForeground.value = foreground
    }

    fun attachWebViewHooks(
        destroyTab: (String) -> Unit,
        saveTabState: (String, Boolean) -> String,
        deleteStateFile: (String) -> Unit,
        clearCacheOnly: () -> Unit,
        clearAllCachesAndHistory: () -> Unit,
        reloadTab: (String) -> Unit = {},
        applySettingsAll: () -> Unit = {}
    ) {
        onDestroyTabWebView = destroyTab
        onSaveTabWebViewState = saveTabState
        onDeleteTabStateFile = deleteStateFile
        onClearCacheOnly = clearCacheOnly
        onClearAllWebViews = clearAllCachesAndHistory
        onReloadTab = reloadTab
        onApplySettingsAll = applySettingsAll
    }

    // ---- Session Restore & Continuous Save ----

    private suspend fun restoreSession() {
        if (sessionRestored) return
        sessionRestored = true
        val existingSpaces = repository.getSpacesOnce()
        val savedSpace = _activeSpaceId.value
        if (existingSpaces.isNotEmpty() && existingSpaces.none { it.id == savedSpace }) {
            _activeSpaceId.value = DownloadEntity.DEFAULT_SPACE_ID
            repository.setActiveSpaceId(DownloadEntity.DEFAULT_SPACE_ID)
        }
        val saved = repository.getSavedTabsOnce()
        if (saved.isNotEmpty()) {
            val thresholdMs = BrowserPreferences.autoCloseThresholdMs(repository.prefs.value.autoCloseTabsMode)
            val now = System.currentTimeMillis()
            val restoredTabs = saved
                .filter { !it.isPrivate }
                .filter { entity ->
                    if (entity.isPinned || thresholdMs == null) true
                    else (now - entity.lastUsedAt) <= thresholdMs
                }
                .sortedWith(compareByDescending<SavedTabEntity> { it.isPinned }.thenBy { it.sortOrder })
                .map { entity ->
                    BrowserTab(
                        id = entity.id,
                        url = entity.url,
                        title = entity.title,
                        spaceId = entity.spaceId.ifBlank { DownloadEntity.DEFAULT_SPACE_ID },
                        isPrivate = false,
                        isPinned = entity.isPinned,
                        scrollY = entity.scrollY,
                        sortOrder = entity.sortOrder,
                        groupName = entity.groupName,
                        statePath = entity.statePath,
                        lastUsedAt = entity.lastUsedAt
                    )
                }
            _tabs.update { current ->
                if (current.isEmpty()) restoredTabs
                else restoredTabs + current.filterNot { cur -> restoredTabs.any { it.id == cur.id } }
            }
            if (_activeTabId.value == null && _screen.value == BrowserScreen.HOME) {
                val savedActive = repository.prefs.value.activeTabId
                val active = restoredTabs.firstOrNull { it.id == savedActive }
                    ?: restoredTabs.maxByOrNull { it.lastUsedAt }
                _activeTabId.value = active?.id
                val lastScreen = repository.prefs.value.lastScreen
                _screen.value = when {
                    lastScreen == BrowserScreen.WEB.name && active != null -> BrowserScreen.WEB
                    lastScreen == BrowserScreen.OPEN_PAGES.name -> BrowserScreen.OPEN_PAGES
                    else -> BrowserScreen.HOME
                }
            }
        }
    }

    fun scheduleSessionSave(immediate: Boolean = false) {
        saveSessionJob?.cancel()
        saveSessionJob = viewModelScope.launch(Dispatchers.IO) {
            if (!immediate) delay(650L)
            persistSessionNow()
        }
    }

    fun persistSessionNow() {
        val currentTabs = _tabs.value.filter { !it.isPrivate }
        val entities = currentTabs.mapIndexed { index, tab ->
            SavedTabEntity(
                id = tab.id,
                spaceId = tab.spaceId,
                url = tab.url,
                title = tab.title,
                isPrivate = false,
                isPinned = tab.isPinned,
                scrollY = scrollPositions[tab.id] ?: tab.scrollY,
                sortOrder = index,
                lastUsedAt = tab.lastUsedAt,
                statePath = tab.statePath,
                groupName = tab.groupName
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            repository.replaceNormalSavedTabs(entities)
            repository.saveSessionPointers(
                activeTabId = _activeTabId.value,
                lastScreen = _screen.value.name
            )
        }
    }

    fun saveAllLiveWebViewStates() {
        val saver = onSaveTabWebViewState ?: return
        var anyChanged = false
        val updated = _tabs.value.map { tab ->
            if (tab.isPrivate) tab
            else {
                val path = saver(tab.id, false)
                val latestScroll = scrollPositions[tab.id] ?: tab.scrollY
                val newPath = if (path.isNotBlank()) path else tab.statePath
                if (newPath != tab.statePath || latestScroll != tab.scrollY) {
                    anyChanged = true
                    tab.copy(statePath = newPath, scrollY = latestScroll)
                } else tab
            }
        }
        if (anyChanged) {
            _tabs.value = updated
        }
        persistSessionNow()
        flushUsageStats()
    }

    // ---- Active Tab Helpers ----

    fun activeTab(): BrowserTab? {
        val split = _splitScreen.value
        if (split != null && _screen.value == BrowserScreen.WEB) {
            val id = if (split.activePaneIsTop) split.topTabId else split.bottomTabId
            _tabs.value.firstOrNull { it.id == id }?.let { return it }
        }
        val id = _activeTabId.value ?: return null
        return _tabs.value.firstOrNull { it.id == id }
    }

    fun visibleSpaceTabs(): List<BrowserTab> {
        val space = _activeSpaceId.value
        return _tabs.value
            .filter { it.isPrivate || it.spaceId == space }
            .sortedWith(compareByDescending<BrowserTab> { it.isPinned }.thenBy { it.sortOrder })
    }

    fun currentSpace(): ProjectSpaceEntity? {
        val id = _activeSpaceId.value
        return spaces.value.firstOrNull { it.id == id } ?: spaces.value.firstOrNull()
    }

    // ---- App Lock ----

    fun unlock() {
        _isLocked.value = false
    }

    fun lockIfEnabled() {
        if (prefs.value.appLockEnabled) {
            _isLocked.value = true
        }
    }

    // ---- Navigation ----

    fun goHome() {
        _screen.value = BrowserScreen.HOME
        _sheet.value = BrowserSheet.None
        _searchOverlayOpen.value = false
        _findInPage.value = FindInPageState()
        _barsVisible.value = true
        scheduleSessionSave()
    }

    fun openPagesList() {
        _screen.value = BrowserScreen.OPEN_PAGES
        _sheet.value = BrowserSheet.None
        _searchOverlayOpen.value = false
        _barsVisible.value = true
        scheduleSessionSave()
    }

    fun openDownloadsScreen() {
        _screen.value = BrowserScreen.DOWNLOADS
        _sheet.value = BrowserSheet.None
        _searchOverlayOpen.value = false
        _barsVisible.value = true
    }

    fun openSheet(newSheet: BrowserSheet) {
        _searchOverlayOpen.value = false
        _sheet.value = newSheet
    }

    fun closeSheet() {
        _sheet.value = BrowserSheet.None
    }

    fun openSearchOverlay(prefill: String? = null) {
        _sheet.value = BrowserSheet.None
        if (prefill != null) {
            _searchDraft.value = prefill
        } else {
            val currentUrl = if (_screen.value == BrowserScreen.WEB) activeTab()?.url.orEmpty() else ""
            _searchDraft.value = currentUrl.ifBlank { repository.prefs.value.lastSearchDraft }
        }
        _searchOverlayOpen.value = true
        _barsVisible.value = true
    }

    fun closeSearchOverlay() {
        _searchOverlayOpen.value = false
        repository.setSearchDraft(_searchDraft.value)
    }

    fun updateSearchDraft(value: String) {
        _searchDraft.value = value
        repository.setSearchDraft(value)
    }

    fun setBarsVisible(visible: Boolean) {
        if (_barsVisible.value != visible) {
            _barsVisible.value = visible
        }
    }

    fun searchOrOpen(rawInput: String, openNewTab: Boolean = false): BrowserTab? {
        val url = UrlUtils.normalizeUserInput(rawInput, prefs.value.searchEngine)
        _searchOverlayOpen.value = false
        _searchDraft.value = ""
        repository.setSearchDraft("")
        _sheet.value = BrowserSheet.None
        val currentTab = activeTab()
        return if (!openNewTab && _screen.value == BrowserScreen.WEB && currentTab != null) {
            updateTab(currentTab.id) {
                it.copy(
                    url = url,
                    title = UrlUtils.displayDomain(url),
                    isLoading = true,
                    progress = 15,
                    error = null,
                    crashed = false,
                    lastUsedAt = System.currentTimeMillis()
                )
            }
            _barsVisible.value = true
            scheduleSessionSave()
            _tabs.value.firstOrNull { it.id == currentTab.id }
        } else {
            openNewTab(url)
        }
    }

    fun openNewTab(url: String, title: String = "", forcePrivate: Boolean? = null): BrowserTab {
        val safeUrl = if (UrlUtils.isSafeHttpUrl(url)) url else UrlUtils.normalizeUserInput(url, prefs.value.searchEngine)
        val usePrivate = forcePrivate ?: _privateMode.value
        val nextSort = (_tabs.value.maxOfOrNull { it.sortOrder } ?: -1) + 1
        val tab = BrowserTab(
            id = UUID.randomUUID().toString(),
            url = safeUrl,
            title = title.ifBlank { UrlUtils.displayDomain(safeUrl) },
            spaceId = _activeSpaceId.value,
            isPrivate = usePrivate,
            sortOrder = nextSort,
            isLoading = true,
            progress = 10,
            lastUsedAt = System.currentTimeMillis()
        )
        _tabs.update { it + tab }
        _activeTabId.value = tab.id
        _screen.value = BrowserScreen.WEB
        _sheet.value = BrowserSheet.None
        _searchOverlayOpen.value = false
        _barsVisible.value = true
        scheduleSessionSave()
        return tab
    }

    fun openOfflineArchiveTab(filePath: String, title: String, originalUrl: String): BrowserTab {
        val nextSort = (_tabs.value.maxOfOrNull { it.sortOrder } ?: -1) + 1
        val tab = BrowserTab(
            id = UUID.randomUUID().toString(),
            url = "file://$filePath",
            title = title.ifBlank { UrlUtils.displayDomain(originalUrl) },
            spaceId = _activeSpaceId.value,
            isPrivate = false,
            sortOrder = nextSort,
            isLoading = true,
            progress = 10,
            lastUsedAt = System.currentTimeMillis()
        )
        _tabs.update { it + tab }
        _activeTabId.value = tab.id
        _screen.value = BrowserScreen.WEB
        _sheet.value = BrowserSheet.None
        _searchOverlayOpen.value = false
        _barsVisible.value = true
        scheduleSessionSave()
        return tab
    }

    fun openPrivateTab(url: String = "https://www.google.com") {
        _privateMode.value = true
        openNewTab(url, forcePrivate = true)
    }

    fun openBackgroundTab(url: String, title: String = ""): BrowserTab {
        val safeUrl = if (UrlUtils.isSafeHttpUrl(url)) url else UrlUtils.normalizeUserInput(url, prefs.value.searchEngine)
        val nextSort = (_tabs.value.maxOfOrNull { it.sortOrder } ?: -1) + 1
        val tab = BrowserTab(
            id = UUID.randomUUID().toString(),
            url = safeUrl,
            title = title.ifBlank { UrlUtils.displayDomain(safeUrl) },
            spaceId = _activeSpaceId.value,
            isPrivate = _privateMode.value,
            sortOrder = nextSort,
            isLoading = false,
            progress = 0,
            lastUsedAt = System.currentTimeMillis()
        )
        _tabs.update { it + tab }
        scheduleSessionSave()
        return tab
    }

    fun selectTab(tabId: String) {
        val target = _tabs.value.firstOrNull { it.id == tabId } ?: return
        if (!target.isPrivate) _activeSpaceId.value = target.spaceId
        _activeTabId.value = tabId
        updateTab(tabId) { it.copy(lastUsedAt = System.currentTimeMillis()) }
        _screen.value = BrowserScreen.WEB
        _sheet.value = BrowserSheet.None
        _searchOverlayOpen.value = false
        _barsVisible.value = true
        scheduleSessionSave()
    }

    fun togglePinTab(tabId: String) {
        updateTab(tabId) { it.copy(isPinned = !it.isPinned) }
        scheduleSessionSave()
    }

    /**
     * Swipe pill left (delta = +1) or right (delta = -1) to switch tabs.
     * Swiping left past the last tab opens a new tab.
     */
    fun switchAdjacentTab(delta: Int) {
        val list = visibleSpaceTabs()
        if (list.isEmpty()) {
            if (delta > 0) openNewTab("https://www.google.com", "Google")
            return
        }
        val currentIdx = list.indexOfFirst { it.id == _activeTabId.value }.coerceAtLeast(0)
        val nextIdx = currentIdx + delta
        when {
            nextIdx in list.indices -> selectTab(list[nextIdx].id)
            delta > 0 -> openNewTab("https://www.google.com", "Google")
            else -> selectTab(list.first().id)
        }
    }

    fun moveTabToGroup(tabId: String, groupName: String) {
        updateTab(tabId) { it.copy(groupName = groupName.trim()) }
        scheduleSessionSave()
    }

    fun createTabGroup(name: String) {
        val clean = UrlUtils.stripControlChars(name).trim().take(28)
        if (clean.isEmpty()) return
        val entity = TabGroupEntity(
            id = UUID.randomUUID().toString(),
            spaceId = _activeSpaceId.value,
            name = clean,
            createdAt = System.currentTimeMillis()
        )
        viewModelScope.launch(Dispatchers.IO) {
            repository.upsertTabGroup(entity)
        }
    }

    fun renameTabGroup(group: TabGroupEntity, newName: String) {
        val clean = UrlUtils.stripControlChars(newName).trim().take(28)
        if (clean.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            repository.renameTabGroup(group.id, clean)
        }
        _tabs.update { list ->
            list.map { if (it.groupName == group.name && it.spaceId == group.spaceId) it.copy(groupName = clean) else it }
        }
        scheduleSessionSave()
    }

    fun deleteTabGroup(group: TabGroupEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteTabGroup(group.id)
        }
        _tabs.update { list ->
            list.map { if (it.groupName == group.name && it.spaceId == group.spaceId) it.copy(groupName = "") else it }
        }
        scheduleSessionSave()
    }

    fun closeTab(tabId: String) {
        val closing = _tabs.value.firstOrNull { it.id == tabId } ?: return
        onDestroyTabWebView?.invoke(tabId)
        onDeleteTabStateFile?.invoke(tabId)
        scrollPositions.remove(tabId)

        _splitScreen.update { split ->
            if (split != null && (split.topTabId == tabId || split.bottomTabId == tabId)) null else split
        }

        _tabs.update { list -> list.filterNot { it.id == tabId } }

        if (closing.isPrivate) {
            if (_tabs.value.none { it.isPrivate }) {
                _privateMode.value = false
                // Strictly clears ONLY the isolated private profile; normal logins stay untouched!
                ProfileManager.clearPrivateProfileData()
            }
        } else {
            viewModelScope.launch(Dispatchers.IO) {
                repository.recordClosedTab(closing.spaceId, closing.url, closing.title)
            }
            showUndoClose(closing)
        }

        if (_activeTabId.value == tabId) {
            val fallback = visibleSpaceTabs().maxByOrNull { it.lastUsedAt } ?: _tabs.value.maxByOrNull { it.lastUsedAt }
            _activeTabId.value = fallback?.id
            if (fallback == null && _screen.value == BrowserScreen.WEB) {
                _screen.value = BrowserScreen.HOME
            }
        }
        scheduleSessionSave()
    }

    fun closeAllTabsKeepPinned() {
        val space = _activeSpaceId.value
        val toClose = _tabs.value.filter { (it.isPrivate || it.spaceId == space) && !it.isPinned }
        if (toClose.isEmpty()) return
        toClose.forEach { tab ->
            onDestroyTabWebView?.invoke(tab.id)
            onDeleteTabStateFile?.invoke(tab.id)
            if (!tab.isPrivate) {
                viewModelScope.launch(Dispatchers.IO) {
                    repository.recordClosedTab(tab.spaceId, tab.url, tab.title)
                }
            }
        }
        val closedIds = toClose.map { it.id }.toSet()
        _tabs.update { list -> list.filterNot { it.id in closedIds } }
        _splitScreen.value = null
        if (_tabs.value.none { it.isPrivate }) {
            _privateMode.value = false
            ProfileManager.clearPrivateProfileData()
        }
        val fallback = _tabs.value.maxByOrNull { it.lastUsedAt }
        _activeTabId.value = fallback?.id
        if (fallback == null && _screen.value == BrowserScreen.WEB) {
            _screen.value = BrowserScreen.HOME
        }
        scheduleSessionSave()
    }

    fun undoLastClosedTab() {
        val banner = _undoCloseBanner.value ?: return
        undoJob?.cancel()
        _undoCloseBanner.value = null
        _activeSpaceId.value = banner.spaceId
        openNewTab(banner.url, banner.tabTitle, forcePrivate = false)
    }

    fun dismissUndoBanner() {
        undoJob?.cancel()
        _undoCloseBanner.value = null
    }

    fun reopenClosedTab(item: ClosedTabEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteClosedTab(item.id)
        }
        _activeSpaceId.value = item.spaceId
        openNewTab(item.url, item.title, forcePrivate = false)
    }

    private fun showUndoClose(tab: BrowserTab) {
        undoJob?.cancel()
        _undoCloseBanner.value = UndoCloseBanner(tab.title, tab.url, tab.spaceId)
        undoJob = viewModelScope.launch {
            delay(4_500L)
            _undoCloseBanner.value = null
        }
    }

    // ---- Split Screen ----

    fun enterSplitScreen(primaryTabId: String, secondTabId: String? = null) {
        val first = _tabs.value.firstOrNull { it.id == primaryTabId } ?: return
        val second = secondTabId?.let { id -> _tabs.value.firstOrNull { it.id == id && it.id != primaryTabId } }
            ?: _tabs.value.firstOrNull { it.id != primaryTabId && it.spaceId == first.spaceId }
            ?: openNewTab("https://www.google.com", "Google", forcePrivate = first.isPrivate)
        _splitScreen.value = SplitScreenState(
            topTabId = first.id,
            bottomTabId = second.id,
            splitRatio = 0.5f,
            activePaneIsTop = true
        )
        _activeTabId.value = first.id
        _screen.value = BrowserScreen.WEB
        _sheet.value = BrowserSheet.None
    }

    fun exitSplitScreen() {
        val split = _splitScreen.value ?: return
        _activeTabId.value = if (split.activePaneIsTop) split.topTabId else split.bottomTabId
        _splitScreen.value = null
    }

    fun swapSplitTabs() {
        _splitScreen.update { it?.copy(topTabId = it.bottomTabId, bottomTabId = it.topTabId) }
    }

    fun setSplitRatio(ratio: Float) {
        _splitScreen.update { it?.copy(splitRatio = ratio.coerceIn(0.25f, 0.75f)) }
    }

    fun setSplitActivePane(isTop: Boolean) {
        _splitScreen.update { split ->
            if (split == null) null
            else {
                _activeTabId.value = if (isTop) split.topTabId else split.bottomTabId
                split.copy(activePaneIsTop = isTop)
            }
        }
    }

    // ---- Spaces (Profiles) ----

    fun switchSpace(spaceId: String) {
        _activeSpaceId.value = spaceId
        repository.setActiveSpaceId(spaceId)
        val firstTab = _tabs.value.filter { !it.isPrivate && it.spaceId == spaceId }.maxByOrNull { it.lastUsedAt }
        _activeTabId.value = firstTab?.id
        _splitScreen.value = null
        scheduleSessionSave()
    }

    fun saveSpace(existingId: String?, name: String, colorHex: Long, note: String = "") {
        val clean = UrlUtils.stripControlChars(name).trim().take(28)
        if (clean.isEmpty()) return
        val id = existingId ?: UUID.randomUUID().toString()
        val preservedCreatedAt = existingId?.let { eid -> spaces.value.firstOrNull { it.id == eid }?.createdAt }
            ?: System.currentTimeMillis()
        val entity = ProjectSpaceEntity(
            id = id,
            name = clean,
            colorHex = colorHex,
            profileName = ProfileManager.profileNameForSpace(id),
            note = UrlUtils.stripControlChars(note).trim().take(80),
            createdAt = preservedCreatedAt
        )
        viewModelScope.launch(Dispatchers.IO) {
            repository.upsertSpace(entity)
        }
        _sheet.value = BrowserSheet.Spaces
    }

    fun deleteSpace(spaceId: String) {
        if (spaceId == DownloadEntity.DEFAULT_SPACE_ID) return
        val doomed = _tabs.value.filter { it.spaceId == spaceId }
        val doomedIds = doomed.map { it.id }.toSet()
        doomed.forEach {
            onDestroyTabWebView?.invoke(it.id)
            onDeleteTabStateFile?.invoke(it.id)
        }
        _splitScreen.update { split ->
            if (split != null && (split.topTabId in doomedIds || split.bottomTabId in doomedIds)) null else split
        }
        _tabs.update { list -> list.filterNot { it.spaceId == spaceId } }
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteSpace(spaceId)
            ProfileManager.deleteSpaceProfile(spaceId)
        }
        if (_activeSpaceId.value == spaceId) {
            switchSpace(DownloadEntity.DEFAULT_SPACE_ID)
        }
        _sheet.value = BrowserSheet.Spaces
    }

    // ---- Find in Page ----

    fun openFindInPage() {
        _sheet.value = BrowserSheet.None
        _findInPage.value = FindInPageState(visible = true, query = _findInPage.value.query)
    }

    fun updateFindQuery(query: String) {
        _findInPage.update { it.copy(query = query) }
    }

    fun onFindMatches(tabId: String, activeOrdinal: Int, count: Int) {
        if (tabId == activeTab()?.id) {
            _findInPage.update { it.copy(activeOrdinal = activeOrdinal, totalMatches = count) }
        }
    }

    fun closeFindInPage() {
        _findInPage.value = FindInPageState()
    }

    // ---- WebView Events ----

    fun onPageStarted(tabId: String, url: String) {
        updateTab(tabId) {
            it.copy(url = url, isLoading = true, progress = 12, error = null, crashed = false)
        }
        _barsVisible.value = true
    }

    fun onPageFinished(tabId: String, url: String, title: String, saveHistory: Boolean = true) {
        val cleanTitle = title.trim().ifBlank { UrlUtils.displayDomain(url) }
        val tab = _tabs.value.firstOrNull { it.id == tabId }
        updateTab(tabId) {
            it.copy(url = url, title = cleanTitle, isLoading = false, progress = 100)
        }
        if (saveHistory && tab != null && !tab.isPrivate) {
            viewModelScope.launch(Dispatchers.IO) {
                repository.addHistory(url, cleanTitle)
            }
        }
        if (tab != null && !tab.isPrivate) {
            onSaveTabWebViewState?.invoke(tabId, false)?.let { path ->
                if (path.isNotBlank()) updateTab(tabId) { it.copy(statePath = path) }
            }
            scheduleSessionSave()
        }
    }

    fun onUrlUpdated(tabId: String, url: String) {
        updateTab(tabId) { if (it.url == url) it else it.copy(url = url) }
    }

    fun onTitleChanged(tabId: String, title: String) {
        updateTab(tabId) {
            val clean = title.trim().ifBlank { UrlUtils.displayDomain(it.url) }
            if (it.title == clean) it else it.copy(title = clean)
        }
    }

    fun onProgressChanged(tabId: String, progress: Int) {
        updateTab(tabId) {
            val loading = progress in 1..99
            if (it.progress == progress && it.isLoading == loading) it else it.copy(progress = progress, isLoading = loading)
        }
    }

    fun onHistoryStateChanged(tabId: String, canGoBack: Boolean, canGoForward: Boolean) {
        updateTab(tabId) {
            if (it.canGoBack == canGoBack && it.canGoForward == canGoForward) it
            else it.copy(canGoBack = canGoBack, canGoForward = canGoForward)
        }
    }

    fun onScrollYChanged(tabId: String, scrollY: Int) {
        // Store in ConcurrentHashMap so 120Hz scrolling NEVER triggers full Compose recomposition
        scrollPositions[tabId] = scrollY
    }

    fun getScrollY(tabId: String): Int =
        scrollPositions[tabId] ?: _tabs.value.firstOrNull { it.id == tabId }?.scrollY ?: 0

    fun onPageError(tabId: String, error: PageErrorInfo) {
        updateTab(tabId) { it.copy(isLoading = false, error = error) }
        _barsVisible.value = true
    }

    fun onErrorCleared(tabId: String) {
        updateTab(tabId) { it.copy(error = null, crashed = false) }
    }

    fun onRendererCrashed(tabId: String) {
        updateTab(tabId) { it.copy(isLoading = false, crashed = true) }
        _barsVisible.value = true
    }

    fun onAdBlocked(count: Long) {
        pendingAds.addAndGet(count)
    }

    fun onEstimatedBytes(bytes: Long) {
        pendingBytes.addAndGet(bytes)
    }

    private fun flushUsageStats() {
        val bytes = pendingBytes.getAndSet(0L)
        val ads = pendingAds.getAndSet(0L)
        if (bytes > 0L || ads > 0L) {
            viewModelScope.launch(Dispatchers.IO) {
                repository.addUsage(bytesDelta = bytes, adsDelta = ads)
            }
        }
    }

    // ---- Security Prompts ----

    fun requestExternalApp(tabId: String, scheme: String, rawUri: String, sourceDomain: String) {
        _externalAppPrompt.value = ExternalAppPrompt(tabId, scheme, rawUri, sourceDomain)
    }

    fun dismissExternalAppPrompt() {
        _externalAppPrompt.value = null
    }

    fun showSafeBrowsingPrompt(prompt: SafeBrowsingPrompt) {
        _safeBrowsingPrompt.value = prompt
    }

    fun resolveSafeBrowsing(proceed: Boolean) {
        val prompt = _safeBrowsingPrompt.value ?: return
        _safeBrowsingPrompt.value = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            runCatching {
                if (proceed) prompt.response?.proceed(true)
                else prompt.response?.backToSafety(true)
            }
        }
    }

    fun showSitePermissionPrompt(prompt: SitePermissionPrompt) {
        _sitePermissionPrompt.value = prompt
    }

    fun resolveSitePermission(
        allow: Boolean,
        remember: Boolean,
        grantedResources: Array<String>? = null
    ) {
        val prompt = _sitePermissionPrompt.value ?: return
        _sitePermissionPrompt.value = null
        val effectiveResources = if (allow) (grantedResources ?: prompt.resources) else emptyArray()
        val anyGranted = allow && effectiveResources.isNotEmpty()
        runCatching {
            if (anyGranted) prompt.request.grant(effectiveResources)
            else prompt.request.deny()
        }
        val camGranted = anyGranted && android.webkit.PermissionRequest.RESOURCE_VIDEO_CAPTURE in effectiveResources
        val micGranted = anyGranted && android.webkit.PermissionRequest.RESOURCE_AUDIO_CAPTURE in effectiveResources
        if (remember && prompt.host.isNotBlank() && (!allow || anyGranted)) {
            viewModelScope.launch(Dispatchers.IO) {
                val existing = repository.getSiteSetting(prompt.host) ?: SiteSettingEntity(prompt.host)
                repository.upsertSiteSetting(
                    existing.copy(
                        cameraAllowed = if (prompt.wantsCamera) (if (!allow) false else camGranted) else existing.cameraAllowed,
                        micAllowed = if (prompt.wantsMic) (if (!allow) false else micGranted) else existing.micAllowed
                    )
                )
            }
        }
    }

    fun showLocationPermissionPrompt(prompt: LocationPermissionPrompt) {
        _locationPermissionPrompt.value = prompt
    }

    fun resolveLocationPermission(allow: Boolean, remember: Boolean) {
        val prompt = _locationPermissionPrompt.value ?: return
        _locationPermissionPrompt.value = null
        runCatching {
            prompt.callback.invoke(prompt.origin, allow, remember && allow)
        }
        if (remember && prompt.host.isNotBlank()) {
            viewModelScope.launch(Dispatchers.IO) {
                val existing = repository.getSiteSetting(prompt.host) ?: SiteSettingEntity(prompt.host)
                repository.upsertSiteSetting(existing.copy(locationAllowed = allow))
            }
        }
    }

    fun offerPasswordSave(host: String, username: String, password: String) {
        val existing = savedPasswords.value.firstOrNull {
            it.host.equals(host, ignoreCase = true) && it.username.equals(username, ignoreCase = true)
        }
        if (existing != null) {
            val currentDec = PasswordVault.decrypt(existing.encryptedPassword, existing.iv)
            if (currentDec == password) return
        }
        _pendingPasswordSave.value = PendingPasswordSave(host, username, password)
    }

    fun dismissPasswordSave() {
        _pendingPasswordSave.value = null
    }

    fun confirmPasswordSave(savedMsg: String) {
        val pending = _pendingPasswordSave.value ?: return
        _pendingPasswordSave.value = null
        viewModelScope.launch(Dispatchers.IO) {
            val enc = PasswordVault.encrypt(pending.password) ?: return@launch
            val id = "${pending.host.lowercase(Locale.US)}::${pending.username.lowercase(Locale.US)}"
            repository.savePassword(
                SavedPasswordEntity(
                    id = id,
                    host = pending.host,
                    username = pending.username,
                    encryptedPassword = enc.ciphertextBase64,
                    iv = enc.ivBase64,
                    updatedAt = System.currentTimeMillis()
                )
            )
            showToast(savedMsg)
        }
    }

    fun deletePassword(id: String) {
        viewModelScope.launch(Dispatchers.IO) { repository.deletePassword(id) }
    }

    fun setVaultUnlocked(unlocked: Boolean) {
        _vaultUnlocked.value = unlocked
    }

    fun setPrivateUnlocked(unlocked: Boolean) {
        _privateUnlocked.value = unlocked
    }

    fun setHideDistractingMode(enabled: Boolean) {
        _hideDistractingMode.value = enabled
    }

    fun setSpeakingTts(speaking: Boolean) {
        _isSpeakingTts.value = speaking
    }

    fun getSiteSettingSync(host: String?): SiteSettingEntity? {
        if (host.isNullOrBlank()) return null
        val clean = host.lowercase(Locale.US)
        return siteSettings.value.firstOrNull { it.host == clean }
    }

    fun isDesktopSiteForHost(host: String?): Boolean =
        getSiteSettingSync(host)?.desktopSite ?: prefs.value.desktopSite

    fun isAdBlockEnabledForHost(host: String?): Boolean =
        getSiteSettingSync(host)?.adBlockEnabled ?: prefs.value.adBlockEnabled

    fun getSiteTextZoom(host: String?): Int =
        getSiteSettingSync(host)?.textZoom ?: prefs.value.textZoom

    fun getHiddenSelectorsForHost(host: String?): String =
        getSiteSettingSync(host)?.hiddenSelectors.orEmpty()

    fun saveHiddenSelector(host: String, selector: String) {
        val cleanHost = host.lowercase(Locale.US)
        val cleanSel = selector.trim()
        if (cleanHost.isBlank() || cleanSel.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val existing = repository.getSiteSetting(cleanHost) ?: SiteSettingEntity(cleanHost)
            val list = existing.hiddenSelectors.split('\n').map { it.trim() }.filter { it.isNotEmpty() }.toMutableList()
            if (cleanSel !in list) list.add(cleanSel)
            repository.upsertSiteSetting(existing.copy(hiddenSelectors = list.takeLast(50).joinToString("\n")))
        }
    }

    fun clearHiddenSelectors(host: String) {
        val cleanHost = host.lowercase(Locale.US)
        viewModelScope.launch(Dispatchers.IO) {
            val existing = repository.getSiteSetting(cleanHost) ?: return@launch
            repository.upsertSiteSetting(existing.copy(hiddenSelectors = ""))
        }
    }

    fun setSiteTextZoom(host: String?, percent: Int) {
        val clamped = percent.coerceIn(70, 160)
        if (host.isNullOrBlank()) {
            setTextZoom(clamped)
            return
        }
        val clean = host.lowercase(Locale.US)
        viewModelScope.launch(Dispatchers.IO) {
            val existing = repository.getSiteSetting(clean) ?: SiteSettingEntity(clean)
            repository.upsertSiteSetting(existing.copy(textZoom = clamped))
        }
        onApplySettingsAll?.invoke()
    }

    fun toggleDesktopSiteForCurrentPage(host: String?) {
        if (host.isNullOrBlank()) {
            setDesktopSite(!prefs.value.desktopSite)
            return
        }
        val clean = host.lowercase(Locale.US)
        val next = !isDesktopSiteForHost(clean)
        viewModelScope.launch(Dispatchers.IO) {
            val existing = repository.getSiteSetting(clean) ?: SiteSettingEntity(clean)
            repository.upsertSiteSetting(existing.copy(desktopSite = next))
        }
        activeTab()?.id?.let { id ->
            onApplySettingsAll?.invoke()
            onReloadTab?.invoke(id)
        }
    }

    fun toggleAdBlockForCurrentPage(host: String?) {
        if (host.isNullOrBlank()) {
            setAdBlock(!prefs.value.adBlockEnabled)
            return
        }
        val clean = host.lowercase(Locale.US)
        val next = !isAdBlockEnabledForHost(clean)
        viewModelScope.launch(Dispatchers.IO) {
            val existing = repository.getSiteSetting(clean) ?: SiteSettingEntity(clean)
            repository.upsertSiteSetting(existing.copy(adBlockEnabled = next))
        }
        activeTab()?.id?.let { id -> onReloadTab?.invoke(id) }
    }

    fun updateSitePermission(
        host: String,
        cameraAllowed: Boolean?,
        micAllowed: Boolean?,
        locationAllowed: Boolean? = getSiteSettingSync(host)?.locationAllowed
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = repository.getSiteSetting(host) ?: SiteSettingEntity(host)
            repository.upsertSiteSetting(
                existing.copy(
                    cameraAllowed = cameraAllowed,
                    micAllowed = micAllowed,
                    locationAllowed = locationAllowed
                )
            )
        }
    }

    fun deleteSiteSetting(host: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteSiteSetting(host)
        }
    }

    // ---- Shortcuts (Add, Edit, Reorder, Delete) ----

    fun saveShortcut(existingId: String?, title: String, rawUrl: String) {
        val cleanTitle = UrlUtils.stripControlChars(title).trim().take(24)
        val url = UrlUtils.normalizeUserInput(rawUrl, prefs.value.searchEngine)
        if (cleanTitle.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val existing = existingId?.let { id -> shortcuts.value.firstOrNull { it.id == id } }
            val nextOrder = existing?.sortOrder ?: ((shortcuts.value.maxOfOrNull { it.sortOrder } ?: -1) + 1)
            repository.upsertShortcut(
                ShortcutEntity(
                    id = existing?.id ?: UUID.randomUUID().toString(),
                    title = cleanTitle,
                    url = url,
                    iconKey = existing?.iconKey ?: "web",
                    sortOrder = nextOrder
                )
            )
            _sheet.value = BrowserSheet.None
        }
    }

    fun moveShortcut(id: String, moveLeft: Boolean) {
        val list = shortcuts.value.sortedBy { it.sortOrder }.toMutableList()
        val idx = list.indexOfFirst { it.id == id }
        if (idx < 0) return
        val target = if (moveLeft) idx - 1 else idx + 1
        if (target !in list.indices) return
        val moved = list.removeAt(idx)
        list.add(target, moved)
        val reindexed = list.mapIndexed { index, item -> item.copy(sortOrder = index) }
        viewModelScope.launch(Dispatchers.IO) {
            repository.upsertShortcuts(reindexed)
        }
    }

    fun deleteShortcut(id: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteShortcut(id)
            _sheet.value = BrowserSheet.None
        }
    }

    // ---- Bookmarks / History / Offline Pages ----

    fun saveCurrentPage(messageSaved: String, messageAlready: String, messageNoPage: String) {
        val tab = activeTab()
        if (tab == null || _screen.value != BrowserScreen.WEB || !UrlUtils.isSafeHttpUrl(tab.url)) {
            showToast(messageNoPage)
            return
        }
        if (bookmarks.value.any { it.url == tab.url }) {
            showToast(messageAlready)
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveBookmark(tab.url, tab.title)
            showToast(messageSaved)
        }
    }

    fun saveBookmarkWithFolder(url: String, title: String, folder: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveBookmark(url, title, folder)
        }
    }

    fun updateBookmarkFolder(url: String, folder: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateBookmarkFolder(url, folder)
        }
    }

    fun removeBookmark(url: String, messageRemoved: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteBookmark(url)
            showToast(messageRemoved)
        }
    }

    fun recordOfflinePage(url: String, title: String, filePath: String) {
        val size = runCatching { File(filePath).length() }.getOrDefault(0L)
        viewModelScope.launch(Dispatchers.IO) {
            repository.upsertOfflinePage(
                OfflinePageEntity(
                    id = UUID.randomUUID().toString(),
                    url = url,
                    title = title.ifBlank { UrlUtils.displayDomain(url) },
                    filePath = filePath,
                    sizeBytes = size,
                    savedAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun deleteOfflinePage(page: OfflinePageEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { File(page.filePath).delete() }
            repository.deleteOfflinePage(page.id)
        }
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch(Dispatchers.IO) { repository.deleteHistoryItem(id) }
    }

    fun clearHistory(message: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.clearHistory()
            showToast(message)
        }
    }

    // ---- Downloads ----

    fun startDownload(
        url: String,
        fileName: String,
        mimeType: String,
        userAgent: String?,
        spaceId: String,
        isPrivate: Boolean
    ) {
        downloader.startDownload(url, fileName, mimeType, userAgent, spaceId, isPrivate)
    }

    fun saveBlobDownload(dataUri: String, suggestedName: String, mimeType: String, spaceId: String) {
        downloader.saveBlobBase64(dataUri, suggestedName, mimeType, spaceId)
    }

    fun pauseDownload(id: Long) = downloader.pause(id)
    fun cancelDownload(id: Long) = downloader.cancel(id)
    fun resumeOrRetryDownload(item: DownloadEntity, userAgent: String? = null) =
        downloader.resumeOrRetry(item, userAgent)

    fun renameDownload(item: DownloadEntity, newNameRaw: String) {
        val clean = newNameRaw.replace(Regex("[/\\\\:*?\"<>|]"), "_").replace("..", "_").trim()
        if (clean.isEmpty() || clean.trim('.').isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val oldFile = if (item.localPath.isNotBlank()) File(item.localPath) else null
            var newPath = item.localPath
            if (oldFile != null && oldFile.exists()) {
                val target = File(oldFile.parentFile, clean)
                if (!target.exists() && oldFile.renameTo(target)) {
                    newPath = target.absolutePath
                }
            }
            repository.renameDownload(item.id, clean, newPath)
            _sheet.value = BrowserSheet.None
        }
    }

    fun deleteDownloadRecord(item: DownloadEntity, deleteFile: Boolean = true) {
        downloader.cancel(item.id)
        viewModelScope.launch(Dispatchers.IO) {
            if (deleteFile && item.localPath.isNotBlank()) {
                runCatching { File(item.localPath).delete() }
            }
            repository.deleteDownload(item.id)
        }
    }

    // ---- Settings & AdBlock Update ----

    fun toggleLanguage() {
        val next = if (prefs.value.language == "bn") "en" else "bn"
        repository.setLanguage(next)
    }

    fun setLanguage(lang: String) {
        repository.setLanguage(if (lang == "bn") "bn" else "en")
    }

    fun setDesktopSite(enabled: Boolean) {
        repository.setDesktopSite(enabled)
        onApplySettingsAll?.invoke()
    }

    fun setAppearanceMode(mode: String) {
        repository.setAppearanceMode(mode)
        onApplySettingsAll?.invoke()
    }

    fun setNightMode(enabled: Boolean) {
        repository.setNightMode(enabled)
        onApplySettingsAll?.invoke()
    }

    fun toggleAppearanceMode(currentlyDark: Boolean) {
        setAppearanceMode(if (currentlyDark) com.example.data.BrowserPreferences.APPEARANCE_LIGHT else com.example.data.BrowserPreferences.APPEARANCE_DARK)
    }
    fun setAdBlock(enabled: Boolean) = repository.setAdBlock(enabled)
    fun setAppLock(enabled: Boolean) = repository.setAppLock(enabled)
    fun setPrivateLock(enabled: Boolean) = repository.setPrivateLock(enabled)
    fun setAutoCloseTabsMode(mode: String) = repository.setAutoCloseTabsMode(mode)

    fun setTextZoom(percent: Int) {
        repository.setTextZoom(percent)
        onApplySettingsAll?.invoke()
    }

    fun setWallpaperPath(path: String) = repository.setWallpaperPath(path)

    fun updateAdBlockList(successFmt: (Int) -> String, failMsg: String) {
        if (_isAdBlockUpdating.value) return
        _isAdBlockUpdating.value = true
        viewModelScope.launch(Dispatchers.IO) {
            val count = AdBlocker.updateFilterListFromUrl(
                getApplication(),
                "https://pgl.yoyo.org/adservers/serverlist.php?hostformat=hosts&showintro=0&mimetype=plaintext"
            )
            _isAdBlockUpdating.value = false
            if (count > 0) {
                repository.setAdBlockUpdatedAt(System.currentTimeMillis())
                showToast(successFmt(count))
            } else {
                showToast(failMsg)
            }
        }
    }

    fun togglePrivateMode(onMsg: String, offMsg: String) {
        val next = !_privateMode.value
        _privateMode.value = next
        if (!next) {
            val privateIds = _tabs.value.filter { it.isPrivate }.map { it.id }
            privateIds.forEach { onDestroyTabWebView?.invoke(it) }
            _tabs.update { list -> list.filterNot { it.isPrivate } }
            if (_activeTabId.value in privateIds) {
                val fallback = _tabs.value.maxByOrNull { it.lastUsedAt }
                _activeTabId.value = fallback?.id
                if (fallback == null) _screen.value = BrowserScreen.HOME
            }
            ProfileManager.clearPrivateProfileData()
            showToast(offMsg)
        } else {
            showToast(onMsg)
        }
    }

    /**
     * Clears HTTP/image cache ONLY — keeps all cookies, logins, and site storage intact!
     */
    fun clearCacheOnly(message: String) {
        onClearCacheOnly?.invoke()
        showToast(message)
    }

    /**
     * Clears ALL history, cookies, logins, site storage, and WebView caches.
     */
    fun clearAllBrowsingData(message: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.clearHistory()
            repository.clearClosedTabs()
        }
        runCatching {
            val cm = CookieManager.getInstance()
            cm.removeAllCookies(null)
            cm.removeSessionCookies(null)
            cm.flush()
            WebStorage.getInstance().deleteAllData()
            WebViewDatabase.getInstance(getApplication()).clearHttpAuthUsernamePassword()
            ProfileManager.clearAllProfilesData()
        }
        onClearAllWebViews?.invoke()
        _sheet.value = BrowserSheet.None
        showToast(message)
    }

    fun showToast(message: String) {
        if (message.isBlank()) return
        toastJob?.cancel()
        _toastMessage.value = message
        toastJob = viewModelScope.launch {
            delay(2_600L)
            _toastMessage.value = null
        }
    }

    fun dismissToast() {
        toastJob?.cancel()
        _toastMessage.value = null
    }

    private fun updateTab(tabId: String, transform: (BrowserTab) -> BrowserTab) {
        _tabs.update { list ->
            var changed = false
            val next = list.map { tab ->
                if (tab.id == tabId) {
                    val updated = transform(tab)
                    if (updated !== tab) changed = true
                    updated
                } else tab
            }
            if (changed) next else list
        }
    }
}
