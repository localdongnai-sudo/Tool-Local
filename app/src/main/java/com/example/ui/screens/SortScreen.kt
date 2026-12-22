package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.SortUiState
import com.example.ui.components.RedActionButton
import com.example.ui.components.ResultCountAndCopyRow
import com.example.ui.components.SingleSerialResultBox
import com.example.ui.components.copyTextToClipboard
import com.example.ui.components.readClipboardText
import com.example.ui.theme.SerialTextStyle

@Composable
fun SortScreen(
    state: SortUiState,
    isWideLayout: Boolean,
    onInputChanged: (String) -> Unit,
    onPasteInput: (String) -> Unit,
    onClearInput: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val count = state.result.totalEnteredCount

    val handleCopyAll: () -> Unit = {
        copyTextToClipboard(context, "Tool Local", state.joinedResultText)
        onShowMessage(context.getString(R.string.sort_copied_message, count))
    }

    val handlePaste: () -> Unit = {
        val clipboard = readClipboardText(context)
        if (clipboard != null) {
            onPasteInput(clipboard)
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
                    .weight(0.48f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SortInputBlock(
                    rawInput = state.rawInput,
                    onInputChanged = onInputChanged,
                    onPaste = handlePaste,
                    onClear = onClearInput,
                )
            }
            Column(
                modifier = Modifier.weight(0.52f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (count > 0) {
                    ResultCountAndCopyRow(
                        count = count,
                        onCopyAll = handleCopyAll,
                        countTag = "sort_total_count",
                        copyButtonTag = "sort_copy_all_button",
                    )
                    SingleSerialResultBox(
                        serialsText = state.joinedResultText,
                        testTag = "sort_result_box",
                        modifier = Modifier.fillMaxWidth(),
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
            SortInputBlock(
                rawInput = state.rawInput,
                onInputChanged = onInputChanged,
                onPaste = handlePaste,
                onClear = onClearInput,
            )

            if (count > 0) {
                ResultCountAndCopyRow(
                    count = count,
                    onCopyAll = handleCopyAll,
                    countTag = "sort_total_count",
                    copyButtonTag = "sort_copy_all_button",
                )
                SingleSerialResultBox(
                    serialsText = state.joinedResultText,
                    testTag = "sort_result_box",
                )
            }
        }
    }
}

@Composable
private fun SortInputBlock(
    rawInput: String,
    onInputChanged: (String) -> Unit,
    onPaste: () -> Unit,
    onClear: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = rawInput,
            onValueChange = onInputChanged,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 148.dp, max = 220.dp)
                .testTag("sort_serial_input"),
            textStyle = SerialTextStyle.copy(color = MaterialTheme.colorScheme.onSurface),
            placeholder = {
                Text(
                    text = stringResource(R.string.sort_input_placeholder),
                    style = SerialTextStyle.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    ),
                )
            },
            shape = MaterialTheme.shapes.medium,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                cursorColor = MaterialTheme.colorScheme.primary,
            ),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            RedActionButton(
                text = stringResource(R.string.action_paste),
                onClick = onPaste,
                icon = Icons.Filled.ContentPaste,
                modifier = Modifier
                    .weight(1f)
                    .testTag("sort_paste_button"),
            )
            RedActionButton(
                text = stringResource(R.string.action_clear),
                onClick = onClear,
                icon = Icons.Filled.DeleteOutline,
                enabled = rawInput.isNotEmpty(),
                modifier = Modifier
                    .weight(1f)
                    .testTag("sort_clear_button"),
            )
        }
    }
}
