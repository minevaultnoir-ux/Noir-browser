package com.example

import android.app.Activity
import android.app.DownloadManager
import android.app.PictureInPictureParams
import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.ComponentCallbacks2
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.res.AssetManager
import android.content.res.Configuration
import android.content.res.Resources
import android.graphics.Color as AndroidColor
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.util.Rational
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.browser.AppLockHelper
import com.example.browser.PageErrorInfo
import com.example.browser.SafeWebViewFactory
import com.example.browser.WebViewCallbacks
import com.example.browser.WebViewPool
import com.example.data.AdBlocker
import com.example.data.DownloadEntity
import com.example.data.UrlUtils
import com.example.ui.components.AppLockOverlay
import com.example.ui.components.BrowseScreen
import com.example.ui.components.ClearDataConfirmDialog
import com.example.ui.components.DownloadsSheet
import com.example.ui.components.EditAddressSheet
import com.example.ui.components.ExternalAppDialog
import com.example.ui.components.HistorySheet
import com.example.ui.components.HomeScreen
import com.example.ui.components.MoreMenuSheet
import com.example.ui.components.OpenPagesScreen
import com.example.ui.components.PothBottomBar
import com.example.ui.components.SavedPagesSheet
import com.example.ui.components.SettingsSheet
import com.example.ui.components.ShortcutEditorDialog
import com.example.ui.state.BrowserScreen
import com.example.ui.state.BrowserSheet
import com.example.ui.state.BrowserViewModel
import com.example.ui.theme.LightAccent
import com.example.ui.theme.LightTextPrimary
import com.example.ui.theme.LightTextSecondary
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.NoirGlassTier
import com.example.ui.theme.PothTheme
import com.example.ui.theme.noirGlassSurface
import java.util.Locale

/**
 * Preserves the Activity ContextWrapper chain (needed by Compose, Dialog, ModalBottomSheet,
 * and AndroidView) while serving localized Bangla/English resources instantaneously.
 */
private class LocalizedContextWrapper(
    base: Context,
    private val localizedResources: Resources
) : ContextWrapper(base) {
    override fun getResources(): Resources = localizedResources
    override fun getAssets(): AssetManager = localizedResources.assets
}

class MainActivity : ComponentActivity() {

    private var viewModelOrNull: BrowserViewModel? = null
    private var startupError: String? = null

    private var filePathCallback: ValueCallback<Array<Uri>>? = null
    private var fullscreenView by mutableStateOf<View?>(null)
    private var fullscreenCallback: WebChromeClient.CustomViewCallback? = null
    private var savedOrientationBeforeFullscreen: Int = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    private var isInPipMode by mutableStateOf(false)

    private var hasStoppedOnce = false
    private var isAuthenticating = false
    private var skipNextLock = false
    private var lastReportedBarsVisible: Boolean? = null
    private var downloadReceiverRegistered = false

