package com.example

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.ActionMode
import android.view.View
import android.view.ViewGroup
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.browser.BrowserActionMode
import com.example.browser.PageErrorInfo
import com.example.browser.SafeWebViewFactory
import com.example.browser.WebViewCallbacks
import com.example.browser.WebViewPool
import com.example.data.UrlUtils
import com.example.ui.components.BrowseScreen
import com.example.ui.components.CardStackScreen
import com.example.ui.components.ClearBrowsingDataDialog
import com.example.ui.components.EditPurposeDialog
import com.example.ui.components.ExternalAppConfirmDialog
import com.example.ui.components.FloatingDomainPill
import com.example.ui.components.FloatingRadialOrb
import com.example.ui.components.GestureGuideOverlay
import com.example.ui.components.HistoryAndBookmarksSheet
import com.example.ui.components.HomeCanvasScreen
import com.example.ui.components.ManageGroupDialog
import com.example.ui.components.NightModeWarmOverlay
import com.example.ui.components.NocturneCanvasBackdrop
import com.example.ui.components.NoteComposerSheet
import com.example.ui.components.SearchOverlay
import com.example.ui.components.SettingsSheet
import com.example.ui.state.ActiveOverlay
import com.example.ui.state.BrowserViewModel
import com.example.ui.state.CardRuntimeState
import com.example.ui.state.ScreenMode
import com.example.ui.state.WheelAction
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.NocturneTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity(), WebViewCallbacks {

    private val viewModel: BrowserViewModel by viewModels()
    private lateinit var webViewPool: WebViewPool

    private var fileUploadCallback: ValueCallback<Array<Uri>>? = null
    private var fullscreenView by mutableStateOf<View?>(null)
    private var fullscreenCallback: WebChromeClient.CustomViewCallback? = null

    private val fileChooserLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val callback = fileUploadCallback
        fileUploadCallback = null
        if (callback == null) return@registerForActivityResult
        val uris = if (result.resultCode == Activity.RESULT_OK) {
            WebChromeClient.FileChooserParams.parseResult(result.resultCode, result.data)
        } else {
            null
        }
        callback.onReceiveValue(uris)
    }

    private val exportBackupLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) viewModel.exportBackup(uri)
    }

    private val importBackupLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importBackup(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WebView.setWebContentsDebuggingEnabled(false)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }

        webViewPool = WebViewPool(this) { cardId, savedState, fallbackUrl ->
            SafeWebViewFactory.create(
                context = this,
                cardId = cardId,
                savedState = savedState,
                fallbackUrl = fallbackUrl,
                callbacks = this
            )
        }

        viewModel.attachWebViewDestroyer { cardId, deleteState ->
            webViewPool.removeAndDestroy(cardId, deleteState)
        }

        handleIncomingIntent(intent)

        setContent {
            NocturneRoot()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_VIEW) {
            val raw = intent.dataString?.let { UrlUtils.stripControlChars(it).trim() }
            if (!raw.isNullOrBlank() && UrlUtils.isSafeHttpUrl(raw)) {
                viewModel.createAndOpenCard(raw)
            }
        }
    }

    override fun onActionModeStarted(mode: ActionMode?) {
        super.onActionModeStarted(mode)
        if (mode != null && viewModel.screenMode.value == ScreenMode.BROWSE) {
            BrowserActionMode.attachSaveAsNoteAction(
                mode = mode,
                getActiveWebView = {
                    val cardId = viewModel.focusedCard()?.id
                    if (cardId != null) webViewPool.peek(cardId) else null
                },
                onTextCaptured = { selected ->
                    runOnUiThread {
                        viewModel.openNewNoteFromSelection(selected)
                    }
                }
            )
        }
    }

    override fun onPause() {
        super.onPause()
        webViewPool.saveAllStates()
        viewModel.onAppPaused()
    }

    override fun onResume() {
        super.onResume()
        viewModel.onAppResumed()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= TRIM_MEMORY_RUNNING_LOW) {
            webViewPool.onTrimMemory()
        }
    }

    override fun onDestroy() {
        hideFullscreenInternal()
        fileUploadCallback?.onReceiveValue(null)
        fileUploadCallback = null
        webViewPool.destroyAll()
        super.onDestroy()
    }

    @Composable
    private fun NocturneRoot() {
        val prefs by viewModel.prefs.collectAsStateWithLifecycle()
        val cards by viewModel.cards.collectAsStateWithLifecycle()
        val groups by viewModel.groups.collectAsStateWithLifecycle()
        val notes by viewModel.notes.collectAsStateWithLifecycle()
        val history by viewModel.history.collectAsStateWithLifecycle()
        val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
        val siteSettings by viewModel.siteSettings.collectAsStateWithLifecycle()
        val screenMode by viewModel.screenMode.collectAsStateWithLifecycle()
        val activeCardId by viewModel.activeCardId.collectAsStateWithLifecycle()
        val splitState by viewModel.splitState.collectAsStateWithLifecycle()
        val overlay by viewModel.overlay.collectAsStateWithLifecycle()
        val runtimeStates by viewModel.runtimeStates.collectAsStateWithLifecycle()
        val isWheelOpen by viewModel.isWheelOpen.collectAsStateWithLifecycle()
        val domainPill by viewModel.domainPill.collectAsStateWithLifecycle()
        val undoBanner by viewModel.undoBanner.collectAsStateWithLifecycle()
        val statusToast by viewModel.statusToast.collectAsStateWithLifecycle()
        val externalAppRequest by viewModel.externalAppRequest.collectAsStateWithLifecycle()
        val canvasDropPrompt by viewModel.canvasDropPrompt.collectAsStateWithLifecycle()
        val nowMs by viewModel.nowMs.collectAsStateWithLifecycle()
        val poolStatus by webViewPool.status.collectAsStateWithLifecycle()

        // Keep active & split WebViews protected from LRU eviction
        LaunchedEffect(activeCardId, splitState, screenMode) {
            val protected = buildSet {
                if (screenMode == ScreenMode.BROWSE) {
                    splitState?.let {
                        add(it.primaryCardId)
                        add(it.secondaryCardId)
                    } ?: activeCardId?.let { add(it) }
                }
            }
            webViewPool.setProtectedCards(protected)
        }

        val focusedCardId = splitState?.focusedCardId ?: activeCardId
        val focusedCard = cards.firstOrNull { it.id == focusedCardId }
        val focusedRuntime = focusedCardId?.let { runtimeStates[it] } ?: CardRuntimeState()
        val keptCards = cards.filter { it.isKept }
        val unkeptCount = cards.count { !it.isKept }

        val shouldHandleBack = fullscreenView != null ||
            isWheelOpen ||
            overlay !is ActiveOverlay.None ||
            externalAppRequest != null ||
            canvasDropPrompt != null ||
            screenMode != ScreenMode.HOME_CANVAS

        BackHandler(enabled = shouldHandleBack) {
            when {
                fullscreenView != null -> hideFullscreenInternal()
                isWheelOpen -> viewModel.setWheelOpen(false)
                externalAppRequest != null -> viewModel.dismissExternalAppRequest()
                overlay !is ActiveOverlay.None -> {
                    if (overlay is ActiveOverlay.GestureGuide) viewModel.markGuideSeen()
                    else viewModel.closeOverlay()
                }
                canvasDropPrompt != null -> viewModel.dismissCanvasDropPrompt()
                screenMode == ScreenMode.BROWSE -> {
                    val wv = focusedCardId?.let { webViewPool.peek(it) }
                    if (wv != null && wv.canGoBack()) {
                        wv.goBack()
                    } else if (splitState != null) {
                        viewModel.exitSplitScreen(keepFocusedCard = true)
                    } else {
                        viewModel.openCardStack()
                    }
                }
                screenMode == ScreenMode.CARD_STACK -> viewModel.openHomeCanvas()
            }
        }

        MyApplicationTheme(nightMode = prefs.nightMode) {
            val palette = NocturneTheme.palette

            Box(modifier = Modifier.fillMaxSize()) {
                // 1. Atmospheric dark canvas backdrop (visible on Home Canvas & Card Stack)
                NocturneCanvasBackdrop()

                // 2. Primary content layer
                when (screenMode) {
                    ScreenMode.HOME_CANVAS -> {
                        HomeCanvasScreen(
                            keptCards = keptCards,
                            groups = groups,
                            notes = notes,
                            dropPrompt = canvasDropPrompt,
                            onOpenCard = { viewModel.openCard(it) },
                            onMoveCard = { id, x, y -> viewModel.moveCardOnCanvas(id, x, y) },
                            onCardDroppedOnCard = { a, b -> viewModel.promptCanvasCardDrop(a, b) },
                            onGroupDroppedCards = { a, b -> viewModel.groupTwoCards(a, b) },
                            onSplitDroppedCards = { a, b -> viewModel.openSplitScreen(a, b) },
                            onDismissDropPrompt = { viewModel.dismissCanvasDropPrompt() },
                            onEditGroup = { gId -> viewModel.openOverlay(ActiveOverlay.ManageGroup(groupId = gId)) },
                            onOpenNote = { viewModel.openEditNote(it) },
                            onMoveNote = { id, x, y -> viewModel.moveNoteOnCanvas(id, x, y) },
                            onOpenNoteSource = { viewModel.openNoteSource(it) },
                            onOpenSearch = { viewModel.openOverlay(ActiveOverlay.Search(defaultNewCard = true)) },
                            onOpenCardStack = { viewModel.openCardStack() },
                            unkeptCount = unkeptCount
                        )
                    }

                    ScreenMode.CARD_STACK -> {
                        CardStackScreen(
                            cards = cards,
                            activeCardId = activeCardId,
                            nowMs = nowMs,
                            runtimeStates = runtimeStates,
                            poolStatus = poolStatus,
                            remainingFraction = { c, now -> viewModel.remainingFractionFor(c, now) },
                            remainingLabel = { c, now -> viewModel.remainingLabelFor(c, now) },
                            isAdBlockActive = { url -> viewModel.isAdBlockActiveForUrl(url) },
                            onOpenCard = { viewModel.openCard(it) },
                            onKeepCard = { viewModel.keepCard(it) },
                            onUnkeepCard = { viewModel.unkeepCard(it) },
                            onDiscardCard = { viewModel.discardCard(it) },
                            onSplitCards = { a, b -> viewModel.openSplitScreen(a, b) },
                            onEditPurpose = { viewModel.openOverlay(ActiveOverlay.EditPurpose(it)) },
                            onOpenHomeCanvas = { viewModel.openHomeCanvas() },
                            onOpenSearch = { viewModel.openOverlay(ActiveOverlay.Search(defaultNewCard = true)) }
                        )
                    }

                    ScreenMode.BROWSE -> {
                        BrowseScreen(
                            activeCard = focusedCard,
                            splitState = splitState,
                            getCard = { id -> cards.firstOrNull { it.id == id } },
                            runtimeStates = runtimeStates,
                            obtainWebView = { id, fallbackUrl -> webViewPool.getOrCreate(id, fallbackUrl) },
                            onRetryCard = { id, url ->
                                viewModel.onErrorCleared(id)
                                val wv = webViewPool.getOrCreate(id, url)
                                wv.loadUrl(url)
                            },
                            onReloadCrashedCard = { id, url ->
                                viewModel.onErrorCleared(id)
                                webViewPool.recreateForCard(id, url)
                            },
                            onOpenInDefaultBrowser = { url -> openExternalUrl(url) },
                            onDismissGoogleBanner = { viewModel.dismissGoogleSignInBanner(it) },
                            onFocusSplitSlot = { viewModel.focusSplitSlot(it) },
                            onResizeSplit = { viewModel.updateSplitRatio(it) },
                            onSwapSplit = { viewModel.swapSplitPanes() },
                            onCloseSplit = { viewModel.exitSplitScreen(keepFocusedCard = true) }
                        )
                    }
                }

                // 3. Transient domain & lock pill on page load, and always visible when wheel is open
                val showDomainPill = (isWheelOpen || (domainPill != null && screenMode == ScreenMode.BROWSE))
                FloatingDomainPill(
                    pill = domainPill,
                    visible = showDomainPill && domainPill != null && fullscreenView == null,
                    onToggleSiteAdBlock = { host, newEnabled ->
                        viewModel.toggleSiteAdBlock(host, newEnabled)
                        focusedCardId?.let { webViewPool.peek(it)?.reload() }
                    },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 8.dp)
                )

                // 4. Undo banner & lightweight status toast
                AnimatedVisibility(
                    visible = undoBanner != null,
                    enter = fadeIn() + slideInVertically { it / 2 },
                    exit = fadeOut() + slideOutVertically { it / 2 },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(start = 18.dp, end = 88.dp, bottom = 22.dp)
                ) {
                    val banner = undoBanner ?: return@AnimatedVisibility
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.deepPanel,
                        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.65f)),
                        shadowElevation = 12.dp,
                        modifier = Modifier.testTag("undo_banner")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 380.dp)
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = banner.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "UNDO",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.accent,
                                modifier = Modifier
                                    .clickable { viewModel.undoDiscard() }
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                                    .testTag("undo_button")
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = statusToast != null && undoBanner == null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 26.dp)
                ) {
                    val msg = statusToast ?: return@AnimatedVisibility
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.deepPanel.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, palette.borderGlow),
                        shadowElevation = 10.dp
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                        )
                    }
                }

                // 5. The single movable Floating Orb + Radial Thumb Wheel
                if (fullscreenView == null && overlay is ActiveOverlay.None) {
                    FloatingRadialOrb(
                        orbOnRight = prefs.orbOnRight,
                        orbYFraction = prefs.orbYFraction,
                        isWheelOpen = isWheelOpen,
                        canGoBack = screenMode == ScreenMode.BROWSE &&
                            (focusedRuntime.canGoBack || splitState != null),
                        canGoForward = screenMode == ScreenMode.BROWSE && focusedRuntime.canGoForward,
                        currentDomainPill = domainPill,
                        onWheelOpenChanged = { viewModel.setWheelOpen(it) },
                        onActionSelected = { action -> handleWheelAction(action, focusedCard?.url) },
                        onOrbMoved = { onRight, yFrac -> viewModel.setOrbPosition(onRight, yFrac) }
                    )
                }

                // 6. Active Overlays
                when (val active = overlay) {
                    ActiveOverlay.None -> Unit

                    is ActiveOverlay.Search -> {
                        SearchOverlay(
                            canReplaceCurrent = screenMode == ScreenMode.BROWSE && focusedCard != null,
                            defaultNewCard = active.defaultNewCard,
                            currentUrl = focusedCard?.url.orEmpty(),
                            bookmarks = bookmarks,
                            onSubmit = { query, purpose, openNew ->
                                val targetCard = focusedCard
                                viewModel.submitSearch(query, purpose, openNew)
                                if (!openNew && screenMode == ScreenMode.BROWSE && targetCard != null) {
                                    val normalized = UrlUtils.normalizeUserInput(query)
                                    webViewPool.getOrCreate(targetCard.id, normalized).loadUrl(normalized)
                                }
                            },
                            onDismiss = { viewModel.closeOverlay() }
                        )
                    }

                    ActiveOverlay.Settings -> {
                        val activeHost = UrlUtils.extractHost(focusedCard?.url)
                        val siteEnabled = activeHost?.let {
                            siteSettings[it.lowercase(Locale.US)]
                                ?: siteSettings[it.lowercase(Locale.US).removePrefix("www.")]
                                ?: true
                        } ?: true

                        SettingsSheet(
                            prefs = prefs,
                            activeUrl = focusedCard?.url,
                            siteAdBlockEnabled = siteEnabled,
                            poolStatus = poolStatus,
                            onToggleNightMode = { viewModel.toggleNightMode(it) },
                            onNightDimChange = { viewModel.setNightDimIntensity(it) },
                            onToggleGlobalAdBlock = {
                                viewModel.toggleGlobalAdBlock(it)
                                focusedCardId?.let { id -> webViewPool.peek(id)?.reload() }
                            },
                            onToggleSiteAdBlock = { host, enabled ->
                                viewModel.toggleSiteAdBlock(host, enabled)
                                focusedCardId?.let { id -> webViewPool.peek(id)?.reload() }
                            },
                            onOpenHomeCanvas = { viewModel.openHomeCanvas() },
                            onOpenHistory = { tab -> viewModel.openOverlay(ActiveOverlay.History(tab)) },
                            onExportBackup = {
                                val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
                                exportBackupLauncher.launch("nocturne-backup-$stamp.json")
                            },
                            onImportBackup = {
                                importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                            onOpenClearData = { viewModel.openOverlay(ActiveOverlay.ClearData) },
                            onOpenGestureGuide = { viewModel.openOverlay(ActiveOverlay.GestureGuide) },
                            onDismiss = { viewModel.closeOverlay() }
                        )
                    }

                    is ActiveOverlay.History -> {
                        HistoryAndBookmarksSheet(
                            initialTab = active.initialTab,
                            history = history,
                            bookmarks = bookmarks,
                            onOpenUrl = { url, title -> viewModel.createAndOpenCard(url, title = title) },
                            onDeleteHistory = { viewModel.deleteHistoryItem(it) },
                            onClearAllHistory = { viewModel.clearAllHistory() },
                            onDeleteBookmark = { viewModel.deleteBookmark(it) },
                            onDismiss = { viewModel.closeOverlay() }
                        )
                    }

                    is ActiveOverlay.NoteEditor -> {
                        NoteComposerSheet(
                            draft = active.draft,
                            onSave = { updated, tint -> viewModel.saveNote(updated, tint) },
                            onDelete = { id -> viewModel.deleteNote(id) },
                            onOpenSource = {
                                val srcCardId = active.draft.sourceCardId
                                val srcUrl = active.draft.sourceUrl
                                viewModel.closeOverlay()
                                if (srcCardId != null && cards.any { it.id == srcCardId }) {
                                    viewModel.openCard(srcCardId)
                                } else if (UrlUtils.isSafeHttpUrl(srcUrl)) {
                                    viewModel.createAndOpenCard(srcUrl, title = active.draft.sourceTitle)
                                }
                            },
                            onDismiss = { viewModel.closeOverlay() }
                        )
                    }

                    ActiveOverlay.GestureGuide -> {
                        GestureGuideOverlay(onGotIt = { viewModel.markGuideSeen() })
                    }

                    ActiveOverlay.ClearData -> {
                        ClearBrowsingDataDialog(
                            onConfirm = { selection ->
                                viewModel.clearBrowsingData(
                                    selection = selection,
                                    clearLiveCaches = { webViewPool.clearCaches() },
                                    clearSavedStates = { webViewPool.clearAllSavedStates() }
                                )
                            },
                            onDismiss = { viewModel.closeOverlay() }
                        )
                    }

                    is ActiveOverlay.ManageGroup -> {
                        val existing = groups.firstOrNull { it.id == active.groupId }
                        ManageGroupDialog(
                            existing = existing,
                            onSave = { name, colorIdx ->
                                viewModel.saveGroup(existing?.id, name, colorIdx, active.cardToAssign)
                            },
                            onDelete = existing?.let { g -> { viewModel.deleteGroup(g.id) } },
                            onDismiss = { viewModel.closeOverlay() }
                        )
                    }

                    is ActiveOverlay.EditPurpose -> {
                        EditPurposeDialog(
                            card = active.card,
                            onSave = { purpose -> viewModel.updateCardPurpose(active.card.id, purpose) },
                            onDismiss = { viewModel.closeOverlay() }
                        )
                    }
                }

                // 7. External App Confirmation Dialog ("Ask before opening other apps")
                externalAppRequest?.let { req ->
                    ExternalAppConfirmDialog(
                        request = req,
                        onAllow = {
                            viewModel.dismissExternalAppRequest()
                            openExternalSchemeSafe(req.rawUri)
                        },
                        onCancel = { viewModel.dismissExternalAppRequest() }
                    )
                }

                // 8. Fullscreen video host (immersive)
                fullscreenView?.let { customVideo ->
                    AndroidView(
                        factory = { ctx ->
                            FrameLayout(ctx).apply {
                                setBackgroundColor(android.graphics.Color.BLACK)
                                (customVideo.parent as? ViewGroup)?.removeView(customVideo)
                                addView(
                                    customVideo,
                                    ViewGroup.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT
                                    )
                                )
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // 9. Warm Night Mode dim wash over the entire screen (touch-transparent)
                NightModeWarmOverlay(
                    enabled = prefs.nightMode,
                    intensity = prefs.nightDimIntensity
                )
            }
        }
    }

    private fun handleWheelAction(action: WheelAction, focusedUrl: String?) {
        val focusedId = viewModel.focusedCard()?.id
        val wv = focusedId?.let { webViewPool.peek(it) }
        when (action) {
            WheelAction.BACK -> {
                if (wv != null && wv.canGoBack()) {
                    wv.goBack()
                } else if (viewModel.splitState.value != null) {
                    viewModel.exitSplitScreen(keepFocusedCard = true)
                } else if (viewModel.screenMode.value == ScreenMode.BROWSE) {
                    viewModel.openCardStack()
                }
            }
            WheelAction.FORWARD -> {
                if (wv != null && wv.canGoForward()) wv.goForward()
            }
            WheelAction.RELOAD -> {
                if (wv != null) {
                    focusedId?.let { viewModel.onErrorCleared(it) }
                    wv.reload()
                } else if (focusedId != null && !focusedUrl.isNullOrBlank()) {
                    viewModel.onErrorCleared(focusedId)
                    webViewPool.recreateForCard(focusedId, focusedUrl)
                }
            }
            WheelAction.SEARCH -> viewModel.openOverlay(ActiveOverlay.Search(defaultNewCard = true))
            WheelAction.CARDS -> viewModel.openCardStack()
            WheelAction.SAVE -> viewModel.keepAndBookmarkFocused()
            WheelAction.SHARE -> {
                if (!focusedUrl.isNullOrBlank() && UrlUtils.isSafeHttpUrl(focusedUrl)) {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, focusedUrl)
                    }
                    startActivity(Intent.createChooser(shareIntent, "Share link"))
                } else {
                    viewModel.showToast("Open a page to share")
                }
            }
            WheelAction.SETTINGS -> viewModel.openOverlay(ActiveOverlay.Settings)
        }
    }

    private fun openExternalUrl(url: String) {
        if (!UrlUtils.isSafeHttpUrl(url)) return
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addCategory(Intent.CATEGORY_BROWSABLE)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            startActivity(intent)
        }.onFailure {
            viewModel.showToast("No external browser found")
        }
    }

    private fun openExternalSchemeSafe(rawUri: String) {
        val clean = UrlUtils.stripControlChars(rawUri).trim()
        if (UrlUtils.isBlockedInternalScheme(clean)) {
            viewModel.showToast("Blocked unsafe external link")
            return
        }
        runCatching {
            val parsed = if (clean.startsWith("intent:", ignoreCase = true)) {
                Intent.parseUri(clean, Intent.URI_INTENT_SCHEME)
            } else {
                Intent(Intent.ACTION_VIEW, Uri.parse(clean))
            }
            val targetData = parsed.data
            if (targetData != null && UrlUtils.isBlockedInternalScheme(targetData.toString())) {
                viewModel.showToast("Blocked unsafe link destination")
                return
            }
            // Strip untrusted action, extras, clipData, component, selector, and grant flags
            val safeIntent = Intent(Intent.ACTION_VIEW).apply {
                if (targetData != null) data = targetData
                addCategory(Intent.CATEGORY_BROWSABLE)
                `package` = parsed.`package`?.takeIf { it != packageName }
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            val resolved = safeIntent.resolveActivity(packageManager)
            if (resolved == null || resolved.packageName == packageName) {
                viewModel.showToast("No external app found for this link")
                return
            }
            startActivity(safeIntent)
        }.onFailure { err ->
            val msg = if (err is ActivityNotFoundException) "No app installed for this link" else "Cannot open link"
            viewModel.showToast(msg)
        }
    }

    private fun hideFullscreenInternal() {
        fullscreenCallback?.onCustomViewHidden()
        fullscreenCallback = null
        fullscreenView = null
        WindowCompat.getInsetsController(window, window.decorView).apply {
            show(WindowInsetsCompat.Type.systemBars())
        }
    }

    // ---- WebViewCallbacks ----

    override fun onPageStarted(cardId: String, url: String) = viewModel.onPageStarted(cardId, url)

    override fun onPageFinished(cardId: String, url: String, title: String) =
        viewModel.onPageFinished(cardId, url, title)

    override fun onTitleChanged(cardId: String, title: String) = viewModel.onTitleChanged(cardId, title)

    override fun onProgressChanged(cardId: String, progress: Int) =
        viewModel.onProgressChanged(cardId, progress)

    override fun onHistoryStateChanged(cardId: String, canGoBack: Boolean, canGoForward: Boolean) =
        viewModel.onHistoryStateChanged(cardId, canGoBack, canGoForward)

    override fun onPageError(cardId: String, error: PageErrorInfo) = viewModel.onPageError(cardId, error)

    override fun onErrorCleared(cardId: String) = viewModel.onErrorCleared(cardId)

    override fun onPopupBlocked(cardId: String) = viewModel.onPopupBlocked(cardId)

    override fun onAdBlocked(cardId: String) = viewModel.onAdBlocked(cardId)

    override fun onGoogleSignInDetected(cardId: String, url: String) =
        viewModel.onGoogleSignInDetected(cardId, url)

    override fun onExternalAppRequest(
        cardId: String,
        scheme: String,
        rawUri: String,
        sourceDomain: String
    ) = viewModel.requestExternalApp(cardId, scheme, rawUri, sourceDomain)

    override fun onRendererCrashed(cardId: String, webView: WebView, didCrash: Boolean) {
        webViewPool.handleRendererCrash(cardId, webView)
        viewModel.onRendererCrashed(cardId)
    }

    override fun onDownloadStarted(message: String) = viewModel.showToast(message)

    override fun onShowFullscreen(view: View, callback: WebChromeClient.CustomViewCallback) {
        if (fullscreenView != null) {
            callback.onCustomViewHidden()
            return
        }
        fullscreenView = view
        fullscreenCallback = callback
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    override fun onHideFullscreen() {
        hideFullscreenInternal()
    }

    override fun onShowFileChooser(
        filePathCallback: ValueCallback<Array<Uri>>,
        params: WebChromeClient.FileChooserParams
    ): Boolean {
        fileUploadCallback?.onReceiveValue(null)
        fileUploadCallback = filePathCallback
        return runCatching {
            val acceptTypes = params.acceptTypes
                ?.map { UrlUtils.stripControlChars(it).trim() }
                ?.filter { it.isNotEmpty() && !it.contains("..") }
                .orEmpty()
            val safeIntent = Intent(Intent.ACTION_GET_CONTENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = if (acceptTypes.size == 1 && acceptTypes[0].contains("/")) acceptTypes[0] else "*/*"
                if (acceptTypes.size > 1) {
                    putExtra(Intent.EXTRA_MIME_TYPES, acceptTypes.toTypedArray())
                }
                if (params.mode == WebChromeClient.FileChooserParams.MODE_OPEN_MULTIPLE) {
                    putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                }
            }
            fileChooserLauncher.launch(Intent.createChooser(safeIntent, "Choose file"))
            true
        }.getOrElse {
            fileUploadCallback = null
            false
        }
    }

    override fun isAdBlockActiveForUrl(pageUrl: String?): Boolean =
        viewModel.isAdBlockActiveForUrl(pageUrl)
}
