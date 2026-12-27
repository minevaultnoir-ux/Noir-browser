package com.example.ui.state

import com.example.browser.PageErrorInfo
import com.example.data.CardEntity

enum class ScreenMode {
    HOME_CANVAS,
    CARD_STACK,
    BROWSE
}

enum class WheelAction(val label: String) {
    BACK("Back"),
    FORWARD("Forward"),
    RELOAD("Reload"),
    SEARCH("Search"),
    CARDS("Cards"),
    SAVE("Save"),
    SHARE("Share"),
    SETTINGS("Settings")
}

data class SplitState(
    val primaryCardId: String,
    val secondaryCardId: String,
    val focusedSlot: Int = 0, // 0 = top, 1 = bottom
    val ratio: Float = 0.5f
) {
    val focusedCardId: String
        get() = if (focusedSlot == 0) primaryCardId else secondaryCardId

    fun contains(cardId: String): Boolean =
        primaryCardId == cardId || secondaryCardId == cardId
}

data class CardRuntimeState(
    val isLoading: Boolean = false,
    val progress: Int = 0,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val error: PageErrorInfo? = null,
    val crashed: Boolean = false,
    val adBlockedCount: Int = 0,
    val popupBlockedCount: Int = 0,
    val googleSignInUrl: String? = null
)

data class UndoBannerState(
    val message: String,
    val discardedCard: CardEntity,
    val token: Long = System.currentTimeMillis()
)

data class DomainPillState(
    val domain: String,
    val fullUrl: String,
    val isSecure: Boolean,
    val isAdBlockActive: Boolean,
    val adBlockedCount: Int = 0,
    val visibleUntilMs: Long = 0L
)

data class ExternalAppRequest(
    val cardId: String,
    val scheme: String,
    val rawUri: String,
    val sourceDomain: String
)

data class NoteDraft(
    val existingNoteId: String? = null,
    val text: String,
    val sourceUrl: String,
    val sourceTitle: String,
    val sourceCardId: String?
)

data class CanvasDropPrompt(
    val draggedCardId: String,
    val targetCardId: String
)

data class ClearDataSelection(
    val clearHistory: Boolean = true,
    val clearCookiesAndStorage: Boolean = true,
    val clearCache: Boolean = true,
    val clearUnkeptCards: Boolean = false
)

sealed class ActiveOverlay {
    data object None : ActiveOverlay()
    data class Search(val defaultNewCard: Boolean = true) : ActiveOverlay()
    data object Settings : ActiveOverlay()
    data class History(val initialTab: Int = 0) : ActiveOverlay() // 0 = history, 1 = bookmarks
    data class NoteEditor(val draft: NoteDraft) : ActiveOverlay()
    data object GestureGuide : ActiveOverlay()
    data object ClearData : ActiveOverlay()
    data class ManageGroup(val groupId: String? = null, val cardToAssign: String? = null) : ActiveOverlay()
    data class EditPurpose(val card: CardEntity) : ActiveOverlay()
}
