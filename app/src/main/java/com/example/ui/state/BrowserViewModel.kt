package com.example.ui.state

import android.app.Application
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.WebStorage
import android.webkit.WebViewDatabase
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.browser.PageErrorInfo
import com.example.data.AdBlocker
import com.example.data.BackupManager
import com.example.data.BookmarkEntity
import com.example.data.BrowserDatabase
import com.example.data.BrowserPreferences
import com.example.data.BrowserRepository
import com.example.data.CardEntity
import com.example.data.GroupEntity
import com.example.data.HistoryEntity
import com.example.data.NoteEntity
import com.example.data.SiteSettingEntity
import com.example.data.UrlUtils
import com.example.data.UserPrefs
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

class BrowserViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        const val EXPIRY_DURATION_MS = 30L * 60L * 1000L // 30 minutes in background
    }

    val repository = BrowserRepository(
        db = BrowserDatabase.getInstance(application),
        preferences = BrowserPreferences(application)
    )

    val cards: StateFlow<List<CardEntity>> = repository.cards
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val groups: StateFlow<List<GroupEntity>> = repository.groups
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val notes: StateFlow<List<NoteEntity>> = repository.notes
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val history: StateFlow<List<HistoryEntity>> = repository.history
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val bookmarks: StateFlow<List<BookmarkEntity>> = repository.bookmarks
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val siteSettings: StateFlow<Map<String, Boolean>> = repository.siteSettings
        .map { list -> list.associate { it.host.lowercase(Locale.US) to it.adBlockEnabled } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val prefs: StateFlow<UserPrefs> = repository.prefs

    private val _screenMode = MutableStateFlow(ScreenMode.HOME_CANVAS)
    val screenMode: StateFlow<ScreenMode> = _screenMode.asStateFlow()

    private val _activeCardId = MutableStateFlow<String?>(null)
    val activeCardId: StateFlow<String?> = _activeCardId.asStateFlow()

    private val _splitState = MutableStateFlow<SplitState?>(null)
    val splitState: StateFlow<SplitState?> = _splitState.asStateFlow()

    private val _overlay = MutableStateFlow<ActiveOverlay>(ActiveOverlay.None)
    val overlay: StateFlow<ActiveOverlay> = _overlay.asStateFlow()

    private val _runtimeStates = MutableStateFlow<Map<String, CardRuntimeState>>(emptyMap())
    val runtimeStates: StateFlow<Map<String, CardRuntimeState>> = _runtimeStates.asStateFlow()

    private val _isWheelOpen = MutableStateFlow(false)
    val isWheelOpen: StateFlow<Boolean> = _isWheelOpen.asStateFlow()

    private val _domainPill = MutableStateFlow<DomainPillState?>(null)
    val domainPill: StateFlow<DomainPillState?> = _domainPill.asStateFlow()

    private val _undoBanner = MutableStateFlow<UndoBannerState?>(null)
    val undoBanner: StateFlow<UndoBannerState?> = _undoBanner.asStateFlow()

    private val _statusToast = MutableStateFlow<String?>(null)
    val statusToast: StateFlow<String?> = _statusToast.asStateFlow()

    private val _externalAppRequest = MutableStateFlow<ExternalAppRequest?>(null)
    val externalAppRequest: StateFlow<ExternalAppRequest?> = _externalAppRequest.asStateFlow()

    private val _canvasDropPrompt = MutableStateFlow<CanvasDropPrompt?>(null)
    val canvasDropPrompt: StateFlow<CanvasDropPrompt?> = _canvasDropPrompt.asStateFlow()

    private val _nowMs = MutableStateFlow(System.currentTimeMillis())
    val nowMs: StateFlow<Long> = _nowMs.asStateFlow()

    private var onDestroyCardWebView: ((String, Boolean) -> Unit)? = null

    init {
        // Show gesture guide automatically on first launch
        if (!prefs.value.hasSeenGuide) {
            _overlay.value = ActiveOverlay.GestureGuide
        }
        startExpiryTicker()
    }

    fun attachWebViewDestroyer(destroyer: (cardId: String, deleteState: Boolean) -> Unit) {
        onDestroyCardWebView = destroyer
    }

    private fun startExpiryTicker() {
        viewModelScope.launch {
            while (true) {
                delay(1000L)
                val now = System.currentTimeMillis()
                _nowMs.value = now
                pruneExpiredUnkeptCards(now)
            }
        }
    }

    private suspend fun pruneExpiredUnkeptCards(now: Long) {
        val activeIds = currentForegroundCardIds()
        val expired = cards.value.filter { card ->
            !card.isKept &&
                card.id !in activeIds &&
                card.backgroundSince != null &&
                (now - card.backgroundSince) >= EXPIRY_DURATION_MS
        }
        if (expired.isEmpty()) return

        expired.forEach { card ->
            onDestroyCardWebView?.invoke(card.id, true)
            repository.deleteCard(card.id)
            _runtimeStates.update { it - card.id }
        }
        val latest = expired.last()
        showUndo("Expired: ${latest.title.ifBlank { UrlUtils.displayDomain(latest.url) }}", latest)
    }

    fun currentForegroundCardIds(): Set<String> {
        if (_screenMode.value != ScreenMode.BROWSE) return emptySet()
        val split = _splitState.value
        if (split != null) return setOf(split.primaryCardId, split.secondaryCardId)
        return _activeCardId.value?.let { setOf(it) } ?: emptySet()
    }

    fun focusedCard(): CardEntity? {
        val id = _splitState.value?.focusedCardId ?: _activeCardId.value ?: return null
        return cards.value.firstOrNull { it.id == id }
    }

    fun getCardById(cardId: String?): CardEntity? {
        if (cardId == null) return null
        return cards.value.firstOrNull { it.id == cardId }
    }

    fun isAdBlockActiveForUrl(url: String?): Boolean {
        val host = UrlUtils.extractHost(url)
        return AdBlocker.isAdBlockEnabledForHost(host, prefs.value.globalAdBlockEnabled, siteSettings.value)
    }

    // ---- Navigation & Screen Transitions ----

    fun openHomeCanvas() {
        markForegroundCardsBackground()
        _screenMode.value = ScreenMode.HOME_CANVAS
        _isWheelOpen.value = false
    }

    fun openCardStack() {
        markForegroundCardsBackground()
        _screenMode.value = ScreenMode.CARD_STACK
        _isWheelOpen.value = false
    }

    fun openCard(cardId: String) {
        val target = cards.value.firstOrNull { it.id == cardId } ?: return
        val previous = currentForegroundCardIds()
        _splitState.value = null
        _activeCardId.value = cardId
        _screenMode.value = ScreenMode.BROWSE
        _overlay.value = ActiveOverlay.None
        _isWheelOpen.value = false

        viewModelScope.launch {
            val now = System.currentTimeMillis()
            previous.filter { it != cardId }.forEach { oldId ->
                repository.getCardById(oldId)?.let { oldCard ->
                    if (oldCard.backgroundSince == null) {
                        repository.upsertCard(oldCard.copy(backgroundSince = now))
                    }
                }
            }
            repository.upsertCard(target.copy(lastActiveAt = now, backgroundSince = null))
        }
        flashDomainPill(target.url)
    }

    fun openSplitScreen(primaryId: String, secondaryId: String) {
        if (primaryId == secondaryId) {
            openCard(primaryId)
            return
        }
        val first = cards.value.firstOrNull { it.id == primaryId } ?: return
        val second = cards.value.firstOrNull { it.id == secondaryId } ?: return
        _canvasDropPrompt.value = null
        _splitState.value = SplitState(primaryCardId = primaryId, secondaryCardId = secondaryId, focusedSlot = 0, ratio = 0.5f)
        _activeCardId.value = primaryId
        _screenMode.value = ScreenMode.BROWSE
        _overlay.value = ActiveOverlay.None
        _isWheelOpen.value = false

        val now = System.currentTimeMillis()
        viewModelScope.launch {
            repository.upsertCard(first.copy(lastActiveAt = now, backgroundSince = null))
            repository.upsertCard(second.copy(lastActiveAt = now, backgroundSince = null))
        }
        flashDomainPill(first.url)
    }

    fun focusSplitSlot(slot: Int) {
        val current = _splitState.value ?: return
        val clamped = slot.coerceIn(0, 1)
        if (current.focusedSlot == clamped) return
        _splitState.value = current.copy(focusedSlot = clamped)
        val cardId = if (clamped == 0) current.primaryCardId else current.secondaryCardId
        _activeCardId.value = cardId
        getCardById(cardId)?.let { flashDomainPill(it.url) }
    }

    fun updateSplitRatio(newRatio: Float) {
        val current = _splitState.value ?: return
        _splitState.value = current.copy(ratio = newRatio.coerceIn(0.24f, 0.76f))
    }

    fun swapSplitPanes() {
        val current = _splitState.value ?: return
        _splitState.value = current.copy(
            primaryCardId = current.secondaryCardId,
            secondaryCardId = current.primaryCardId,
            focusedSlot = if (current.focusedSlot == 0) 1 else 0
        )
    }

    fun exitSplitScreen(keepFocusedCard: Boolean = true) {
        val current = _splitState.value ?: return
        val keepId = current.focusedCardId
        val otherId = if (current.focusedSlot == 0) current.secondaryCardId else current.primaryCardId
        _splitState.value = null
        val now = System.currentTimeMillis()
        viewModelScope.launch {
            repository.getCardById(otherId)?.let { other ->
                repository.upsertCard(other.copy(backgroundSince = now))
            }
        }
        if (keepFocusedCard) {
            _activeCardId.value = keepId
            _screenMode.value = ScreenMode.BROWSE
        } else {
            _screenMode.value = ScreenMode.CARD_STACK
        }
    }

    private fun markForegroundCardsBackground() {
        val fg = currentForegroundCardIds()
        if (fg.isEmpty()) return
        val now = System.currentTimeMillis()
        viewModelScope.launch {
            fg.forEach { id ->
                repository.getCardById(id)?.let { card ->
                    repository.upsertCard(card.copy(backgroundSince = now))
                }
            }
        }
    }

    fun onAppPaused() {
        markForegroundCardsBackground()
    }

    fun onAppResumed() {
        val now = System.currentTimeMillis()
        _nowMs.value = now
        val fg = currentForegroundCardIds()
        if (fg.isNotEmpty()) {
            viewModelScope.launch {
                fg.forEach { id ->
                    repository.getCardById(id)?.let { card ->
                        repository.upsertCard(card.copy(lastActiveAt = now, backgroundSince = null))
                    }
                }
            }
        }
    }

    // ---- Card Creation, Keep, Discard, Undo, Purpose ----

    fun submitSearch(rawInput: String, purpose: String, openInNewCard: Boolean) {
        val url = UrlUtils.normalizeUserInput(rawInput)
        val cleanPurpose = purpose.trim().take(120)
        _overlay.value = ActiveOverlay.None

        val focused = focusedCard()
        if (!openInNewCard && _screenMode.value == ScreenMode.BROWSE && focused != null) {
            viewModelScope.launch {
                val updated = focused.copy(
                    url = url,
                    title = UrlUtils.displayDomain(url),
                    purpose = cleanPurpose.ifEmpty { focused.purpose },
                    lastActiveAt = System.currentTimeMillis(),
                    backgroundSince = null
                )
                repository.upsertCard(updated)
            }
            flashDomainPill(url)
            // Caller (MainActivity) will load URL in live WebView
        } else {
            createAndOpenCard(url, cleanPurpose)
        }
    }

    fun createAndOpenCard(url: String, purpose: String = "", title: String = ""): CardEntity {
        val safeUrl = if (UrlUtils.isSafeHttpUrl(url)) url else UrlUtils.normalizeUserInput(url)
        val now = System.currentTimeMillis()
        val maxSort = cards.value.maxOfOrNull { it.sortOrder } ?: 0
        val count = cards.value.count { it.isKept }
        val card = CardEntity(
            id = UUID.randomUUID().toString(),
            url = safeUrl,
            title = title.ifBlank { UrlUtils.displayDomain(safeUrl) },
            purpose = purpose.trim().take(120),
            isKept = false,
            canvasX = 0.06f + ((count % 3) * 0.14f),
            canvasY = 0.14f + ((count / 3) % 4) * 0.16f,
            createdAt = now,
            lastActiveAt = now,
            backgroundSince = null,
            sortOrder = maxSort + 1
        )
        val prevFg = currentForegroundCardIds()
        _splitState.value = null
        _activeCardId.value = card.id
        _screenMode.value = ScreenMode.BROWSE
        _overlay.value = ActiveOverlay.None
        _isWheelOpen.value = false

        viewModelScope.launch {
            prevFg.forEach { oldId ->
                repository.getCardById(oldId)?.let { oldCard ->
                    repository.upsertCard(oldCard.copy(backgroundSince = now))
                }
            }
            repository.upsertCard(card)
        }
        flashDomainPill(safeUrl)
        return card
    }

    fun keepCard(cardId: String) {
        viewModelScope.launch {
            val card = repository.getCardById(cardId) ?: return@launch
            val keptCount = cards.value.count { it.isKept }
            val updated = card.copy(
                isKept = true,
                backgroundSince = null,
                canvasX = if (card.isKept) card.canvasX else (0.06f + (keptCount % 2) * 0.44f).coerceIn(0.04f, 0.56f),
                canvasY = if (card.isKept) card.canvasY else (0.12f + ((keptCount / 2) % 4) * 0.19f).coerceIn(0.08f, 0.72f)
            )
            repository.upsertCard(updated)
            showToast("Kept on canvas")
        }
    }

    fun unkeepCard(cardId: String) {
        viewModelScope.launch {
            val card = repository.getCardById(cardId) ?: return@launch
            repository.upsertCard(
                card.copy(
                    isKept = false,
                    groupId = null,
                    backgroundSince = System.currentTimeMillis()
                )
            )
            showToast("Moved back to 30m stack")
        }
    }

    fun toggleBookmarkForFocused() {
        val card = focusedCard() ?: return
        viewModelScope.launch {
            val nowBookmarked = !card.isBookmarked
            repository.upsertCard(card.copy(isBookmarked = nowBookmarked))
            if (nowBookmarked) {
                repository.upsertBookmark(
                    BookmarkEntity(
                        url = card.url,
                        title = card.title.ifBlank { UrlUtils.displayDomain(card.url) }
                    )
                )
                showToast("Saved & bookmarked")
            } else {
                repository.deleteBookmark(card.url)
                showToast("Bookmark removed")
            }
        }
    }

    fun keepAndBookmarkFocused() {
        val card = focusedCard()
        if (card == null) {
            showToast("Open a page to save it")
            return
        }
        viewModelScope.launch {
            val keptCount = cards.value.count { it.isKept }
            repository.upsertCard(
                card.copy(
                    isKept = true,
                    isBookmarked = true,
                    backgroundSince = null,
                    canvasX = if (card.isKept) card.canvasX else (0.06f + (keptCount % 2) * 0.44f).coerceIn(0.04f, 0.56f),
                    canvasY = if (card.isKept) card.canvasY else (0.12f + ((keptCount / 2) % 4) * 0.19f).coerceIn(0.08f, 0.72f)
                )
            )
            repository.upsertBookmark(
                BookmarkEntity(
                    url = card.url,
                    title = card.title.ifBlank { UrlUtils.displayDomain(card.url) }
                )
            )
            showToast("Kept on canvas & bookmarked")
        }
    }

    fun discardCard(cardId: String) {
        val card = cards.value.firstOrNull { it.id == cardId } ?: return
        if (_activeCardId.value == cardId) {
            _activeCardId.value = null
        }
        if (_splitState.value?.contains(cardId) == true) {
            _splitState.value = null
        }
        onDestroyCardWebView?.invoke(cardId, true)
        viewModelScope.launch {
            repository.deleteCard(cardId)
            _runtimeStates.update { it - cardId }
            showUndo("Discarded ${card.title.ifBlank { UrlUtils.displayDomain(card.url) }}", card)
        }
    }

    fun undoDiscard() {
        val banner = _undoBanner.value ?: return
        _undoBanner.value = null
        viewModelScope.launch {
            val restored = banner.discardedCard.copy(
                backgroundSince = if (banner.discardedCard.isKept) null else System.currentTimeMillis()
            )
            repository.upsertCard(restored)
            showToast("Card restored")
        }
    }

    fun dismissUndo() {
        _undoBanner.value = null
    }

    private fun showUndo(message: String, card: CardEntity) {
        val token = System.currentTimeMillis()
        _undoBanner.value = UndoBannerState(message = message, discardedCard = card, token = token)
        viewModelScope.launch {
            delay(6000L)
            if (_undoBanner.value?.token == token) {
                _undoBanner.value = null
            }
        }
    }

    fun updateCardPurpose(cardId: String, newPurpose: String) {
        viewModelScope.launch {
            val card = repository.getCardById(cardId) ?: return@launch
            repository.upsertCard(card.copy(purpose = newPurpose.trim().take(120)))
            _overlay.value = ActiveOverlay.None
            showToast("Purpose updated")
        }
    }

    fun moveCardOnCanvas(cardId: String, xFraction: Float, yFraction: Float) {
        viewModelScope.launch {
            val card = repository.getCardById(cardId) ?: return@launch
            repository.upsertCard(
                card.copy(
                    canvasX = xFraction.coerceIn(0.02f, 0.62f),
                    canvasY = yFraction.coerceIn(0.04f, 0.82f)
                )
            )
        }
    }

    // ---- Groups on Home Canvas ----

    fun promptCanvasCardDrop(draggedCardId: String, targetCardId: String) {
        if (draggedCardId == targetCardId) return
        _canvasDropPrompt.value = CanvasDropPrompt(draggedCardId, targetCardId)
    }

    fun dismissCanvasDropPrompt() {
        _canvasDropPrompt.value = null
    }

    fun groupTwoCards(cardAId: String, cardBId: String, groupName: String = "Cluster") {
        _canvasDropPrompt.value = null
        viewModelScope.launch {
            val cardA = repository.getCardById(cardAId) ?: return@launch
            val cardB = repository.getCardById(cardBId) ?: return@launch
            val existingGroupId = cardB.groupId ?: cardA.groupId
            val targetGroupId = if (existingGroupId != null) {
                existingGroupId
            } else {
                val colorIdx = groups.value.size % 5
                val group = GroupEntity(
                    id = UUID.randomUUID().toString(),
                    name = groupName,
                    colorIndex = colorIdx,
                    canvasX = minOf(cardA.canvasX, cardB.canvasX),
                    canvasY = minOf(cardA.canvasY, cardB.canvasY)
                )
                repository.upsertGroup(group)
                group.id
            }
            repository.upsertCard(cardA.copy(isKept = true, groupId = targetGroupId, backgroundSince = null))
            repository.upsertCard(cardB.copy(isKept = true, groupId = targetGroupId, backgroundSince = null))
            showToast("Grouped cards together")
        }
    }

    fun assignCardToGroup(cardId: String, groupId: String?) {
        viewModelScope.launch {
            val card = repository.getCardById(cardId) ?: return@launch
            repository.upsertCard(card.copy(groupId = groupId))
            _overlay.value = ActiveOverlay.None
            showToast(if (groupId == null) "Removed from group" else "Moved to group")
        }
    }

    fun saveGroup(existingId: String?, name: String, colorIndex: Int, assignCardId: String?) {
        val cleanName = name.trim().ifBlank { "Group" }.take(32)
        viewModelScope.launch {
            val id = existingId ?: UUID.randomUUID().toString()
            val existing = groups.value.firstOrNull { it.id == id }
            repository.upsertGroup(
                GroupEntity(
                    id = id,
                    name = cleanName,
                    colorIndex = colorIndex,
                    canvasX = existing?.canvasX ?: 0.06f,
                    canvasY = existing?.canvasY ?: 0.14f,
                    createdAt = existing?.createdAt ?: System.currentTimeMillis()
                )
            )
            if (assignCardId != null) {
                repository.getCardById(assignCardId)?.let { card ->
                    repository.upsertCard(card.copy(groupId = id))
                }
            }
            _overlay.value = ActiveOverlay.None
        }
    }

    fun deleteGroup(groupId: String) {
        viewModelScope.launch {
            cards.value.filter { it.groupId == groupId }.forEach { card ->
                repository.upsertCard(card.copy(groupId = null))
            }
            repository.deleteGroup(groupId)
            _overlay.value = ActiveOverlay.None
            showToast("Group removed")
        }
    }

    // ---- Linked Notes from Selected Text ----

    fun openNewNoteFromSelection(selectedText: String) {
        val card = focusedCard()
        _overlay.value = ActiveOverlay.NoteEditor(
            NoteDraft(
                text = selectedText.take(1200),
                sourceUrl = card?.url.orEmpty(),
                sourceTitle = card?.title?.ifBlank { UrlUtils.displayDomain(card.url) }.orEmpty(),
                sourceCardId = card?.id
            )
        )
    }

    fun openEditNote(note: NoteEntity) {
        _overlay.value = ActiveOverlay.NoteEditor(
            NoteDraft(
                existingNoteId = note.id,
                text = note.text,
                sourceUrl = note.sourceUrl,
                sourceTitle = note.sourceTitle,
                sourceCardId = note.sourceCardId
            )
        )
    }

    fun saveNote(draft: NoteDraft, tintIndex: Int) {
        val cleanText = draft.text.trim().take(1200)
        if (cleanText.isEmpty()) return
        viewModelScope.launch {
            val existing = draft.existingNoteId?.let { id -> notes.value.firstOrNull { it.id == id } }
            val idx = notes.value.size
            val note = NoteEntity(
                id = existing?.id ?: UUID.randomUUID().toString(),
                text = cleanText,
                sourceUrl = draft.sourceUrl,
                sourceTitle = draft.sourceTitle.ifBlank { UrlUtils.displayDomain(draft.sourceUrl) },
                sourceCardId = draft.sourceCardId,
                canvasX = existing?.canvasX ?: (0.08f + (idx % 2) * 0.36f).coerceIn(0.04f, 0.56f),
                canvasY = existing?.canvasY ?: (0.46f + ((idx / 2) % 3) * 0.16f).coerceIn(0.10f, 0.78f),
                tintIndex = tintIndex,
                createdAt = existing?.createdAt ?: System.currentTimeMillis()
            )
            repository.upsertNote(note)
            _overlay.value = ActiveOverlay.None
            showToast("Note pinned to canvas")
        }
    }

    fun moveNoteOnCanvas(noteId: String, xFraction: Float, yFraction: Float) {
        viewModelScope.launch {
            val note = notes.value.firstOrNull { it.id == noteId } ?: return@launch
            repository.upsertNote(
                note.copy(
                    canvasX = xFraction.coerceIn(0.02f, 0.60f),
                    canvasY = yFraction.coerceIn(0.04f, 0.82f)
                )
            )
        }
    }

    fun deleteNote(noteId: String) {
        viewModelScope.launch {
            repository.deleteNote(noteId)
            if (_overlay.value is ActiveOverlay.NoteEditor) {
                _overlay.value = ActiveOverlay.None
            }
            showToast("Note deleted")
        }
    }

    fun openNoteSource(note: NoteEntity) {
        val linkedCard = note.sourceCardId?.let { id -> cards.value.firstOrNull { it.id == id } }
        if (linkedCard != null) {
            openCard(linkedCard.id)
        } else if (UrlUtils.isSafeHttpUrl(note.sourceUrl)) {
            createAndOpenCard(note.sourceUrl, purpose = "From note", title = note.sourceTitle)
        }
    }

    // ---- WebView Runtime Callbacks ----

    fun onPageStarted(cardId: String, url: String) {
        _runtimeStates.update { map ->
            val current = map[cardId] ?: CardRuntimeState()
            map + (cardId to current.copy(isLoading = true, progress = 12, error = null, crashed = false, googleSignInUrl = null))
        }
        viewModelScope.launch {
            repository.getCardById(cardId)?.let { card ->
                if (card.url != url) {
                    repository.upsertCard(card.copy(url = url, lastActiveAt = System.currentTimeMillis()))
                }
            }
        }
        if (focusedCard()?.id == cardId) {
            flashDomainPill(url)
        }
    }

    fun onPageFinished(cardId: String, url: String, title: String) {
        _runtimeStates.update { map ->
            val current = map[cardId] ?: CardRuntimeState()
            map + (cardId to current.copy(isLoading = false, progress = 100))
        }
        val cleanTitle = title.trim().ifBlank { UrlUtils.displayDomain(url) }
        viewModelScope.launch {
            repository.getCardById(cardId)?.let { card ->
                repository.upsertCard(card.copy(url = url, title = cleanTitle, lastActiveAt = System.currentTimeMillis()))
            }
            repository.addHistory(url, cleanTitle)
        }
        if (focusedCard()?.id == cardId) {
            flashDomainPill(url)
        }
    }

    fun onTitleChanged(cardId: String, title: String) {
        viewModelScope.launch {
            repository.getCardById(cardId)?.let { card ->
                if (card.title != title) {
                    repository.upsertCard(card.copy(title = title.take(160)))
                }
            }
        }
    }

    fun onProgressChanged(cardId: String, progress: Int) {
        _runtimeStates.update { map ->
            val current = map[cardId] ?: CardRuntimeState()
            map + (cardId to current.copy(progress = progress, isLoading = progress in 1..99))
        }
    }

    fun onHistoryStateChanged(cardId: String, canGoBack: Boolean, canGoForward: Boolean) {
        _runtimeStates.update { map ->
            val current = map[cardId] ?: CardRuntimeState()
            map + (cardId to current.copy(canGoBack = canGoBack, canGoForward = canGoForward))
        }
    }

    fun onPageError(cardId: String, error: PageErrorInfo) {
        _runtimeStates.update { map ->
            val current = map[cardId] ?: CardRuntimeState()
            map + (cardId to current.copy(isLoading = false, error = error))
        }
        if ((error.isSslError || error.isSafeBrowsing) && focusedCard()?.id == cardId) {
            _domainPill.update { pill ->
                pill?.copy(isSecure = false)
            }
        }
    }

    fun onErrorCleared(cardId: String) {
        _runtimeStates.update { map ->
            val current = map[cardId] ?: CardRuntimeState()
            map + (cardId to current.copy(error = null, crashed = false))
        }
    }

    fun onPopupBlocked(cardId: String) {
        _runtimeStates.update { map ->
            val current = map[cardId] ?: CardRuntimeState()
            map + (cardId to current.copy(popupBlockedCount = current.popupBlockedCount + 1))
        }
        showToast("Popup blocked")
    }

    fun onAdBlocked(cardId: String) {
        _runtimeStates.update { map ->
            val current = map[cardId] ?: CardRuntimeState()
            map + (cardId to current.copy(adBlockedCount = current.adBlockedCount + 1))
        }
        if (focusedCard()?.id == cardId) {
            _domainPill.update { pill ->
                pill?.copy(adBlockedCount = (_runtimeStates.value[cardId]?.adBlockedCount ?: 0))
            }
        }
    }

    fun onGoogleSignInDetected(cardId: String, url: String) {
        _runtimeStates.update { map ->
            val current = map[cardId] ?: CardRuntimeState()
            map + (cardId to current.copy(googleSignInUrl = url))
        }
    }

    fun dismissGoogleSignInBanner(cardId: String) {
        _runtimeStates.update { map ->
            val current = map[cardId] ?: CardRuntimeState()
            map + (cardId to current.copy(googleSignInUrl = null))
        }
    }

    fun onRendererCrashed(cardId: String) {
        _runtimeStates.update { map ->
            val current = map[cardId] ?: CardRuntimeState()
            map + (cardId to current.copy(isLoading = false, crashed = true))
        }
        showToast("Page crashed — safely recovered")
    }

    fun requestExternalApp(cardId: String, scheme: String, rawUri: String, sourceDomain: String) {
        _externalAppRequest.value = ExternalAppRequest(cardId, scheme, rawUri, sourceDomain)
    }

    fun dismissExternalAppRequest() {
        _externalAppRequest.value = null
    }

    // ---- Domain Pill & Wheel ----

    fun setWheelOpen(open: Boolean) {
        _isWheelOpen.value = open
        if (open) {
            focusedCard()?.let { card ->
                _domainPill.value = DomainPillState(
                    domain = UrlUtils.displayDomain(card.url),
                    fullUrl = card.url,
                    isSecure = UrlUtils.isSecureUrl(card.url),
                    isAdBlockActive = isAdBlockActiveForUrl(card.url),
                    adBlockedCount = _runtimeStates.value[card.id]?.adBlockedCount ?: 0,
                    visibleUntilMs = Long.MAX_VALUE
                )
            }
        } else {
            _domainPill.update { pill ->
                if (pill == null) null else pill.copy(visibleUntilMs = System.currentTimeMillis() + 1800L)
            }
        }
    }

    fun flashDomainPill(url: String, durationMs: Long = 2600L) {
        if (url.isBlank()) return
        val cardId = focusedCard()?.id
        val state = DomainPillState(
            domain = UrlUtils.displayDomain(url),
            fullUrl = url,
            isSecure = UrlUtils.isSecureUrl(url),
            isAdBlockActive = isAdBlockActiveForUrl(url),
            adBlockedCount = cardId?.let { _runtimeStates.value[it]?.adBlockedCount } ?: 0,
            visibleUntilMs = if (_isWheelOpen.value) Long.MAX_VALUE else System.currentTimeMillis() + durationMs
        )
        _domainPill.value = state
        if (!_isWheelOpen.value) {
            val hideAt = state.visibleUntilMs
            viewModelScope.launch {
                delay(durationMs + 100L)
                if (!_isWheelOpen.value && (_domainPill.value?.visibleUntilMs ?: 0L) <= hideAt) {
                    _domainPill.value = null
                }
            }
        }
    }

    // ---- Settings, Ad-Block, Night Mode, History, Bookmarks ----

    fun openOverlay(newOverlay: ActiveOverlay) {
        _isWheelOpen.value = false
        _overlay.value = newOverlay
    }

    fun closeOverlay() {
        _overlay.value = ActiveOverlay.None
    }

    fun markGuideSeen() {
        repository.markGuideSeen(true)
        if (_overlay.value is ActiveOverlay.GestureGuide) {
            _overlay.value = ActiveOverlay.None
        }
    }

    fun setOrbPosition(onRight: Boolean, yFraction: Float) {
        repository.setOrbPosition(onRight, yFraction)
    }

    fun toggleNightMode(enabled: Boolean) {
        repository.setNightMode(enabled)
    }

    fun setNightDimIntensity(intensity: Float) {
        repository.setNightDimIntensity(intensity)
    }

    fun toggleGlobalAdBlock(enabled: Boolean) {
        repository.setGlobalAdBlock(enabled)
        focusedCard()?.let { flashDomainPill(it.url, 2200L) }
    }

    fun toggleSiteAdBlock(host: String, enabled: Boolean) {
        val clean = host.trim().lowercase(Locale.US)
        if (clean.isEmpty()) return
        viewModelScope.launch {
            repository.setSiteAdBlock(clean, enabled)
            showToast(if (enabled) "Ad block ON for $clean" else "Ad block OFF for $clean")
            focusedCard()?.let { flashDomainPill(it.url, 2400L) }
        }
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch { repository.deleteHistoryItem(id) }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.clearHistory()
            showToast("History cleared")
        }
    }

    fun deleteBookmark(url: String) {
        viewModelScope.launch {
            repository.deleteBookmark(url)
            cards.value.filter { it.url == url && it.isBookmarked }.forEach { card ->
                repository.upsertCard(card.copy(isBookmarked = false))
            }
        }
    }

    fun clearBrowsingData(
        selection: ClearDataSelection,
        clearLiveCaches: () -> Unit,
        clearSavedStates: () -> Unit = {}
    ) {
        viewModelScope.launch {
            if (selection.clearHistory) {
                repository.clearHistory()
                clearSavedStates()
            }
            if (selection.clearCookiesAndStorage) {
                runCatching {
                    val cm = CookieManager.getInstance()
                    cm.removeAllCookies(null)
                    cm.removeSessionCookies(null)
                    cm.flush()
                    WebStorage.getInstance().deleteAllData()
                    WebViewDatabase.getInstance(getApplication()).clearHttpAuthUsernamePassword()
                }
                clearSavedStates()
            }
            if (selection.clearCache) {
                clearLiveCaches()
            }
            if (selection.clearUnkeptCards) {
                cards.value.filter { !it.isKept }.forEach { card ->
                    onDestroyCardWebView?.invoke(card.id, true)
                    repository.deleteCard(card.id)
                }
                if (_activeCardId.value != null && cards.value.none { it.id == _activeCardId.value }) {
                    _activeCardId.value = null
                    _screenMode.value = ScreenMode.HOME_CANVAS
                }
            }
            _overlay.value = ActiveOverlay.None
            showToast("Selected browsing data cleared")
        }
    }

    // ---- Backup & Restore ----

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            val result = BackupManager.exportToUri(getApplication(), uri, repository)
            result.onSuccess { s ->
                showToast("Backed up ${s.cardsCount} cards, ${s.bookmarksCount} bookmarks, ${s.historyCount} history")
            }.onFailure { err ->
                showToast("Backup failed: ${err.message ?: "error"}")
            }
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            val result = BackupManager.importFromUri(getApplication(), uri, repository)
            result.onSuccess { s ->
                showToast("Restored ${s.cardsCount} cards, ${s.bookmarksCount} bookmarks, ${s.historyCount} history")
            }.onFailure { err ->
                showToast("Restore failed: ${err.message ?: "invalid file"}")
            }
        }
    }

    fun showToast(message: String) {
        _statusToast.value = message
        viewModelScope.launch {
            delay(2800L)
            if (_statusToast.value == message) {
                _statusToast.value = null
            }
        }
    }

    fun remainingFractionFor(card: CardEntity, now: Long): Float {
        if (card.isKept) return 1f
        val bgSince = card.backgroundSince ?: return 1f
        val elapsed = (now - bgSince).coerceAtLeast(0L)
        return (1f - (elapsed.toFloat() / EXPIRY_DURATION_MS.toFloat())).coerceIn(0f, 1f)
    }

    fun remainingLabelFor(card: CardEntity, now: Long): String {
        if (card.isKept) return "KEPT"
        val bgSince = card.backgroundSince ?: return "ACTIVE"
        val remainingMs = (EXPIRY_DURATION_MS - (now - bgSince)).coerceAtLeast(0L)
        val totalSec = remainingMs / 1000L
        val mins = totalSec / 60L
        val secs = totalSec % 60L
        return String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}
