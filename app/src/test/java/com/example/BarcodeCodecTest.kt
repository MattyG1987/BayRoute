package com.example

import com.example.scanner.BarcodeCodec
import com.example.scanner.BarcodeSymbology
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BarcodeCodecTest {

    @Test
    fun upcAAndEan13EncodeExactStandardModuleLengths() {
        val upcA = BarcodeCodec.encode("041220100101", BarcodeSymbology.UPC_A)
        assertEquals(95, upcA.modules.size)
        // Start guard 101 and end guard 101
        assertEquals(listOf(true, false, true), upcA.modules.take(3))
        assertEquals(listOf(true, false, true), upcA.modules.takeLast(3))

        val ean13 = BarcodeCodec.encode("041220100101", BarcodeSymbology.EAN_13)
        assertEquals(95, ean13.modules.size)
        assertEquals(listOf(true, false, true), ean13.modules.take(3))
        assertEquals(listOf(true, false, true), ean13.modules.takeLast(3))
    }

    @Test
    fun itf14AndEan8AndCode128AndCode39EncodeValidModules() {
        val itf14 = BarcodeCodec.encode("041220100101", BarcodeSymbology.ITF_14)
        assertTrue(itf14.hasBearerBars)
        assertTrue(itf14.modules.isNotEmpty())

        val ean8 = BarcodeCodec.encode("96385074", BarcodeSymbology.EAN_8)
        assertEquals(67, ean8.modules.size)

        val code128 = BarcodeCodec.encode("SKU-1482011", BarcodeSymbology.CODE_128)
        assertFalse(code128.hasBearerBars)
        assertTrue(code128.modules.size > 40)

        val code39 = BarcodeCodec.encode("A4-B2-100", BarcodeSymbology.CODE_39)
        assertTrue(code39.displayText.startsWith("*") && code39.displayText.endsWith("*"))
        assertTrue(code39.modules.size > 40)
    }

    @Test
    fun upcERoundTripAndLookupCandidatesExpandCommonFormats() {
        val upcA = "041200001230"
        val check = BarcodeCodec.computeGs1CheckDigit(upcA.substring(0, 11))
        val validUpcA = upcA.substring(0, 11) + check

        val upcE = BarcodeCodec.tryConvertUpcAToUpcE(validUpcA)
        assertTrue("Expected compressible UPC-A to convert to UPC-E", upcE != null)
        assertEquals(validUpcA, BarcodeCodec.expandUpcEToUpcA(upcE!!))

        val encodedUpcE = BarcodeCodec.encode(upcE, BarcodeSymbology.UPC_E)
        assertEquals(51, encodedUpcE.modules.size)

        // Verify EAN-13 -> UPC-A and ITF-14 -> UPC-A lookup normalization
        val ean13Candidates = BarcodeCodec.expandLookupCandidates("0041220100101")
        assertTrue(ean13Candidates.contains("041220100101"))

        val itf14Body = "104122010010"
        val itf14Full = itf14Body + BarcodeCodec.computeGs1CheckDigit(itf14Body)
        // 1 + 04122010010 + check (14 digits) -> inner 11 = 04122010010 + check
        val itfSample = "1041220100101" + BarcodeCodec.computeGs1CheckDigit("1041220100101")
        val itfCandidates = BarcodeCodec.expandLookupCandidates(itfSample)
        assertTrue(itfCandidates.any { it.startsWith("04122010010") })

        val skuCandidates = BarcodeCodec.expandLookupCandidates("SKU-1482011")
        assertTrue(skuCandidates.contains("1482011"))
    }
}