    private val downloadCompleteReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != DownloadManager.ACTION_DOWNLOAD_COMPLETE) return
            val id = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L)
            if (id < 0L) return
            val statusResult = queryDownloadStatus(id) ?: return
            val (status, fileTitle) = statusResult
            val vm = viewModelOrNull ?: return
            vm.updateDownloadStatus(id, status)
            val ctx = localizedContext()
            when (status) {
                DownloadEntity.STATUS_SUCCESS ->
                    vm.showToast(ctx.getString(R.string.download_completed, fileTitle))
                DownloadEntity.STATUS_FAILED ->
                    vm.showToast(ctx.getString(R.string.download_failed))
            }
        }
    }

    private val fileChooserLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val callback = filePathCallback
        filePathCallback = null
        if (callback == null) return@registerForActivityResult

        if (result.resultCode != Activity.RESULT_OK || result.data == null) {
            callback.onReceiveValue(null)
            return@registerForActivityResult
        }

        val data = result.data
        val uris = mutableListOf<Uri>()
        data?.clipData?.let { clip ->
            for (i in 0 until clip.itemCount) {
                clip.getItemAt(i).uri?.let { uris.add(it) }
            }
        } ?: data?.data?.let { uris.add(it) }

        callback.onReceiveValue(if (uris.isEmpty()) null else uris.toTypedArray())
    }

    private val legacyLockLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        isAuthenticating = false
        if (result.resultCode == Activity.RESULT_OK) {
            viewModelOrNull?.unlock()
        }
    }

    private val webViewCallbacks = object : WebViewCallbacks {
        override fun onPageStarted(tabId: String, url: String) {
            lastReportedBarsVisible = true
            runOnUiThread { viewModelOrNull?.onPageStarted(tabId, url) }
        }

        override fun onPageFinished(tabId: String, url: String, title: String, saveHistory: Boolean) {
            runOnUiThread { viewModelOrNull?.onPageFinished(tabId, url, title, saveHistory) }
        }

        override fun onUrlUpdated(tabId: String, url: String) {
            runOnUiThread { viewModelOrNull?.onUrlUpdated(tabId, url) }
        }

        override fun onTitleChanged(tabId: String, title: String) {
            runOnUiThread { viewModelOrNull?.onTitleChanged(tabId, title) }
        }

        override fun onProgressChanged(tabId: String, progress: Int) {
            runOnUiThread { viewModelOrNull?.onProgressChanged(tabId, progress) }
        }

        override fun onHistoryStateChanged(tabId: String, canGoBack: Boolean, canGoForward: Boolean) {
            runOnUiThread { viewModelOrNull?.onHistoryStateChanged(tabId, canGoBack, canGoForward) }
        }

        override fun onPageError(tabId: String, error: PageErrorInfo) {
            lastReportedBarsVisible = true
            runOnUiThread { viewModelOrNull?.onPageError(tabId, error) }
        }

        override fun onErrorCleared(tabId: String) {
            runOnUiThread { viewModelOrNull?.onErrorCleared(tabId) }
        }

        override fun onScrollChanged(tabId: String, scrollY: Int, oldScrollY: Int) {
            if (fullscreenView != null || isInPipMode) return
            val delta = scrollY - oldScrollY
            if (delta > 28 && scrollY > 120) {
                if (lastReportedBarsVisible != false) {
                    lastReportedBarsVisible = false
                    runOnUiThread { viewModelOrNull?.setBarsVisible(false) }
                }
            } else if (delta < -18 || scrollY <= 40) {
                if (lastReportedBarsVisible != true) {
                    lastReportedBarsVisible = true
                    runOnUiThread { viewModelOrNull?.setBarsVisible(true) }
                }
            }
        }

        override fun onPopupBlocked(tabId: String) {
            runOnUiThread {
                viewModelOrNull?.showToast(localizedContext().getString(R.string.msg_popup_blocked))
            }
        }

        override fun onExternalAppRequest(tabId: String, scheme: String, rawUri: String, sourceDomain: String) {
            runOnUiThread {
                viewModelOrNull?.requestExternalApp(tabId, scheme, rawUri, sourceDomain)
            }
        }

        override fun onRendererCrashed(tabId: String, webView: WebView) {
            lastReportedBarsVisible = true
            runOnUiThread {
                webViewPool.removeAndDestroy(tabId)
                viewModelOrNull?.onRendererCrashed(tabId)
            }
        }

        override fun onDownloadStarted(fileName: String, url: String, downloadId: Long, mimeType: String) {
            runOnUiThread {
                viewModelOrNull?.recordDownload(fileName, url, downloadId, mimeType)
                viewModelOrNull?.showToast(localizedContext().getString(R.string.download_started, fileName))
            }
        }

        override fun onDownloadDuplicate() {
            runOnUiThread {
                viewModelOrNull?.showToast(localizedContext().getString(R.string.download_duplicate))
            }
        }

        override fun onDownloadBlockedHttp() {
            runOnUiThread {
                viewModelOrNull?.showToast(localizedContext().getString(R.string.download_blocked_http))
            }
        }

        override fun onDownloadFailed() {
            runOnUiThread {
                viewModelOrNull?.showToast(localizedContext().getString(R.string.download_failed))
            }
        }

        override fun onShowFullscreen(view: View, callback: WebChromeClient.CustomViewCallback) {
            runOnUiThread {
                if (fullscreenView == null) {
                    savedOrientationBeforeFullscreen = requestedOrientation
                }
                fullscreenCallback?.onCustomViewHidden()
                fullscreenView = view
                fullscreenCallback = callback
                window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                setSystemBarsHidden(true)
            }
        }

        override fun onHideFullscreen() {
            runOnUiThread { exitFullscreen() }
        }

        override fun onShowFileChooser(
            filePathCallback: ValueCallback<Array<Uri>>,
            params: WebChromeClient.FileChooserParams
        ): Boolean {
            this@MainActivity.filePathCallback?.onReceiveValue(null)
            this@MainActivity.filePathCallback = filePathCallback

            val acceptTypes = params.acceptTypes
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?: emptyList()

            val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = when {
                    acceptTypes.size == 1 -> acceptTypes.first()
                    else -> "*/*"
                }
                if (acceptTypes.size > 1) {
                    putExtra(Intent.EXTRA_MIME_TYPES, acceptTypes.toTypedArray())
                }
                if (params.mode == WebChromeClient.FileChooserParams.MODE_OPEN_MULTIPLE) {
                    putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                }
            }

            return runCatching {
                skipNextLock = true
                fileChooserLauncher.launch(intent)
                true
            }.getOrElse {
                skipNextLock = false
                this@MainActivity.filePathCallback?.onReceiveValue(null)
                this@MainActivity.filePathCallback = null
                false
            }
        }

        override fun isAdBlockEnabled(): Boolean = viewModelOrNull?.prefs?.value?.adBlockEnabled ?: true
        override fun isDesktopSite(): Boolean = viewModelOrNull?.prefs?.value?.desktopSite ?: false
        override fun isDataSaver(): Boolean = viewModelOrNull?.prefs?.value?.dataSaverEnabled ?: false
        override fun isNightMode(): Boolean = viewModelOrNull?.prefs?.value?.nightMode ?: false
    }

    private val webViewPool: WebViewPool by lazy {
        WebViewPool(maxLive = 3) { tabId, url, isPrivate ->
            SafeWebViewFactory.create(
                context = applicationContext,
                tabId = tabId,
                initialUrl = url,
                isPrivate = isPrivate,
                callbacks = webViewCallbacks
            )
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Guarantee a crisp white window background immediately so launch can never look black.
        window.setBackgroundDrawable(ColorDrawable(AndroidColor.WHITE))

        runCatching {
            enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
                navigationBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
            )
        }.onFailure { err ->
            Log.e(TAG, "Edge-to-edge setup warning", err)
        }

        runCatching {
            WebView.setWebContentsDebuggingEnabled(false)
        }.onFailure { err ->
            Log.e(TAG, "WebView debug flag skipped", err)
        }

        val vm = try {
            ViewModelProvider(this)[BrowserViewModel::class.java].also { created ->
                created.attachWebViewHooks(
                    destroyTab = { tabId -> webViewPool.removeAndDestroy(tabId) },
                    clearAllCachesAndHistory = { webViewPool.clearCachesAndHistory() }
                )
            }
        } catch (err: Throwable) {
            Log.e(TAG, "Startup initialization failed", err)
            startupError = err.localizedMessage ?: err::class.java.simpleName
            null
        }
        viewModelOrNull = vm

        registerDownloadReceiver()

        if (vm != null) {
            runCatching { handleIncomingIntent(intent) }
                .onFailure { err -> Log.e(TAG, "Incoming intent handling failed", err) }
        }

        setContent {
            val errorMsg = startupError
            if (vm == null || errorMsg != null) {
                StartupErrorScreen(
                    detail = errorMsg ?: "Could not initialize browser.",
                    onRetry = { recreate() }
                )
                return@setContent
            }

            NoirBrowserRoot(viewModel = vm)
        }
    }

    @Composable
    private fun NoirBrowserRoot(viewModel: BrowserViewModel) {
        val prefs by viewModel.prefs.collectAsStateWithLifecycle()
        val screen by viewModel.screen.collectAsStateWithLifecycle()
        val tabs by viewModel.tabs.collectAsStateWithLifecycle()
        val activeTabId by viewModel.activeTabId.collectAsStateWithLifecycle()
        val sheet by viewModel.sheet.collectAsStateWithLifecycle()
        val shortcuts by viewModel.shortcuts.collectAsStateWithLifecycle()
        val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
        val history by viewModel.history.collectAsStateWithLifecycle()
        val downloads by viewModel.downloads.collectAsStateWithLifecycle()
        val privateMode by viewModel.privateMode.collectAsStateWithLifecycle()
        val barsVisible by viewModel.barsVisible.collectAsStateWithLifecycle()
        val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
        val externalPrompt by viewModel.externalAppPrompt.collectAsStateWithLifecycle()
        val isLocked by viewModel.isLocked.collectAsStateWithLifecycle()

        val activeTab = remember(tabs, activeTabId) {
            tabs.firstOrNull { it.id == activeTabId }
        }

        // Runtime Bangla / English locale switching that preserves the Activity ContextWrapper chain.
        val baseContext = LocalContext.current
        val baseConfig = LocalConfiguration.current
        val (localizedConfig, localizedCtx) = remember(prefs.language, baseConfig, baseContext) {
            val locale = Locale(prefs.language)
            val cfg = Configuration(baseConfig).apply { setLocale(locale) }
            val res = runCatching { baseContext.createConfigurationContext(cfg).resources }
                .getOrDefault(baseContext.resources)
            cfg to LocalizedContextWrapper(baseContext, res)
        }

        // Sync active tab, pause background WebViews, and keep CookieManager aligned with active tab privacy
        LaunchedEffect(activeTabId, screen, activeTab?.isPrivate) {
            val activeWebTabId = if (screen == BrowserScreen.WEB) activeTabId else null
            webViewPool.setActiveTab(activeWebTabId)
            if (screen == BrowserScreen.WEB && activeTab != null) {
                runCatching {
                    CookieManager.getInstance().setAcceptCookie(!activeTab.isPrivate)
                }
            }
        }

        // Sync DownloadManager statuses whenever the user opens the Downloads sheet
        LaunchedEffect(sheet) {
            if (sheet is BrowserSheet.Downloads) {
                syncAllDownloadStatuses(downloads)
            }
        }

        LaunchedEffect(isLocked) {
            if (isLocked && !isAuthenticating) {
                triggerAppLockPrompt()
            }
        }

        val view = LocalView.current
        SideEffect {
            runCatching {
                val bgColor = if (prefs.nightMode) AndroidColor.parseColor("#14171A") else AndroidColor.WHITE
                window.setBackgroundDrawable(ColorDrawable(bgColor))
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !prefs.nightMode
                controller.isAppearanceLightNavigationBars = !prefs.nightMode
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    window.isNavigationBarContrastEnforced = false
                }
            }
        }

        BackHandler(
            enabled = fullscreenView != null ||
                sheet !is BrowserSheet.None ||
                externalPrompt != null ||
                screen == BrowserScreen.WEB ||
                screen == BrowserScreen.OPEN_PAGES
        ) {
            when {
                fullscreenView != null -> exitFullscreen()
                externalPrompt != null -> viewModel.dismissExternalAppPrompt()
                sheet !is BrowserSheet.None -> viewModel.closeSheet()
                screen == BrowserScreen.WEB -> {
                    val tab = viewModel.activeTab()
                    val wv = tab?.let { webViewPool.peek(it.id) }
                    if (wv != null && wv.canGoBack()) {
                        wv.goBack()
                    } else {
                        viewModel.goHome()
                    }
                }
                screen == BrowserScreen.OPEN_PAGES -> viewModel.goHome()
            }
        }

        CompositionLocalProvider(
            LocalContext provides localizedCtx,
            LocalConfiguration provides localizedConfig
        ) {
            MyApplicationTheme(nightMode = prefs.nightMode) {
                val colors = PothTheme.colors
                val showBottomBar = !isInPipMode && when (screen) {
                    BrowserScreen.WEB -> {
                        barsVisible ||
                            activeTab?.isLoading == true ||
                            activeTab?.error != null ||
                            activeTab?.crashed == true
                    }
                    else -> true
                }

                val canGoBack = screen != BrowserScreen.HOME

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.bg)
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            when (screen) {
                                BrowserScreen.HOME -> {
                                    HomeScreen(
                                        shortcuts = shortcuts,
                                        bookmarks = bookmarks,
                                        history = history,
                                        privateMode = privateMode,
                                        onToggleLanguage = { viewModel.toggleLanguage() },
                                        onSearch = { raw ->
                                            val created = viewModel.searchOrOpen(raw, openNewTab = true)
                                            if (created != null) {
                                                webViewPool.setActiveTab(created.id)
                                            }
                                        },
                                        onOpenShortcut = { shortcut ->
                                            val created = viewModel.openNewTab(shortcut.url, shortcut.title)
                                            webViewPool.setActiveTab(created.id)
                                        },
                                        onOpenBookmark = { url, title ->
                                            val created = viewModel.openNewTab(url, title)
                                            webViewPool.setActiveTab(created.id)
                                        },
                                        onAddShortcut = {
                                            viewModel.openSheet(BrowserSheet.ShortcutEditor(null))
                                        },
                                        onEditShortcut = { shortcut ->
                                            viewModel.openSheet(BrowserSheet.ShortcutEditor(shortcut))
                                        }
                                    )
                                }

                                BrowserScreen.WEB -> {
                                    val tab = activeTab
                                    if (tab != null) {
                                        BrowseScreen(
                                            tab = tab,
                                            allTabs = tabs,
                                            barsVisible = barsVisible && !isInPipMode,
                                            obtainWebView = { tabId, url, isPrivate ->
                                                webViewPool.getOrCreate(tabId, url, isPrivate)
                                            },
                                            peekWebView = { tabId -> webViewPool.peek(tabId) },
                                            onSelectTab = { tabId ->
                                                viewModel.selectTab(tabId)
                                                webViewPool.setActiveTab(tabId)
                                            },
                                            onCloseTab = { tabId ->
                                                viewModel.closeTab(tabId)
                                            },
                                            onAddressTap = {
                                                viewModel.openSheet(BrowserSheet.EditAddress(tab.url))
                                            },
                                            onForward = {
                                                val wv = webViewPool.peek(tab.id)
                                                if (wv != null && wv.canGoForward()) {
                                                    wv.goForward()
                                                }
                                            },
                                            onReloadOrStop = {
                                                val wv = webViewPool.peek(tab.id)
                                                if (tab.isLoading) {
                                                    wv?.stopLoading()
                                                } else if (tab.crashed) {
                                                    viewModel.onErrorCleared(tab.id)
                                                    webViewPool.recreateForTab(tab.id, tab.url, tab.isPrivate)
                                                } else {
                                                    viewModel.onErrorCleared(tab.id)
                                                    wv?.reload() ?: webViewPool.getOrCreate(tab.id, tab.url, tab.isPrivate)
                                                }
                                            },
                                            onRetry = {
                                                val target = tab.error?.url?.takeIf { UrlUtils.isSafeHttpUrl(it) } ?: tab.url
                                                viewModel.onErrorCleared(tab.id)
                                                val wv = webViewPool.peek(tab.id)
                                                if (wv != null && UrlUtils.isSafeHttpUrl(target)) {
                                                    wv.loadUrl(target)
                                                } else {
                                                    webViewPool.recreateForTab(tab.id, target, tab.isPrivate)
                                                }
                                            },
                                            onReloadCrashed = {
                                                viewModel.onErrorCleared(tab.id)
                                                webViewPool.recreateForTab(tab.id, tab.url, tab.isPrivate)
                                            },
                                            onOpenExternal = { url ->
                                                openExternalHttpUrl(url)
                                            }
                                        )
                                    } else {
                                        LaunchedEffect(Unit) { viewModel.goHome() }
                                    }
                                }

                                BrowserScreen.OPEN_PAGES -> {
                                    OpenPagesScreen(
                                        tabs = tabs,
                                        activeTabId = activeTabId,
                                        onSelectTab = { tabId -> viewModel.selectTab(tabId) },
                                        onCloseTab = { tabId -> viewModel.closeTab(tabId) },
                                        onOpenNewPage = { viewModel.goHome() }
                                    )
                                }
                            }
                        }

                        val isMoreOpen = sheet !is BrowserSheet.None &&
                            sheet !is BrowserSheet.EditAddress &&
                            sheet !is BrowserSheet.ShortcutEditor

                        PothBottomBar(
                            visible = showBottomBar,
                            currentScreen = screen,
                            isMoreOpen = isMoreOpen,
                            canGoBack = canGoBack,
                            openTabsCount = tabs.size,
                            onBack = {
                                when (screen) {
                                    BrowserScreen.WEB -> {
                                        val tab = viewModel.activeTab()
                                        val wv = tab?.let { webViewPool.peek(it.id) }
                                        if (wv != null && wv.canGoBack()) {
                                            wv.goBack()
                                        } else {
                                            viewModel.goHome()
                                        }
                                    }
                                    BrowserScreen.OPEN_PAGES -> viewModel.goHome()
                                    BrowserScreen.HOME -> Unit
                                }
                            },
                            onHome = { viewModel.goHome() },
                            onOpenPages = { viewModel.openPagesList() },
                            onMore = { viewModel.openSheet(BrowserSheet.MoreMenu) }
                        )
                    }

                    if (!isInPipMode) {
                        AnimatedVisibility(
                            visible = !toastMessage.isNullOrBlank(),
                            enter = fadeIn(),
                            exit = fadeOut(),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(bottom = if (showBottomBar) 96.dp else 18.dp)
                                .padding(horizontal = 20.dp)
                        ) {
                            toastMessage?.let { msg ->
                                ToastBanner(
                                    message = msg,
                                    onDismiss = { viewModel.dismissToast() }
                                )
                            }
                        }
                    }

                    // Fullscreen HTML5 / YouTube video container
                    fullscreenView?.let { customView ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black)
                        ) {
                            AndroidView(
                                factory = { ctx ->
                                    FrameLayout(ctx).apply {
                                        (customView.parent as? ViewGroup)?.removeView(customView)
                                        addView(
                                            customView,
                                            ViewGroup.LayoutParams(
                                                ViewGroup.LayoutParams.MATCH_PARENT,
                                                ViewGroup.LayoutParams.MATCH_PARENT
                                            )
                                        )
                                    }
                                },
                                onRelease = { container -> container.removeAllViews() },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    if (isLocked && !isInPipMode) {
                        AppLockOverlay(
                            onUnlockClick = { triggerAppLockPrompt() }
                        )
                    }
                }

                if (!isInPipMode) {
                    when (val currentSheet = sheet) {
                        BrowserSheet.None -> Unit

                        BrowserSheet.MoreMenu -> {
                            MoreMenuSheet(
                                desktopSite = prefs.desktopSite,
                                privateMode = privateMode,
                                nightMode = prefs.nightMode,
                                onToggleDesktopSite = { enabled ->
                                    applyDesktopSiteChange(enabled)
                                },
                                onTranslateBangla = {
                                    viewModel.closeSheet()
                                    val tab = viewModel.activeTab()
                                    if (screen == BrowserScreen.WEB && tab != null && UrlUtils.isSafeHttpUrl(tab.url)) {
                                        val translateUrl = UrlUtils.googleTranslateToBanglaUrl(tab.url)
                                        val wv = webViewPool.peek(tab.id)
                                        if (wv != null) {
                                            wv.loadUrl(translateUrl)
                                        } else {
                                            viewModel.searchOrOpen(translateUrl, openNewTab = false)
                                        }
                                    } else {
                                        viewModel.showToast(localizedCtx.getString(R.string.msg_open_page_first))
                                    }
                                },
                                onOpenSavedPages = {
                                    viewModel.openSheet(BrowserSheet.SavedPages)
                                },
                                onOpenDownloads = {
                                    viewModel.openSheet(BrowserSheet.Downloads)
                                },
                                onOpenHistory = {
                                    viewModel.openSheet(BrowserSheet.History)
                                },
                                onTogglePrivateMode = {
                                    viewModel.togglePrivateMode(
                                        onMsg = localizedCtx.getString(R.string.msg_private_on),
                                        offMsg = localizedCtx.getString(R.string.msg_private_off)
                                    )
                                    viewModel.closeSheet()
                                },
                                onToggleNightMode = { enabled ->
                                    applyNightModeChange(enabled)
                                },
                                onOpenSettings = {
                                    viewModel.openSheet(BrowserSheet.Settings)
                                },
                                onDismiss = { viewModel.closeSheet() }
                            )
                        }

                        BrowserSheet.SavedPages -> {
                            SavedPagesSheet(
                                bookmarks = bookmarks,
                                canSaveCurrent = screen == BrowserScreen.WEB && activeTab != null,
                                onSaveCurrent = {
                                    viewModel.saveCurrentPage(
                                        messageSaved = localizedCtx.getString(R.string.msg_page_saved),
                                        messageAlready = localizedCtx.getString(R.string.saved_already),
                                        messageNoPage = localizedCtx.getString(R.string.msg_open_page_first)
                                    )
                                },
                                onOpenUrl = { url, title ->
                                    val tab = viewModel.openNewTab(url, title)
                                    webViewPool.setActiveTab(tab.id)
                                },
                                onDeleteBookmark = { url ->
                                    viewModel.removeBookmark(
                                        url = url,
                                        messageRemoved = localizedCtx.getString(R.string.msg_page_removed)
                                    )
                                },
                                onDismiss = { viewModel.closeSheet() }
                            )
                        }

                        BrowserSheet.History -> {
                            HistorySheet(
                                history = history,
                                onOpenUrl = { url, title ->
                                    val tab = viewModel.openNewTab(url, title)
                                    webViewPool.setActiveTab(tab.id)
                                },
                                onDeleteItem = { id -> viewModel.deleteHistoryItem(id) },
                                onClearAll = {
                                    viewModel.clearHistory(localizedCtx.getString(R.string.msg_history_cleared))
                                },
                                onDismiss = { viewModel.closeSheet() }
                            )
                        }

                        BrowserSheet.Downloads -> {
                            DownloadsSheet(
                                downloads = downloads,
                                onOpenSystemDownloads = { openSystemDownloads() },
                                onOpenDownload = { item -> openDownloadedFile(item) },
                                onShareDownload = { item -> shareDownloadedFile(item) },
                                onDismiss = { viewModel.closeSheet() }
                            )
                        }

                        BrowserSheet.Settings -> {
                            SettingsSheet(
                                prefs = prefs,
                                onToggleDesktopSite = { enabled ->
                                    applyDesktopSiteChange(enabled)
                                },
                                onToggleAdBlock = { enabled ->
                                    viewModel.setAdBlock(enabled)
                                },
                                onToggleDataSaver = { enabled ->
                                    viewModel.setDataSaver(enabled)
                                    val desktop = viewModel.prefs.value.desktopSite
                                    webViewPool.applyToAllLive { wv ->
                                        SafeWebViewFactory.applySettings(wv, desktop, enabled)
                                    }
                                },
                                onToggleAppLock = { enabled ->
                                    if (enabled && !AppLockHelper.isDeviceLockAvailable(this@MainActivity)) {
                                        viewModel.showToast(localizedCtx.getString(R.string.lock_unavailable))
                                    } else {
                                        viewModel.setAppLock(enabled)
                                    }
                                },
                                onSelectLanguage = { code ->
                                    viewModel.setLanguage(code)
                                },
                                onSelectSearchEngine = { engine ->
                                    viewModel.setSearchEngine(engine)
                                },
                                onOpenClearData = {
                                    viewModel.openSheet(BrowserSheet.ConfirmClearData)
                                },
                                onDismiss = { viewModel.closeSheet() }
                            )
                        }

                        is BrowserSheet.EditAddress -> {
                            EditAddressSheet(
                                initialUrl = currentSheet.initialUrl,
                                bookmarks = bookmarks,
                                history = history,
                                onSubmit = { raw ->
                                    val targetTab = viewModel.searchOrOpen(raw, openNewTab = false)
                                    if (targetTab != null) {
                                        val wv = webViewPool.peek(targetTab.id)
                                        if (wv != null && UrlUtils.isSafeHttpUrl(targetTab.url)) {
                                            wv.loadUrl(targetTab.url)
                                        }
                                    }
                                },
                                onDismiss = { viewModel.closeSheet() }
                            )
                        }

                        is BrowserSheet.ShortcutEditor -> {
                            ShortcutEditorDialog(
                                existing = currentSheet.existing,
                                onSave = { title, url ->
                                    viewModel.saveShortcut(currentSheet.existing?.id, title, url)
                                },
                                onDelete = currentSheet.existing?.let { existing ->
                                    { viewModel.deleteShortcut(existing.id) }
                                },
                                onDismiss = { viewModel.closeSheet() }
                            )
                        }

                        BrowserSheet.ConfirmClearData -> {
                            ClearDataConfirmDialog(
                                onConfirm = {
                                    viewModel.clearAllBrowsingData(
                                        localizedCtx.getString(R.string.msg_data_cleared)
                                    )
                                },
                                onDismiss = { viewModel.closeSheet() }
                            )
                        }
                    }

                    externalPrompt?.let { prompt ->
                        ExternalAppDialog(
                            prompt = prompt,
                            onAllow = {
                                viewModel.dismissExternalAppPrompt()
                                openExternalSchemeSafe(prompt.rawUri)
                            },
                            onDismiss = { viewModel.dismissExternalAppPrompt() }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (viewModelOrNull != null) {
            runCatching { handleIncomingIntent(intent) }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        // Enter Picture-in-Picture automatically when leaving while watching fullscreen video (API 26+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && fullscreenView != null && !isInPipMode) {
            runCatching {
                val params = PictureInPictureParams.Builder()
                    .setAspectRatio(Rational(16, 9))
                    .build()
                enterPictureInPictureMode(params)
            }
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInPipMode = isInPictureInPictureMode
        if (!isInPictureInPictureMode && fullscreenView != null) {
            setSystemBarsHidden(true)
        }
    }

    override fun onPause() {
        super.onPause()
        // Keep active WebView playing during PiP video mode
        if (!isInPipMode) {
            webViewPool.setHostResumed(false)
        }
    }

    override fun onStop() {
        super.onStop()
        hasStoppedOnce = true
        val vm = viewModelOrNull ?: return
        if (skipNextLock) {
            skipNextLock = false
            return
        }
        if (vm.prefs.value.appLockEnabled && !isAuthenticating && !isInPipMode) {
            vm.lockIfEnabled()
        }
    }

    override fun onResume() {
        super.onResume()
        webViewPool.setHostResumed(true)
        val vm = viewModelOrNull ?: return
        if (hasStoppedOnce && vm.isLocked.value && !isAuthenticating) {
            triggerAppLockPrompt()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) {
            webViewPool.onTrimMemory()
        }
    }

    override fun onDestroy() {
        if (downloadReceiverRegistered) {
            runCatching { unregisterReceiver(downloadCompleteReceiver) }
            downloadReceiverRegistered = false
        }
        filePathCallback?.onReceiveValue(null)
        filePathCallback = null
        fullscreenCallback?.onCustomViewHidden()
        fullscreenCallback = null
        fullscreenView = null
        runCatching { webViewPool.destroyAll() }
        super.onDestroy()
    }

    private fun registerDownloadReceiver() {
        if (downloadReceiverRegistered) return
        runCatching {
            val filter = IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE)
            ContextCompat.registerReceiver(
                this,
                downloadCompleteReceiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            downloadReceiverRegistered = true
        }.onFailure { err ->
            Log.e(TAG, "Download receiver registration failed", err)
        }
    }

    private fun queryDownloadStatus(downloadId: Long): Pair<String, String>? {
        return runCatching {
            val dm = getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val query = DownloadManager.Query().setFilterById(downloadId)
            dm.query(query)?.use { cursor ->
                if (!cursor.moveToFirst()) return null
                val statusIdx = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
                val titleIdx = cursor.getColumnIndex(DownloadManager.COLUMN_TITLE)
                val dmStatus = if (statusIdx >= 0) cursor.getInt(statusIdx) else -1
                val title = if (titleIdx >= 0) cursor.getString(titleIdx).orEmpty() else "download"
                val mapped = when (dmStatus) {
                    DownloadManager.STATUS_SUCCESSFUL -> DownloadEntity.STATUS_SUCCESS
                    DownloadManager.STATUS_FAILED -> DownloadEntity.STATUS_FAILED
                    DownloadManager.STATUS_PAUSED -> DownloadEntity.STATUS_PAUSED
                    DownloadManager.STATUS_PENDING -> DownloadEntity.STATUS_PENDING
                    else -> DownloadEntity.STATUS_RUNNING
                }
                mapped to title
            }
        }.getOrNull()
    }

    private fun syncAllDownloadStatuses(items: List<DownloadEntity>) {
        val vm = viewModelOrNull ?: return
        items.filter { it.downloadId >= 0L && it.status != DownloadEntity.STATUS_SUCCESS }.forEach { entry ->
            val result = queryDownloadStatus(entry.downloadId)
            if (result != null && result.first != entry.status) {
                vm.updateDownloadStatus(entry.downloadId, result.first)
            }
        }
    }

    private fun openDownloadedFile(item: DownloadEntity) {
        val vm = viewModelOrNull ?: return
        val ctx = localizedContext()
        if (item.downloadId < 0L) {
            vm.showToast(ctx.getString(R.string.download_file_missing))
            return
        }
        runCatching {
            val dm = getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val uri = dm.getUriForDownloadedFile(item.downloadId)
            if (uri == null) {
                vm.showToast(ctx.getString(R.string.download_file_missing))
                return
            }
            val mime = item.mimeType.ifBlank { dm.getMimeTypeForDownloadedFile(item.downloadId) ?: "*/*" }
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mime)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            skipNextLock = true
            startActivity(intent)
        }.onFailure {
            skipNextLock = false
            vm.showToast(ctx.getString(R.string.msg_no_app))
        }
    }

    private fun shareDownloadedFile(item: DownloadEntity) {
        val vm = viewModelOrNull ?: return
        val ctx = localizedContext()
        if (item.downloadId < 0L) {
            vm.showToast(ctx.getString(R.string.download_file_missing))
            return
        }
        runCatching {
            val dm = getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val uri = dm.getUriForDownloadedFile(item.downloadId)
            if (uri == null) {
                vm.showToast(ctx.getString(R.string.download_file_missing))
                return
            }
            val mime = item.mimeType.ifBlank { dm.getMimeTypeForDownloadedFile(item.downloadId) ?: "*/*" }
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = mime
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            skipNextLock = true
            startActivity(Intent.createChooser(shareIntent, item.fileName))
        }.onFailure {
            skipNextLock = false
            vm.showToast(ctx.getString(R.string.msg_no_app))
        }
    }

    private fun localizedContext(): Context {
        val lang = viewModelOrNull?.prefs?.value?.language ?: "en"
        val locale = Locale(lang)
        val cfg = Configuration(resources.configuration).apply { setLocale(locale) }
        return runCatching { createConfigurationContext(cfg) }.getOrDefault(this)
    }

    private fun applyDesktopSiteChange(enabled: Boolean) {
        val vm = viewModelOrNull ?: return
        vm.setDesktopSite(enabled)
        val dataSaver = vm.prefs.value.dataSaverEnabled
        webViewPool.applyToAllLive { wv ->
            SafeWebViewFactory.applySettings(wv, enabled, dataSaver)
            wv.reload()
        }
    }

    private fun applyNightModeChange(enabled: Boolean) {
        val vm = viewModelOrNull ?: return
        vm.setNightMode(enabled)
        val bgColor = if (enabled) AndroidColor.parseColor("#14171A") else AndroidColor.WHITE
        webViewPool.applyToAllLive { wv ->
            wv.setBackgroundColor(bgColor)
        }
    }

    private fun triggerAppLockPrompt() {
        val vm = viewModelOrNull ?: return
        if (isAuthenticating) return
        val ctx = localizedContext()
        isAuthenticating = true
        runCatching {
            AppLockHelper.authenticate(
                activity = this,
                title = ctx.getString(R.string.lock_title),
                subtitle = ctx.getString(R.string.lock_desc),
                cancelLabel = ctx.getString(R.string.shortcut_cancel),
                onSuccess = {
                    isAuthenticating = false
                    vm.unlock()
                },
                onUnavailable = {
                    isAuthenticating = false
                    vm.setAppLock(false)
                    vm.unlock()
                    vm.showToast(ctx.getString(R.string.lock_unavailable))
                },
                onFailure = {
                    isAuthenticating = false
                },
                fallbackLauncher = { intent ->
                    runCatching {
                        legacyLockLauncher.launch(intent)
                    }.onFailure {
                        isAuthenticating = false
                    }
                }
            )
        }.onFailure {
            isAuthenticating = false
            vm.unlock()
        }
    }

    private fun handleIncomingIntent(intent: Intent?) {
        val vm = viewModelOrNull ?: return
        if (intent?.action != Intent.ACTION_VIEW) return
        val data = intent.dataString ?: return
        val clean = UrlUtils.stripControlChars(data).trim()
        if (UrlUtils.isSafeHttpUrl(clean)) {
            val tab = vm.openNewTab(clean)
            webViewPool.setActiveTab(tab.id)
        }
    }

    private fun openSystemDownloads() {
        val vm = viewModelOrNull ?: return
        runCatching {
            val intent = Intent(DownloadManager.ACTION_VIEW_DOWNLOADS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            skipNextLock = true
            startActivity(intent)
        }.onFailure {
            skipNextLock = false
            vm.showToast(localizedContext().getString(R.string.msg_no_app))
        }
    }

    private fun openExternalHttpUrl(url: String) {
        val vm = viewModelOrNull ?: return
        val clean = UrlUtils.stripControlChars(url).trim()
        if (!UrlUtils.isSafeHttpUrl(clean)) return
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(clean)).apply {
                addCategory(Intent.CATEGORY_BROWSABLE)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            skipNextLock = true
            startActivity(intent)
        }.onFailure {
            skipNextLock = false
            vm.showToast(localizedContext().getString(R.string.msg_no_app))
        }
    }

    private fun openExternalSchemeSafe(rawUri: String) {
        val vm = viewModelOrNull ?: return
        val clean = UrlUtils.stripControlChars(rawUri).trim()
        if (UrlUtils.isBlockedInternalScheme(clean)) return

        val ctx = localizedContext()
        try {
            val intent = if (clean.startsWith("intent:", ignoreCase = true)) {
                val parsed = Intent.parseUri(clean, Intent.URI_INTENT_SCHEME)
                parsed.action = Intent.ACTION_VIEW
                parsed.addCategory(Intent.CATEGORY_BROWSABLE)
                parsed.component = null
                parsed.selector = null
                parsed.setPackage(null)
                val dataUri = parsed.data
                if (dataUri == null || UrlUtils.isBlockedInternalScheme(dataUri.toString())) {
                    val fallback = parsed.getStringExtra("browser_fallback_url")
                    if (!fallback.isNullOrBlank() && UrlUtils.isSafeHttpUrl(fallback) &&
                        !AdBlocker.isBlockedHost(UrlUtils.extractHost(fallback))
                    ) {
                        val tab = vm.openNewTab(fallback)
                        webViewPool.setActiveTab(tab.id)
                    }
                    return
                }
                parsed.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                parsed
            } else {
                val uri = Uri.parse(clean)
                val scheme = uri.scheme?.lowercase(Locale.US).orEmpty()
                if (scheme.isEmpty() || scheme == "android-app" || scheme == "package") return
                Intent(Intent.ACTION_VIEW, uri).apply {
                    addCategory(Intent.CATEGORY_BROWSABLE)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }

            val resolved = intent.resolveActivity(packageManager)
            if (resolved == null || resolved.packageName == packageName) {
                vm.showToast(ctx.getString(R.string.msg_no_app))
                return
            }
            skipNextLock = true
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            skipNextLock = false
            vm.showToast(ctx.getString(R.string.msg_no_app))
        } catch (_: Exception) {
            skipNextLock = false
            vm.showToast(ctx.getString(R.string.msg_no_app))
        }
    }

    private fun exitFullscreen() {
        val hadFullscreen = fullscreenView != null
        fullscreenCallback?.onCustomViewHidden()
        fullscreenCallback = null
        fullscreenView = null
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (hadFullscreen) {
            requestedOrientation = savedOrientationBeforeFullscreen
        }
        setSystemBarsHidden(false)
    }

    private fun setSystemBarsHidden(hidden: Boolean) {
        runCatching {
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            if (hidden) {
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    companion object {
        private const val TAG = "NoirBrowser"
    }
}

@Composable
private fun StartupErrorScreen(
    detail: String,
    onRetry: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(28.dp)
            .testTag("startup_error_screen")
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "Noir Browser",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = LightAccent,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Could not open Home",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = LightTextPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = detail,
                fontSize = 14.sp,
                color = LightTextSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(22.dp))
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(containerColor = LightAccent),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    text = "Retry",
                    fontSize = 16.sp,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun ToastBanner(
    message: String,
    onDismiss: () -> Unit
) {
    if (message.isBlank()) return
    val colors = PothTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .noirGlassSurface(tier = NoirGlassTier.OVERLAY, shape = RoundedCornerShape(999.dp))
            .clickable(onClick = onDismiss)
            .padding(horizontal = 18.dp, vertical = 12.dp)
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = colors.textPrimary,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = stringResource(R.string.msg_close),
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = colors.accent,
            modifier = Modifier.padding(start = 12.dp)
        )
    }
}
