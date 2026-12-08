package com.kreativekoala.elevatecareers.ui.application

import android.annotation.SuppressLint
import android.webkit.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kreativekoala.elevatecareers.R
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kreativekoala.elevatecareers.Job
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JobApplicationScreen(
    job: Job,
    onBackClick: () -> Unit,
    viewModel: JobApplicationViewModel = viewModel(),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()

    var webView: WebView? by remember { mutableStateOf(null) }
    var loadingProgress by remember { mutableIntStateOf(0) }
    var pageTitle by remember { mutableStateOf("") }
    var showVoiceDialog by remember { mutableStateOf(false) }
    var showAutofillInfo by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        viewModel.loadAutofillData()
    }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Text(
                            text = pageTitle.ifEmpty { job.companyName },
                            maxLines = 1
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onBackClick) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
                        }
                    },
                    actions = {
                        IconButton(onClick = { webView?.reload() }) {
                            Icon(Icons.Default.Refresh, stringResource(R.string.refresh))
                        }
                    }
                )

                // Loading progress bar
                if (loadingProgress < 100) {
                    LinearProgressIndicator(
                        progress = { loadingProgress / 100f },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        floatingActionButton = {
            // Voice input button - shows when there are unfilled fields
            if (uiState.autofillData != null && uiState.unfilledFields.isNotEmpty() && !uiState.isAutoFilling) {
                ExtendedFloatingActionButton(
                    onClick = { showVoiceDialog = true },
                    icon = { Icon(androidx.compose.material.icons.Icons.Default.Mic, stringResource(R.string.voice)) },
                    text = { Text(stringResource(R.string.fill_with_voice, uiState.unfilledFields.size)) }
                )
            }
        },
        modifier = modifier
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when {
                uiState.isLoading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                uiState.autofillData != null || uiState.autofillUnavailable -> {
                    JobApplicationWebView(
                        url = job.applyUrl,
                        onWebViewCreated = { webView = it },
                        onProgressChanged = { loadingProgress = it },
                        onTitleChanged = { pageTitle = it },
                        onPageFinished = { view ->
                            // Auto-fill the form when page loads (no-op without autofill data)
                            if (uiState.autofillData != null) {
                                viewModel.injectAutofill(view, job.applyUrl)
                            }
                        },
                        onUnfilledFieldsDetected = { fields ->
                            viewModel.setUnfilledFields(fields)
                        }
                    )
                }
            }

            // Guests (or failed profile loads) still see the page; tell them autofill needs a profile
            if (uiState.autofillUnavailable && showAutofillInfo) {
                Card(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp)
                        .fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(start = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.autofill_requires_sign_in),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { showAutofillInfo = false }) {
                            Icon(Icons.Default.Close, stringResource(R.string.dismiss))
                        }
                    }
                }
            }

            // Autofill status overlay
            if (uiState.isAutoFilling) {
                Card(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp)
                        .fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(stringResource(R.string.auto_filling_application))
                    }
                }
            }
        }
    }

    // Voice input dialog
    if (showVoiceDialog && uiState.autofillData != null) {
        VoiceInputDialog(
            unfilledFields = uiState.unfilledFields,
            onFieldFilled = { fieldName, value ->
                webView?.let { view ->
                    viewModel.fillField(view, fieldName, value)
                }
            },
            onDismiss = { showVoiceDialog = false }
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun JobApplicationWebView(
    url: String,
    onWebViewCreated: (WebView) -> Unit,
    onProgressChanged: (Int) -> Unit,
    onTitleChanged: (String) -> Unit,
    onPageFinished: (WebView) -> Unit,
    onUnfilledFieldsDetected: (List<String>) -> Unit
) {
    val context = LocalContext.current

    AndroidView(
        factory = { ctx ->
            WebView(ctx).apply {
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    loadWithOverviewMode = true
                    useWideViewPort = true
                    setSupportZoom(true)
                    builtInZoomControls = true
                    displayZoomControls = false
                }

                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        super.onPageFinished(view, url)
                        view?.let { onPageFinished(it) }
                    }

                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): Boolean {
                        return false // Let WebView handle navigation
                    }
                }

                webChromeClient = object : WebChromeClient() {
                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                        onProgressChanged(newProgress)
                    }

                    override fun onReceivedTitle(view: WebView?, title: String?) {
                        title?.let { onTitleChanged(it) }
                    }
                }

                onWebViewCreated(this)
                loadUrl(url)
            }
        },
        modifier = Modifier.fillMaxSize()
    )
}