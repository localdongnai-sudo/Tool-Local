package com.example.domain

import java.math.BigInteger

object SerialRules {
    const val REQUIRED_PREFIX = "840"
    const val REQUIRED_LENGTH = 16
    const val MAX_BATCH_SIZE = 50_000
    val VALID_SERIAL_REGEX = Regex("^\\d{16}$")
    val EMBEDDED_SERIAL_REGEX = Regex("(?<!\\d)\\d{16}(?!\\d)")
    val TOKEN_SPLIT_REGEX = Regex("[\\s,;|/]+")
    val DIGITS_ONLY_REGEX = Regex("^\\d+$")
}

data class SortedSerialItem(
    val index: Int,
    val value: String,
    val isDuplicate: Boolean,
)

data class SortParseResult(
    val totalEnteredCount: Int = 0,
    val uniqueCount: Int = 0,
    val duplicateCount: Int = 0,
    val invalidTokens: List<String> = emptyList(),
    val displayItems: List<SortedSerialItem> = emptyList(),
    val plainSortedList: List<String> = emptyList(),
    val minSerial: String? = null,
    val maxSerial: String? = null,
)

enum class BatchInputMode {
    QUANTITY,
    END_SERIAL,
}

enum class BatchErrorType {
    START_REQUIRED,
    DIGITS_ONLY,
    INVALID_QUANTITY,
    END_REQUIRED,
    END_LESS_THAN_START,
    TOO_LARGE,
}

sealed interface BatchGenerationResult {
    data object Empty : BatchGenerationResult

    data class Error(
        val type: BatchErrorType,
        val computedEnd: String? = null,
    ) : BatchGenerationResult

    data class Success(
        val startSerial: String,
        val endSerial: String,
        val count: Int,
        val isAutoCalculatedEnd: Boolean,
        val isStandard840TwelveDigit: Boolean,
        val serials: List<String>,
    ) : BatchGenerationResult
}

object SerialProcessor {

    fun parseAndSort(
        rawInput: String,
        ascending: Boolean = true,
        removeDuplicates: Boolean = false,
    ): SortParseResult {
        if (rawInput.isBlank()) return SortParseResult()

        val validSerials = ArrayList<String>()
        val invalidTokens = ArrayList<String>()

        val rawTokens = rawInput.split(SerialRules.TOKEN_SPLIT_REGEX)
        for (token in rawTokens) {
            val cleaned = token.trim()
            if (cleaned.isEmpty()) continue

            if (SerialRules.VALID_SERIAL_REGEX.matches(cleaned)) {
                validSerials.add(cleaned)
            } else {
                // Support pasted chat/list snippets such as "1. 840123456789" or "SIM:840123456789"
                val embeddedMatches = SerialRules.EMBEDDED_SERIAL_REGEX.findAll(cleaned)
                    .map { it.value }
                    .toList()
                if (embeddedMatches.isNotEmpty()) {
                    validSerials.addAll(embeddedMatches)
                } else {
                    invalidTokens.add(cleaned)
                }
            }
        }

        if (validSerials.isEmpty()) {
            return SortParseResult(invalidTokens = invalidTokens)
        }

        val frequencyMap = HashMap<String, Int>(validSerials.size)
        for (serial in validSerials) {
            frequencyMap[serial] = (frequencyMap[serial] ?: 0) + 1
        }

        val sortedAll = if (ascending) validSerials.sorted() else validSerials.sortedDescending()
        val displayList = if (removeDuplicates) {
            val seen = HashSet<String>(frequencyMap.size)
            sortedAll.filter { seen.add(it) }
        } else {
            sortedAll
        }

        val uniqueCount = frequencyMap.size
        val duplicateCount = validSerials.size - uniqueCount
        val minSerial = frequencyMap.keys.minOrNull()
        val maxSerial = frequencyMap.keys.maxOrNull()

        val items = displayList.mapIndexed { idx, serial ->
            SortedSerialItem(
                index = idx + 1,
                value = serial,
                isDuplicate = (frequencyMap[serial] ?: 0) > 1,
            )
        }

        return SortParseResult(
            totalEnteredCount = validSerials.size,
            uniqueCount = uniqueCount,
            duplicateCount = duplicateCount,
            invalidTokens = invalidTokens,
            displayItems = items,
            plainSortedList = displayList,
            minSerial = minSerial,
            maxSerial = maxSerial,
        )
    }

