package com.example

import android.Manifest
import android.app.Activity
import android.app.PictureInPictureParams
import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.ComponentCallbacks2
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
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
import android.view.WindowManager
import android.webkit.PermissionRequest
import android.webkit.SafeBrowsingResponse
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebView
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.example.browser.AppLockHelper
import com.example.browser.MediaPlaybackService
import com.example.browser.PageErrorInfo
import com.example.browser.PageErrorKind
import com.example.browser.ProfileManager
import com.example.browser.ResumableDownloader
import com.example.browser.SafeWebViewFactory
import com.example.browser.WebViewCallbacks
import com.example.browser.WebViewPool
import com.example.data.AdBlocker
import com.example.data.DownloadEntity
import com.example.data.NetworkUtils
import com.example.data.UrlUtils
import com.example.ui.components.AppLockScreen
import com.example.ui.components.BrowseScreen
import com.example.ui.components.ClosedTabsSheet
import com.example.ui.components.ConfirmClearDataDialog
import com.example.ui.components.ConfirmDeleteSpaceDialog
import com.example.ui.components.ConfirmExitDialog
import com.example.ui.components.DownloadsScreen
import com.example.ui.components.ExternalAppDialog
import com.example.ui.components.FullscreenVideoOverlay
import com.example.ui.components.HistorySheet
import com.example.ui.components.HomeScreen
import com.example.ui.components.MoreMenuSheet
import com.example.ui.components.OfflinePagesSheet
import com.example.ui.components.OpenPagesScreen
import com.example.ui.components.PothBottomBar
import com.example.ui.components.QrShareDialog
import com.example.ui.components.RenameDownloadDialog
import com.example.ui.components.SafeBrowsingWarningDialog
import com.example.ui.components.SavedPagesSheet
import com.example.ui.components.SearchOverlay
import com.example.ui.components.SettingsSheet
import com.example.ui.components.ShortcutEditorDialog
import com.example.ui.components.SitePermissionDialog
import com.example.ui.components.SitePermissionsSheet
import com.example.ui.components.SpaceEditorDialog
import com.example.ui.components.SpacesSheet
import com.example.ui.components.UsageStatsSheet
import com.example.ui.state.BrowserScreen
import com.example.ui.state.BrowserSheet
import com.example.ui.state.BrowserViewModel
import com.example.ui.state.SafeBrowsingPrompt
import com.example.ui.state.SitePermissionPrompt
import com.example.ui.theme.LightAccent
import com.example.ui.theme.LightTextPrimary
import com.example.ui.theme.LightTextSecondary
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.NoirGlassTier
import com.example.ui.theme.PothTheme
import com.example.ui.theme.noirGlassSurface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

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

    private var isAuthenticating = false
    private var skipNextLock = false
    private var lastReportedBarsVisible: Boolean? = null
    private var mediaReceiverRegistered = false
    private var isBackgroundMediaActive = false
    private var hostIsPaused = false
    private var pendingSitePermissionRemember = false
    private var notificationPermissionRequestedThisSession = false

    private val siteRuntimePermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val vm = viewModelOrNull ?: return@registerForActivityResult
        val prompt = vm.sitePermissionPrompt.value ?: return@registerForActivityResult
        val grantedResources = prompt.resources.filter { res ->
            when (res) {
                PermissionRequest.RESOURCE_VIDEO_CAPTURE ->
                    results[Manifest.permission.CAMERA] == true ||
                        ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                PermissionRequest.RESOURCE_AUDIO_CAPTURE ->
                    results[Manifest.permission.RECORD_AUDIO] == true ||
                        ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                else -> true
            }
        }.toTypedArray()
        vm.resolveSitePermission(
            allow = grantedResources.isNotEmpty(),
            remember = pendingSitePermissionRemember,
            grantedResources = grantedResources
        )
        pendingSitePermissionRemember = false
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Downloads proceed regardless of notification permission decision */ }

    private val mediaControlReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != MediaPlaybackService.BROADCAST_CONTROL) return
            val cmd = intent.getStringExtra(MediaPlaybackService.EXTRA_CMD) ?: return
            val wv = viewModelOrNull?.activeTab()?.let { webViewPool.peek(it.id) } ?: return
            when (cmd) {
                MediaPlaybackService.CMD_TOGGLE -> {
                    SafeWebViewFactory.toggleMediaPlayPause(wv)
                    wv.postDelayed({
                        if (isFinishing || isDestroyed || !wv.isAttachedToWindow) return@postDelayed
                        SafeWebViewFactory.queryActiveMediaState(wv) { playing, title ->
                            MediaPlaybackService.update(this@MainActivity, title, playing)
                        }
                    }, 220L)
                }
                MediaPlaybackService.CMD_STOP -> {
                    SafeWebViewFactory.pauseAllMedia(wv)
                    isBackgroundMediaActive = false
                    webViewPool.setAllowBackgroundMedia(false)
                    MediaPlaybackService.stop(this@MainActivity)
                }
            }
        }
    }

    private val wallpaperPickerLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val vm = viewModelOrNull ?: return@registerForActivityResult
        if (uri == null) return@registerForActivityResult
        lifecycleScope.launch(Dispatchers.IO) {
            runCatching {
                val dest = File(filesDir, "home_wallpaper.jpg")
                // Downsample once on import so high-res 48MP photos never bloat disk or RAM
                val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                contentResolver.openInputStream(uri)?.use { input ->
                    android.graphics.BitmapFactory.decodeStream(input, null, bounds)
                }
                var sample = 1
                val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
                while (maxDim > 0 && maxDim / sample > 1600) sample *= 2
                val opts = android.graphics.BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = android.graphics.Bitmap.Config.RGB_565
                }
                val decoded = contentResolver.openInputStream(uri)?.use { input ->
                    android.graphics.BitmapFactory.decodeStream(input, null, opts)
                }
                if (decoded != null) {
                    FileOutputStream(dest).use { out ->
                        decoded.compress(android.graphics.Bitmap.CompressFormat.JPEG, 88, out)
                    }
                    decoded.recycle()
                } else {
                    contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(dest).use { out -> input.copyTo(out) }
                    }
                }
                if (dest.exists() && dest.length() > 0L) {
                    vm.setWallpaperPath(dest.absolutePath)
                }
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
            for (i in 0 until clip.itemCount) clip.getItemAt(i).uri?.let { uris.add(it) }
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
            viewModelOrNull?.onScrollYChanged(tabId, scrollY)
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
            runOnUiThread { viewModelOrNull?.requestExternalApp(tabId, scheme, rawUri, sourceDomain) }
        }

        override fun onRendererCrashed(tabId: String, webView: WebView) {
            lastReportedBarsVisible = true
            runOnUiThread {
                webViewPool.removeAndDestroy(tabId)
                viewModelOrNull?.onRendererCrashed(tabId)
            }
        }

        override fun onSafeBrowsingPrompt(
            tabId: String,
            url: String,
            threatType: Int,
            response: SafeBrowsingResponse?
        ) {
            runOnUiThread {
                viewModelOrNull?.showSafeBrowsingPrompt(
                    SafeBrowsingPrompt(tabId, url, threatType, response)
                )
            }
        }

        override fun onPermissionPrompt(
            tabId: String,
            originHost: String,
            resources: Array<String>,
            request: PermissionRequest
        ) {
            val wantsCam = PermissionRequest.RESOURCE_VIDEO_CAPTURE in resources
            val wantsMic = PermissionRequest.RESOURCE_AUDIO_CAPTURE in resources
            runOnUiThread {
                viewModelOrNull?.showSitePermissionPrompt(
                    SitePermissionPrompt(tabId, originHost, wantsCam, wantsMic, resources, request)
                )
            }
        }

        override fun onDownloadRequested(
            url: String,
            userAgent: String?,
            contentDisposition: String?,
            mimeType: String?,
            spaceId: String,
            isPrivate: Boolean
        ) {
            requestNotificationPermissionIfNeeded()
            val guessed = SafeWebViewFactory.sanitizeDownloadName(
                URLUtil.guessFileName(url, contentDisposition, mimeType)
            )
            val resolvedMime = SafeWebViewFactory.resolveMimeType(guessed, mimeType)
            viewModelOrNull?.startDownload(url, guessed, resolvedMime, userAgent, spaceId, isPrivate)
        }

        override fun onBlobDownloadRequested(
            dataUri: String,
            suggestedName: String,
            mimeType: String,
            spaceId: String
        ) {
            viewModelOrNull?.saveBlobDownload(dataUri, suggestedName, mimeType, spaceId)
        }

        override fun onAdBlocked(count: Long) {
            viewModelOrNull?.onAdBlocked(count)
        }

        override fun onEstimatedBytes(bytes: Long) {
            viewModelOrNull?.onEstimatedBytes(bytes)
        }

        override fun onFindMatches(tabId: String, activeOrdinal: Int, count: Int) {
            runOnUiThread { viewModelOrNull?.onFindMatches(tabId, activeOrdinal, count) }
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
            val acceptTypes = params.acceptTypes?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList()
            val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = if (acceptTypes.size == 1) acceptTypes.first() else "*/*"
                if (acceptTypes.size > 1) putExtra(Intent.EXTRA_MIME_TYPES, acceptTypes.toTypedArray())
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

        override fun isAdBlockEnabledForHost(host: String?): Boolean =
            viewModelOrNull?.isAdBlockEnabledForHost(host) ?: true

        override fun isDesktopSiteForHost(host: String?): Boolean =
            viewModelOrNull?.isDesktopSiteForHost(host) ?: false

        override fun isDataSaver(): Boolean = viewModelOrNull?.prefs?.value?.dataSaverEnabled ?: false
        override fun isNightMode(): Boolean = viewModelOrNull?.prefs?.value?.nightMode ?: false
        override fun textZoomPercent(): Int = viewModelOrNull?.prefs?.value?.textZoom ?: 100
        override fun getSitePermission(host: String, isCamera: Boolean): Boolean? {
            val s = viewModelOrNull?.getSiteSettingSync(host) ?: return null
            return if (isCamera) s.cameraAllowed else s.micAllowed
        }

        override fun getInitialScrollY(tabId: String): Int =
            viewModelOrNull?.getScrollY(tabId) ?: 0
    }

    private val webViewPool: WebViewPool by lazy {
        WebViewPool(context = applicationContext, maxLive = 4) { tabId, url, spaceId, isPrivate, savedState ->
            try {
                SafeWebViewFactory.create(
                    context = applicationContext,
                    tabId = tabId,
                    initialUrl = url,
                    spaceId = spaceId,
                    isPrivate = isPrivate,
                    savedState = savedState,
                    callbacks = webViewCallbacks
                )
            } catch (e: Throwable) {
                com.example.browser.BrowserDiagnostics.recordWebViewInitError(e)
                throw e
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setBackgroundDrawable(ColorDrawable(AndroidColor.WHITE))

        runCatching {
            enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
                navigationBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
            )
        }
        runCatching { WebView.setWebContentsDebuggingEnabled(false) }

        val vm = try {
            ViewModelProvider(this)[BrowserViewModel::class.java].also { created ->
                created.attachWebViewHooks(
                    destroyTab = { tabId -> webViewPool.removeAndDestroy(tabId) },
                    saveTabState = { tabId, isPrivate -> webViewPool.saveTabState(tabId, isPrivate) },
                    deleteStateFile = { tabId -> webViewPool.deleteStateFile(tabId) },
                    clearCacheOnly = { webViewPool.clearCacheOnly() },
                    clearAllCachesAndHistory = {
                        webViewPool.clearCachesAndHistory()
                        webViewPool.clearAllStateFiles()
                    },
                    reloadTab = { tabId ->
                        webViewPool.peek(tabId)?.reload()
                    },
                    applySettingsAll = {
                        val p = created.prefs.value
                        webViewPool.applyToAllLive { wv ->
                            val host = UrlUtils.extractHost(wv.url)
                            SafeWebViewFactory.applySettings(
                                wv,
                                created.isDesktopSiteForHost(host),
                                p.dataSaverEnabled,
                                p.textZoom
                            )
                        }
                    }
                )
            }
        } catch (err: Throwable) {
            Log.e(TAG, "Startup failed", err)
            startupError = err.localizedMessage ?: err::class.java.simpleName
            null
        }
        viewModelOrNull = vm

        registerMediaReceiver()

        // Auto-reload offline error tabs when internet returns
        lifecycleScope.launch {
            NetworkUtils.observeConnectivity(this@MainActivity).collect { online ->
                if (!online) return@collect
                val activeVm = viewModelOrNull ?: return@collect
                val tab = activeVm.activeTab() ?: return@collect
                if (tab.error?.kind == PageErrorKind.NO_INTERNET) {
                    activeVm.onErrorCleared(tab.id)
                    val target = tab.error.url.ifBlank { tab.url }
                    webViewPool.peek(tab.id)?.loadUrl(target)
                        ?: webViewPool.recreateForTab(tab.id, target, tab.spaceId, tab.isPrivate)
                }
            }
        }

        if (vm != null) {
            runCatching { handleIncomingIntent(intent) }
        }

        setContent {
            val errorMsg = startupError
            if (vm == null || errorMsg != null) {
                StartupErrorScreen(detail = errorMsg ?: "Could not initialize browser.", onRetry = { recreate() })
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
        val activeSpaceId by viewModel.activeSpaceId.collectAsStateWithLifecycle()
        val spaces by viewModel.spaces.collectAsStateWithLifecycle()
        val splitScreen by viewModel.splitScreen.collectAsStateWithLifecycle()
        val searchOverlayOpen by viewModel.searchOverlayOpen.collectAsStateWithLifecycle()
        val searchDraft by viewModel.searchDraft.collectAsStateWithLifecycle()
        val findInPage by viewModel.findInPage.collectAsStateWithLifecycle()
        val sheet by viewModel.sheet.collectAsStateWithLifecycle()
        val shortcuts by viewModel.shortcuts.collectAsStateWithLifecycle()
        val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
        val history by viewModel.history.collectAsStateWithLifecycle()
        val downloads by viewModel.downloads.collectAsStateWithLifecycle()
        val closedTabs by viewModel.closedTabs.collectAsStateWithLifecycle()
        val offlinePages by viewModel.offlinePages.collectAsStateWithLifecycle()
        val siteSettings by viewModel.siteSettings.collectAsStateWithLifecycle()
        val usageDaily by viewModel.usageDaily.collectAsStateWithLifecycle()
        val privateMode by viewModel.privateMode.collectAsStateWithLifecycle()
        val barsVisible by viewModel.barsVisible.collectAsStateWithLifecycle()
        val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
        val undoBanner by viewModel.undoCloseBanner.collectAsStateWithLifecycle()
        val externalPrompt by viewModel.externalAppPrompt.collectAsStateWithLifecycle()
        val safeBrowsingPrompt by viewModel.safeBrowsingPrompt.collectAsStateWithLifecycle()
        val sitePermissionPrompt by viewModel.sitePermissionPrompt.collectAsStateWithLifecycle()
        val isLocked by viewModel.isLocked.collectAsStateWithLifecycle()
        val isAdBlockUpdating by viewModel.isAdBlockUpdating.collectAsStateWithLifecycle()

        val activeTab = remember(tabs, activeTabId, splitScreen) {
            if (splitScreen != null) {
                val id = if (splitScreen!!.activePaneIsTop) splitScreen!!.topTabId else splitScreen!!.bottomTabId
                tabs.firstOrNull { it.id == id }
            } else tabs.firstOrNull { it.id == activeTabId }
        }
        val currentSpace = remember(spaces, activeSpaceId) {
            spaces.firstOrNull { it.id == activeSpaceId } ?: spaces.firstOrNull()
        }
        val spaceTabs = remember(tabs, activeSpaceId) {
            tabs.filter { it.isPrivate || it.spaceId == activeSpaceId }
        }

        val baseContext = LocalContext.current
        val baseConfig = LocalConfiguration.current
        val (localizedConfig, localizedCtx) = remember(prefs.language, baseConfig, baseContext) {
            val locale = Locale(prefs.language)
            val cfg = Configuration(baseConfig).apply { setLocale(locale) }
            val res = runCatching { baseContext.createConfigurationContext(cfg).resources }
                .getOrDefault(baseContext.resources)
            cfg to LocalizedContextWrapper(baseContext, res)
        }

        // Keep WebViewPool active tabs synced (supports 2 simultaneous tabs in Split Screen!)
        LaunchedEffect(activeTabId, screen, splitScreen) {
            val activeIds = when {
                screen != BrowserScreen.WEB -> emptySet()
                splitScreen != null -> setOf(splitScreen!!.topTabId, splitScreen!!.bottomTabId)
                activeTabId != null -> setOf(activeTabId!!)
                else -> emptySet()
            }
            webViewPool.setActiveTabs(activeIds)
        }

        LaunchedEffect(isLocked) {
            if (isLocked && !isAuthenticating) triggerAppLockPrompt()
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

        // Exact back order requested:
        // keyboard/search -> find/popup/sheet -> fullscreen -> prev page -> Home -> confirm exit
        BackHandler(enabled = true) {
            when {
                fullscreenView != null -> exitFullscreen()
                safeBrowsingPrompt != null -> viewModel.resolveSafeBrowsing(proceed = false)
                sitePermissionPrompt != null -> viewModel.resolveSitePermission(allow = false, remember = false)
                externalPrompt != null -> viewModel.dismissExternalAppPrompt()
                searchOverlayOpen -> viewModel.closeSearchOverlay()
                findInPage.visible -> {
                    activeTab?.let { webViewPool.peek(it.id)?.clearMatches() }
                    viewModel.closeFindInPage()
                }
                sheet !is BrowserSheet.None -> viewModel.closeSheet()
                screen == BrowserScreen.DOWNLOADS -> viewModel.goHome()
                screen == BrowserScreen.WEB -> {
                    val wv = activeTab?.let { webViewPool.peek(it.id) }
                    if (wv != null && wv.canGoBack()) wv.goBack()
                    else viewModel.goHome()
                }
                screen == BrowserScreen.OPEN_PAGES -> viewModel.goHome()
                else -> viewModel.openSheet(BrowserSheet.ConfirmExit)
            }
        }

        CompositionLocalProvider(
            LocalContext provides localizedCtx,
            LocalConfiguration provides localizedConfig
        ) {
            MyApplicationTheme(nightMode = prefs.nightMode) {
                val colors = PothTheme.colors
                val showLiquidBar = !isInPipMode && !searchOverlayOpen && when (screen) {
                    BrowserScreen.WEB -> barsVisible || activeTab?.isLoading == true || activeTab?.error != null || activeTab?.crashed == true
                    BrowserScreen.DOWNLOADS -> false
                    else -> true
                }

                Box(modifier = Modifier.fillMaxSize().background(colors.bg)) {
                    when (screen) {
                        BrowserScreen.HOME -> {
                            HomeScreen(
                                shortcuts = shortcuts,
                                bookmarks = bookmarks,
                                currentSpace = currentSpace,
                                wallpaperPath = prefs.wallpaperPath,
                                languageCode = prefs.language,
                                isPrivate = privateMode,
                                onToggleLanguage = { viewModel.toggleLanguage() },
                                onOpenSpaces = { viewModel.openSheet(BrowserSheet.Spaces) },
                                onShortcutClick = { sc -> viewModel.openNewTab(sc.url, sc.title) },
                                onShortcutLongPress = { sc -> viewModel.openSheet(BrowserSheet.ShortcutEditor(sc)) },
                                onAddShortcutClick = { viewModel.openSheet(BrowserSheet.ShortcutEditor(null)) },
                                onBookmarkClick = { bm -> viewModel.openNewTab(bm.url, bm.title) }
                            )
                        }

                        BrowserScreen.WEB -> {
                            BrowseScreen(
                                tab = activeTab,
                                splitScreen = splitScreen,
                                allTabs = tabs,
                                findInPage = findInPage,
                                bottomInsetDp = if (showLiquidBar) 82 else 0,
                                provideWebView = { t ->
                                    webViewPool.getOrCreate(t.id, t.url, t.spaceId, t.isPrivate, t.statePath)
                                },
                                onRetry = { id ->
                                    val t = tabs.firstOrNull { it.id == id } ?: return@BrowseScreen
                                    val target = t.error?.url?.takeIf { UrlUtils.isSafeHttpUrl(it) } ?: t.url
                                    viewModel.onErrorCleared(id)
                                    val wv = webViewPool.peek(id)
                                    if (wv != null && UrlUtils.isSafeHttpUrl(target)) wv.loadUrl(target)
                                    else webViewPool.recreateForTab(id, target, t.spaceId, t.isPrivate)
                                },
                                onFindQueryChange = { q ->
                                    viewModel.updateFindQuery(q)
                                    activeTab?.let { webViewPool.peek(it.id)?.findAllAsync(q) }
                                },
                                onFindNext = { activeTab?.let { webViewPool.peek(it.id)?.findNext(true) } },
                                onFindPrev = { activeTab?.let { webViewPool.peek(it.id)?.findNext(false) } },
                                onCloseFind = {
                                    activeTab?.let { webViewPool.peek(it.id)?.clearMatches() }
                                    viewModel.closeFindInPage()
                                },
                                onSplitRatioChange = { viewModel.setSplitRatio(it) },
                                onSplitSwap = { viewModel.swapSplitTabs() },
                                onSplitExit = { viewModel.exitSplitScreen() },
                                onSplitSelectPane = { viewModel.setSplitActivePane(it) }
                            )
                        }

                        BrowserScreen.OPEN_PAGES -> {
                            OpenPagesScreen(
                                tabs = spaceTabs,
                                activeTabId = activeTabId,
                                currentSpace = currentSpace,
                                closedTabsCount = closedTabs.size,
                                onSelectTab = { viewModel.selectTab(it) },
                                onCloseTab = { viewModel.closeTab(it) },
                                onTogglePinTab = { viewModel.togglePinTab(it) },
                                onSplitTab = { id -> viewModel.enterSplitScreen(id) },
                                onNewTab = { viewModel.openSearchOverlay("") },
                                onNewPrivateTab = { viewModel.openPrivateTab() },
                                onCloseAllKeepPinned = { viewModel.closeAllTabsKeepPinned() },
                                onOpenSpaces = { viewModel.openSheet(BrowserSheet.Spaces) },
                                onOpenClosedTabs = { viewModel.openSheet(BrowserSheet.ClosedTabs) }
                            )
                        }

                        BrowserScreen.DOWNLOADS -> {
                            DownloadsScreen(
                                downloads = downloads,
                                onBack = { viewModel.goHome() },
                                onPause = { viewModel.pauseDownload(it) },
                                onResumeOrRetry = { item ->
                                    viewModel.resumeOrRetryDownload(item, activeTab?.let { webViewPool.peek(it.id)?.settings?.userAgentString })
                                },
                                onCancel = { viewModel.cancelDownload(it) },
                                onOpenOrInstall = { item -> openOrInstallDownload(item) },
                                onRename = { item -> viewModel.openSheet(BrowserSheet.RenameDownload(item)) },
                                onShare = { item -> shareDownload(item) },
                                onDelete = { item -> viewModel.deleteDownloadRecord(item, deleteFile = true) }
                            )
                        }
                    }

                    // Single floating translucent Liquid Bar
                    PothBottomBar(
                        currentScreen = screen,
                        currentSiteLabel = activeTab?.let { tab ->
                            if (tab.url.startsWith("file://", ignoreCase = true)) {
                                tab.title.ifBlank { localizedCtx.getString(R.string.more_offline_pages_title) }
                            } else {
                                UrlUtils.displayDomain(tab.url)
                            }
                        }.orEmpty(),
                        isSecureSite = UrlUtils.isSecureUrl(activeTab?.url),
                        openPagesCount = spaceTabs.size,
                        isPrivate = activeTab?.isPrivate == true || privateMode,
                        visible = showLiquidBar,
                        isMoreOpen = sheet is BrowserSheet.MoreMenu,
                        isSearchOpen = searchOverlayOpen,
                        onHome = { viewModel.goHome() },
                        onSearch = { viewModel.openSearchOverlay() },
                        onOpenPages = { viewModel.openPagesList() },
                        onLongPressTabPrivate = { viewModel.openPrivateTab() },
                        onMore = { viewModel.openSheet(BrowserSheet.MoreMenu) },
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )

                    // Undo closed tab banner
                    if (!isInPipMode) {
                        AnimatedVisibility(
                            visible = undoBanner != null,
                            enter = fadeIn(),
                            exit = fadeOut(),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(bottom = if (showLiquidBar) 92.dp else 18.dp, start = 16.dp, end = 16.dp)
                        ) {
                            undoBanner?.let { banner ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .noirGlassSurface(tier = NoirGlassTier.OVERLAY, shape = RoundedCornerShape(999.dp))
                                        .padding(horizontal = 16.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = localizedCtx.getString(R.string.tab_closed_undo, banner.tabTitle),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(onClick = { viewModel.undoLastClosedTab() }) {
                                        Text(stringResource(R.string.tab_undo_action), color = colors.accent, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        // Toast banner
                        AnimatedVisibility(
                            visible = !toastMessage.isNullOrBlank() && undoBanner == null,
                            enter = fadeIn(),
                            exit = fadeOut(),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(bottom = if (showLiquidBar) 92.dp else 18.dp, start = 16.dp, end = 16.dp)
                        ) {
                            toastMessage?.let { msg ->
                                ToastBanner(message = msg, onDismiss = { viewModel.dismissToast() })
                            }
                        }
                    }

                    // Search overlay rising directly above keyboard
                    SearchOverlay(
                        visible = searchOverlayOpen,
                        query = searchDraft,
                        bookmarks = bookmarks,
                        history = history,
                        shortcuts = shortcuts,
                        onQueryChange = { viewModel.updateSearchDraft(it) },
                        onSubmit = { raw ->
                            val openNew = screen != BrowserScreen.WEB
                            val target = viewModel.searchOrOpen(raw, openNewTab = openNew)
                            if (target != null && !openNew) {
                                webViewPool.peek(target.id)?.let { wv ->
                                    wv.settings.allowFileAccess = false
                                    wv.loadUrl(target.url)
                                }
                            }
                        },
                        onDismiss = { viewModel.closeSearchOverlay() }
                    )

                    // Fullscreen video overlay with brightness / volume / double-tap seek gestures
                    fullscreenView?.let { customView ->
                        FullscreenVideoOverlay(
                            customView = customView,
                            activeWebView = activeTab?.let { webViewPool.peek(it.id) },
                            onExitFullscreen = { exitFullscreen() }
                        )
                    }

                    if (isLocked && !isInPipMode) {
                        AppLockScreen(onUnlockClick = { triggerAppLockPrompt() })
                    }
                }

                // Sheets & Dialogs
                if (!isInPipMode) {
                    val activeHost = UrlUtils.extractHost(activeTab?.url)
                    when (val currentSheet = sheet) {
                        BrowserSheet.None -> Unit
                        BrowserSheet.MoreMenu -> MoreMenuSheet(
                            desktopSiteForPage = viewModel.isDesktopSiteForHost(activeHost),
                            adBlockForPage = viewModel.isAdBlockEnabledForHost(activeHost),
                            privateMode = privateMode,
                            nightMode = prefs.nightMode,
                            textZoomPercent = prefs.textZoom,
                            onDismiss = { viewModel.closeSheet() },
                            onToggleDesktopSite = {
                                viewModel.toggleDesktopSiteForCurrentPage(activeHost)
                                viewModel.closeSheet()
                            },
                            onToggleAdBlockSite = {
                                viewModel.toggleAdBlockForCurrentPage(activeHost)
                                viewModel.closeSheet()
                            },
                            onFindInPage = {
                                if (screen == BrowserScreen.WEB && activeTab != null) viewModel.openFindInPage()
                                else viewModel.showToast(localizedCtx.getString(R.string.msg_open_page_first))
                            },
                            onTextZoomChange = { viewModel.setTextZoom(it) },
                            onSaveOffline = { saveCurrentPageOffline(localizedCtx) },
                            onOpenOfflinePages = { viewModel.openSheet(BrowserSheet.OfflinePages) },
                            onQrShare = {
                                val t = activeTab
                                if (screen == BrowserScreen.WEB && t != null && UrlUtils.isSafeHttpUrl(t.url)) {
                                    viewModel.openSheet(BrowserSheet.QrShare(t.url, t.title))
                                } else {
                                    viewModel.showToast(localizedCtx.getString(R.string.msg_open_page_first))
                                }
                            },
                            onSplitScreen = {
                                val t = activeTab
                                if (t != null) viewModel.enterSplitScreen(t.id)
                                else viewModel.showToast(localizedCtx.getString(R.string.msg_open_page_first))
                            },
                            onSaveBookmark = {
                                viewModel.saveCurrentPage(
                                    localizedCtx.getString(R.string.msg_page_saved),
                                    localizedCtx.getString(R.string.saved_already),
                                    localizedCtx.getString(R.string.msg_open_page_first)
                                )
                                viewModel.closeSheet()
                            },
                            onOpenDownloads = { viewModel.openDownloadsScreen() },
                            onOpenHistory = { viewModel.openSheet(BrowserSheet.History) },
                            onTogglePrivate = {
                                viewModel.togglePrivateMode(
                                    localizedCtx.getString(R.string.msg_private_on),
                                    localizedCtx.getString(R.string.msg_private_off)
                                )
                                viewModel.closeSheet()
                            },
                            onToggleNight = { viewModel.setNightMode(!prefs.nightMode) },
                            onOpenUsageStats = { viewModel.openSheet(BrowserSheet.UsageStats) },
                            onOpenSettings = { viewModel.openSheet(BrowserSheet.Settings) }
                        )

                        BrowserSheet.Downloads -> {
                            LaunchedEffect(Unit) { viewModel.openDownloadsScreen() }
                        }

                        BrowserSheet.SavedPages -> SavedPagesSheet(
                            bookmarks = bookmarks,
                            onDismiss = { viewModel.closeSheet() },
                            onSaveCurrent = {
                                viewModel.saveCurrentPage(
                                    localizedCtx.getString(R.string.msg_page_saved),
                                    localizedCtx.getString(R.string.saved_already),
                                    localizedCtx.getString(R.string.msg_open_page_first)
                                )
                            },
                            onOpenBookmark = { url -> viewModel.openNewTab(url) },
                            onRemoveBookmark = { url -> viewModel.removeBookmark(url, localizedCtx.getString(R.string.msg_page_removed)) }
                        )

                        BrowserSheet.History -> HistorySheet(
                            history = history,
                            onDismiss = { viewModel.closeSheet() },
                            onOpenUrl = { url -> viewModel.openNewTab(url) },
                            onDeleteItem = { viewModel.deleteHistoryItem(it) },
                            onClearAll = { viewModel.clearHistory(localizedCtx.getString(R.string.msg_history_cleared)) }
                        )

                        BrowserSheet.Settings -> SettingsSheet(
                            prefs = prefs,
                            isAdBlockUpdating = isAdBlockUpdating,
                            onDismiss = { viewModel.closeSheet() },
                            onSetLanguage = { viewModel.setLanguage(it) },
                            onPickWallpaper = {
                                skipNextLock = true
                                wallpaperPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            onResetWallpaper = { viewModel.setWallpaperPath("") },
                            onToggleDesktop = { viewModel.setDesktopSite(it) },
                            onToggleAdBlock = { viewModel.setAdBlock(it) },
                            onUpdateAdBlockList = {
                                viewModel.updateAdBlockList(
                                    successFmt = { n -> localizedCtx.getString(R.string.settings_adblock_updated, n) },
                                    failMsg = localizedCtx.getString(R.string.settings_adblock_update_fail)
                                )
                            },
                            onToggleDataSaver = { viewModel.setDataSaver(it) },
                            onTextZoomChange = { viewModel.setTextZoom(it) },
                            onToggleAppLock = { enabled ->
                                if (enabled && !AppLockHelper.isDeviceLockAvailable(this@MainActivity)) {
                                    viewModel.showToast(localizedCtx.getString(R.string.lock_unavailable))
                                } else viewModel.setAppLock(enabled)
                            },
                            onSelectSearchEngine = { viewModel.setSearchEngine(it) },
                            onOpenSitePermissions = { viewModel.openSheet(BrowserSheet.SitePermissions) },
                            onOpenUsageStats = { viewModel.openSheet(BrowserSheet.UsageStats) },
                            onClearCacheOnly = {
                                viewModel.clearCacheOnly(localizedCtx.getString(R.string.msg_cache_cleared))
                            },
                            onRequestClearAllData = { viewModel.openSheet(BrowserSheet.ConfirmClearData) }
                        )

                        BrowserSheet.Spaces -> SpacesSheet(
                            spaces = spaces,
                            activeSpaceId = activeSpaceId,
                            isMultiProfileSupported = viewModel.isMultiProfileSupported,
                            onDismiss = { viewModel.closeSheet() },
                            onSelectSpace = {
                                viewModel.switchSpace(it)
                                viewModel.closeSheet()
                            },
                            onCreateSpace = { viewModel.openSheet(BrowserSheet.SpaceEditor(null)) },
                            onEditSpace = { viewModel.openSheet(BrowserSheet.SpaceEditor(it)) },
                            onRequestDeleteSpace = { viewModel.openSheet(BrowserSheet.ConfirmDeleteSpace(it)) }
                        )

                        is BrowserSheet.SpaceEditor -> SpaceEditorDialog(
                            existing = currentSheet.existing,
                            onDismiss = { viewModel.openSheet(BrowserSheet.Spaces) },
                            onSave = { id, name, color, note -> viewModel.saveSpace(id, name, color, note) }
                        )

                        is BrowserSheet.ConfirmDeleteSpace -> ConfirmDeleteSpaceDialog(
                            space = currentSheet.space,
                            onDismiss = { viewModel.openSheet(BrowserSheet.Spaces) },
                            onConfirm = { viewModel.deleteSpace(currentSheet.space.id) }
                        )

                        BrowserSheet.OfflinePages -> OfflinePagesSheet(
                            pages = offlinePages,
                            onDismiss = { viewModel.closeSheet() },
                            onOpenPage = { page ->
                                val file = File(page.filePath)
                                val canonical = runCatching { file.canonicalPath }.getOrNull()
                                if (file.exists() && canonical != null) {
                                    val tab = viewModel.openOfflineArchiveTab(canonical, page.title, page.url)
                                    val wv = webViewPool.getOrCreate(tab.id, "file://$canonical", tab.spaceId, false)
                                    val loaded = SafeWebViewFactory.loadOfflineArchive(applicationContext, wv, file)
                                    if (!loaded) {
                                        viewModel.showToast(localizedCtx.getString(R.string.download_file_missing))
                                    }
                                } else {
                                    viewModel.showToast(localizedCtx.getString(R.string.download_file_missing))
                                }
                            },
                            onDeletePage = { viewModel.deleteOfflinePage(it) }
                        )

                        BrowserSheet.ClosedTabs -> ClosedTabsSheet(
                            closedTabs = closedTabs,
                            onDismiss = { viewModel.closeSheet() },
                            onReopen = { viewModel.reopenClosedTab(it) }
                        )

                        BrowserSheet.SitePermissions -> SitePermissionsSheet(
                            settings = siteSettings,
                            onDismiss = { viewModel.closeSheet() },
                            onUpdate = { host, cam, mic -> viewModel.updateSitePermission(host, cam, mic) },
                            onDelete = { viewModel.deleteSiteSetting(it) }
                        )

                        BrowserSheet.UsageStats -> UsageStatsSheet(
                            usageDaily = usageDaily,
                            onDismiss = { viewModel.closeSheet() }
                        )

                        is BrowserSheet.QrShare -> QrShareDialog(
                            url = currentSheet.url,
                            title = currentSheet.title,
                            onDismiss = { viewModel.closeSheet() }
                        )

                        is BrowserSheet.ShortcutEditor -> ShortcutEditorDialog(
                            existing = currentSheet.existing,
                            onDismiss = { viewModel.closeSheet() },
                            onSave = { id, title, url -> viewModel.saveShortcut(id, title, url) },
                            onDelete = { viewModel.deleteShortcut(it) },
                            onMoveLeft = { viewModel.moveShortcut(it, moveLeft = true) },
                            onMoveRight = { viewModel.moveShortcut(it, moveLeft = false) }
                        )

                        is BrowserSheet.RenameDownload -> RenameDownloadDialog(
                            item = currentSheet.item,
                            onDismiss = { viewModel.closeSheet() },
                            onConfirm = { newName -> viewModel.renameDownload(currentSheet.item, newName) }
                        )

                        is BrowserSheet.EditAddress -> {
                            LaunchedEffect(Unit) { viewModel.openSearchOverlay(currentSheet.initialUrl) }
                        }

                        BrowserSheet.ConfirmClearData -> ConfirmClearDataDialog(
                            onDismiss = { viewModel.closeSheet() },
                            onConfirm = { viewModel.clearAllBrowsingData(localizedCtx.getString(R.string.msg_data_cleared)) }
                        )

                        BrowserSheet.ConfirmExit -> ConfirmExitDialog(
                            onDismiss = { viewModel.closeSheet() },
                            onConfirmExit = {
                                viewModel.saveAllLiveWebViewStates()
                                ProfileManager.flushAllProfiles()
                                finish()
                            }
                        )
                    }

                    safeBrowsingPrompt?.let { prompt ->
                        SafeBrowsingWarningDialog(
                            prompt = prompt,
                            onGoBack = { viewModel.resolveSafeBrowsing(proceed = false) },
                            onContinue = { viewModel.resolveSafeBrowsing(proceed = true) }
                        )
                    }

                    sitePermissionPrompt?.let { prompt ->
                        SitePermissionDialog(
                            prompt = prompt,
                            onDecision = { allow, remember ->
                                handleSitePermissionDecision(prompt, allow, remember)
                            }
                        )
                    }

                    externalPrompt?.let { prompt ->
                        ExternalAppDialog(
                            prompt = prompt,
                            onDismiss = { viewModel.dismissExternalAppPrompt() },
                            onOpen = {
                                viewModel.dismissExternalAppPrompt()
                                openExternalSchemeSafe(prompt.rawUri)
                            }
                        )
                    }
                }
            }
        }
    }

    private fun saveCurrentPageOffline(ctx: Context) {
        val vm = viewModelOrNull ?: return
        val tab = vm.activeTab()
        val wv = tab?.let { webViewPool.peek(it.id) }
        if (tab == null || wv == null) {
            vm.showToast(ctx.getString(R.string.msg_open_page_first))
            return
        }
        val dir = File(filesDir, "offline_pages").apply { if (!exists()) mkdirs() }
        val file = File(dir, "page_${System.currentTimeMillis()}.mht")
        wv.saveWebArchive(file.absolutePath, false) { path ->
            if (!path.isNullOrBlank() && File(path).exists()) {
                vm.recordOfflinePage(tab.url, tab.title, path)
                vm.showToast(ctx.getString(R.string.offline_saved_ok))
            } else {
                vm.showToast(ctx.getString(R.string.offline_save_failed))
            }
        }
        vm.closeSheet()
    }

    private fun openOrInstallDownload(item: DownloadEntity) {
        val vm = viewModelOrNull ?: return
        val ctx = localizedContext()
        val file = File(item.localPath)
        if (!file.exists()) {
            vm.showToast(ctx.getString(R.string.download_file_missing))
            return
        }
        skipNextLock = true
        ResumableDownloader.openOrInstallApk(this, file) {
            vm.showToast(ctx.getString(R.string.download_install_perm_needed))
        }
    }

    private fun shareDownload(item: DownloadEntity) {
        val vm = viewModelOrNull ?: return
        val ctx = localizedContext()
        val file = File(item.localPath)
        if (!file.exists()) {
            vm.showToast(ctx.getString(R.string.download_file_missing))
            return
        }
        runCatching {
            val uri = ResumableDownloader.uriForFile(this, file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = ResumableDownloader.resolveMime(file.name)
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            skipNextLock = true
            startActivity(Intent.createChooser(intent, item.fileName))
        }.onFailure {
            skipNextLock = false
            vm.showToast(ctx.getString(R.string.msg_no_app))
        }
    }

    private fun registerMediaReceiver() {
        if (mediaReceiverRegistered) return
        val filter = IntentFilter(MediaPlaybackService.BROADCAST_CONTROL)
        ContextCompat.registerReceiver(this, mediaControlReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        mediaReceiverRegistered = true
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra("open_downloads", false)) {
            viewModelOrNull?.openDownloadsScreen()
        } else if (viewModelOrNull != null) {
            runCatching { handleIncomingIntent(intent) }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && fullscreenView != null && !isInPipMode) {
            runCatching {
                val params = PictureInPictureParams.Builder().setAspectRatio(Rational(16, 9)).build()
                enterPictureInPictureMode(params)
            }
        }
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInPipMode = isInPictureInPictureMode
        if (!isInPictureInPictureMode && fullscreenView != null) setSystemBarsHidden(true)
    }

    private fun handleSitePermissionDecision(
        prompt: SitePermissionPrompt,
        allow: Boolean,
        remember: Boolean
    ) {
        val vm = viewModelOrNull ?: return
        if (!allow) {
            vm.resolveSitePermission(allow = false, remember = remember)
            return
        }
        val missingOsPermissions = buildList {
            if (prompt.wantsCamera &&
                ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED
            ) {
                add(Manifest.permission.CAMERA)
            }
            if (prompt.wantsMic &&
                ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED
            ) {
                add(Manifest.permission.RECORD_AUDIO)
            }
        }
        if (missingOsPermissions.isEmpty()) {
            vm.resolveSitePermission(allow = true, remember = remember)
        } else {
            pendingSitePermissionRemember = remember
            skipNextLock = true
            runCatching {
                siteRuntimePermissionLauncher.launch(missingOsPermissions.toTypedArray())
            }.onFailure {
                skipNextLock = false
                pendingSitePermissionRemember = false
                vm.resolveSitePermission(allow = false, remember = false)
            }
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted && !notificationPermissionRequestedThisSession) {
                notificationPermissionRequestedThisSession = true
                skipNextLock = true
                runCatching {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }.onFailure {
                    skipNextLock = false
                }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        hostIsPaused = true
        viewModelOrNull?.setHostForeground(false)
        // Flush cookies across all profiles & save full session state immediately
        ProfileManager.flushAllProfiles()
        viewModelOrNull?.saveAllLiveWebViewStates()
        if (isInPipMode || isBackgroundMediaActive) return
        val activeWv = viewModelOrNull?.activeTab()?.let { webViewPool.peek(it.id) }
        if (activeWv != null) {
            // Query JS media state before pausing WebView timers
            SafeWebViewFactory.queryActiveMediaState(activeWv) { playing, title ->
                if (!hostIsPaused || isFinishing || isDestroyed) return@queryActiveMediaState
                if (playing) {
                    isBackgroundMediaActive = true
                    webViewPool.setAllowBackgroundMedia(true)
                    MediaPlaybackService.update(this@MainActivity, title, true)
                } else {
                    isBackgroundMediaActive = false
                    webViewPool.setAllowBackgroundMedia(false)
                    webViewPool.setHostResumed(false)
                    MediaPlaybackService.stop(this@MainActivity)
                }
            }
        } else {
            webViewPool.setHostResumed(false)
        }
    }

    override fun onStop() {
        super.onStop()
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
        hostIsPaused = false
        viewModelOrNull?.setHostForeground(true)
        webViewPool.setHostResumed(true)
        isBackgroundMediaActive = false
        webViewPool.setAllowBackgroundMedia(false)
        MediaPlaybackService.stop(this)
        if (viewModelOrNull?.screen?.value == BrowserScreen.WEB) {
            webViewPool.resumeActiveTabs()
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_MODERATE ||
            level == ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN
        ) {
            viewModelOrNull?.saveAllLiveWebViewStates()
            webViewPool.onTrimMemory(level)
        }
    }

    override fun onDestroy() {
        if (mediaReceiverRegistered) {
            runCatching { unregisterReceiver(mediaControlReceiver) }
            mediaReceiverRegistered = false
        }
        MediaPlaybackService.stop(this)
        viewModelOrNull?.saveAllLiveWebViewStates()
        ProfileManager.flushAllProfiles()
        webViewPool.destroyAll()
        super.onDestroy()
    }

    private fun localizedContext(): Context {
        val lang = viewModelOrNull?.prefs?.value?.language ?: "en"
        val cfg = Configuration(resources.configuration).apply { setLocale(Locale(lang)) }
        return runCatching { createConfigurationContext(cfg) }.getOrDefault(this)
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
                onFailure = { isAuthenticating = false },
                fallbackLauncher = { intent ->
                    runCatching { legacyLockLauncher.launch(intent) }.onFailure { isAuthenticating = false }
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
        if (UrlUtils.isSafeHttpUrl(clean)) vm.openNewTab(clean)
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
                    ) vm.openNewTab(fallback)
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
        if (hadFullscreen) requestedOrientation = savedOrientationBeforeFullscreen
        setSystemBarsHidden(false)
    }

    private fun setSystemBarsHidden(hidden: Boolean) {
        runCatching {
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            if (hidden) {
                controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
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
private fun StartupErrorScreen(detail: String, onRetry: () -> Unit) {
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
            Text("Noir Browser", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = LightAccent)
            Spacer(modifier = Modifier.height(14.dp))
            Text("Could not open Home", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = LightTextPrimary)
            Spacer(modifier = Modifier.height(8.dp))
            Text(detail, fontSize = 14.sp, color = LightTextSecondary, textAlign = TextAlign.Center)
            Spacer(modifier = Modifier.height(22.dp))
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(containerColor = LightAccent),
                shape = RoundedCornerShape(16.dp)
            ) { Text("Retry", fontSize = 16.sp, color = Color.White, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) }
        }
    }
}

@Composable
private fun ToastBanner(message: String, onDismiss: () -> Unit) {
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
        Text(message, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = colors.textPrimary, modifier = Modifier.weight(1f))
        Text(stringResource(R.string.msg_close), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), color = colors.accent, modifier = Modifier.padding(start = 12.dp))
    }
}
