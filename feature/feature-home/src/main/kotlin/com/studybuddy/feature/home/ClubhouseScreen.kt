package com.studybuddy.feature.home

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Resources
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.studybuddy.core.domain.model.PracticePick
import com.studybuddy.core.domain.repository.ClubhouseStore
import com.studybuddy.core.ui.animation.isReducedMotionEnabled
import com.studybuddy.core.ui.components.LocalClubhouseCompanion
import com.studybuddy.core.ui.sound.BuddyVoice
import com.studybuddy.core.ui.sound.rememberBuddyVoice
import com.studybuddy.core.ui.theme.LocalSoundEnabled
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private const val BRIDGE_NAME = "ClubhouseAndroid"
private const val STARTUP_TIMEOUT_MS = 20_000L

/** Android WebView invokes @JavascriptInterface methods on its own background thread. */
private class ClubhouseBridge(
    @Volatile var current: String,
    private val profileId: String,
    private val createdAt: Long,
    private val store: ClubhouseStore,
    private val speech: BuddyVoice,
    private val isResumed: () -> Boolean,
    private val onHomework: (String) -> Unit,
    private val onWarmUp: () -> Unit,
    private val onIntent: (HomeIntent) -> Unit,
    private val onBuddy: (String?) -> Unit,
    private val onReady: () -> Unit,
    private val onFallback: () -> Unit,
) {
    private val ui = Handler(Looper.getMainLooper())

    @Volatile private var disposed = false

    private fun dispatch(action: () -> Unit) {
        ui.post { if (!disposed) action() }
    }

    fun dispose() {
        disposed = true
        ui.removeCallbacksAndMessages(null)
        speech.close()
    }

    @JavascriptInterface
    fun snapshot(): String = current

    @JavascriptInterface
    fun loadRoom(): String? = if (disposed) null else runCatching { store.load(profileId, createdAt) }.getOrNull()

    @JavascriptInterface
    fun saveRoom(state: String?): Boolean {
        if (disposed || state == null) return false
        return runCatching { store.save(profileId, createdAt, state) }.isSuccess
    }

    @JavascriptInterface
    fun launch(route: String?) {
        if (route == "warmUp") {
            dispatch {
                speech.stop()
                if (isResumed()) onWarmUp()
            }
            return
        }
        if (route == "homeworkDictee" || route == "homeworkTables") {
            dispatch {
                speech.stop()
                onHomework(route)
            }
            return
        }
        val intent = clubhouseIntent(route) ?: return
        dispatch {
            speech.stop()
            onIntent(intent)
        }
    }

    @JavascriptInterface
    fun setSound(enabled: Boolean) = dispatch {
        if (!enabled) speech.locale = null
        onIntent(HomeIntent.SetSound(profileId, enabled))
    }

    @JavascriptInterface
    fun playBuddy(
        species: String?,
        clip: String?,
    ) = dispatch {
        if (isResumed()) speech.play(species, clip)
    }

    @JavascriptInterface
    fun quietBuddy() = dispatch { speech.stop() }

    @JavascriptInterface
    fun setBuddy(species: String?) = dispatch {
        speech.species = species
        onBuddy(species)
    }

    @JavascriptInterface
    fun ready() = dispatch(onReady)

    @JavascriptInterface
    fun fallback() = dispatch(onFallback)
}

