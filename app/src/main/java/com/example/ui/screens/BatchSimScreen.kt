package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.BatchErrorType
import com.example.domain.BatchGenerationResult
import com.example.domain.SerialRules
import com.example.ui.BatchUiState
import com.example.ui.components.RedActionButton
import com.example.ui.components.ResultCountAndCopyRow
import com.example.ui.components.SingleSerialResultBox
import com.example.ui.components.copyTextToClipboard
import com.example.ui.components.readClipboardText
import com.example.ui.theme.SerialTextStyle

@Composable
fun BatchSimScreen(
    state: BatchUiState,
    isWideLayout: Boolean,
    onStartChanged: (String) -> Unit,
    onQuantityChanged: (String) -> Unit,
    onEndChanged: (String) -> Unit,
    onClearAll: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val result = state.result

    val handleCopyAll: (Int) -> Unit = { count ->
        copyTextToClipboard(context, "Tool Local", state.joinedResultText)
        onShowMessage(context.getString(R.string.batch_copied_message, count))
    }

    val pasteDigitsInto: ((String) -> Unit) -> Unit = { setter ->
        val clipboard = readClipboardText(context)
        if (clipboard != null) {
            setter(clipboard)
        } else {
            onShowMessage(context.getString(R.string.sort_paste_empty))
        }
    }

    if (isWideLayout) {
        Row(
            modifier = modifier
                .fillMaxSize()
                .padding(16.dp)
                .imePadding(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(
                modifier = Modifier
                    .weight(0.46f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                BatchInputBlock(
                    state = state,
                    onStartChanged = onStartChanged,
                    onQuantityChanged = onQuantityChanged,
                    onEndChanged = onEndChanged,
                    onPasteStart = { pasteDigitsInto(onStartChanged) },
                    onPasteEnd = { pasteDigitsInto(onEndChanged) },
                    onClearAll = onClearAll,
                )
                if (result is BatchGenerationResult.Error) {
                    BatchErrorText(result.type)
                }
            }

            Column(
                modifier = Modifier.weight(0.54f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (result is BatchGenerationResult.Success) {
                    ResultCountAndCopyRow(
                        count = result.count,
                        onCopyAll = { handleCopyAll(result.count) },
                        countTag = "batch_total_count",
                        copyButtonTag = "batch_copy_all_button",
                    )
                    SingleSerialResultBox(
                        serialsText = state.joinedResultText,
                        testTag = "batch_result_box",
                    )
                }
            }
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BatchInputBlock(
                state = state,
                onStartChanged = onStartChanged,
                onQuantityChanged = onQuantityChanged,
                onEndChanged = onEndChanged,
                onPasteStart = { pasteDigitsInto(onStartChanged) },
                onPasteEnd = { pasteDigitsInto(onEndChanged) },
                onClearAll = onClearAll,
            )

            when (result) {
                is BatchGenerationResult.Error -> BatchErrorText(result.type)
                is BatchGenerationResult.Success -> {
                    ResultCountAndCopyRow(
                        count = result.count,
                        onCopyAll = { handleCopyAll(result.count) },
                        countTag = "batch_total_count",
                        copyButtonTag = "batch_copy_all_button",
                    )
                    SingleSerialResultBox(
                        serialsText = state.joinedResultText,
                        testTag = "batch_result_box",
                    )
                }
                BatchGenerationResult.Empty -> Unit
            }
        }
    }
}

@Composable
private fun BatchInputBlock(
    state: BatchUiState,
    onStartChanged: (String) -> Unit,
    onQuantityChanged: (String) -> Unit,
    onEndChanged: (String) -> Unit,
    onPasteStart: () -> Unit,
    onPasteEnd: () -> Unit,
    onClearAll: () -> Unit,
) {
    val hasAnyInput = state.startSerial.isNotEmpty() ||
        state.quantity.isNotEmpty() ||
        state.endSerial.isNotEmpty()

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        PlainBatchField(
            label = stringResource(R.string.batch_start_label),
            value = state.startSerial,
            onValueChange = onStartChanged,
            onPaste = onPasteStart,
            imeAction = ImeAction.Next,
            testTag = "batch_start_input",
        )

        PlainBatchField(
            label = stringResource(R.string.batch_qty_label),
            value = state.quantity,
            onValueChange = onQuantityChanged,
            onPaste = null,
            imeAction = ImeAction.Next,
            testTag = "batch_qty_input",
        )

        PlainBatchField(
            label = stringResource(R.string.batch_end_label),
            value = state.endSerial,
            onValueChange = onEndChanged,
            onPaste = onPasteEnd,
            imeAction = ImeAction.Done,
            testTag = "batch_end_input",
        )

        RedActionButton(
            text = stringResource(R.string.action_clear),
            onClick = onClearAll,
            icon = Icons.Filled.DeleteOutline,
            enabled = hasAnyInput,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("batch_clear_button"),
        )
    }
}

@Composable
private fun PlainBatchField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    onPaste: (() -> Unit)?,
    imeAction: ImeAction,
    testTag: String,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        singleLine = true,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        textStyle = SerialTextStyle.copy(color = MaterialTheme.colorScheme.onSurface),
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Number,
            imeAction = imeAction,
        ),
        trailingIcon = {
            if (value.isNotEmpty()) {
                IconButton(onClick = { onValueChange("") }) {
                    Icon(
                        imageVector = Icons.Filled.Clear,
                        contentDescription = stringResource(R.string.cd_clear_input),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            } else if (onPaste != null) {
                IconButton(onClick = onPaste) {
                    Icon(
                        imageVector = Icons.Filled.ContentPaste,
                        contentDescription = stringResource(R.string.cd_paste_input),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        },
        shape = MaterialTheme.shapes.medium,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
            focusedLabelColor = MaterialTheme.colorScheme.primary,
            unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            cursorColor = MaterialTheme.colorScheme.primary,
        ),
    )
}

@Composable
private fun BatchErrorText(errorType: BatchErrorType) {
    val message = when (errorType) {
        BatchErrorType.START_REQUIRED -> stringResource(R.string.error_start_required)
        BatchErrorType.DIGITS_ONLY -> stringResource(R.string.error_digits_only)
        BatchErrorType.INVALID_QUANTITY -> stringResource(R.string.error_invalid_quantity)
        BatchErrorType.END_REQUIRED -> stringResource(R.string.error_end_required)
        BatchErrorType.END_LESS_THAN_START -> stringResource(R.string.error_end_less_than_start)
        BatchErrorType.TOO_LARGE -> stringResource(R.string.error_batch_too_large, SerialRules.MAX_BATCH_SIZE)
    }

    Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium.copy(
            color = MaterialTheme.colorScheme.error,
            fontWeight = FontWeight.Medium,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("batch_error_banner"),
    )
}
