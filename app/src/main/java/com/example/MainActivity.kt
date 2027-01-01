package com.example

import android.Manifest
import android.app.role.RoleManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentCallbacks2
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.print.PrintAttributes
import android.print.PrintManager
import android.provider.MediaStore
import android.provider.Settings
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.view.View
import android.view.ViewGroup
import android.webkit.GeolocationPermissions
import android.webkit.ValueCallback
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.BackEventCompat
import androidx.activity.ComponentActivity
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.CancellationException
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.ActiveSheet
import com.example.core.BrowserDestination
import com.example.core.LibraryTab
import com.example.core.PermissionKind
import com.example.core.ThemeMode
import com.example.core.UrlResolver
import com.example.design.LiquidGlassToast
import com.example.design.LocalAnimatedVisibilityScope
import com.example.design.LocalSharedTransitionScope
import com.example.design.Vela
import com.example.design.VelaMotion
import com.example.design.VelaTheme
import com.example.design.destinationTransform
import com.example.design.interactiveBackPreview
import com.example.design.velaDepthRecede
import com.example.engine.MediaControllerService
import com.example.engine.PrivacyAuth
import com.example.engine.ReaderExtractor
import com.example.engine.WebEngineManager
import com.example.engine.WebHostCallbacks
import com.example.features.AddressOverlay
import com.example.features.DownloadsSheet
import com.example.features.FavoriteEditorDialog
import com.example.features.FloatingToolbar
import com.example.features.GroupEditorDialog
import com.example.features.LibrarySheet
import com.example.features.LockOverlay
import com.example.features.MoveTabSheet
import com.example.features.PageMenuSheet
import com.example.features.ReaderModeSheet
import com.example.features.SettingsSheet
import com.example.features.SimpleConfirmDialog
import com.example.features.SitePermissionDialog
import com.example.features.SslWarningDialog
import com.example.features.StartPage
import com.example.features.TabGridScreen
import com.example.features.VelaViewModel
import com.example.features.WebViewport
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

class MainActivity : ComponentActivity() {

    private val vm: VelaViewModel by viewModels()
    private lateinit var engine: WebEngineManager
    private var tts: TextToSpeech? = null
    private var fullscreenView by mutableStateOf<View?>(null)
    private var fullscreenExitCallback: (() -> Unit)? = null

