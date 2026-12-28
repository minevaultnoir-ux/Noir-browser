package com.example

import android.Manifest
import android.app.Activity
import android.app.PictureInPictureParams
import android.app.role.RoleManager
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
import android.provider.Settings
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import android.util.Rational
import android.view.View
import android.view.WindowManager
import android.webkit.GeolocationPermissions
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
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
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
import com.example.browser.PageTools
import com.example.browser.ProfileManager
import com.example.browser.ResumableDownloader
import com.example.browser.SafeWebViewFactory
import com.example.browser.WebViewCallbacks
import com.example.browser.WebViewPool
import com.example.data.AdBlocker
import com.example.data.BrowserPreferences
import com.example.data.DownloadEntity
import com.example.data.NetworkUtils
import com.example.data.UrlUtils
import com.example.ui.components.AddressPill
import com.example.ui.components.AppLockScreen
import com.example.ui.components.BookmarksFolderSheet
import com.example.ui.components.BrowseScreen
import com.example.ui.components.ClosedTabsSheet
import com.example.ui.components.ConfirmClearDataDialog
import com.example.ui.components.ConfirmCloseAllTabsDialog
import com.example.ui.components.ConfirmDeleteGroupDialog
import com.example.ui.components.ConfirmDeleteSpaceDialog
import com.example.ui.components.ConfirmExitDialog
import com.example.ui.components.DownloadsScreen
import com.example.ui.components.ExternalAppDialog
import com.example.ui.components.FullscreenVideoOverlay
import com.example.ui.components.HistoryByDateSheet
import com.example.ui.components.HomeScreen
import com.example.ui.components.LinkActionsSheet
import com.example.ui.components.LocationPermissionDialog
import com.example.ui.components.MoreMenuSheet
import com.example.ui.components.MoveTabToGroupSheet
import com.example.ui.components.OfflinePagesSheet
import com.example.ui.components.OpenPagesScreen
import com.example.ui.components.PasswordSaveDialog
import com.example.ui.components.PasswordsVaultSheet
import com.example.ui.components.PothBottomBar
import com.example.ui.components.QrShareDialog
import com.example.ui.components.ReaderModeSheet
import com.example.ui.components.RenameDownloadDialog
import com.example.ui.components.SafeBrowsingWarningDialog
import com.example.ui.components.SearchOverlay
import com.example.ui.components.SettingsSheet
import com.example.ui.components.ShortcutEditorDialog
import com.example.ui.components.SitePermissionDialog
import com.example.ui.components.SitePermissionsSheet
import com.example.ui.components.SpaceEditorDialog
import com.example.ui.components.SpacesSheet
import com.example.ui.components.TabGroupsSheet
import com.example.ui.components.UsageStatsSheet
import com.example.ui.state.BrowserScreen
import com.example.ui.state.BrowserSheet
import com.example.ui.state.BrowserViewModel
import com.example.ui.state.LocationPermissionPrompt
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
import kotlinx.coroutines.withContext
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
    private var pendingLocationPermissionRemember = false
    private var notificationPermissionRequestedThisSession = false
    private var textToSpeech: TextToSpeech? = null
    private var ttsReady = false
    private var pendingBiometricAction: (() -> Unit)? = null
    private var lastCapturedTabId: String? = null

    private val locationRuntimePermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = results[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            results[Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        viewModelOrNull?.resolveLocationPermission(granted, pendingLocationPermissionRemember)
        pendingLocationPermissionRemember = false
    }

    private val voiceSearchLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode != Activity.RESULT_OK) return@registerForActivityResult
        val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.trim()
        if (!spoken.isNullOrBlank()) {
            val vm = viewModelOrNull ?: return@registerForActivityResult
            val openNew = vm.screen.value != BrowserScreen.WEB
            val target = vm.searchOrOpen(spoken, openNewTab = openNew)
            if (target != null && !openNew) {
                webViewPool.peek(target.id)?.loadUrl(target.url)
            }
        }
    }

    private val defaultBrowserLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { /* User finishes system role prompt */ }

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
        val action = pendingBiometricAction
        pendingBiometricAction = null
        if (result.resultCode == Activity.RESULT_OK) {
            if (action != null) action.invoke()
            else viewModelOrNull?.unlock()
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

        override fun isDataSaver(): Boolean = false
        override fun isNightMode(): Boolean = isEffectiveDarkNow()
        override fun textZoomPercent(): Int = viewModelOrNull?.prefs?.value?.textZoom ?: 100
        override fun getSiteTextZoom(host: String?): Int =
            viewModelOrNull?.getSiteTextZoom(host) ?: textZoomPercent()
        override fun getSitePermission(host: String, isCamera: Boolean): Boolean? {
            val s = viewModelOrNull?.getSiteSettingSync(host) ?: return null
            return if (isCamera) s.cameraAllowed else s.micAllowed
        }

        override fun getSiteLocationPermission(host: String): Boolean? {
            val s = viewModelOrNull?.getSiteSettingSync(host) ?: return null
            return s.locationAllowed
        }

        override fun onLocationPrompt(
            tabId: String,
            origin: String,
            originHost: String,
            callback: GeolocationPermissions.Callback
        ) {
            runOnUiThread {
                viewModelOrNull?.showLocationPermissionPrompt(
                    LocationPermissionPrompt(tabId, origin, originHost, callback)
                )
            }
        }

        override fun getHiddenSelectorsForHost(host: String?): String =
            viewModelOrNull?.getHiddenSelectorsForHost(host).orEmpty()

        override fun onElementHidden(tabId: String, host: String, selector: String) {
            runOnUiThread { viewModelOrNull?.saveHiddenSelector(host, selector) }
        }

        override fun onPasswordSubmitted(tabId: String, host: String, username: String, password: String) {
            runOnUiThread { viewModelOrNull?.offerPasswordSave(host, username, password) }
        }

        override fun onLinkLongPressed(tabId: String, url: String) {
            runOnUiThread {
                if (UrlUtils.isSafeHttpUrl(url)) {
                    viewModelOrNull?.openSheet(BrowserSheet.LinkActions(url))
                }
            }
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
                        val darkBg = isEffectiveDarkNow()
                        webViewPool.applyToAllLive { wv ->
                            wv.setBackgroundColor(if (darkBg) AndroidColor.BLACK else AndroidColor.WHITE)
                            val host = UrlUtils.extractHost(wv.url)
                            SafeWebViewFactory.applySettings(
                                wv,
                                created.isDesktopSiteForHost(host),
                                false,
                                created.getSiteTextZoom(host)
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
        val tabGroups by viewModel.tabGroups.collectAsStateWithLifecycle()
        val savedPasswords by viewModel.savedPasswords.collectAsStateWithLifecycle()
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
        val locationPermissionPrompt by viewModel.locationPermissionPrompt.collectAsStateWithLifecycle()
        val pendingPasswordSave by viewModel.pendingPasswordSave.collectAsStateWithLifecycle()
        val vaultUnlocked by viewModel.vaultUnlocked.collectAsStateWithLifecycle()
        val hideDistractingMode by viewModel.hideDistractingMode.collectAsStateWithLifecycle()
        val isSpeakingTts by viewModel.isSpeakingTts.collectAsStateWithLifecycle()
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
        val clipboard = LocalClipboardManager.current
        val (localizedConfig, localizedCtx) = remember(prefs.language, baseConfig, baseContext) {
            val locale = Locale(prefs.language)
            val cfg = Configuration(baseConfig).apply { setLocale(locale) }
            val res = runCatching { baseContext.createConfigurationContext(cfg).resources }
                .getOrDefault(baseContext.resources)
            cfg to LocalizedContextWrapper(baseContext, res)
        }

        // Capture preview thumbnail when leaving WEB or switching tabs
        LaunchedEffect(activeTabId, screen, splitScreen) {
            val prev = lastCapturedTabId
            if (prev != null && (screen != BrowserScreen.WEB || prev != activeTabId)) {
                webViewPool.captureThumbnail(prev)
            }
            if (screen == BrowserScreen.WEB && activeTabId != null) {
                lastCapturedTabId = activeTabId
            }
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

        val systemDark = isSystemInDarkTheme()
        val effectiveDark = when (prefs.appearanceMode) {
            BrowserPreferences.APPEARANCE_DARK -> true
            BrowserPreferences.APPEARANCE_LIGHT -> false
            else -> systemDark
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

        // Exact back order requested:
        // keyboard/search -> hide mode / find / sheet -> fullscreen -> prev page -> Home -> confirm exit
        BackHandler(enabled = true) {
            when {
                fullscreenView != null -> exitFullscreen()
                safeBrowsingPrompt != null -> viewModel.resolveSafeBrowsing(proceed = false)
                sitePermissionPrompt != null -> viewModel.resolveSitePermission(allow = false, remember = false)
                locationPermissionPrompt != null -> viewModel.resolveLocationPermission(allow = false, remember = false)
                pendingPasswordSave != null -> viewModel.dismissPasswordSave()
                externalPrompt != null -> viewModel.dismissExternalAppPrompt()
                searchOverlayOpen -> viewModel.closeSearchOverlay()
                hideDistractingMode -> {
                    activeTab?.let { webViewPool.peek(it.id)?.let { wv -> PageTools.setDistractionHiderMode(wv, false) } }
                    viewModel.setHideDistractingMode(false)
                }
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
            MyApplicationTheme(appearanceMode = prefs.appearanceMode) {
                val colors = PothTheme.colors
                val showLiquidBar = !isInPipMode && !searchOverlayOpen && when (screen) {
                    BrowserScreen.WEB -> barsVisible || activeTab?.isLoading == true || activeTab?.error != null || activeTab?.crashed == true
                    BrowserScreen.DOWNLOADS -> false
                    else -> true
                }
                val showAddressPill = showLiquidBar && screen == BrowserScreen.WEB && activeTab != null && !hideDistractingMode
                val webBottomClearance = when {
                    showAddressPill -> 144
                    showLiquidBar -> 86
                    else -> 0
                }
                val activeHost = UrlUtils.extractHost(activeTab?.url)
                val hasHiddenOnHost = viewModel.getHiddenSelectorsForHost(activeHost).isNotBlank()

                Box(modifier = Modifier.fillMaxSize().background(colors.bg)) {
                    when (screen) {
                        BrowserScreen.HOME -> {
                            HomeScreen(
                                shortcuts = shortcuts,
                                closedTabs = closedTabs.take(5),
                                currentSpace = currentSpace,
                                wallpaperPath = prefs.wallpaperPath,
                                languageCode = prefs.language,
                                isDarkMode = effectiveDark,
                                isPrivate = privateMode,
                                onToggleTheme = { viewModel.toggleAppearanceMode(effectiveDark) },
                                onToggleLanguage = { viewModel.toggleLanguage() },
                                onOpenSpaces = { viewModel.openSheet(BrowserSheet.Spaces) },
                                onShortcutClick = { sc -> viewModel.openNewTab(sc.url, sc.title) },
                                onShortcutLongPress = { sc -> viewModel.openSheet(BrowserSheet.ShortcutEditor(sc)) },
                                onAddShortcutClick = { viewModel.openSheet(BrowserSheet.ShortcutEditor(null)) },
                                onReopenClosedTab = { closed -> viewModel.reopenClosedTab(closed) }
                            )
                        }

                        BrowserScreen.WEB -> {
                            BrowseScreen(
                                tab = activeTab,
                                splitScreen = splitScreen,
                                allTabs = tabs,
                                findInPage = findInPage,
                                bottomInsetDp = webBottomClearance,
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
                                onSplitSelectPane = { viewModel.setSplitActivePane(it) },
                                hideDistractingMode = hideDistractingMode,
                                hasHiddenElements = hasHiddenOnHost,
                                onDoneHideMode = {
                                    activeTab?.let { webViewPool.peek(it.id)?.let { wv -> PageTools.setDistractionHiderMode(wv, false) } }
                                    viewModel.setHideDistractingMode(false)
                                },
                                onResetHiddenElements = {
                                    activeHost?.let { host -> viewModel.clearHiddenSelectors(host) }
                                    activeTab?.let { webViewPool.peek(it.id)?.let { wv -> PageTools.clearHiddenSelectors(wv) } }
                                },
                                onEdgeBack = {
                                    val wv = activeTab?.let { webViewPool.peek(it.id) }
                                    if (wv != null && wv.canGoBack()) wv.goBack()
                                },
                                onEdgeForward = {
                                    val wv = activeTab?.let { webViewPool.peek(it.id) }
                                    if (wv != null && wv.canGoForward()) wv.goForward()
                                },
                                onPullToReload = {
                                    activeTab?.let { webViewPool.peek(it.id)?.reload() }
                                }
                            )
                        }

                        BrowserScreen.OPEN_PAGES -> {
                            OpenPagesScreen(
                                tabs = spaceTabs,
                                tabGroups = tabGroups,
                                activeTabId = activeTabId,
                                currentSpace = currentSpace,
                                closedTabsCount = closedTabs.size,
                                getThumbnail = { id -> webViewPool.getThumbnail(id) },
                                onSelectTab = { viewModel.selectTab(it) },
                                onCloseTab = { viewModel.closeTab(it) },
                                onTogglePinTab = { viewModel.togglePinTab(it) },
                                onMoveToGroup = { t -> viewModel.openSheet(BrowserSheet.MoveTabToGroup(t)) },
                                onManageGroups = { viewModel.openSheet(BrowserSheet.TabGroups) },
                                onNewTab = { viewModel.openSearchOverlay("") },
                                onNewPrivateTab = { requestPrivateTabAccess(viewModel) },
                                onCloseAllKeepPinned = { viewModel.openSheet(BrowserSheet.ConfirmCloseAllTabs) },
                                onOpenSpaces = { viewModel.openSheet(BrowserSheet.Spaces) },
                                onOpenClosedTabs = { viewModel.openSheet(BrowserSheet.ClosedTabs) },
                                onLinkCopied = { viewModel.showToast(localizedCtx.getString(R.string.msg_link_copied)) }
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

                    // Floating Safari Address Pill directly above the 4-item Liquid Nav Bar
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.align(Alignment.BottomCenter)
                    ) {
                        AddressPill(
                            visible = showAddressPill,
                            domain = activeTab?.let { tab ->
                                if (tab.url.startsWith("file://", ignoreCase = true)) {
                                    tab.title.ifBlank { localizedCtx.getString(R.string.more_offline_pages_title) }
                                } else {
                                    UrlUtils.displayDomain(tab.url)
                                }
                            }.orEmpty(),
                            isSecure = UrlUtils.isSecureUrl(activeTab?.url),
                            isLoading = activeTab?.isLoading == true,
                            progress = activeTab?.progress ?: 0,
                            isPrivate = activeTab?.isPrivate == true || privateMode,
                            onTapAddress = { viewModel.openSearchOverlay(activeTab?.url.orEmpty()) },
                            onReloadOrStop = {
                                val t = activeTab ?: return@AddressPill
                                val wv = webViewPool.peek(t.id) ?: return@AddressPill
                                if (t.isLoading) wv.stopLoading() else wv.reload()
                            },
                            onSwipeNextTab = { viewModel.switchAdjacentTab(1) },
                            onSwipePrevTab = { viewModel.switchAdjacentTab(-1) },
                            modifier = Modifier.padding(bottom = 8.dp)
                        )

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
                            onSearch = {
                                val initial = if (screen == BrowserScreen.WEB) activeTab?.url.orEmpty() else ""
                                viewModel.openSearchOverlay(initial)
                            },
                            onOpenPages = {
                                if (screen == BrowserScreen.WEB) activeTab?.id?.let { webViewPool.captureThumbnail(it) }
                                viewModel.openPagesList()
                            },
                            onLongPressTabPrivate = { requestPrivateTabAccess(viewModel) },
                            onMore = { viewModel.openSheet(BrowserSheet.MoreMenu) }
                        )
                    }

                    // Undo closed tab & toast banners
                    val bannerBottomPad = when {
                        showAddressPill -> 150.dp
                        showLiquidBar -> 92.dp
                        else -> 18.dp
                    }
                    if (!isInPipMode) {
                        AnimatedVisibility(
                            visible = undoBanner != null,
                            enter = fadeIn(),
                            exit = fadeOut(),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(bottom = bannerBottomPad, start = 16.dp, end = 16.dp)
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

                        AnimatedVisibility(
                            visible = !toastMessage.isNullOrBlank() && undoBanner == null,
                            enter = fadeIn(),
                            exit = fadeOut(),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(bottom = bannerBottomPad, start = 16.dp, end = 16.dp)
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
                        isPrivate = privateMode,
                        openTabs = spaceTabs,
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
                        onSelectOpenTab = { id -> viewModel.selectTab(id) },
                        onVoiceSearch = { launchVoiceSearch(localizedCtx) },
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
                    when (val currentSheet = sheet) {
                        BrowserSheet.None -> Unit
                        BrowserSheet.MoreMenu -> MoreMenuSheet(
                            desktopSiteForPage = viewModel.isDesktopSiteForHost(activeHost),
                            adBlockForPage = viewModel.isAdBlockEnabledForHost(activeHost),
                            privateMode = privateMode,
                            isDarkMode = effectiveDark,
                            hideDistractingMode = hideDistractingMode,
                            isSpeakingTts = isSpeakingTts,
                            textZoomPercent = viewModel.getSiteTextZoom(activeHost),
                            onDismiss = { viewModel.closeSheet() },
                            onToggleDesktopSite = {
                                viewModel.toggleDesktopSiteForCurrentPage(activeHost)
                                viewModel.closeSheet()
                            },
                            onFindInPage = {
                                if (screen == BrowserScreen.WEB && activeTab != null) viewModel.openFindInPage()
                                else viewModel.showToast(localizedCtx.getString(R.string.msg_open_page_first))
                            },
                            onTextZoomChange = { viewModel.setSiteTextZoom(activeHost, it) },
                            onReaderMode = { openReaderMode(localizedCtx) },
                            onTranslateBangla = { translateActivePage("bn", localizedCtx) },
                            onTranslateEnglish = { translateActivePage("en", localizedCtx) },
                            onListenToPage = { toggleListenToPage(localizedCtx) },
                            onScreenshotVisible = { captureScreenshot(fullPage = false, localizedCtx) },
                            onScreenshotFull = { captureScreenshot(fullPage = true, localizedCtx) },
                            onSavePdf = { exportActivePagePdf(localizedCtx) },
                            onQrShare = {
                                val t = activeTab
                                if (screen == BrowserScreen.WEB && t != null && UrlUtils.isSafeHttpUrl(t.url)) {
                                    viewModel.openSheet(BrowserSheet.QrShare(t.url, t.title))
                                } else {
                                    viewModel.showToast(localizedCtx.getString(R.string.msg_open_page_first))
                                }
                            },
                            onToggleHideDistracting = {
                                val t = activeTab
                                val wv = t?.let { webViewPool.peek(it.id) }
                                if (screen == BrowserScreen.WEB && wv != null) {
                                    val next = !hideDistractingMode
                                    viewModel.setHideDistractingMode(next)
                                    PageTools.setDistractionHiderMode(wv, next)
                                    viewModel.closeSheet()
                                } else {
                                    viewModel.showToast(localizedCtx.getString(R.string.msg_open_page_first))
                                }
                            },
                            onSplitScreen = {
                                val t = activeTab
                                if (t != null) viewModel.enterSplitScreen(t.id)
                                else viewModel.showToast(localizedCtx.getString(R.string.msg_open_page_first))
                            },
                            onAddToHomeScreen = { pinActiveSiteToHomeScreen(localizedCtx) },
                            onSaveBookmark = {
                                viewModel.saveCurrentPage(
                                    localizedCtx.getString(R.string.msg_page_saved),
                                    localizedCtx.getString(R.string.saved_already),
                                    localizedCtx.getString(R.string.msg_open_page_first)
                                )
                                viewModel.closeSheet()
                            },
                            onOpenBookmarks = { viewModel.openSheet(BrowserSheet.SavedPages) },
                            onOpenHistory = { viewModel.openSheet(BrowserSheet.History) },
                            onOpenOfflinePages = { viewModel.openSheet(BrowserSheet.OfflinePages) },
                            onSaveOffline = { saveCurrentPageOffline(localizedCtx) },
                            onOpenPasswords = { viewModel.openSheet(BrowserSheet.Passwords) },
                            onToggleAdBlockSite = {
                                viewModel.toggleAdBlockForCurrentPage(activeHost)
                                viewModel.closeSheet()
                            },
                            onOpenPrivacyReport = { viewModel.openSheet(BrowserSheet.UsageStats) },
                            onOpenDownloads = { viewModel.openDownloadsScreen() },
                            onOpenSpaces = { viewModel.openSheet(BrowserSheet.Spaces) },
                            onTogglePrivate = {
                                if (!privateMode && prefs.privateLockEnabled) {
                                    authenticateForAction(localizedCtx) {
                                        viewModel.setPrivateUnlocked(true)
                                        viewModel.togglePrivateMode(
                                            localizedCtx.getString(R.string.msg_private_on),
                                            localizedCtx.getString(R.string.msg_private_off)
                                        )
                                        viewModel.closeSheet()
                                    }
                                } else {
                                    viewModel.togglePrivateMode(
                                        localizedCtx.getString(R.string.msg_private_on),
                                        localizedCtx.getString(R.string.msg_private_off)
                                    )
                                    viewModel.closeSheet()
                                }
                            },
                            onToggleTheme = { viewModel.toggleAppearanceMode(effectiveDark) },
                            onOpenSettings = { viewModel.openSheet(BrowserSheet.Settings) }
                        )

                        BrowserSheet.Downloads -> {
                            LaunchedEffect(Unit) { viewModel.openDownloadsScreen() }
                        }

                        BrowserSheet.SavedPages -> BookmarksFolderSheet(
                            bookmarks = bookmarks,
                            onDismiss = { viewModel.closeSheet() },
                            onSaveCurrent = { folder ->
                                val t = activeTab
                                if (t != null && screen == BrowserScreen.WEB && UrlUtils.isSafeHttpUrl(t.url)) {
                                    viewModel.saveBookmarkWithFolder(t.url, t.title, folder)
                                    viewModel.showToast(localizedCtx.getString(R.string.msg_page_saved))
                                } else {
                                    viewModel.showToast(localizedCtx.getString(R.string.msg_open_page_first))
                                }
                            },
                            onOpenBookmark = { url -> viewModel.openNewTab(url) },
                            onUpdateFolder = { url, folder -> viewModel.updateBookmarkFolder(url, folder) },
                            onRemoveBookmark = { url -> viewModel.removeBookmark(url, localizedCtx.getString(R.string.msg_page_removed)) }
                        )

                        BrowserSheet.History -> HistoryByDateSheet(
                            history = history,
                            onDismiss = { viewModel.closeSheet() },
                            onOpenUrl = { url -> viewModel.openNewTab(url) },
                            onDeleteItem = { viewModel.deleteHistoryItem(it) },
                            onClearAll = { viewModel.clearHistory(localizedCtx.getString(R.string.msg_history_cleared)) }
                        )

                        BrowserSheet.Passwords -> PasswordsVaultSheet(
                            passwords = savedPasswords,
                            unlocked = vaultUnlocked,
                            currentHost = activeHost,
                            onRequestUnlock = {
                                authenticateForAction(localizedCtx) {
                                    viewModel.setVaultUnlocked(true)
                                }
                            },
                            onAutofill = { username, password ->
                                val wv = activeTab?.let { webViewPool.peek(it.id) }
                                if (wv != null) {
                                    PageTools.autofillCredentials(wv, username, password)
                                    viewModel.closeSheet()
                                }
                            },
                            onDelete = { viewModel.deletePassword(it) },
                            onDismiss = { viewModel.closeSheet() }
                        )

                        BrowserSheet.TabGroups -> TabGroupsSheet(
                            groups = tabGroups.filter { it.spaceId == activeSpaceId },
                            onDismiss = { viewModel.closeSheet() },
                            onCreate = { name -> viewModel.createTabGroup(name) },
                            onRename = { grp, newName -> viewModel.renameTabGroup(grp, newName) },
                            onRequestDelete = { grp -> viewModel.openSheet(BrowserSheet.ConfirmDeleteGroup(grp)) }
                        )

                        is BrowserSheet.ConfirmDeleteGroup -> ConfirmDeleteGroupDialog(
                            group = currentSheet.group,
                            onDismiss = { viewModel.openSheet(BrowserSheet.TabGroups) },
                            onConfirm = {
                                viewModel.deleteTabGroup(currentSheet.group)
                                viewModel.openSheet(BrowserSheet.TabGroups)
                            }
                        )

                        is BrowserSheet.MoveTabToGroup -> MoveTabToGroupSheet(
                            tab = currentSheet.tab,
                            groups = tabGroups.filter { it.spaceId == activeSpaceId },
                            onDismiss = { viewModel.closeSheet() },
                            onSelectGroup = { grpName ->
                                viewModel.moveTabToGroup(currentSheet.tab.id, grpName)
                                viewModel.closeSheet()
                            }
                        )

                        is BrowserSheet.ReaderMode -> ReaderModeSheet(
                            article = currentSheet.article,
                            url = currentSheet.url,
                            onDismiss = { viewModel.closeSheet() }
                        )

                        is BrowserSheet.LinkActions -> LinkActionsSheet(
                            url = currentSheet.url,
                            onDismiss = { viewModel.closeSheet() },
                            onOpen = {
                                val t = activeTab
                                if (t != null && screen == BrowserScreen.WEB) {
                                    webViewPool.peek(t.id)?.loadUrl(currentSheet.url)
                                    viewModel.closeSheet()
                                } else {
                                    viewModel.openNewTab(currentSheet.url)
                                }
                            },
                            onOpenBackground = {
                                viewModel.openBackgroundTab(currentSheet.url)
                                viewModel.closeSheet()
                            },
                            onOpenPrivate = {
                                viewModel.closeSheet()
                                requestPrivateTabAccess(viewModel, currentSheet.url)
                            },
                            onCopy = {
                                clipboard.setText(AnnotatedString(currentSheet.url))
                                viewModel.showToast(localizedCtx.getString(R.string.msg_link_copied))
                                viewModel.closeSheet()
                            },
                            onShare = {
                                shareTextLink(currentSheet.url, localizedCtx)
                                viewModel.closeSheet()
                            }
                        )

                        is BrowserSheet.BookmarkEditor -> viewModel.closeSheet()
                        BrowserSheet.TextZoom -> viewModel.closeSheet()

                        BrowserSheet.ConfirmCloseAllTabs -> ConfirmCloseAllTabsDialog(
                            onDismiss = { viewModel.closeSheet() },
                            onConfirm = {
                                viewModel.closeAllTabsKeepPinned()
                                viewModel.closeSheet()
                            }
                        )

                        BrowserSheet.Settings -> SettingsSheet(
                            prefs = prefs,
                            isAdBlockUpdating = isAdBlockUpdating,
                            onDismiss = { viewModel.closeSheet() },
                            onSetLanguage = { viewModel.setLanguage(it) },
                            onSetAppearanceMode = { viewModel.setAppearanceMode(it) },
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
                            onAutoCloseModeChange = { viewModel.setAutoCloseTabsMode(it) },
                            onTextZoomChange = { viewModel.setTextZoom(it) },
                            onToggleAppLock = { enabled ->
                                if (enabled && !AppLockHelper.isDeviceLockAvailable(this@MainActivity)) {
                                    viewModel.showToast(localizedCtx.getString(R.string.lock_unavailable))
                                } else viewModel.setAppLock(enabled)
                            },
                            onTogglePrivateLock = { enabled ->
                                if (enabled && !AppLockHelper.isDeviceLockAvailable(this@MainActivity)) {
                                    viewModel.showToast(localizedCtx.getString(R.string.lock_unavailable))
                                } else viewModel.setPrivateLock(enabled)
                            },
                            onSetDefaultBrowser = { requestDefaultBrowserRole() },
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
                            onUpdate = { host, cam, mic, loc -> viewModel.updateSitePermission(host, cam, mic, loc) },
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

                    locationPermissionPrompt?.let { prompt ->
                        LocationPermissionDialog(
                            prompt = prompt,
                            onDecision = { allow, remember ->
                                handleLocationPermissionDecision(allow, remember)
                            }
                        )
                    }

                    pendingPasswordSave?.let { pending ->
                        PasswordSaveDialog(
                            pending = pending,
                            onDismiss = { viewModel.dismissPasswordSave() },
                            onSave = {
                                viewModel.confirmPasswordSave(localizedCtx.getString(R.string.msg_password_saved))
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
        vm.setVaultUnlocked(false)
        vm.setPrivateUnlocked(false)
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
        runCatching {
            textToSpeech?.stop()
            textToSpeech?.shutdown()
            textToSpeech = null
        }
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

    private fun isEffectiveDarkNow(): Boolean {
        val mode = viewModelOrNull?.prefs?.value?.appearanceMode ?: BrowserPreferences.APPEARANCE_LIGHT
        return when (mode) {
            BrowserPreferences.APPEARANCE_DARK -> true
            BrowserPreferences.APPEARANCE_LIGHT -> false
            else -> (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        }
    }

    private fun requestPrivateTabAccess(vm: BrowserViewModel, url: String = "https://www.google.com") {
        val ctx = localizedContext()
        if (vm.prefs.value.privateLockEnabled && !vm.privateUnlocked.value && AppLockHelper.isDeviceLockAvailable(this)) {
            authenticateForAction(ctx) {
                vm.setPrivateUnlocked(true)
                vm.openPrivateTab(url)
            }
        } else {
            vm.openPrivateTab(url)
        }
    }

    private fun authenticateForAction(ctx: Context, onSuccess: () -> Unit) {
        if (isAuthenticating) return
        if (!AppLockHelper.isDeviceLockAvailable(this)) {
            viewModelOrNull?.showToast(ctx.getString(R.string.lock_unavailable))
            return
        }
        isAuthenticating = true
        pendingBiometricAction = onSuccess
        runCatching {
            AppLockHelper.authenticate(
                activity = this,
                title = ctx.getString(R.string.lock_title),
                subtitle = ctx.getString(R.string.lock_desc),
                cancelLabel = ctx.getString(R.string.shortcut_cancel),
                onSuccess = {
                    isAuthenticating = false
                    pendingBiometricAction = null
                    onSuccess()
                },
                onUnavailable = {
                    isAuthenticating = false
                    pendingBiometricAction = null
                    viewModelOrNull?.showToast(ctx.getString(R.string.lock_unavailable))
                },
                onFailure = {
                    isAuthenticating = false
                    pendingBiometricAction = null
                },
                fallbackLauncher = { intent ->
                    runCatching { legacyLockLauncher.launch(intent) }.onFailure {
                        isAuthenticating = false
                        pendingBiometricAction = null
                    }
                }
            )
        }.onFailure {
            isAuthenticating = false
            pendingBiometricAction = null
        }
    }

    private fun handleLocationPermissionDecision(allow: Boolean, remember: Boolean) {
        val vm = viewModelOrNull ?: return
        if (!allow) {
            vm.resolveLocationPermission(allow = false, remember = remember)
            return
        }
        val hasFine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (hasFine || hasCoarse) {
            vm.resolveLocationPermission(allow = true, remember = remember)
        } else {
            pendingLocationPermissionRemember = remember
            skipNextLock = true
            runCatching {
                locationRuntimePermissionLauncher.launch(
                    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                )
            }.onFailure {
                skipNextLock = false
                pendingLocationPermissionRemember = false
                vm.resolveLocationPermission(allow = false, remember = false)
            }
        }
    }

    private fun launchVoiceSearch(ctx: Context) {
        val vm = viewModelOrNull ?: return
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PROMPT, ctx.getString(R.string.search_voice))
        }
        runCatching {
            skipNextLock = true
            voiceSearchLauncher.launch(intent)
        }.onFailure {
            skipNextLock = false
            vm.showToast(ctx.getString(R.string.msg_voice_unavailable))
        }
    }

    private fun openReaderMode(ctx: Context) {
        val vm = viewModelOrNull ?: return
        val t = vm.activeTab()
        val wv = t?.let { webViewPool.peek(it.id) }
        if (t == null || wv == null) {
            vm.showToast(ctx.getString(R.string.msg_open_page_first))
            return
        }
        PageTools.extractReaderArticle(wv) { article ->
            runOnUiThread {
                if (article == null) {
                    vm.showToast(ctx.getString(R.string.msg_reader_unavailable))
                } else {
                    vm.openSheet(BrowserSheet.ReaderMode(article, t.url))
                }
            }
        }
    }

    private fun translateActivePage(targetLang: String, ctx: Context) {
        val vm = viewModelOrNull ?: return
        val t = vm.activeTab()
        val wv = t?.let { webViewPool.peek(it.id) }
        if (t == null || wv == null || !UrlUtils.isSafeHttpUrl(t.url)) {
            vm.showToast(ctx.getString(R.string.msg_open_page_first))
            return
        }
        val translated = UrlUtils.translateUrl(t.url, targetLang)
        wv.loadUrl(translated)
        vm.closeSheet()
    }

    private fun toggleListenToPage(ctx: Context) {
        val vm = viewModelOrNull ?: return
        if (vm.isSpeakingTts.value) {
            runCatching { textToSpeech?.stop() }
            vm.setSpeakingTts(false)
            vm.closeSheet()
            return
        }
        val t = vm.activeTab()
        val wv = t?.let { webViewPool.peek(it.id) }
        if (t == null || wv == null) {
            vm.showToast(ctx.getString(R.string.msg_open_page_first))
            return
        }
        PageTools.extractSpeechText(wv) { speechText ->
            runOnUiThread {
                if (speechText.isBlank()) {
                    vm.showToast(ctx.getString(R.string.msg_reader_unavailable))
                    return@runOnUiThread
                }
                val startSpeaking = {
                    val tts = textToSpeech
                    if (tts != null) {
                        val lang = if (vm.prefs.value.language == "bn") Locale("bn", "BD") else Locale.US
                        runCatching { tts.language = lang }
                        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                            override fun onStart(utteranceId: String?) {}
                            override fun onDone(utteranceId: String?) {
                                runOnUiThread { vm.setSpeakingTts(false) }
                            }
                            @Deprecated("Deprecated in Java")
                            override fun onError(utteranceId: String?) {
                                runOnUiThread { vm.setSpeakingTts(false) }
                            }
                        })
                        tts.speak(speechText.take(3500), TextToSpeech.QUEUE_FLUSH, null, "noir_tts")
                        vm.setSpeakingTts(true)
                        vm.closeSheet()
                    }
                }
                if (ttsReady && textToSpeech != null) {
                    startSpeaking()
                } else {
                    textToSpeech = TextToSpeech(applicationContext) { status ->
                        runOnUiThread {
                            if (status == TextToSpeech.SUCCESS) {
                                ttsReady = true
                                startSpeaking()
                            } else {
                                vm.showToast(ctx.getString(R.string.msg_tts_unavailable))
                            }
                        }
                    }
                }
            }
        }
    }

    private fun captureScreenshot(fullPage: Boolean, ctx: Context) {
        val vm = viewModelOrNull ?: return
        val t = vm.activeTab()
        val wv = t?.let { webViewPool.peek(it.id) }
        if (t == null || wv == null) {
            vm.showToast(ctx.getString(R.string.msg_open_page_first))
            return
        }
        vm.closeSheet()
        wv.postDelayed({
            val file = PageTools.saveScreenshot(applicationContext, wv, fullPage)
            if (file != null && file.exists()) {
                vm.showToast(ctx.getString(R.string.msg_screenshot_saved))
                runCatching {
                    val uri = ResumableDownloader.uriForFile(this, file)
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "image/png"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    skipNextLock = true
                    startActivity(Intent.createChooser(intent, file.name))
                }.onFailure { skipNextLock = false }
            } else {
                vm.showToast(ctx.getString(R.string.msg_screenshot_failed))
            }
        }, 120L)
    }

    private fun exportActivePagePdf(ctx: Context) {
        val vm = viewModelOrNull ?: return
        val t = vm.activeTab()
        val wv = t?.let { webViewPool.peek(it.id) }
        if (t == null || wv == null) {
            vm.showToast(ctx.getString(R.string.msg_open_page_first))
            return
        }
        vm.closeSheet()
        if (PageTools.saveAsPdf(this, wv, t.title)) {
            vm.showToast(ctx.getString(R.string.msg_pdf_started))
        }
    }

    private fun pinActiveSiteToHomeScreen(ctx: Context) {
        val vm = viewModelOrNull ?: return
        val t = vm.activeTab()
        if (t == null || !UrlUtils.isSafeHttpUrl(t.url)) {
            vm.showToast(ctx.getString(R.string.msg_open_page_first))
            return
        }
        vm.closeSheet()
        val launchIntent = Intent(Intent.ACTION_VIEW, Uri.parse(t.url), this, MainActivity::class.java)
        val shortcut = ShortcutInfoCompat.Builder(this, "site_${t.url.hashCode()}")
            .setShortLabel(t.title.ifBlank { UrlUtils.displayDomain(t.url) }.take(20))
            .setIcon(IconCompat.createWithResource(this, R.mipmap.ic_launcher))
            .setIntent(launchIntent)
            .build()
        if (ShortcutManagerCompat.isRequestPinShortcutSupported(this)) {
            ShortcutManagerCompat.requestPinShortcut(this, shortcut, null)
            vm.showToast(ctx.getString(R.string.msg_shortcut_pinned))
        } else {
            vm.showToast(ctx.getString(R.string.msg_no_app))
        }
    }

    private fun shareTextLink(url: String, ctx: Context) {
        runCatching {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, url)
            }
            skipNextLock = true
            startActivity(Intent.createChooser(intent, UrlUtils.displayDomain(url)))
        }.onFailure {
            skipNextLock = false
            viewModelOrNull?.showToast(ctx.getString(R.string.msg_no_app))
        }
    }

    private fun requestDefaultBrowserRole() {
        runCatching {
            skipNextLock = true
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val roleManager = getSystemService(RoleManager::class.java)
                if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_BROWSER) &&
                    !roleManager.isRoleHeld(RoleManager.ROLE_BROWSER)
                ) {
                    defaultBrowserLauncher.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_BROWSER))
                    return
                }
            }
            startActivity(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))
        }.onFailure { skipNextLock = false }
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
