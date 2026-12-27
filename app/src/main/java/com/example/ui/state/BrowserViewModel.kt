package com.example.ui.state

import android.app.Application
import android.webkit.CookieManager
import android.webkit.WebStorage
import android.webkit.WebViewDatabase
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.browser.PageErrorInfo
import com.example.data.BookmarkEntity
import com.example.data.BrowserDatabase
import com.example.data.BrowserPreferences
import com.example.data.BrowserPrefs
import com.example.data.BrowserRepository
import com.example.data.DownloadEntity
import com.example.data.HistoryEntity
import com.example.data.SearchEngine
import com.example.data.ShortcutEntity
import com.example.data.UrlUtils
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

class BrowserViewModel(application: Application) : AndroidViewModel(application) {

    val repository = BrowserRepository(
        db = BrowserDatabase.getInstance(application),
        preferences = BrowserPreferences(application)
    )

    val shortcuts: StateFlow<List<ShortcutEntity>> = repository.shortcuts
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val bookmarks: StateFlow<List<BookmarkEntity>> = repository.bookmarks
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val history: StateFlow<List<HistoryEntity>> = repository.history
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val downloads: StateFlow<List<DownloadEntity>> = repository.downloads
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val prefs: StateFlow<BrowserPrefs> = repository.prefs

    private val _screen = MutableStateFlow(BrowserScreen.HOME)
    val screen: StateFlow<BrowserScreen> = _screen.asStateFlow()

    private val _tabs = MutableStateFlow<List<BrowserTab>>(emptyList())
    val tabs: StateFlow<List<BrowserTab>> = _tabs.asStateFlow()

    private val _activeTabId = MutableStateFlow<String?>(null)
    val activeTabId: StateFlow<String?> = _activeTabId.asStateFlow()

    private val _sheet = MutableStateFlow<BrowserSheet>(BrowserSheet.None)
    val sheet: StateFlow<BrowserSheet> = _sheet.asStateFlow()

    private val _privateMode = MutableStateFlow(false)
    val privateMode: StateFlow<Boolean> = _privateMode.asStateFlow()

    private val _barsVisible = MutableStateFlow(true)
    val barsVisible: StateFlow<Boolean> = _barsVisible.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _externalAppPrompt = MutableStateFlow<ExternalAppPrompt?>(null)
    val externalAppPrompt: StateFlow<ExternalAppPrompt?> = _externalAppPrompt.asStateFlow()

    private val _isLocked = MutableStateFlow(repository.prefs.value.appLockEnabled)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    private var onDestroyTabWebView: ((String) -> Unit)? = null
    private var onClearAllWebViews: (() -> Unit)? = null
    private var toastJob: Job? = null

    init {
        viewModelScope.launch {
            repository.ensureDefaultShortcuts()
        }
    }

    fun attachWebViewHooks(
        destroyTab: (String) -> Unit,
        clearAllCachesAndHistory: () -> Unit
    ) {
        onDestroyTabWebView = destroyTab
        onClearAllWebViews = clearAllCachesAndHistory
    }

    fun activeTab(): BrowserTab? {
        val id = _activeTabId.value ?: return null
        return _tabs.value.firstOrNull { it.id == id }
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
        _barsVisible.value = true
    }

    fun openPagesList() {
        _screen.value = BrowserScreen.OPEN_PAGES
        _sheet.value = BrowserSheet.None
        _barsVisible.value = true
    }

    fun openSheet(newSheet: BrowserSheet) {
        _sheet.value = newSheet
    }

    fun closeSheet() {
        _sheet.value = BrowserSheet.None
    }

    fun setBarsVisible(visible: Boolean) {
        if (_barsVisible.value != visible) {
            _barsVisible.value = visible
        }
    }