/** Key this composition by profile ID so siblings never share a document or bridge. */
@Composable
internal fun ClubhouseScreen(
    state: HomeState,
    onIntent: (HomeIntent) -> Unit,
    onFallback: () -> Unit,
    onHomework: (String) -> Unit,
    viewModel: ClubhouseViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val companion by rememberUpdatedState(LocalClubhouseCompanion.current)
    val homework = state.todayPlan?.homework
    var links by remember(homework, lifecycle) { mutableStateOf(HomeworkLinks()) }
    LaunchedEffect(homework, lifecycle) {
        if (homework != null) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                viewModel.links(state.profileId, state.profileCreatedAt, homework).collect { links = it }
            }
        }
    }
    val launchHomework by rememberUpdatedState<(String) -> Unit> { subject ->
        if (lifecycle.currentState == Lifecycle.State.RESUMED && homework != null) {
            onHomework(if (subject == "homeworkDictee") links.dictee.route else links.tables.route)
        }
    }
    val soundEnabled = LocalSoundEnabled.current
    // The bridge only needs availability. Keep review prompts, including
    // parent-supplied spellings, out of the web document and its storage.
    var picks by remember(state.profileId, homework) { mutableStateOf(emptyList<PracticePick>()) }
    LaunchedEffect(state.profileId, homework, lifecycle) {
        if (homework != null) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                viewModel.warmUp(state.profileId, homework).collect { picks = it }
            }
        }
    }
    val snapshot = state.clubhouseSnapshot(soundEnabled, isReducedMotionEnabled(), links, picks.isNotEmpty())
    var document by remember { mutableStateOf<String?>(null) }
    var browser by remember { mutableStateOf<WebView?>(null) }
    val speech = rememberBuddyVoice { speaking ->
        browser?.evaluateJavascript("window.clubhouseSpeaking?.($speaking)", null)
    }
    var ready by remember { mutableStateOf(false) }
    var warmingUp by remember { mutableStateOf(false) }
    val openWarmUp by rememberUpdatedState { if (picks.isNotEmpty()) warmingUp = true }
    val bridge = remember(speech) {
        ClubhouseBridge(
            current = snapshot,
            profileId = state.profileId,
            createdAt = state.profileCreatedAt,
            store = viewModel.store,
            speech = speech,
            isResumed = { lifecycle.currentState == Lifecycle.State.RESUMED && !warmingUp },
            onHomework = { launchHomework(it) },
            onWarmUp = { openWarmUp() },
            onIntent = { if (lifecycle.currentState == Lifecycle.State.RESUMED) onIntent(it) },
            onBuddy = { companion?.equip(state.profileId, state.profileCreatedAt, it) },
            onReady = { ready = true },
            onFallback = onFallback,
        )
    }

    LaunchedEffect(Unit) {
        document = withContext(Dispatchers.IO) { readDocument(context) }
        if (document == null) onFallback()
    }
    LaunchedEffect(ready) {
        // A disabled WebView, old JavaScript engine or unsupported GPU must not
        // trap a child behind an empty launcher. Do not count time off-screen.
        if (!ready) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                delay(STARTUP_TIMEOUT_MS)
                onFallback()
            }
        }
    }
    LaunchedEffect(speech, soundEnabled, state.locale) {
        speech.locale = if (soundEnabled) {
            buddySpeechLocale(state.locale, Resources.getSystem().configuration.locales[0])
        } else {
            null
        }
    }
    LaunchedEffect(snapshot, ready) {
        bridge.current = snapshot
        if (ready) browser?.evaluateJavascript("window.clubhouseUpdate?.($snapshot)", null)
    }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    browser?.evaluateJavascript("window.clubhousePause?.()", null)
                    browser?.onPause()
                }
                Lifecycle.Event.ON_RESUME -> {
                    browser?.onResume()
                    if (!warmingUp) browser?.evaluateJavascript("window.clubhouseResume?.()", null)
                }
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            bridge.dispose()
        }
    }
    if (warmingUp && picks.isNotEmpty()) {
        DisposableEffect(browser) {
            browser?.evaluateJavascript("window.clubhousePause?.()", null)
            onDispose {
                if (lifecycle.currentState == Lifecycle.State.RESUMED) {
                    browser?.evaluateJavascript("window.clubhouseResume?.()", null)
                }
            }
        }
        key(picks) { WarmUpDialog(picks) { warmingUp = false } }
    } else if (warmingUp) {
        LaunchedEffect(Unit) { warmingUp = false }
    }
    BackHandler {
        if (!ready) {
            context.activity()?.moveTaskToBack(true)
        } else {
            browser?.evaluateJavascript("window.clubhouseBack?.() === true") { handled ->
                if (handled != "true" && lifecycle.currentState == Lifecycle.State.RESUMED) {
                    context.activity()?.moveTaskToBack(true)
                }
            }
        }
    }

    Box(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).safeDrawingPadding(),
        contentAlignment = Alignment.Center,
    ) {
        document?.let { html ->
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    // A FrameLayout can outlive a crashed renderer until Compose removes it.
                    FrameLayout(ctx).apply {
                        val web = try {
                            WebView(ctx)
                        } catch (_: RuntimeException) {
                            post { bridge.fallback() }
                            return@apply
                        }
                        browser = web
                        addView(web)
                        web.openClubhouse(html, state.clubhouseOrigin(), bridge) {
                            browser = null
                            removeView(web)
                            web.destroy()
                            bridge.fallback()
                        }
                    }
                },
                onRelease = { host ->
                    bridge.dispose()
                    browser?.let { web ->
                        host.removeView(web)
                        web.removeJavascriptInterface(BRIDGE_NAME)
                        web.destroy()
                    }
                    browser = null
                },
            )
        }
        if (!ready) {
            Column(
                modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
                verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CircularProgressIndicator()
                Text(stringResource(R.string.clubhouse_loading), style = MaterialTheme.typography.titleLarge)
                TextButton(onClick = onFallback) { Text(stringResource(R.string.clubhouse_classic)) }
            }
        }
    }
}

private fun readDocument(context: Context): String? = try {
    context.assets.open("clubhouse/index.html").bufferedReader().use { clubhouseDocument(it.readText()) }
} catch (_: IOException) {
    null
} catch (_: IllegalArgumentException) {
    null
}

private tailrec fun Context.activity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.activity()
    else -> null
}

@SuppressLint("SetJavaScriptEnabled")
private fun WebView.openClubhouse(
    html: String,
    origin: String,
    bridge: ClubhouseBridge,
    onRendererLost: () -> Unit,
) {
    settings.apply {
        blockNetworkLoads = true
        allowFileAccess = false
        allowContentAccess = false
        mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
        javaScriptCanOpenWindowsAutomatically = false
        setSupportZoom(false)
        useWideViewPort = true
        domStorageEnabled = true
        javaScriptEnabled = true
    }
    overScrollMode = WebView.OVER_SCROLL_NEVER
    setDownloadListener { _, _, _, _, _ -> }
    webViewClient = object : WebViewClient() {
        override fun shouldOverrideUrlLoading(
            view: WebView,
            request: WebResourceRequest,
        ): Boolean = true

        override fun shouldInterceptRequest(
            view: WebView,
            request: WebResourceRequest,
        ): WebResourceResponse? = when (request.url.scheme) {
            "data", "blob" -> null
            else -> WebResourceResponse("text/plain", "UTF-8", null)
        }

        override fun onRenderProcessGone(
            view: WebView,
            detail: RenderProcessGoneDetail,
        ): Boolean {
            onRendererLost()
            return true
        }
    }
    addJavascriptInterface(bridge, BRIDGE_NAME)
    loadDataWithBaseURL(origin, html, "text/html", "UTF-8", null)
}
