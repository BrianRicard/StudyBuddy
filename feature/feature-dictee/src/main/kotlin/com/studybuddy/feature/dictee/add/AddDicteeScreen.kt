package com.studybuddy.feature.dictee.add

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.studybuddy.core.ui.R as CoreUiR
import com.studybuddy.core.ui.ocr.DicteeOcrParser
import com.studybuddy.core.ui.ocr.DicteePhotoScanner
import com.studybuddy.core.ui.ocr.OfflineOcrRecognizer
import com.studybuddy.core.ui.theme.StudyBuddyTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Composable
fun AddDicteeScreen(
    onNavigateBack: () -> Unit,
    viewModel: AddDicteeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is AddDicteeEffect.NavigateBack -> onNavigateBack()
                is AddDicteeEffect.ShowSnackbar -> {
                    val message = if (effect.formatArg > 0) {
                        context.getString(effect.messageResId, effect.formatArg)
                    } else {
                        context.getString(effect.messageResId)
                    }
                    snackbarHostState.showSnackbar(message)
                }
            }
        }
    }

    AddDicteeContent(
        state = state,
        snackbarHostState = snackbarHostState,
        onIntent = viewModel::onIntent,
        onNavigateBack = onNavigateBack,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddDicteeContent(
    state: AddDicteeState,
    snackbarHostState: SnackbarHostState,
    onIntent: (AddDicteeIntent) -> Unit,
    onNavigateBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showDeleteDialog by remember { mutableStateOf(false) }
    var scanUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    var pendingOcrWords by rememberSaveable { mutableStateOf<List<String>?>(null) }
    var pendingCameraUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    val isScanningOcr = scanUri != null

    fun showScanError(message: Int = CoreUiR.string.ocr_scan_failed) {
        scope.launch { snackbarHostState.showSnackbar(context.getString(message)) }
    }

    fun clearCameraCapture() {
        val capture = pendingCameraUri ?: return
        pendingCameraUri = null
        scope.launch(Dispatchers.IO) {
            runCatching { context.contentResolver.delete(capture, null, null) }
        }
    }

    // If the tablet rotates while processing, resume the pending scan in the new composition.
    LaunchedEffect(scanUri) {
        val uri = scanUri ?: return@LaunchedEffect
        val result = DicteePhotoScanner.scan(context, uri)
        if (uri == pendingCameraUri) clearCameraCapture()
        scanUri = null
        val words = result.getOrNull()
        when {
            words == null -> showScanError()
            words.isEmpty() -> showScanError(CoreUiR.string.ocr_no_words_found)
            else -> pendingOcrWords = words
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture(),
    ) { saved ->
        if (saved) {
            scanUri = pendingCameraUri
        } else {
            clearCameraCapture()
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent(),
    ) { uri: Uri? ->
        scanUri = uri
    }

    val txtLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent(),
    ) { uri: Uri? ->
        uri?.let {
            val text = context.contentResolver.openInputStream(it)?.bufferedReader()?.readText()
            if (text != null) {
                onIntent(AddDicteeIntent.ImportFile(text, "text/plain"))
            }
        }
    }

    val csvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        uri?.let {
            val text = context.contentResolver.openInputStream(it)?.bufferedReader()?.readText()
            if (text != null) {
                onIntent(AddDicteeIntent.ImportFile(text, "text/csv"))
            }
        }
    }

    val jsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent(),
    ) { uri: Uri? ->
        uri?.let {
            val text = context.contentResolver.openInputStream(it)?.bufferedReader()?.readText()
            if (text != null) {
                onIntent(AddDicteeIntent.ImportFile(text, "application/json"))
            }
        }
    }

    if (showDeleteDialog) {
        DeleteListDialog(
            onConfirm = {
                showDeleteDialog = false
                onIntent(AddDicteeIntent.DeleteList)
            },
            onDismiss = { showDeleteDialog = false },
        )
    }

    pendingOcrWords?.let { detected ->
        OcrReviewWordsDialog(
            detectedWords = detected,
            existingWords = state.words.map { it.word },
            onConfirm = { selected ->
                pendingOcrWords = null
                onIntent(AddDicteeIntent.AddScannedWords(selected))
            },
            onDismiss = { pendingOcrWords = null },
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(
                            if (state.isEditMode) {
                                CoreUiR.string.dictee_edit_list
                            } else {
                                CoreUiR.string.dictee_new_word_list
                            },
                        ),
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(CoreUiR.string.navigate_back),
                        )
                    }
                },
                actions = {
                    if (state.isEditMode) {
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = stringResource(CoreUiR.string.dictee_delete),
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding(),
        ) {
            // Keep the scan tools reachable above long lists, even with the keyboard open.
            LazyColumn(
                modifier = Modifier.weight(1f).padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                item {
                    Column(
                        modifier = Modifier.padding(top = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OutlinedTextField(
                            value = state.title,
                            onValueChange = { onIntent(AddDicteeIntent.UpdateTitle(it)) },
                            label = { Text(stringResource(CoreUiR.string.dictee_list_title_label)) },
                            placeholder = { Text(stringResource(CoreUiR.string.dictee_list_title_hint)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        Text(
                            text = stringResource(CoreUiR.string.dictee_language),
                            style = MaterialTheme.typography.labelLarge,
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            LanguageDicteeChip("fr", "Fran\u00e7ais", state.language, onIntent)
                            LanguageDicteeChip("en", "English", state.language, onIntent)
                            LanguageDicteeChip("de", "Deutsch", state.language, onIntent)
                        }

                        // Word entry row
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            OutlinedTextField(
                                value = state.currentWordInput,
                                onValueChange = { onIntent(AddDicteeIntent.UpdateWordInput(it)) },
                                label = { Text(stringResource(CoreUiR.string.dictee_add_word)) },
                                placeholder = {
                                    Text(stringResource(CoreUiR.string.dictee_word_entry_hint))
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(
                                    onDone = { onIntent(AddDicteeIntent.AddWord) },
                                ),
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = { onIntent(AddDicteeIntent.AddWord) },
                                enabled = state.currentWordInput.isNotBlank(),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = stringResource(CoreUiR.string.dictee_add),
                                )
                            }
                        }
                    }
                }

                item {
                    Column(
                        modifier = Modifier.padding(vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))

                        Text(
                            text = stringResource(CoreUiR.string.ocr_scan_sheet_section),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.align(Alignment.CenterHorizontally),
                        )

                        if (isScanningOcr) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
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
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                FilledTonalButton(
                                    onClick = {
                                        runCatching {
                                            val uri = OfflineOcrRecognizer.createTempScanImageUri(context)
                                            pendingCameraUri = uri
                                            cameraLauncher.launch(uri)
                                        }.onFailure {
                                            clearCameraCapture()
                                            showScanError()
                                        }
                                    },
                                    enabled = !state.isSaving,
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
                                    onClick = {
                                        runCatching { galleryLauncher.launch("image/*") }
                                            .onFailure { showScanError() }
                                    },
                                    enabled = !state.isSaving,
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

                        Text(
                            text = stringResource(CoreUiR.string.dictee_or_import),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.align(Alignment.CenterHorizontally),
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = { txtLauncher.launch("text/plain") },
                                enabled = !state.isSaving && !isScanningOcr,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(stringResource(CoreUiR.string.dictee_import_txt))
                            }
                            OutlinedButton(
                                onClick = { csvLauncher.launch(arrayOf("text/csv", "text/comma-separated-values")) },
                                enabled = !state.isSaving && !isScanningOcr,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(stringResource(CoreUiR.string.dictee_import_csv))
                            }
                            OutlinedButton(
                                onClick = { jsonLauncher.launch("application/json") },
                                enabled = !state.isSaving && !isScanningOcr,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(stringResource(CoreUiR.string.dictee_import_json))
                            }
                        }
                    }
                }

                item {
                    if (state.words.isNotEmpty()) {
                        Text(
                            text = stringResource(
                                CoreUiR.string.dictee_words_count,
                                state.words.size,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                items(state.words, key = { it.id }) { draft ->
                    WordDraftItem(
                        word = draft.word,
                        onRemove = { onIntent(AddDicteeIntent.RemoveWord(draft.id)) },
                    )
                }
            }

            Column(Modifier.padding(horizontal = 16.dp)) {
                Button(
                    onClick = { onIntent(AddDicteeIntent.Save) },
                    enabled = state.isValid && !state.isSaving && !isScanningOcr,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (state.isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Text(
                            stringResource(
                                if (state.isEditMode) {
                                    CoreUiR.string.dictee_save_list
                                } else {
                                    CoreUiR.string.dictee_create
                                },
                            ),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun WordDraftItem(
    word: String,
    onRemove: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = word,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onRemove) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = stringResource(CoreUiR.string.dictee_delete),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun LanguageDicteeChip(
    code: String,
    label: String,
    selectedLanguage: String,
    onIntent: (AddDicteeIntent) -> Unit,
) {
    FilterChip(
        selected = selectedLanguage == code,
        onClick = { onIntent(AddDicteeIntent.UpdateLanguage(code)) },
        label = { Text(label) },
    )
}

@Composable
private fun DeleteListDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(CoreUiR.string.dictee_delete_list_title)) },
        text = { Text(stringResource(CoreUiR.string.dictee_delete_list_message)) },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.error,
                ),
            ) {
                Text(stringResource(CoreUiR.string.dictee_delete))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(CoreUiR.string.dictee_cancel))
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OcrReviewWordsDialog(
    detectedWords: List<String>,
    existingWords: List<String>,
    onConfirm: (List<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedWords by rememberSaveable(detectedWords) { mutableStateOf(detectedWords) }
    var corrections by rememberSaveable(detectedWords) { mutableStateOf<String?>(null) }
    val reviewed = corrections?.lines() ?: detectedWords.filter { it in selectedWords }
    val additions = DicteeOcrParser.newWords(reviewed, existingWords)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(CoreUiR.string.ocr_review_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (corrections == null) {
                    Text(
                        text = stringResource(CoreUiR.string.ocr_review_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(
                        onClick = { corrections = reviewed.joinToString("\n") },
                    ) {
                        Text(stringResource(CoreUiR.string.dictee_edit_list))
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        detectedWords.forEach { word ->
                            val isSelected = word in selectedWords
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedWords = if (isSelected) selectedWords - word else selectedWords + word
                                },
                                label = { Text(word) },
                            )
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = corrections.orEmpty(),
                        onValueChange = { corrections = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(CoreUiR.string.ocr_one_per_line)) },
                        minLines = 3,
                        maxLines = 8,
                        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false),
                    )
                }
                if (additions.size < reviewed.count { it.isNotBlank() }) {
                    Text(
                        text = stringResource(CoreUiR.string.ocr_duplicates),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(additions) },
                enabled = additions.isNotEmpty(),
            ) {
                Text(
                    if (additions.size == 1) {
                        stringResource(CoreUiR.string.ocr_add_one)
                    } else {
                        stringResource(CoreUiR.string.ocr_add_selected, additions.size)
                    },
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(CoreUiR.string.dictee_cancel))
            }
        },
    )
}

@Preview(showBackground = true)
@Composable
private fun AddDicteeScreenPreview() {
    StudyBuddyTheme {
        AddDicteeContent(
            state = AddDicteeState(
                title = "Week 1 Words",
                words = listOf(
                    DicteeWordDraft("1", "bonjour"),
                    DicteeWordDraft("2", "merci"),
                    DicteeWordDraft("3", "au revoir"),
                ),
            ),
            snackbarHostState = SnackbarHostState(),
            onIntent = {},
            onNavigateBack = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun AddDicteeEditModePreview() {
    StudyBuddyTheme {
        AddDicteeContent(
            state = AddDicteeState(
                title = "Difficult Words",
                isEditMode = true,
                editingSetId = "abc",
                words = listOf(
                    DicteeWordDraft("1", "aujourd'hui"),
                    DicteeWordDraft("2", "malheureusement"),
                ),
            ),
            snackbarHostState = SnackbarHostState(),
            onIntent = {},
            onNavigateBack = {},
        )
    }
}
