package com.example

import com.example.domain.BatchErrorType
import com.example.domain.BatchGenerationResult
import com.example.domain.BatchInputMode
import com.example.domain.SerialProcessor
import com.example.domain.SerialRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SerialProcessorTest {

    @Test
    fun parseAndSort_valid16DigitSerials_sortsAscendingAndCountsTotal() {
        val raw = """
            8409998887776665
            8400001112223334
            8984012345678901
            8400001112223334
        """.trimIndent()

        val result = SerialProcessor.parseAndSort(raw, ascending = true, removeDuplicates = false)

        assertEquals(4, result.totalEnteredCount)
        assertEquals(3, result.uniqueCount)
        assertEquals(1, result.duplicateCount)
        assertTrue(result.invalidTokens.isEmpty())
        assertEquals(
            listOf(
                "8400001112223334",
                "8400001112223334",
                "8409998887776665",
                "8984012345678901",
            ),
            result.plainSortedList,
        )
        assertEquals("8400001112223334", result.minSerial)
        assertEquals("8984012345678901", result.maxSerial)
        assertTrue(result.displayItems[0].isDuplicate)
        assertFalse(result.displayItems[2].isDuplicate)
    }

    @Test
    fun parseAndSort_removeDuplicates_keepsUniqueSortedDescending() {
        val raw = "8401111111110001, 8403333333330003; 8401111111110001 8402222222220002"
        val result = SerialProcessor.parseAndSort(raw, ascending = false, removeDuplicates = true)

        assertEquals(4, result.totalEnteredCount)
        assertEquals(3, result.uniqueCount)
        assertEquals(1, result.duplicateCount)
        assertEquals(
            listOf("8403333333330003", "8402222222220002", "8401111111110001"),
            result.plainSortedList,
        )
    }

    @Test
    fun parseAndSort_rejectsWrongLengthAndExtractsEmbedded16Digit() {
        val raw = """
            840123456789
            84012345678901234
            SIM:8405556667778889
            abc
        """.trimIndent()

        val result = SerialProcessor.parseAndSort(raw)

        assertEquals(1, result.totalEnteredCount)
        assertEquals(listOf("8405556667778889"), result.plainSortedList)
        assertEquals(listOf("840123456789", "84012345678901234", "abc"), result.invalidTokens)
    }

    @Test
    fun generateBatch_withQuantity_appliesStartPlusQtyMinusOne() {
        val result = SerialProcessor.generateBatch(
            startRaw = "840100000001",
            quantityRaw = "5",
            endRaw = "",
            mode = BatchInputMode.QUANTITY,
        )

        assertTrue(result is BatchGenerationResult.Success)
        val success = result as BatchGenerationResult.Success
        assertEquals("840100000001", success.startSerial)
        assertEquals("840100000005", success.endSerial)
        assertEquals(5, success.count)
        assertTrue(success.isAutoCalculatedEnd)
        assertEquals(
            listOf(
                "840100000001",
                "840100000002",
                "840100000003",
                "840100000004",
                "840100000005",
            ),
            success.serials,
        )
    }

    @Test
    fun generateBatch_withoutQuantity_usesEndSerialRangeAndPreservesLeadingZeros() {
        val result = SerialProcessor.generateBatch(
            startRaw = "0008",
            quantityRaw = "",
            endRaw = "0011",
            mode = BatchInputMode.END_SERIAL,
        )

        assertTrue(result is BatchGenerationResult.Success)
        val success = result as BatchGenerationResult.Success
        assertEquals(4, success.count)
        assertFalse(success.isAutoCalculatedEnd)
        assertEquals(listOf("0008", "0009", "0010", "0011"), success.serials)
    }

    @Test
    fun generateBatch_endLessThanStart_returnsError() {
        val result = SerialProcessor.generateBatch(
            startRaw = "840100000010",
            quantityRaw = "",
            endRaw = "840100000005",
            mode = BatchInputMode.END_SERIAL,
        )

        assertTrue(result is BatchGenerationResult.Error)
        assertEquals(BatchErrorType.END_LESS_THAN_START, (result as BatchGenerationResult.Error).type)
    }

    @Test
    fun generateBatch_exceedsMaxLimit_returnsTooLargeWithComputedEnd() {
        val result = SerialProcessor.generateBatch(
            startRaw = "840000000001",
            quantityRaw = (SerialRules.MAX_BATCH_SIZE + 1).toString(),
            endRaw = "",
            mode = BatchInputMode.QUANTITY,
        )

        assertTrue(result is BatchGenerationResult.Error)
        val error = result as BatchGenerationResult.Error
        assertEquals(BatchErrorType.TOO_LARGE, error.type)
        assertEquals("840000050001", error.computedEnd)
    }
}
