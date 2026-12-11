package com.example.fridgewise.ui.screens.assistant

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.fridgewise.R
import com.example.fridgewise.assistant.ParsedItem
import com.example.fridgewise.ui.theme.Dimens
import com.example.fridgewise.ui.theme.FridgeWiseTheme
import com.example.fridgewise.ui.viewmodels.AssistantEvent
import com.example.fridgewise.ui.viewmodels.AssistantUiState
import com.example.fridgewise.ui.viewmodels.AssistantViewModel
import com.example.fridgewise.ui.viewmodels.ChatMessage

/** Stateful assistant chat: wires [AssistantViewModel] to [AssistantContent] and forwards the add-form event. */
@Composable
fun AssistantScreen(
    onBack: () -> Unit,
    onOpenAddForm: (ParsedItem) -> Unit,
    viewModel: AssistantViewModel = viewModel(factory = AssistantViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    // Collect only while RESUMED: a buffered event waits for the screen instead of being dropped while it is paused.
    LaunchedEffect(viewModel, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            viewModel.events.collect { event ->
                when (event) {
                    is AssistantEvent.OpenAddForm -> onOpenAddForm(event.item)
                }
            }
        }
    }
    AssistantContent(
        state = state,
        onBack = onBack,
        onInputChange = viewModel::onInputChange,
        onSend = viewModel::send,
        onChipClick = viewModel::onChipClick,
        onFillChipClick = viewModel::onFillChipClick,
        onOpenForm = onOpenAddForm,
    )
}

/** Stateless chat UI. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssistantContent(
    state: AssistantUiState,
    onBack: () -> Unit,
    onInputChange: (String) -> Unit,
    onSend: () -> Unit,
    onChipClick: (String) -> Unit,
    onFillChipClick: (String) -> Unit,
    onOpenForm: (ParsedItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    // Scroll to the newest bubble (or the typing indicator) whenever the conversation grows.
    LaunchedEffect(state.messages.size, state.isSending) {
        val last = state.messages.size + (if (state.isSending) 1 else 0) - 1
        if (last >= 0) listState.animateScrollToItem(last)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.assistant_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            painter = painterResource(R.drawable.ic_arrow_back),
                            contentDescription = stringResource(R.string.cd_back),
                        )
                    }
                },
            )
        },
        bottomBar = {
            InputBar(
                state = state,
                onInputChange = onInputChange,
                onSend = onSend,
                onChipClick = onChipClick,
                onFillChipClick = onFillChipClick,
            )
        },
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            Text(
                text = stringResource(R.string.assistant_privacy_note),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = Dimens.screenPadding, vertical = Dimens.xs),
            )
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(Dimens.screenPadding),
                verticalArrangement = Arrangement.spacedBy(Dimens.sm),
            ) {
                if (state.messages.isEmpty()) {
                    item(key = "intro") {
                        Text(
                            text = stringResource(R.string.assistant_intro),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                val latestAssistantId = state.messages.lastOrNull { !it.fromUser }?.id
                items(state.messages, key = { it.id }) { message ->
                    MessageBubble(message, isLatestAssistant = message.id == latestAssistantId, onOpenForm = onOpenForm)
                }
                if (state.isSending) item(key = "typing") { TypingIndicator() }
            }
        }
    }
}

@Composable
private fun MessageBubble(message: ChatMessage, isLatestAssistant: Boolean, onOpenForm: (ParsedItem) -> Unit) {
    val fromUser = message.fromUser
    val description = stringResource(
        if (fromUser) R.string.cd_message_from_user else R.string.cd_message_from_assistant,
        message.text,
    )
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (fromUser) Alignment.End else Alignment.Start,
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = if (fromUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = if (fromUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(start = if (fromUser) 48.dp else 0.dp, end = if (fromUser) 0.dp else 48.dp),
        ) {
            Text(
                text = message.text,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(horizontal = Dimens.md, vertical = Dimens.sm)
                    .semantics {
                        contentDescription = description
                        if (isLatestAssistant) liveRegion = LiveRegionMode.Polite
                    },
            )
        }
        message.addItem?.let { item ->
            TextButton(onClick = { onOpenForm(item) }) { Text(stringResource(R.string.assistant_open_form)) }
        }
        if (!fromUser && message.offline) {
            Text(
                text = stringResource(R.string.assistant_offline_label),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = Dimens.sm, top = Dimens.xs),
            )
        }
    }
}

@Composable
private fun TypingIndicator() {
    val description = stringResource(R.string.assistant_typing)
    Row(
        modifier = Modifier.clearAndSetSemantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.sm),
    ) {
        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
        Text(
            text = stringResource(R.string.assistant_typing),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun InputBar(
    state: AssistantUiState,
    onInputChange: (String) -> Unit,
    onSend: () -> Unit,
    onChipClick: (String) -> Unit,
    onFillChipClick: (String) -> Unit,
) {
    val cook = stringResource(R.string.assistant_chip_cook)
    val expiring = stringResource(R.string.assistant_chip_expiring)
    val add = stringResource(R.string.assistant_chip_add)
    Surface(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime)), color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
        Column(modifier = Modifier.padding(horizontal = Dimens.screenPadding, vertical = Dimens.sm)) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(Dimens.sm),
            ) {
                // The first two chips send right away; the add chip fills the input so the user can edit the example.
                listOf(cook to false, expiring to false, add to true).forEach { (label, fillOnly) ->
                    AssistChip(
                        onClick = { if (fillOnly) onFillChipClick(label) else onChipClick(label) },
                        enabled = !state.isSending,
                        label = { Text(label) },
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = Dimens.sm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.sm),
            ) {
                OutlinedTextField(
                    value = state.input,
                    onValueChange = onInputChange,
                    modifier = Modifier.weight(1f).heightIn(min = Dimens.minTouchTarget),
                    placeholder = { Text(stringResource(R.string.assistant_input_hint)) },
                    maxLines = 3,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { onSend() }),
                )
                IconButton(onClick = onSend, enabled = state.canSend) {
                    Icon(
                        painter = painterResource(R.drawable.ic_send),
                        contentDescription = stringResource(R.string.cd_assistant_send),
                    )
                }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun AssistantPreview() {
    FridgeWiseTheme {
        AssistantContent(
            state = AssistantUiState(
                messages = listOf(
                    ChatMessage(1, true, "Tối nay nấu gì?"),
                    ChatMessage(2, false, "Bạn nên dùng thịt bò (còn 2 ngày) trước.", offline = true),
                ),
                isSending = true,
            ),
            onBack = {},
            onInputChange = {},
            onSend = {},
            onChipClick = {},
            onFillChipClick = {},
            onOpenForm = {},
        )
    }
}