    private val fileChooserLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val cb = vm.pendingFileChooser
        vm.pendingFileChooser = null
        val uris = if (result.resultCode == RESULT_OK) {
            result.data?.data?.let { arrayOf(it) }
        } else null
        cb?.onReceiveValue(uris)
    }

    private val voiceLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                vm.navigateInActiveTab(spoken)
            }
        }
    }

    private val wallpaperPicker = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val target = File(filesDir, "vela_start_wallpaper.jpg")
                contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(target).use { output -> input.copyTo(output) }
                }
                vm.setWallpaperPath(target.absolutePath)
            }
        }
    }

    private val defaultBrowserLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { /* OS handles result */ }

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = results.values.any { it }
        pendingRuntimeCallback?.invoke(granted)
        pendingRuntimeCallback = null
    }
    private var pendingRuntimeCallback: ((Boolean) -> Unit)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        engine = WebEngineManager(
            context = this,
            callbacks = object : WebHostCallbacks {
                override fun isShieldEnabledForHost(host: String): Boolean = vm.isShieldEnabledForHost(host)
                override fun isDesktopEnabledForHost(host: String): Boolean = vm.isDesktopEnabledForHost(host)
                override fun getZoomForHost(host: String): Int = vm.getZoomForHost(host)
                override fun isDarkTheme(): Boolean = isEffectiveDark()
                override fun onTrackerBlocked() = vm.onTrackerBlocked()
                override fun onPageStarted(tabId: String, url: String) = vm.onEnginePageStarted(tabId, url)
                override fun onPageFinished(tabId: String, url: String, title: String, scrollY: Int) {
                    vm.onEnginePageFinished(tabId, url, title, scrollY)
                    engine.captureThumbnail(tabId)
                }
                override fun onProgress(tabId: String, progress: Int) = vm.onEngineProgress(tabId, progress)
                override fun onTitle(tabId: String, title: String) = vm.onEngineTitle(tabId, title)
                override fun onNavigationState(tabId: String, canGoBack: Boolean, canGoForward: Boolean) =
                    vm.onEngineNavState(tabId, canGoBack, canGoForward)
                override fun onScroll(tabId: String, scrollY: Int, oldScrollY: Int) {
                    val delta = scrollY - oldScrollY
                    if (scrollY <= 12) vm.setToolbarVisible(true)
                    else if (delta > 16) vm.setToolbarVisible(false)
                    else if (delta < -14) vm.setToolbarVisible(true)
                }
                override fun onPageError(tabId: String, isOffline: Boolean, description: String) =
                    vm.onEngineError(tabId, isOffline, description)
                override fun onRendererCrashed(tabId: String) = vm.onEngineCrashed(tabId)
                override fun onSslBlocked(host: String) = vm.showSheet(ActiveSheet.SslWarning(host))
                override fun onDownload(url: String, contentDisposition: String?, mimeType: String?) {
                    vm.startDownload(url, contentDisposition, mimeType, getString(R.string.msg_download_started))
                }
                override fun onOpenNewWindow(url: String, isPrivate: Boolean) =
                    vm.openNewTab(url = url, isPrivate = isPrivate)

                override fun onPermissionRequest(
                    host: String,
                    wantsCamera: Boolean,
                    wantsMic: Boolean,
                    onDecision: (Boolean) -> Unit
                ) {
                    val kind = if (wantsCamera) PermissionKind.CAMERA else PermissionKind.MICROPHONE
                    vm.requestSitePermission(host, kind) { allow ->
                        if (!allow) {
                            onDecision(false)
                        } else {
                            val needed = buildList {
                                if (wantsCamera) add(Manifest.permission.CAMERA)
                                if (wantsMic) add(Manifest.permission.RECORD_AUDIO)
                            }.toTypedArray()
                            pendingRuntimeCallback = onDecision
                            permissionLauncher.launch(needed)
                        }
                    }
                }

                override fun onLocationRequest(
                    host: String,
                    origin: String,
                    callback: GeolocationPermissions.Callback
                ) {
                    vm.requestSitePermission(host, PermissionKind.LOCATION) { allow ->
                        if (!allow) {
                            callback.invoke(origin, false, false)
                        } else {
                            pendingRuntimeCallback = { granted ->
                                callback.invoke(origin, granted, false)
                            }
                            permissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    }
                }

                override fun onShowFileChooser(callback: ValueCallback<Array<Uri>>): Boolean {
                    vm.pendingFileChooser?.onReceiveValue(null)
                    vm.pendingFileChooser = callback
                    val pickIntent = Intent(Intent.ACTION_GET_CONTENT).apply {
                        addCategory(Intent.CATEGORY_OPENABLE)
                        type = "*/*"
                    }
                    return runCatching {
                        fileChooserLauncher.launch(Intent.createChooser(pickIntent, "Choose file"))
                        true
                    }.getOrElse {
                        vm.pendingFileChooser = null
                        callback.onReceiveValue(null)
                        false
                    }
                }

                override fun onEnterFullscreen(view: View, exit: () -> Unit) {
                    fullscreenExitCallback = exit
                    fullscreenView = view
                }

                override fun onExitFullscreen() {
                    fullscreenView = null
                    fullscreenExitCallback = null
                }
            }
        )

        vm.bindEngineHooks(
            destroyTab = { id, isPriv -> engine.destroyTab(id, isPriv) },
            applyAll = {
                val bg = if (isEffectiveDark()) AndroidColor.BLACK else AndroidColor.WHITE
                engine.applySettingsToAll(bg)
            },
            clearData = { engine.clearWebsiteData() },
            reloadTab = { id ->
                val tab = vm.tabs.value.firstOrNull { it.id == id }
                val wv = engine.peek(id)
                if (tab != null && wv != null && tab.url.isNotBlank()) {
                    if (wv.url != tab.url) wv.loadUrl(tab.url) else wv.reload()
                }
            }
        )

        handleIncomingIntent(intent)

        setContent {
            VelaRoot()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        val data = intent?.dataString ?: return
        if (UrlResolver.isSafeWebUrl(data)) {
            vm.openNewTab(url = data, isPrivate = false)
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND) {
            engine.onTrimMemory()
        }
    }

    override fun onDestroy() {
        runCatching {
            tts?.stop()
            tts?.shutdown()
            tts = null
        }
        MediaControllerService.stop(this)
        engine.destroyAll()
        super.onDestroy()
    }

    @Deprecated("Required for legacy Keyguard fallback on API < 30")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == PrivacyAuth.REQUEST_KEYGUARD && resultCode == RESULT_OK) {
            vm.unlockApp()
        }
    }

    private fun isEffectiveDark(): Boolean {
        return when (vm.config.value.themeMode) {
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
            ThemeMode.SYSTEM -> (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        }
    }

    @OptIn(ExperimentalSharedTransitionApi::class)
    @Composable
    private fun VelaRoot() {
        val config by vm.config.collectAsStateWithLifecycle()
        val tabs by vm.tabs.collectAsStateWithLifecycle()
        val activeTabId by vm.activeTabId.collectAsStateWithLifecycle()
        val activeGroupId by vm.activeGroupId.collectAsStateWithLifecycle()
        val groups by vm.groups.collectAsStateWithLifecycle()
        val favorites by vm.favorites.collectAsStateWithLifecycle()
        val bookmarks by vm.bookmarks.collectAsStateWithLifecycle()
        val readingList by vm.readingList.collectAsStateWithLifecycle()
        val history by vm.history.collectAsStateWithLifecycle()
        val downloads by vm.downloads.collectAsStateWithLifecycle()
        val privateMode by vm.privateMode.collectAsStateWithLifecycle()
        val destination by vm.destination.collectAsStateWithLifecycle()
        val addressOpen by vm.addressOverlayOpen.collectAsStateWithLifecycle()
        val addressDraft by vm.addressDraft.collectAsStateWithLifecycle()
        val suggestions by vm.suggestions.collectAsStateWithLifecycle()
        val toolbarVisible by vm.toolbarVisible.collectAsStateWithLifecycle()
        val sheet by vm.sheet.collectAsStateWithLifecycle()
        val findBar by vm.findBar.collectAsStateWithLifecycle()
        val pendingPerm by vm.pendingPermission.collectAsStateWithLifecycle()
        val toastMsg by vm.toastMessage.collectAsStateWithLifecycle()
        val undoTab by vm.undoClosedTab.collectAsStateWithLifecycle()
        val isLocked by vm.isLocked.collectAsStateWithLifecycle()
        val isSpeaking by vm.isSpeaking.collectAsStateWithLifecycle()

        val systemDark = isSystemInDarkTheme()
        val effectiveDark = when (config.themeMode) {
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
            ThemeMode.SYSTEM -> systemDark
        }

        val view = LocalView.current
        SideEffect {
            runCatching {
                val bgColor = if (effectiveDark) AndroidColor.BLACK else AndroidColor.parseColor("#F2F2F7")
                window.setBackgroundDrawable(ColorDrawable(bgColor))
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !effectiveDark
                controller.isAppearanceLightNavigationBars = !effectiveDark
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    window.isNavigationBarContrastEnforced = false
                }
            }
        }

        LaunchedEffect(activeTabId) {
            engine.suspendBackgroundExcept(activeTabId)
        }

        LaunchedEffect(toastMsg) {
            toastMsg?.let {
                Toast.makeText(this@MainActivity, it, Toast.LENGTH_SHORT).show()
                vm.clearToast()
            }
        }

        val snackbarHost = remember { SnackbarHostState() }
        val undoLabel = stringResource(R.string.tabs_undo)
        val closedLabel = stringResource(R.string.tabs_closed_undo)
        LaunchedEffect(undoTab) {
            if (undoTab != null) {
                val result = snackbarHost.showSnackbar(
                    message = closedLabel,
                    actionLabel = undoLabel,
                    duration = SnackbarDuration.Short
                )
                if (result == SnackbarResult.ActionPerformed) vm.undoCloseTab()
                else vm.clearUndoTab()
            }
        }

        val visibleTabs = remember(tabs, privateMode, activeGroupId) { vm.visibleTabs() }
        val activeTab = remember(tabs, activeTabId) { tabs.firstOrNull { it.id == activeTabId } }
        val activeGroupName = remember(groups, activeGroupId) {
            groups.firstOrNull { it.id == activeGroupId }?.name ?: "Start"
        }

        val clipboardUrl = remember(addressOpen) {
            if (!addressOpen) null
            else runCatching {
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                val text = cm?.primaryClip?.getItemAt(0)?.text?.toString()
                text?.takeIf { UrlResolver.looksLikeClipboardUrl(it) }
            }.getOrNull()
        }

        val backProgress = remember { Animatable(0f) }
        var backEdge by remember { mutableIntStateOf(BackEventCompat.EDGE_LEFT) }

        // Predictive interactive swipe-back gesture hierarchy
        PredictiveBackHandler(enabled = true) { progressFlow ->
            try {
                progressFlow.collect { event ->
                    backEdge = event.swipeEdge
                    backProgress.snapTo(event.progress)
                }
                backProgress.snapTo(0f)
                when {
                    fullscreenView != null -> {
                        fullscreenExitCallback?.invoke()
                        fullscreenView = null
                    }
                    pendingPerm != null -> vm.resolvePermission(false)
                    addressOpen -> vm.closeAddressOverlay()
                    findBar.visible -> {
                        activeTab?.let { engine.peek(it.id)?.clearMatches() }
                        vm.closeFindBar()
                    }
                    sheet !is ActiveSheet.None -> vm.closeSheet()
                    destination == BrowserDestination.TAB_GRID -> vm.openWebViewOrStart()
                    destination == BrowserDestination.WEB_VIEW -> {
                        val wv = activeTab?.let { engine.peek(it.id) }
                        if (wv != null && wv.canGoBack()) wv.goBack()
                        else vm.openStartPage()
                    }
                    else -> vm.showSheet(ActiveSheet.ExitConfirm)
                }
            } catch (_: CancellationException) {
                backProgress.animateTo(0f, VelaMotion.snappySpring())
            }
        }

        VelaTheme(themeMode = config.themeMode) {
            if (isLocked) {
                Box(modifier = Modifier.fillMaxSize().background(Vela.colors.canvas), contentAlignment = Alignment.Center) {
                    LockOverlay(onUnlock = { triggerUnlock() })
                }
                LaunchedEffect(Unit) { triggerUnlock() }
                return@VelaTheme
            }

            val fsView = fullscreenView
            if (fsView != null) {
                androidx.compose.ui.viewinterop.AndroidView(
                    factory = {
                        FrameLayout(it).apply {
                            setBackgroundColor(AndroidColor.BLACK)
                            (fsView.parent as? ViewGroup)?.removeView(fsView)
                            addView(fsView, FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            ))
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
                return@VelaTheme
            }

            Scaffold(
                containerColor = Vela.colors.canvas,
                snackbarHost = {
                    SnackbarHost(snackbarHost) { data ->
                        LiquidGlassToast(data = data)
                    }
                }
            ) { _ ->
                SharedTransitionLayout(modifier = Modifier.fillMaxSize()) {
                    CompositionLocalProvider(LocalSharedTransitionScope provides this) {
                        val activeDestBackProgress = if (addressOpen || sheet !is ActiveSheet.None || findBar.visible) 0f else backProgress.value
                        val addressBackProgress = if (addressOpen) backProgress.value else 0f
                        val reduceMotion = Vela.capabilities.reduceMotion

                        Box(modifier = Modifier.fillMaxSize()) {
                            AnimatedContent(
                                targetState = destination,
                                transitionSpec = { destinationTransform(initialState, targetState, reduceMotion) },
                                label = "velaDestinationTransition",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .velaDepthRecede(active = addressOpen || sheet !is ActiveSheet.None)
                                    .interactiveBackPreview(activeDestBackProgress, backEdge)
                            ) { target ->
                                CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                                    when (target) {
                                        BrowserDestination.START_PAGE -> {
                                            StartPage(
                                                favorites = favorites,
                                                readingList = readingList,
                                                recentHistory = history,
                                                activeGroupName = activeGroupName,
                                                activeTabId = activeTabId,
                                                trackersBlocked = config.trackersBlockedTotal,
                                                wallpaperPath = config.wallpaperPath,
                                                isPrivate = privateMode,
                                                isDarkMode = effectiveDark,
                                                onToggleTheme = { vm.toggleDayNight(effectiveDark) },
                                                onOpenTabGrid = { vm.openTabGrid() },
                                                onOpenUrl = { url, title -> vm.openNewTab(url, title, privateMode) },
                                                onEditFavorite = { fav ->
                                                    vm.showSheet(
                                                        ActiveSheet.FavoriteEditor(
                                                            existingId = fav?.id,
                                                            title = fav?.title.orEmpty(),
                                                            url = fav?.url.orEmpty()
                                                        )
                                                    )
                                                },
                                                onOpenReadingList = { vm.showSheet(ActiveSheet.Library(LibraryTab.READING_LIST)) }
                                            )
                                        }

                                        BrowserDestination.WEB_VIEW -> {
                                            val current = activeTab
                                            if (current != null) {
                                                WebViewport(
                                                    tab = current,
                                                    findBar = findBar,
                                                    provideWebView = { t -> engine.getOrCreate(t.id, t.url, t.isPrivate) },
                                                    onRefresh = {
                                                        val wv = engine.peek(current.id)
                                                        if (wv != null && current.url.isNotBlank()) wv.loadUrl(current.url)
                                                    },
                                                    onFindQueryChange = { q ->
                                                        vm.updateFindQuery(q)
                                                        val wv = engine.peek(current.id)
                                                        wv?.setFindListener { active, total, _ ->
                                                            vm.updateFindResults(active, total)
                                                        }
                                                        if (q.isNotBlank()) wv?.findAllAsync(q) else wv?.clearMatches()
                                                    },
                                                    onFindNext = { engine.peek(current.id)?.findNext(true) },
                                                    onFindPrev = { engine.peek(current.id)?.findNext(false) },
                                                    onFindClose = {
                                                        engine.peek(current.id)?.clearMatches()
                                                        vm.closeFindBar()
                                                    }
                                                )
                                            } else {
                                                LaunchedEffect(Unit) { vm.openStartPage() }
                                            }
                                        }

                                        BrowserDestination.TAB_GRID -> {
                                            TabGridScreen(
                                                tabs = visibleTabs,
                                                activeTabId = activeTabId,
                                                groups = groups,
                                                activeGroupId = activeGroupId,
                                                isPrivate = privateMode,
                                                thumbnailFor = { engine.getThumbnail(it) },
                                                onSelectTab = { vm.selectTab(it) },
                                                onCloseTab = { vm.closeTab(it) },
                                                onTogglePin = { vm.togglePinTab(it) },
                                                onCopyLink = { url -> copyToClipboard(url) },
                                                onMoveTab = { id -> vm.showSheet(ActiveSheet.MoveTab(id)) },
                                                onNewTab = { vm.openNewTab(isPrivate = privateMode) },
                                                onSelectGroup = { vm.selectGroup(it) },
                                                onCreateGroup = { vm.showSheet(ActiveSheet.GroupEditor()) },
                                                onRenameGroup = { g -> vm.showSheet(ActiveSheet.GroupEditor(g.id, g.name)) },
                                                onDeleteGroup = { g ->
                                                    val count = tabs.count { !it.isPrivate && it.groupId == g.id }
                                                    vm.showSheet(ActiveSheet.DeleteGroupConfirm(g.id, g.name, count))
                                                },
                                                onTogglePrivate = { vm.togglePrivateMode(it) },
                                                onCloseAll = { vm.showSheet(ActiveSheet.CloseAllConfirm) },
                                                onDone = { vm.openWebViewOrStart() }
                                            )
                                        }
                                    }
                                }
                            }

                            // Safari Floating Bottom Toolbar (visible on Start Page and WebView)
                            FloatingToolbar(
                                visible = destination != BrowserDestination.TAB_GRID && toolbarVisible && !addressOpen && !findBar.visible,
                                tab = activeTab,
                                tabCount = visibleTabs.size.coerceAtLeast(1),
                                isPrivate = privateMode,
                                onAddressTap = {
                                    val initial = activeTab?.takeIf { !it.isStartPage }?.url.orEmpty()
                                    vm.openAddressOverlay(initial)
                                },
                                onReloadOrStop = {
                                    val t = activeTab ?: return@FloatingToolbar
                                    val wv = engine.peek(t.id) ?: return@FloatingToolbar
                                    if (t.isLoading) wv.stopLoading() else wv.reload()
                                },
                                onSwipeTabDelta = { delta -> vm.switchTabByDelta(delta) },
                                onBack = { activeTab?.let { engine.peek(it.id)?.goBack() } },
                                onForward = { activeTab?.let { engine.peek(it.id)?.goForward() } },
                                onOpenMenu = { vm.showSheet(ActiveSheet.PageMenu) },
                                onOpenLibrary = { vm.showSheet(ActiveSheet.Library(LibraryTab.BOOKMARKS)) },
                                onOpenTabs = {
                                    activeTab?.let { engine.captureThumbnail(it.id) }
                                    vm.openTabGrid()
                                },
                                modifier = Modifier.align(Alignment.BottomCenter)
                            )

                            // Keyboard-anchored Address Overlay with matched-geometry morph from Address Pill
                            AddressOverlay(
                                visible = addressOpen,
                                draft = addressDraft,
                                clipboardUrl = clipboardUrl,
                                suggestions = suggestions,
                                isPrivate = privateMode,
                                backProgress = addressBackProgress,
                                backEdge = backEdge,
                                onDraftChange = { vm.updateAddressDraft(it) },
                                onSubmit = { vm.navigateInActiveTab(it) },
                                onVoiceSearch = { launchVoiceSearch() },
                                onDismiss = { vm.closeAddressOverlay() }
                            )

                            // Active Bottom Sheets & Dialogs
                            RenderActiveSheet(
                                sheet = sheet,
                                activeTab = activeTab,
                                config = config,
                                groups = groups,
                                bookmarks = bookmarks,
                                readingList = readingList,
                                history = history,
                                downloads = downloads,
                                effectiveDark = effectiveDark,
                                isSpeaking = isSpeaking
                            )

                            pendingPerm?.let { req ->
                                SitePermissionDialog(
                                    request = req,
                                    onAllow = { vm.resolvePermission(true) },
                                    onBlock = { vm.resolvePermission(false) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun RenderActiveSheet(
        sheet: ActiveSheet,
        activeTab: com.example.core.TabSnapshot?,
        config: com.example.core.BrowserConfig,
        groups: List<com.example.core.TabGroupRecord>,
        bookmarks: List<com.example.core.BookmarkRecord>,
        readingList: List<com.example.core.ReadingRecord>,
        history: List<com.example.core.HistoryRecord>,
        downloads: List<com.example.core.DownloadItemUi>,
        effectiveDark: Boolean,
        isSpeaking: Boolean
    ) {
        val onWebPage = activeTab != null && !activeTab.isStartPage
        val activeHost = UrlResolver.extractHost(activeTab?.url)

        when (sheet) {
            ActiveSheet.None -> Unit

            ActiveSheet.PageMenu -> PageMenuSheet(
                onWebPage = onWebPage,
                isDarkMode = effectiveDark,
                desktopSite = activeTab?.desktopMode == true || config.desktopDefault,
                shieldActive = vm.isShieldEnabledForHost(activeHost),
                isSpeaking = isSpeaking,
                textZoom = if (activeHost.isNotBlank()) vm.getZoomForHost(activeHost) else config.textZoom,
                onDismiss = { vm.closeSheet() },
                onShare = {
                    activeTab?.let { shareLink(it.url, it.title) }
                    vm.closeSheet()
                },
                onCopyLink = {
                    activeTab?.let { copyToClipboard(it.url) }
                    vm.closeSheet()
                },
                onAddBookmark = {
                    vm.saveCurrentBookmark(toast = getString(R.string.msg_bookmark_saved))
                    vm.closeSheet()
                },
                onSaveReadingList = {
                    vm.saveCurrentToReadingList(toast = getString(R.string.msg_reading_saved))
                    vm.closeSheet()
                },
                onReaderMode = {
                    val t = activeTab
                    val wv = t?.let { engine.peek(it.id) }
                    if (t == null || wv == null || t.isStartPage) {
                        vm.showToast(getString(R.string.msg_open_page_first))
                    } else {
                        ReaderExtractor.extract(wv, t.url) { article ->
                            if (article != null) vm.showSheet(ActiveSheet.Reader(article))
                            else vm.showToast(getString(R.string.reader_unavailable))
                        }
                    }
                },
                onFindInPage = {
                    if (onWebPage) vm.openFindBar()
                    else vm.showToast(getString(R.string.msg_open_page_first))
                },
                onToggleDesktop = {
                    vm.toggleDesktopForActiveTab()
                    vm.closeSheet()
                },
                onZoomChange = { vm.setZoomForActiveHost(it) },
                onTranslate = {
                    val t = activeTab
                    if (t != null && !t.isStartPage) {
                        vm.navigateInActiveTab(UrlResolver.buildTranslateUrl(t.url, "en"))
                    }
                    vm.closeSheet()
                },
                onListen = { toggleSpeech(activeTab?.id) },
                onToggleShield = {
                    vm.toggleShieldForHost(activeHost)
                    vm.closeSheet()
                },
                onScreenshot = {
                    capturePageScreenshot(activeTab?.id)
                    vm.closeSheet()
                },
                onSavePdf = {
                    exportPdf(activeTab?.id, activeTab?.title)
                    vm.closeSheet()
                },
                onAddToHomeScreen = {
                    activeTab?.let { pinShortcut(it.url, it.title) }
                    vm.closeSheet()
                },
                onToggleTheme = { vm.toggleDayNight(effectiveDark) },
                onOpenDownloads = { vm.showSheet(ActiveSheet.Downloads) },
                onOpenSettings = { vm.showSheet(ActiveSheet.Settings) }
            )

            is ActiveSheet.Library -> LibrarySheet(
                initialTab = sheet.initialTab,
                bookmarks = bookmarks,
                readingList = readingList,
                history = history,
                onDismiss = { vm.closeSheet() },
                onOpenUrl = { url, title -> vm.openNewTab(url, title) },
                onDeleteBookmark = { vm.deleteBookmark(it) },
                onDeleteReading = { vm.deleteReadingItem(it) },
                onDeleteHistory = { vm.deleteHistoryItem(it) },
                onClearHistory = { vm.clearHistory(getString(R.string.msg_history_cleared)) }
            )

            ActiveSheet.Downloads -> DownloadsSheet(
                items = downloads,
                onDismiss = { vm.closeSheet() },
                onOpen = { item ->
                    vm.downloadEngine.openFile(
                        com.example.core.DownloadRecord(
                            item.id, item.url, item.fileName, item.localPath, item.mimeType,
                            item.totalBytes, item.downloadedBytes, item.status.code, item.createdAt
                        )
                    )
                },
                onShare = { item ->
                    vm.downloadEngine.shareFile(
                        com.example.core.DownloadRecord(
                            item.id, item.url, item.fileName, item.localPath, item.mimeType,
                            item.totalBytes, item.downloadedBytes, item.status.code, item.createdAt
                        )
                    )
                },
                onPause = { vm.pauseDownload(it) },
                onResume = { vm.resumeDownload(it) },
                onCancel = { vm.cancelDownload(it) },
                onDelete = { vm.deleteDownload(it) }
            )

            ActiveSheet.Settings -> SettingsSheet(
                config = config,
                onDismiss = { vm.closeSheet() },
                onThemeChange = { vm.setThemeMode(it) },
                onPickWallpaper = {
                    wallpaperPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                onResetWallpaper = { vm.setWallpaperPath("") },
                onSearchProviderChange = { vm.setSearchProvider(it) },
                onDesktopDefaultChange = { vm.setDesktopDefault(it) },
                onTextZoomChange = { vm.setTextZoom(it) },
                onAutoCloseChange = { vm.setAutoClosePolicy(it) },
                onSetDefaultBrowser = { requestDefaultBrowser() },
                onShieldChange = { vm.setShieldEnabled(it) },
                onAppLockChange = { enabled ->
                    if (enabled && !PrivacyAuth.canAuthenticate(this)) {
                        vm.showToast(getString(R.string.msg_no_lock))
                    } else vm.setAppLockEnabled(enabled)
                },
                onRequestClearData = { vm.showSheet(ActiveSheet.ClearDataConfirm) }
            )

            is ActiveSheet.Reader -> ReaderModeSheet(
                article = sheet.article,
                onDismiss = { vm.closeSheet() }
            )

            is ActiveSheet.FavoriteEditor -> FavoriteEditorDialog(
                isEdit = sheet.existingId != null,
                initialTitle = sheet.title,
                initialUrl = sheet.url,
                onSave = { title, url -> vm.saveFavorite(sheet.existingId, title, url) },
                onDelete = sheet.existingId?.let { id ->
                    {
                        vm.deleteFavorite(id)
                        vm.closeSheet()
                    }
                },
                onDismiss = { vm.closeSheet() }
            )

            is ActiveSheet.GroupEditor -> GroupEditorDialog(
                isRename = sheet.groupId != null,
                initialName = sheet.currentName,
                onSave = { name ->
                    if (sheet.groupId != null) vm.renameGroup(sheet.groupId, name)
                    else vm.createGroup(name)
                },
                onDismiss = { vm.closeSheet() }
            )

            is ActiveSheet.MoveTab -> MoveTabSheet(
                groups = groups,
                onSelect = { groupId -> vm.moveTabToGroup(sheet.tabId, groupId) },
                onDismiss = { vm.closeSheet() }
            )

            is ActiveSheet.DeleteGroupConfirm -> SimpleConfirmDialog(
                title = getString(R.string.tabs_delete_group),
                body = getString(R.string.tabs_delete_group_confirm, sheet.name, sheet.tabCount),
                confirmText = getString(R.string.action_delete),
                onConfirm = { vm.deleteGroup(sheet.groupId) },
                onDismiss = { vm.closeSheet() }
            )

            ActiveSheet.CloseAllConfirm -> SimpleConfirmDialog(
                title = getString(R.string.tabs_close_all),
                body = getString(R.string.tabs_close_all_confirm),
                confirmText = getString(R.string.tabs_close_all),
                onConfirm = { vm.closeAllUnpinnedInView() },
                onDismiss = { vm.closeSheet() }
            )

            ActiveSheet.ClearDataConfirm -> SimpleConfirmDialog(
                title = getString(R.string.settings_clear_data_title),
                body = getString(R.string.settings_clear_data_body),
                confirmText = getString(R.string.action_delete),
                onConfirm = { vm.clearAllWebsiteData(getString(R.string.msg_data_cleared)) },
                onDismiss = { vm.closeSheet() }
            )

            ActiveSheet.ExitConfirm -> SimpleConfirmDialog(
                title = getString(R.string.exit_confirm_title),
                body = getString(R.string.exit_confirm_body),
                confirmText = getString(R.string.exit_button),
                destructive = false,
                onConfirm = { finish() },
                onDismiss = { vm.closeSheet() }
            )

            is ActiveSheet.SslWarning -> SslWarningDialog(
                host = sheet.host,
                onDismiss = { vm.closeSheet() }
            )
        }
    }

    private fun triggerUnlock() {
        if (!PrivacyAuth.canAuthenticate(this)) {
            vm.unlockApp()
            return
        }
        PrivacyAuth.prompt(
            activity = this,
            title = getString(R.string.lock_title),
            subtitle = getString(R.string.lock_subtitle),
            cancelText = getString(R.string.action_cancel),
            onSuccess = { vm.unlockApp() },
            onFailure = { /* keep lock screen visible */ }
        )
    }

    private fun copyToClipboard(text: String) {
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        cm.setPrimaryClip(ClipData.newPlainText("url", text))
        vm.showToast(getString(R.string.msg_link_copied))
    }

    private fun shareLink(url: String, title: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, url)
        }
        startActivity(Intent.createChooser(intent, title))
    }

    private fun launchVoiceSearch() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PROMPT, getString(R.string.address_placeholder))
        }
        runCatching { voiceLauncher.launch(intent) }
            .onFailure { vm.showToast(getString(R.string.msg_no_voice)) }
    }

    private fun toggleSpeech(tabId: String?) {
        if (vm.isSpeaking.value) {
            tts?.stop()
            vm.setSpeaking(false)
            return
        }
        val wv = engine.peek(tabId) ?: run {
            vm.showToast(getString(R.string.msg_open_page_first))
            return
        }
        ReaderExtractor.extractPlainTextForSpeech(wv) { text ->
            if (text.isBlank()) {
                vm.showToast(getString(R.string.reader_unavailable))
                return@extractPlainTextForSpeech
            }
            if (tts == null) {
                tts = TextToSpeech(this) { status ->
                    if (status == TextToSpeech.SUCCESS) {
                        tts?.language = Locale.getDefault()
                        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "vela_tts")
                        vm.setSpeaking(true)
                    } else {
                        vm.showToast(getString(R.string.msg_no_tts))
                    }
                }
            } else {
                tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "vela_tts")
                vm.setSpeaking(true)
            }
        }
        vm.closeSheet()
    }

    private fun capturePageScreenshot(tabId: String?) {
        val wv = engine.peek(tabId) ?: run {
            vm.showToast(getString(R.string.msg_open_page_first))
            return
        }
        if (wv.width <= 0 || wv.height <= 0) {
            vm.showToast(getString(R.string.msg_screenshot_failed))
            return
        }
        runCatching {
            val bmp = Bitmap.createBitmap(wv.width, wv.height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            wv.draw(canvas)
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, "vela_${System.currentTimeMillis()}.png")
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Vela")
                }
            }
            val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("MediaStore insert failed")
            contentResolver.openOutputStream(uri)?.use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            bmp.recycle()
            vm.showToast(getString(R.string.msg_screenshot_saved))
        }.onFailure {
            vm.showToast(getString(R.string.msg_screenshot_failed))
        }
    }

    private fun exportPdf(tabId: String?, title: String?) {
        val wv = engine.peek(tabId) ?: run {
            vm.showToast(getString(R.string.msg_open_page_first))
            return
        }
        runCatching {
            val pm = getSystemService(Context.PRINT_SERVICE) as PrintManager
            val jobName = (title?.takeIf { it.isNotBlank() } ?: "Vela Page")
            pm.print(jobName, wv.createPrintDocumentAdapter(jobName), PrintAttributes.Builder().build())
            vm.showToast(getString(R.string.msg_pdf_opening))
        }
    }

    private fun pinShortcut(url: String, title: String) {
        if (!UrlResolver.isSafeWebUrl(url)) return
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url), this, MainActivity::class.java)
        val shortcut = ShortcutInfoCompat.Builder(this, "vela_${url.hashCode()}")
            .setShortLabel(title.ifBlank { UrlResolver.displayHost(url) }.take(20))
            .setIcon(IconCompat.createWithResource(this, R.mipmap.ic_launcher))
            .setIntent(intent)
            .build()
        if (ShortcutManagerCompat.requestPinShortcut(this, shortcut, null)) {
            vm.showToast(getString(R.string.msg_shortcut_added))
        }
    }

    private fun requestDefaultBrowser() {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val rm = getSystemService(RoleManager::class.java)
                if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_BROWSER) && !rm.isRoleHeld(RoleManager.ROLE_BROWSER)) {
                    defaultBrowserLauncher.launch(rm.createRequestRoleIntent(RoleManager.ROLE_BROWSER))
                    return
                }
            }
            startActivity(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))
        }
    }
}
