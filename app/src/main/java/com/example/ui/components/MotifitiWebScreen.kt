package com.example.ui.components

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.R
import com.example.data.MotifitiConstants
import com.example.util.LinkActions

private fun safeDestroyWebView(webView: WebView?) {
    if (webView == null) return
    runCatching { webView.stopLoading() }
    runCatching { (webView.parent as? ViewGroup)?.removeView(webView) }
    runCatching { webView.destroy() }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun MotifitiWebScreen(
    isVisible: Boolean,
    pendingLoadUrl: String?,
    reloadNonce: Int,
    clearCacheNonce: Int,
    goBackNonce: Int,
    goForwardNonce: Int,
    hasError: Boolean,
    errorDescription: String?,
    onPageStarted: (String) -> Unit,
    onProgressChanged: (Int) -> Unit,
    onTitleChanged: (String) -> Unit,
    onPageFinished: (url: String, title: String, canGoBack: Boolean, canGoForward: Boolean) -> Unit,
    onHistoryChanged: (canGoBack: Boolean, canGoForward: Boolean) -> Unit,
    onPageError: (String?) -> Unit,
    onPendingUrlConsumed: () -> Unit,
    onExternalLaunchFailed: () -> Unit,
    onRetry: () -> Unit,
    onOpenSaved: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var webViewSessionKey by remember { mutableIntStateOf(0) }
    var lastLoadedUrl by remember { mutableStateOf(MotifitiConstants.HOME_URL) }
    var useSoftwareLayer by remember { mutableStateOf(false) }
    var rendererCrashCount by remember { mutableIntStateOf(0) }
    var filePathCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }
    var lastHandledReload by remember { mutableIntStateOf(reloadNonce) }
    var lastHandledCache by remember { mutableIntStateOf(clearCacheNonce) }
    var lastHandledBack by remember { mutableIntStateOf(goBackNonce) }
    var lastHandledForward by remember { mutableIntStateOf(goForwardNonce) }

    // Zero-permission Android Photo Picker for vehicle photo uploads on motifiti.co.ke
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10)
    ) { uris ->
        filePathCallback?.onReceiveValue(uris.toTypedArray())
        filePathCallback = null
    }

    LaunchedEffect(pendingLoadUrl) {
        val url = pendingLoadUrl ?: return@LaunchedEffect
        lastLoadedUrl = url
        val webView = webViewRef
        if (webView != null) {
            webView.loadUrl(url)
            onPendingUrlConsumed()
        } else {
            webViewSessionKey += 1
            onPendingUrlConsumed()
        }
    }

    LaunchedEffect(reloadNonce) {
        if (reloadNonce != lastHandledReload) {
            lastHandledReload = reloadNonce
            val wv = webViewRef
            if (wv != null) {
                wv.reload()
            } else {
                rendererCrashCount = 0
                webViewSessionKey += 1
            }
        }
    }

    LaunchedEffect(clearCacheNonce) {
        if (clearCacheNonce != lastHandledCache) {
            lastHandledCache = clearCacheNonce
            webViewRef?.clearCache(true)
        }
    }

    LaunchedEffect(goBackNonce) {
        if (goBackNonce != lastHandledBack) {
            lastHandledBack = goBackNonce
            webViewRef?.let { wv ->
                if (wv.canGoBack()) wv.goBack()
            }
        }
    }

    LaunchedEffect(goForwardNonce) {
        if (goForwardNonce != lastHandledForward) {
            lastHandledForward = goForwardNonce
            webViewRef?.let { wv ->
                if (wv.canGoForward()) wv.goForward()
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            filePathCallback?.onReceiveValue(null)
            filePathCallback = null
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        androidx.compose.runtime.key(webViewSessionKey) {
            AndroidView(
            modifier = Modifier
                .fillMaxSize()
                .testTag("motifiti_webview"),
            factory = { ctx ->
                WebView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                    if (useSoftwareLayer) {
                        setLayerType(View.LAYER_TYPE_SOFTWARE, null)
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, false)
                    }
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        useWideViewPort = true
                        loadWithOverviewMode = true
                        setSupportZoom(true)
                        builtInZoomControls = true
                        displayZoomControls = false
                        allowFileAccess = false
                        allowContentAccess = true
                        mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                        cacheMode = WebSettings.LOAD_DEFAULT
                    }
                    CookieManager.getInstance().setAcceptCookie(true)
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, false)

                    webViewClient = object : WebViewClient() {
                        private var mainFrameErrorOccurred = false

                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?,
                        ): Boolean {
                            val uri = request?.url ?: return false
                            val urlString = uri.toString()

                            if (LinkActions.isExternalMessagingOrAppLink(urlString)) {
                                if (!LinkActions.openExternalUrl(ctx, urlString)) {
                                    onExternalLaunchFailed()
                                }
                                return true
                            }

                            val scheme = uri.scheme?.lowercase()
                            if (scheme != "http" && scheme != "https") {
                                if (!LinkActions.openExternalUrl(ctx, urlString)) {
                                    onExternalLaunchFailed()
                                }
                                return true
                            }

                            return if (MotifitiConstants.isAllowedInternalHost(uri.host)) {
                                if (scheme == "http") {
                                    val upgraded = uri.buildUpon().scheme("https").build().toString()
                                    view?.loadUrl(upgraded)
                                    true
                                } else {
                                    false
                                }
                            } else {
                                if (!LinkActions.openExternalUrl(ctx, urlString)) {
                                    onExternalLaunchFailed()
                                }
                                true
                            }
                        }

                        override fun onRenderProcessGone(
                            view: WebView?,
                            detail: RenderProcessGoneDetail?,
                        ): Boolean {
                            val crashedView = view
                            if (crashedView === webViewRef) {
                                webViewRef = null
                            }
                            safeDestroyWebView(crashedView)

                            if (rendererCrashCount < 1) {
                                rendererCrashCount += 1
                                // Retry with software layer to avoid virtual GPU / sandbox crashes
                                useSoftwareLayer = true
                                webViewSessionKey += 1
                            } else {
                                onPageError("The browser renderer stopped unexpectedly. Tap retry or open in your external browser.")
                            }
                            return true
                        }

                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                            super.onPageStarted(view, url, favicon)
                            mainFrameErrorOccurred = false
                            if (url != null) {
                                lastLoadedUrl = url
                                onPageStarted(url)
                            }
                            onHistoryChanged(view?.canGoBack() == true, view?.canGoForward() == true)
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            if (url != null && url != "about:blank") {
                                lastLoadedUrl = url
                                if (!mainFrameErrorOccurred) {
                                    rendererCrashCount = 0
                                }
                                onPageFinished(
                                    url,
                                    view?.title.orEmpty(),
                                    view?.canGoBack() == true,
                                    view?.canGoForward() == true,
                                )
                            }
                        }

                        override fun onReceivedError(
                            view: WebView?,
                            request: WebResourceRequest?,
                            error: WebResourceError?,
                        ) {
                            super.onReceivedError(view, request, error)
                            val failingUrl = request?.url?.toString()
                            val description = error?.description?.toString()
                            val isAborted = description?.contains("ERR_ABORTED", ignoreCase = true) == true
                            if (request?.isForMainFrame == true &&
                                failingUrl != "about:blank" &&
                                !isAborted
                            ) {
                                mainFrameErrorOccurred = true
                                onPageError(description)
                            }
                        }
                    }

                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            super.onProgressChanged(view, newProgress)
                            onProgressChanged(newProgress)
                        }

                        override fun onReceivedTitle(view: WebView?, title: String?) {
                            super.onReceivedTitle(view, title)
                            if (!title.isNullOrBlank()) onTitleChanged(title)
                        }

                        override fun onShowFileChooser(
                            webView: WebView?,
                            callback: ValueCallback<Array<Uri>>?,
                            fileChooserParams: FileChooserParams?,
                        ): Boolean {
                            filePathCallback?.onReceiveValue(null)
                            filePathCallback = callback
                            return try {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                                true
                            } catch (_: Exception) {
                                filePathCallback?.onReceiveValue(null)
                                filePathCallback = null
                                false
                            }
                        }
                    }

                    webViewRef = this
                    loadUrl(lastLoadedUrl)
                }
            },
            update = { webView ->
                webView.importantForAccessibility = if (isVisible) {
                    View.IMPORTANT_FOR_ACCESSIBILITY_AUTO
                } else {
                    View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
                }
            },
            onRelease = { releasedView ->
                if (webViewRef === releasedView) {
                    webViewRef = null
                }
                safeDestroyWebView(releasedView)
            },
        )
        }

        AnimatedVisibility(
            visible = hasError,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            OfflineGarageView(
                errorDetail = errorDescription,
                onRetry = onRetry,
                onOpenSaved = onOpenSaved,
                onOpenExternal = {
                    if (!LinkActions.openExternalUrl(context, lastLoadedUrl)) {
                        onExternalLaunchFailed()
                    }
                },
            )
        }
    }
}

@Composable
private fun OfflineGarageView(
    errorDetail: String?,
    onRetry: () -> Unit,
    onOpenSaved: () -> Unit,
    onOpenExternal: () -> Unit,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_offline_garage_1798196376446)
    } else {
        null
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 460.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
            ) {
                AsyncImage(
                    model = R.drawable.img_offline_garage_1798196376446,
                    contentDescription = stringResource(R.string.offline_title),
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(4f / 3f)
                        .clip(RoundedCornerShape(24.dp)),
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.errorContainer,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WifiOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = MotifitiConstants.DISPLAY_DOMAIN,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = stringResource(R.string.offline_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = stringResource(R.string.offline_message),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            if (!errorDetail.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = errorDetail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = onOpenSaved,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("offline_open_saved_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bookmark,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.nav_saved))
                }

                Button(
                    onClick = onRetry,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("retry_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.action_retry))
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            androidx.compose.material3.TextButton(
                onClick = onOpenExternal,
                modifier = Modifier.testTag("offline_open_external_button"),
            ) {
                Text(stringResource(R.string.more_open_external))
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = stringResource(R.string.offline_tip),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
            )
        }
    }
}