    fun searchOrOpen(rawInput: String, openNewTab: Boolean = false): BrowserTab? {
        val url = UrlUtils.normalizeUserInput(rawInput, prefs.value.searchEngine)
        _sheet.value = BrowserSheet.None
        val currentId = _activeTabId.value
        return if (!openNewTab && _screen.value == BrowserScreen.WEB && currentId != null) {
            updateTab(currentId) {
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
            _tabs.value.firstOrNull { it.id == currentId }
        } else {
            openNewTab(url)
        }
    }

    fun openNewTab(url: String, title: String = ""): BrowserTab {
        val safeUrl = if (UrlUtils.isSafeHttpUrl(url)) url else UrlUtils.normalizeUserInput(url, prefs.value.searchEngine)
        val tab = BrowserTab(
            id = UUID.randomUUID().toString(),
            url = safeUrl,
            title = title.ifBlank { UrlUtils.displayDomain(safeUrl) },
            isPrivate = _privateMode.value,
            isLoading = true,
            progress = 10,
            lastUsedAt = System.currentTimeMillis()
        )
        _tabs.update { it + tab }
        _activeTabId.value = tab.id
        _screen.value = BrowserScreen.WEB
        _sheet.value = BrowserSheet.None
        _barsVisible.value = true
        return tab
    }

    fun selectTab(tabId: String) {
        if (_tabs.value.none { it.id == tabId }) return
        _activeTabId.value = tabId
        updateTab(tabId) { it.copy(lastUsedAt = System.currentTimeMillis()) }
        _screen.value = BrowserScreen.WEB
        _sheet.value = BrowserSheet.None
        _barsVisible.value = true
    }

    fun closeTab(tabId: String) {
        val closing = _tabs.value.firstOrNull { it.id == tabId } ?: return
        onDestroyTabWebView?.invoke(tabId)
        _tabs.update { list -> list.filterNot { it.id == tabId } }
        if (closing.isPrivate && _tabs.value.none { it.isPrivate }) {
            clearCookiesAndCacheOnly()
        }
        if (_activeTabId.value == tabId) {
            val fallback = _tabs.value.maxByOrNull { it.lastUsedAt }
            _activeTabId.value = fallback?.id
            if (fallback == null && _screen.value == BrowserScreen.WEB) {
                _screen.value = BrowserScreen.HOME
            }
        }
    }

    // ---- WebView Events ----

    fun onPageStarted(tabId: String, url: String) {
        updateTab(tabId) {
            it.copy(
                url = url,
                isLoading = true,
                progress = 12,
                error = null,
                crashed = false
            )
        }
        _barsVisible.value = true
    }

    fun onPageFinished(tabId: String, url: String, title: String, saveHistory: Boolean = true) {
        val cleanTitle = title.trim().ifBlank { UrlUtils.displayDomain(url) }
        val tab = _tabs.value.firstOrNull { it.id == tabId }
        updateTab(tabId) {
            it.copy(
                url = url,
                title = cleanTitle,
                isLoading = false,
                progress = 100
            )
        }
        // Only save valid, non-errored pages when NOT in private browsing
        if (saveHistory && tab != null && !tab.isPrivate) {
            viewModelScope.launch {
                repository.addHistory(url, cleanTitle)
            }
        }
    }

    fun onUrlUpdated(tabId: String, url: String) {
        updateTab(tabId) {
            if (it.url == url) it else it.copy(url = url)
        }
    }

    fun onTitleChanged(tabId: String, title: String) {
        updateTab(tabId) { it.copy(title = title.trim().ifBlank { UrlUtils.displayDomain(it.url) }) }
    }

    fun onProgressChanged(tabId: String, progress: Int) {
        updateTab(tabId) { it.copy(progress = progress, isLoading = progress in 1..99) }
    }

    fun onHistoryStateChanged(tabId: String, canGoBack: Boolean, canGoForward: Boolean) {
        updateTab(tabId) { it.copy(canGoBack = canGoBack, canGoForward = canGoForward) }
    }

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

    fun requestExternalApp(tabId: String, scheme: String, rawUri: String, sourceDomain: String) {
        _externalAppPrompt.value = ExternalAppPrompt(tabId, scheme, rawUri, sourceDomain)
    }

    fun dismissExternalAppPrompt() {
        _externalAppPrompt.value = null
    }

    // ---- Shortcuts ----

    fun saveShortcut(existingId: String?, title: String, rawUrl: String) {
        val cleanTitle = UrlUtils.stripControlChars(title).trim().take(24)
        val url = UrlUtils.normalizeUserInput(rawUrl, prefs.value.searchEngine)
        if (cleanTitle.isEmpty()) return
        viewModelScope.launch {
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

    fun deleteShortcut(id: String) {
        viewModelScope.launch {
            repository.deleteShortcut(id)
            _sheet.value = BrowserSheet.None
        }
    }

    // ---- Bookmarks / History / Downloads ----

    fun saveCurrentPage(messageSaved: String, messageAlready: String, messageNoPage: String) {
        val tab = activeTab()
        if (tab == null || _screen.value != BrowserScreen.WEB) {
            showToast(messageNoPage)
            return
        }
        if (bookmarks.value.any { it.url == tab.url }) {
            showToast(messageAlready)
            return
        }
        viewModelScope.launch {
            repository.saveBookmark(tab.url, tab.title)
            showToast(messageSaved)
        }
    }

    fun removeBookmark(url: String, messageRemoved: String) {
        viewModelScope.launch {
            repository.deleteBookmark(url)
            showToast(messageRemoved)
        }
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch { repository.deleteHistoryItem(id) }
    }

    fun clearHistory(message: String) {
        viewModelScope.launch {
            repository.clearHistory()
            showToast(message)
        }
    }

    fun recordDownload(fileName: String, url: String, downloadId: Long, mimeType: String) {
        viewModelScope.launch {
            repository.recordDownload(
                fileName = fileName,
                url = url,
                downloadId = downloadId,
                mimeType = mimeType,
                status = DownloadEntity.STATUS_RUNNING
            )
        }
    }

    fun updateDownloadStatus(downloadId: Long, status: String) {
        viewModelScope.launch {
            repository.updateDownloadStatus(downloadId, status)
        }
    }

    fun deleteDownloadRecord(id: Long) {
        viewModelScope.launch {
            repository.deleteDownload(id)
        }
    }

    // ---- Settings & Modes ----

    fun toggleLanguage() {
        val next = if (prefs.value.language == "bn") "en" else "bn"
        repository.setLanguage(next)
    }

    fun setLanguage(lang: String) {
        repository.setLanguage(if (lang == "bn") "bn" else "en")
    }

    fun setDesktopSite(enabled: Boolean) = repository.setDesktopSite(enabled)
    fun setNightMode(enabled: Boolean) = repository.setNightMode(enabled)
    fun setAdBlock(enabled: Boolean) = repository.setAdBlock(enabled)
    fun setDataSaver(enabled: Boolean) = repository.setDataSaver(enabled)
    fun setAppLock(enabled: Boolean) = repository.setAppLock(enabled)
    fun setSearchEngine(engine: SearchEngine) = repository.setSearchEngine(engine)

    fun togglePrivateMode(onMsg: String, offMsg: String) {
        val next = !_privateMode.value
        _privateMode.value = next
        if (!next) {
            // Turning OFF private mode closes private tabs & clears cookies and cache
            val privateIds = _tabs.value.filter { it.isPrivate }.map { it.id }
            privateIds.forEach { onDestroyTabWebView?.invoke(it) }
            _tabs.update { list -> list.filterNot { it.isPrivate } }
            if (_activeTabId.value in privateIds) {
                val fallback = _tabs.value.maxByOrNull { it.lastUsedAt }
                _activeTabId.value = fallback?.id
                if (fallback == null) _screen.value = BrowserScreen.HOME
            }
            clearCookiesAndCacheOnly()
            showToast(offMsg)
        } else {
            showToast(onMsg)
        }
    }

    fun clearAllBrowsingData(message: String) {
        viewModelScope.launch {
            repository.clearHistory()
            clearCookiesAndCacheOnly()
            _sheet.value = BrowserSheet.None
            showToast(message)
        }
    }

    private fun clearCookiesAndCacheOnly() {
        runCatching {
            val cm = CookieManager.getInstance()
            cm.removeAllCookies(null)
            cm.removeSessionCookies(null)
            cm.flush()
            WebStorage.getInstance().deleteAllData()
            WebViewDatabase.getInstance(getApplication()).clearHttpAuthUsernamePassword()
        }
        onClearAllWebViews?.invoke()
    }

    fun showToast(message: String) {
        if (message.isBlank()) return
        toastJob?.cancel()
        _toastMessage.value = message
        toastJob = viewModelScope.launch {
            delay(2600L)
            _toastMessage.value = null
        }
    }

    fun dismissToast() {
        toastJob?.cancel()
        _toastMessage.value = null
    }

    private fun updateTab(tabId: String, transform: (BrowserTab) -> BrowserTab) {
        _tabs.update { list ->
            list.map { if (it.id == tabId) transform(it) else it }
        }
    }
}
