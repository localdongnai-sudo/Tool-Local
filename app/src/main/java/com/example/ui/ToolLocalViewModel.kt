package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.BatchGenerationResult
import com.example.domain.BatchInputMode
import com.example.domain.SerialProcessor
import com.example.domain.SortParseResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppTab {
    SORT,
    BATCH,
}

data class SortUiState(
    val rawInput: String = "",
    val result: SortParseResult = SortParseResult(),
    val joinedResultText: String = "",
)

data class BatchUiState(
    val startSerial: String = "",
    val quantity: String = "",
    val endSerial: String = "",
    val mode: BatchInputMode = BatchInputMode.END_SERIAL,
    val result: BatchGenerationResult = BatchGenerationResult.Empty,
    val joinedResultText: String = "",
)

class ToolLocalViewModel : ViewModel() {

    private val _selectedTab = MutableStateFlow(AppTab.SORT)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _sortState = MutableStateFlow(SortUiState())
    val sortState: StateFlow<SortUiState> = _sortState.asStateFlow()

    private val _batchState = MutableStateFlow(BatchUiState())
    val batchState: StateFlow<BatchUiState> = _batchState.asStateFlow()

    private var sortJob: Job? = null
    private var batchJob: Job? = null

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
    }

    // ---- Sort Tab Actions ----

    fun onSortInputChanged(newInput: String) {
        _sortState.update { it.copy(rawInput = newInput) }
        recomputeSort()
    }

    fun onPasteSortInput(clipboardText: String) {
        _sortState.update { it.copy(rawInput = clipboardText) }
        recomputeSort()
    }

    fun clearSortInput() {
        sortJob?.cancel()
        _sortState.value = SortUiState()
    }

    private fun recomputeSort() {
        val snapshot = _sortState.value
        sortJob?.cancel()
        sortJob = viewModelScope.launch {
            val (parsed, joined) = withContext(Dispatchers.Default) {
                val res = SerialProcessor.parseAndSort(
                    rawInput = snapshot.rawInput,
                    ascending = true,
                    removeDuplicates = false,
                )
                res to res.plainSortedList.joinToString("\n")
            }
            _sortState.update { current ->
                if (current.rawInput == snapshot.rawInput) {
                    current.copy(result = parsed, joinedResultText = joined)
                } else {
                    current
                }
            }
        }
    }

    // ---- Batch ("Sim lô") Tab Actions ----

    fun onBatchStartChanged(raw: String) {
        val digits = SerialProcessor.filterDigitsOnly(raw)
        val nextMode = if (_batchState.value.quantity.isNotEmpty()) {
            BatchInputMode.QUANTITY
        } else {
            BatchInputMode.END_SERIAL
        }
        _batchState.update { it.copy(startSerial = digits, mode = nextMode) }
        recomputeBatch()
    }

    fun onBatchQuantityChanged(raw: String) {
        val digits = SerialProcessor.filterDigitsOnly(raw)
        val nextMode = if (digits.isNotEmpty()) BatchInputMode.QUANTITY else BatchInputMode.END_SERIAL
        _batchState.update { it.copy(quantity = digits, mode = nextMode) }
        recomputeBatch()
    }

    fun onBatchEndChanged(raw: String) {
        val digits = SerialProcessor.filterDigitsOnly(raw)
        _batchState.update {
            it.copy(
                endSerial = digits,
                quantity = "",
                mode = BatchInputMode.END_SERIAL,
            )
        }
        recomputeBatch()
    }

    fun clearBatchInputs() {
        batchJob?.cancel()
        _batchState.value = BatchUiState()
    }

    private fun recomputeBatch() {
        val snapshot = _batchState.value
        batchJob?.cancel()
        batchJob = viewModelScope.launch {
            val (generated, joined) = withContext(Dispatchers.Default) {
                val res = SerialProcessor.generateBatch(
                    startRaw = snapshot.startSerial,
                    quantityRaw = snapshot.quantity,
                    endRaw = snapshot.endSerial,
                    mode = snapshot.mode,
                )
                val text = if (res is BatchGenerationResult.Success) {
                    res.serials.joinToString("\n")
                } else {
                    ""
                }
                res to text
            }
            _batchState.update { current ->
                if (current.startSerial == snapshot.startSerial &&
                    current.quantity == snapshot.quantity &&
                    current.endSerial == snapshot.endSerial &&
                    current.mode == snapshot.mode
                ) {
                    val syncedEnd = when {
                        generated is BatchGenerationResult.Success && generated.isAutoCalculatedEnd ->
                            generated.endSerial
                        generated is BatchGenerationResult.Error && generated.computedEnd != null ->
                            generated.computedEnd
                        else -> current.endSerial
                    }
                    current.copy(
                        endSerial = syncedEnd,
                        result = generated,
                        joinedResultText = joined,
                    )
                } else {
                    current
                }
            }
        }
    }
}
