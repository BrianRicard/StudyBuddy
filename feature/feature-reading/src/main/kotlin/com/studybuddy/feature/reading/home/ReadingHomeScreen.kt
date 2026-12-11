package com.studybuddy.feature.reading.home

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.studybuddy.core.domain.model.ReadingPassage
import com.studybuddy.core.domain.model.ReadingTheme
import com.studybuddy.core.ui.R as CoreUiR
import com.studybuddy.core.ui.ocr.OfflineOcrRecognizer
import com.studybuddy.core.ui.ocr.ReadingOcrParser
import com.studybuddy.core.ui.theme.StudyBuddyTheme
import com.studybuddy.feature.reading.R
import kotlinx.coroutines.launch

@Composable
fun ReadingHomeScreen(
    onNavigateBack: () -> Unit,
    onNavigateToPassage: (String) -> Unit,
    viewModel: ReadingHomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is ReadingHomeEffect.NavigateToPassage -> onNavigateToPassage(effect.passageId)
            }
        }
    }

    ReadingHomeContent(
        state = state,
        onIntent = viewModel::onIntent,
        onNavigateBack = onNavigateBack,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReadingHomeContent(
    state: ReadingHomeState,
    onIntent: (ReadingHomeIntent) -> Unit,
    onNavigateBack: () -> Unit,
) {
    val displayedPassages = state.visiblePassages
    var showScanDialog by remember { mutableStateOf(false) }
    var pendingDeletePassage by remember { mutableStateOf<ReadingPassage?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.reading_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(CoreUiR.string.navigate_back),
                        )
                    }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showScanDialog = true },
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.DocumentScanner,
                        contentDescription = null,
                    )
                },
                text = { Text(stringResource(R.string.reading_scan_page)) },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            LanguageChips(
                selectedLanguage = state.selectedLanguage,
                onSelect = { onIntent(ReadingHomeIntent.SelectLanguage(it)) },
            )

            TierFilterChips(
                selectedTier = state.selectedTier,
                filterScannedOnly = state.filterScannedOnly,
                scannedCount = state.scannedCount,
                onSelectTier = { onIntent(ReadingHomeIntent.SelectTier(it)) },
                onSelectMyScans = { onIntent(ReadingHomeIntent.SelectMyScans) },
            )

            if (state.isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            } else if (displayedPassages.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(
                            if (state.filterScannedOnly) {
                                R.string.reading_scanned_empty
                            } else {
                                R.string.reading_no_passages
                            },
                        ),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 8.dp,
                        bottom = 96.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(displayedPassages, key = { it.id }) { passage ->
                        PassageCard(
                            passage = passage,
                            onClick = {
                                if (!passage.isLocked) {
                                    onIntent(ReadingHomeIntent.OpenPassage(passage.id))
                                }
                            },
                            onDeleteClick = if (passage.isUserScanned) {
                                { pendingDeletePassage = passage }
                            } else {
                                null
                            },
                        )
                    }
                }
            }
        }
    }

    if (showScanDialog) {
        ScanReadingDialog(
            initialLanguage = state.selectedLanguage,
            onDismiss = { showScanDialog = false },
            onSaveAndRead = { title, language, body ->
                showScanDialog = false
                onIntent(
                    ReadingHomeIntent.SaveScannedPassage(
                        title = title,
                        language = language,
                        body = body,
                    ),
                )
            },
        )
    }

    val toDelete = pendingDeletePassage
    if (toDelete != null) {
        AlertDialog(
            onDismissRequest = { pendingDeletePassage = null },
            title = { Text(stringResource(R.string.reading_delete_title)) },
            text = { Text(stringResource(R.string.reading_delete_message, toDelete.title)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDeletePassage = null
                        onIntent(ReadingHomeIntent.DeleteScannedPassage(toDelete.id))
                    },
                ) {
                    Text(
                        text = stringResource(R.string.reading_delete_confirm),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeletePassage = null }) {
                    Text(stringResource(CoreUiR.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun ScanReadingDialog(
    initialLanguage: String,
    onDismiss: () -> Unit,
    onSaveAndRead: (title: String, language: String, body: String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf("") }
    var language by remember { mutableStateOf(initialLanguage) }
    var body by remember { mutableStateOf("") }
    var isScanning by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val wordCount = remember(body) { ReadingOcrParser.countWords(body) }

    val processScanUri: (Uri) -> Unit = { imageUri ->
        scope.launch {
            isScanning = true
            statusMessage = null
            val result = OfflineOcrRecognizer.recognizeTextFromUri(context, imageUri)
            isScanning = false
            result.fold(
                onSuccess = { rawText ->
                    val parsed = ReadingOcrParser.extractReading(rawText)
                    if (parsed.body.isNotBlank() || parsed.title.isNotBlank()) {
                        if (title.isBlank() && parsed.title.isNotBlank()) {
                            title = parsed.title
                        }
                        val nextChunk = parsed.body.ifBlank { parsed.title }
                        body = if (body.isBlank()) {
                            nextChunk
                        } else {
                            "${body.trimEnd()}\n\n$nextChunk"
                        }
                        statusMessage = context.getString(R.string.reading_scan_success)
                    } else {
                        statusMessage = context.getString(CoreUiR.string.ocr_no_text_found)
                    }
                },
                onFailure = {
                    statusMessage = context.getString(CoreUiR.string.ocr_scan_failed)
                },
            )
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture(),
    ) { saved ->
        val uri = pendingCameraUri
        if (saved && uri != null) {
            processScanUri(uri)
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent(),
    ) { uri: Uri? ->
        uri?.let(processScanUri)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .widthIn(max = 560.dp)
                .imePadding(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(R.string.reading_scan_dialog_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = stringResource(R.string.reading_scan_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Text(
                    text = stringResource(CoreUiR.string.ocr_scan_sheet_section),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )

                if (isScanning) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(CoreUiR.string.ocr_scanning),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        FilledTonalButton(
                            onClick = {
                                val uri = OfflineOcrRecognizer.createTempScanImageUri(context)
                                pendingCameraUri = uri
                                cameraLauncher.launch(uri)
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoCamera,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(CoreUiR.string.ocr_take_photo))
                        }
                        FilledTonalButton(
                            onClick = { galleryLauncher.launch("image/*") },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoLibrary,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(CoreUiR.string.ocr_pick_photo))
                        }
                    }
                }

                if (statusMessage != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = statusMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("EN" to "English", "FR" to "Fran\u00e7ais", "DE" to "Deutsch").forEach { (code, label) ->
                        FilterChip(
                            selected = language == code,
                            onClick = { language = code },
                            label = { Text(label) },
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(R.string.reading_scan_title_label)) },
                    placeholder = { Text(stringResource(R.string.reading_scan_title_placeholder)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text(stringResource(R.string.reading_scan_body_label)) },
                    placeholder = { Text(stringResource(R.string.reading_scan_body_placeholder)) },
                    minLines = 5,
                    maxLines = 10,
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.reading_scan_word_count, wordCount),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    if (body.isNotBlank()) {
                        Text(
                            text = stringResource(R.string.reading_scan_append_hint),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.End,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(CoreUiR.string.cancel))
                    }
                    Button(
                        onClick = { onSaveAndRead(title, language, body) },
                        enabled = body.isNotBlank() && !isScanning,
                    ) {
                        Text(stringResource(R.string.reading_scan_save_and_read))
                    }
                }
            }
        }
    }
}

@Composable
private fun LanguageChips(
    selectedLanguage: String,
    onSelect: (String) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilterChip(
            selected = selectedLanguage == "EN",
            onClick = { onSelect("EN") },
            label = { Text("English") },
        )
        FilterChip(
            selected = selectedLanguage == "FR",
            onClick = { onSelect("FR") },
            label = { Text("Fran\u00e7ais") },
        )
        FilterChip(
            selected = selectedLanguage == "DE",
            onClick = { onSelect("DE") },
            label = { Text("Deutsch") },
        )
    }
}

@Composable
private fun TierFilterChips(
    selectedTier: Int?,
    filterScannedOnly: Boolean,
    scannedCount: Int,
    onSelectTier: (Int?) -> Unit,
    onSelectMyScans: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilterChip(
            selected = !filterScannedOnly && selectedTier == null,
            onClick = { onSelectTier(null) },
            label = { Text(stringResource(CoreUiR.string.reading_filter_all)) },
        )
        FilterChip(
            selected = filterScannedOnly,
            onClick = onSelectMyScans,
            label = { Text(stringResource(R.string.reading_filter_my_scans, scannedCount)) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.DocumentScanner,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
            },
        )
        (1..4).forEach { tier ->
            FilterChip(
                selected = !filterScannedOnly && selectedTier == tier,
                onClick = { onSelectTier(tier) },
                label = { Text(stringResource(CoreUiR.string.reading_filter_tier, tier)) },
            )
        }
    }
}

@Composable
private fun PassageCard(
    passage: ReadingPassage,
    onClick: () -> Unit,
    onDeleteClick: (() -> Unit)? = null,
) {
    val alpha = if (passage.isLocked) 0.55f else 1f
    val isAdvanced = passage.tier >= 3 && !passage.isUserScanned

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
            .alpha(alpha),
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = when {
            passage.isUserScanned -> BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f))
            isAdvanced -> BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
            else -> null
        },
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            passage.isUserScanned -> MaterialTheme.colorScheme.tertiaryContainer
                            isAdvanced -> MaterialTheme.colorScheme.primaryContainer
                            else -> MaterialTheme.colorScheme.secondaryContainer
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (passage.isUserScanned) {
                        Icons.Rounded.DocumentScanner
                    } else {
                        Icons.Rounded.AutoStories
                    },
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                    tint = when {
                        passage.isUserScanned -> MaterialTheme.colorScheme.onTertiaryContainer
                        isAdvanced -> MaterialTheme.colorScheme.onPrimaryContainer
                        else -> MaterialTheme.colorScheme.onSecondaryContainer
                    },
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = passage.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (passage.isUserScanned) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                        ) {
                            Text(
                                text = stringResource(R.string.reading_scanned_badge),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    } else {
                        ThemeTag(theme = passage.theme)
                    }
                    Text(
                        text = "~${passage.wordCount} ${stringResource(R.string.reading_words)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (isAdvanced) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                        ) {
                            Text(
                                text = stringResource(CoreUiR.string.reading_advanced_badge),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                if (!passage.isUserScanned) {
                    Spacer(modifier = Modifier.height(6.dp))
                    TierIndicator(tier = passage.tier)
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            if (passage.isLocked) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = stringResource(R.string.reading_locked),
                    modifier = Modifier.size(24.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (passage.bestScore != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                if (!passage.isUserScanned && passage.bestTotal != null) {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "${passage.bestScore}/${passage.bestTotal}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                            }
                        }
                    }
                    if (onDeleteClick != null) {
                        IconButton(onClick = onDeleteClick) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = stringResource(R.string.reading_delete_action),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeTag(theme: ReadingTheme) {
    val label = when (theme) {
        ReadingTheme.ANIMALS -> stringResource(R.string.reading_theme_animals)
        ReadingTheme.ADVENTURE -> stringResource(R.string.reading_theme_adventure)
        ReadingTheme.FAMILY -> stringResource(R.string.reading_theme_family)
        ReadingTheme.SCHOOL -> stringResource(R.string.reading_theme_school)
        ReadingTheme.NATURE -> stringResource(R.string.reading_theme_nature)
        ReadingTheme.SCIENCE -> stringResource(R.string.reading_theme_science)
    }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun TierIndicator(tier: Int) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        repeat(tier.coerceIn(0, 4)) {
            Icon(
                imageVector = Icons.Rounded.Star,
                contentDescription = null,
                modifier = Modifier.size(15.dp),
                tint = MaterialTheme.colorScheme.tertiary,
            )
        }
        repeat((4 - tier).coerceIn(0, 4)) {
            Icon(
                imageVector = Icons.Rounded.Star,
                contentDescription = null,
                modifier = Modifier
                    .size(15.dp)
                    .alpha(0.2f),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ReadingHomePreview() {
    StudyBuddyTheme {
        ReadingHomeContent(
            state = ReadingHomeState(
                isLoading = false,
                passages = listOf(
                    ReadingPassage(
                        id = "1",
                        language = "EN",
                        tier = 1,
                        theme = ReadingTheme.ANIMALS,
                        title = "The Tortoise and the Hare",
                        passage = "",
                        wordCount = 62,
                        source = "PUBLIC_DOMAIN",
                        sourceAttribution = "Adapted from Aesop",
                        questions = emptyList(),
                        bestScore = 3,
                        bestTotal = 3,
                    ),
                    ReadingPassage(
                        id = "2",
                        language = "EN",
                        tier = 4,
                        theme = ReadingTheme.SCIENCE,
                        title = "Exploring the Red Planet",
                        passage = "",
                        wordCount = 190,
                        source = "ORIGINAL",
                        sourceAttribution = null,
                        questions = emptyList(),
                        isLocked = false,
                    ),
                ),
            ),
            onIntent = {},
            onNavigateBack = {},
        )
    }
}