    fun generateBatch(
        startRaw: String,
        quantityRaw: String,
        endRaw: String,
        mode: BatchInputMode,
    ): BatchGenerationResult {
        val start = startRaw.trim()
        val qtyStr = quantityRaw.trim()
        val end = endRaw.trim()

        if (start.isEmpty() && qtyStr.isEmpty() && end.isEmpty()) {
            return BatchGenerationResult.Empty
        }
        if (start.isEmpty()) {
            return BatchGenerationResult.Error(BatchErrorType.START_REQUIRED)
        }
        if (!SerialRules.DIGITS_ONLY_REGEX.matches(start)) {
            return BatchGenerationResult.Error(BatchErrorType.DIGITS_ONLY)
        }

        val startNum = start.toBigInteger()
        val useQuantity = mode == BatchInputMode.QUANTITY && qtyStr.isNotEmpty()

        return if (useQuantity) {
            if (!SerialRules.DIGITS_ONLY_REGEX.matches(qtyStr)) {
                return BatchGenerationResult.Error(BatchErrorType.INVALID_QUANTITY)
            }
            val qtyBig = qtyStr.toBigInteger()
            if (qtyBig <= BigInteger.ZERO) {
                return BatchGenerationResult.Error(BatchErrorType.INVALID_QUANTITY)
            }
            val endNum = startNum.add(qtyBig).subtract(BigInteger.ONE)
            val width = maxOf(start.length, endNum.toString().length)
            val endFormatted = endNum.toString().padStart(width, '0')
            val maxBatch = BigInteger.valueOf(SerialRules.MAX_BATCH_SIZE.toLong())
            if (qtyBig > maxBatch) {
                return BatchGenerationResult.Error(
                    type = BatchErrorType.TOO_LARGE,
                    computedEnd = endFormatted,
                )
            }
            val count = qtyBig.toInt()
            val startFormatted = startNum.toString().padStart(width, '0')
            val list = buildSequenceList(startNum, count, width)
            BatchGenerationResult.Success(
                startSerial = startFormatted,
                endSerial = endFormatted,
                count = count,
                isAutoCalculatedEnd = true,
                isStandard840TwelveDigit = isStandard840(startFormatted) && isStandard840(endFormatted),
                serials = list,
            )
        } else {
            if (end.isEmpty()) {
                return BatchGenerationResult.Empty
            }
            if (!SerialRules.DIGITS_ONLY_REGEX.matches(end)) {
                return BatchGenerationResult.Error(BatchErrorType.DIGITS_ONLY)
            }
            val endNum = end.toBigInteger()
            if (endNum < startNum) {
                return BatchGenerationResult.Error(BatchErrorType.END_LESS_THAN_START)
            }
            val countBig = endNum.subtract(startNum).add(BigInteger.ONE)
            val maxBatch = BigInteger.valueOf(SerialRules.MAX_BATCH_SIZE.toLong())
            if (countBig > maxBatch) {
                return BatchGenerationResult.Error(BatchErrorType.TOO_LARGE)
            }
            val count = countBig.toInt()
            val width = maxOf(start.length, end.length)
            val startFormatted = startNum.toString().padStart(width, '0')
            val endFormatted = endNum.toString().padStart(width, '0')
            val list = buildSequenceList(startNum, count, width)
            BatchGenerationResult.Success(
                startSerial = startFormatted,
                endSerial = endFormatted,
                count = count,
                isAutoCalculatedEnd = false,
                isStandard840TwelveDigit = isStandard840(startFormatted) && isStandard840(endFormatted),
                serials = list,
            )
        }
    }

    private fun buildSequenceList(start: BigInteger, count: Int, width: Int): List<String> {
        val result = ArrayList<String>(count)
        var current = start
        repeat(count) {
            result.add(current.toString().padStart(width, '0'))
            current = current.add(BigInteger.ONE)
        }
        return result
    }

    private fun isStandard840(value: String): Boolean {
        return SerialRules.VALID_SERIAL_REGEX.matches(value)
    }

    fun filterDigitsOnly(raw: String): String {
        return raw.filter { it.isDigit() }
    }
}
