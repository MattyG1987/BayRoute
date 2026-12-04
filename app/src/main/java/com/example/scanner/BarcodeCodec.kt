package com.example.scanner

enum class BarcodeSymbology(val label: String) {
    UPC_A("UPC-A"),
    EAN_13("EAN-13"),
    CODE_128("Code 128"),
    CODE_39("Code 39"),
    ITF_14("ITF-14"),
    UPC_E("UPC-E"),
    EAN_8("EAN-8"),
}

data class EncodedBarcode(
    val symbology: BarcodeSymbology,
    val displayText: String,
    /** Sequence of module states: true = black bar, false = white space */
    val modules: List<Boolean>,
    val hasBearerBars: Boolean = false,
)

object BarcodeCodec {

    // === UPC-A / EAN-13 / EAN-8 / UPC-E Tables ===
    private val L_CODES = arrayOf(
        "0001101", "0011001", "0010011", "0111101", "0100011",
        "0110001", "0101111", "0111011", "0110111", "0001011",
    )
    private val G_CODES = arrayOf(
        "0100111", "0110011", "0011011", "0100001", "0011101",
        "0111001", "0000101", "0010001", "0001001", "0010111",
    )
    private val R_CODES = arrayOf(
        "1110010", "1100110", "1101100", "1000010", "1011100",
        "1001110", "1010000", "1000100", "1001000", "1110100",
    )
    private val EAN13_PARITY = arrayOf(
        "LLLLLL", "LLGLGG", "LLGGLG", "LLGGGL", "LGLLGG",
        "LGGLLG", "LGGGLL", "LGLGLG", "LGLGGL", "LGGLGL",
    )
    // UPC-E parity for number system 0 (for number system 1, invert L <-> G)
    private val UPCE_PARITY_0 = arrayOf(
        "GGGLLL", "GGLGLL", "GGLLGL", "GGLLLG", "GLGGLL",
        "GLLGGL", "GLLLGG", "GLGLGL", "GLGLLG", "GLLGLG",
    )

    // === ITF (Interleaved 2 of 5) digit weights (n=1, w=3 modules) ===
    private val ITF_WEIGHTS = arrayOf(
        "nnwwn", "wnnnw", "nwnnw", "wwnnn", "nnwnw",
        "wnwnn", "nwwnn", "nnnww", "wnnwn", "nwnwn",
    )

    // === Code 39 Character Set ===
    private val CODE39_MAP = mapOf(
        '0' to "nnnwwnwnn", '1' to "wnnwnnnnw", '2' to "nnwwnnnnw", '3' to "wnwwnnnnn",
        '4' to "nnnwwnnnw", '5' to "wnnwwnnnn", '6' to "nnwwwnnnn", '7' to "nnnwnnwnw",
        '8' to "wnnwnnwnn", '9' to "nnwwnnwnn", 'A' to "wnnnnwnnw", 'B' to "nnwnnwnnw",
        'C' to "wnwnnwnnn", 'D' to "nnnnwwnnw", 'E' to "wnnnwwnnn", 'F' to "nnwnwwnnn",
        'G' to "nnnnnwwnw", 'H' to "wnnnnwwnn", 'I' to "nnwnnwwnn", 'J' to "nnnnwwwnn",
        'K' to "wnnnnnnww", 'L' to "nnwnnnnww", 'M' to "wnwnnnnwn", 'N' to "nnnnwnnww",
        'O' to "wnnnwnnwn", 'P' to "nnwnwnnwn", 'Q' to "nnnnnnwww", 'R' to "wnnnnnwwn",
        'S' to "nnwnnnwwn", 'T' to "nnnnwnwwn", 'U' to "wwnnnnnnw", 'V' to "nwwnnnnnw",
        'W' to "wwwnnnnnn", 'X' to "nwnnwnnnw", 'Y' to "wwnnwnnnn", 'Z' to "nwwnwnnnn",
        '-' to "nwnnnnwnw", '.' to "wwnnnnwnn", ' ' to "nwwnnnwnn", '$' to "nwnwnwnnn",
        '/' to "nwnwnnnwn", '+' to "nwnnnwnwn", '%' to "nnnwnwnwn", '*' to "nwnnwnwnn",
    )

    // === Code 128 Patterns (values 0..106) ===
    private val CODE128_PATTERNS = arrayOf(
        "212222", "222122", "222221", "121223", "121322", "131222", "122213", "122312",
        "132212", "221213", "221312", "231212", "112232", "122132", "122231", "113222",
        "123122", "123221", "223211", "221132", "221231", "213212", "223112", "312131",
        "311222", "321122", "321221", "312212", "322112", "322211", "212123", "212321",
        "232121", "111323", "131123", "131321", "112313", "132113", "132311", "211313",
        "231113", "231311", "112133", "112331", "132131", "113123", "113321", "133121",
        "313121", "211331", "231131", "213113", "213311", "213131", "311123", "311321",
        "331121", "312113", "312311", "332111", "314111", "221411", "431111", "111224",
        "111422", "121124", "121421", "141122", "141221", "112214", "112412", "122114",
        "122411", "142112", "142211", "241211", "221114", "413111", "241112", "134111",
        "111242", "121142", "121241", "114212", "124112", "124211", "411212", "421112",
        "421211", "212141", "214121", "412121", "111143", "111341", "131141", "114113",
        "114311", "411113", "411311", "113141", "114131", "311141", "411131", "211412",
        "211214", "211232", "2331112",
    )

    fun availableSymbologies(rawCode: String): List<BarcodeSymbology> {
        val cleaned = rawCode.trim()
        val digitsOnly = cleaned.all { it.isDigit() }
        val result = mutableListOf<BarcodeSymbology>()

        if (digitsOnly) {
            when (cleaned.length) {
                12 -> {
                    result.add(BarcodeSymbology.UPC_A)
                    result.add(BarcodeSymbology.EAN_13)
                    if (tryConvertUpcAToUpcE(cleaned) != null) {
                        result.add(BarcodeSymbology.UPC_E)
                    }
                    result.add(BarcodeSymbology.ITF_14)
                }
                11 -> {
                    result.add(BarcodeSymbology.UPC_A)
                    result.add(BarcodeSymbology.EAN_13)
                    result.add(BarcodeSymbology.ITF_14)
                }
                13 -> {
                    result.add(BarcodeSymbology.EAN_13)
                    if (cleaned.startsWith("0")) {
                        result.add(BarcodeSymbology.UPC_A)
                    }
                    result.add(BarcodeSymbology.ITF_14)
                }
                14 -> {
                    result.add(BarcodeSymbology.ITF_14)
                    if (cleaned.startsWith("00")) {
                        result.add(BarcodeSymbology.UPC_A)
                    }
                }
                8 -> {
                    if (cleaned.startsWith("0") || cleaned.startsWith("1")) {
                        result.add(BarcodeSymbology.UPC_E)
                    }
                    result.add(BarcodeSymbology.EAN_8)
                    result.add(BarcodeSymbology.ITF_14)
                }
                7 -> {
                    result.add(BarcodeSymbology.EAN_8)
                }
            }
        }

        result.add(BarcodeSymbology.CODE_128)
        if (cleaned.uppercase().all { it in CODE39_MAP && it != '*' }) {
            result.add(BarcodeSymbology.CODE_39)
        }
        return result.distinct()
    }

    fun preferredSymbology(rawCode: String): BarcodeSymbology {
        return availableSymbologies(rawCode).firstOrNull() ?: BarcodeSymbology.CODE_128
    }

    fun encode(rawCode: String, symbology: BarcodeSymbology): EncodedBarcode {
        val cleaned = rawCode.trim()
        return when (symbology) {
            BarcodeSymbology.UPC_A -> encodeUpcA(cleaned) ?: encodeCode128(cleaned)
            BarcodeSymbology.EAN_13 -> encodeEan13(cleaned) ?: encodeCode128(cleaned)
            BarcodeSymbology.EAN_8 -> encodeEan8(cleaned) ?: encodeCode128(cleaned)
            BarcodeSymbology.UPC_E -> encodeUpcE(cleaned) ?: encodeCode128(cleaned)
            BarcodeSymbology.ITF_14 -> encodeItf14(cleaned) ?: encodeCode128(cleaned)
            BarcodeSymbology.CODE_39 -> encodeCode39(cleaned) ?: encodeCode128(cleaned)
            BarcodeSymbology.CODE_128 -> encodeCode128(cleaned)
        }
    }

    fun computeGs1CheckDigit(digitsWithoutCheck: String): Int {
        var oddSum = 0
        var evenSum = 0
        // From right to left: rightmost digit of body has weight 3
        val len = digitsWithoutCheck.length
        for (i in 0 until len) {
            val digit = digitsWithoutCheck[len - 1 - i].digitToInt()
            if (i % 2 == 0) oddSum += digit else evenSum += digit
        }
        val total = oddSum * 3 + evenSum
        return (10 - (total % 10)) % 10
    }

    private fun encodeUpcA(raw: String): EncodedBarcode? {
        val digits = raw.filter { it.isDigit() }
        val twelve = when (digits.length) {
            11 -> digits + computeGs1CheckDigit(digits)
            12 -> digits.substring(0, 11) + computeGs1CheckDigit(digits.substring(0, 11))
            13 if digits.startsWith("0") -> digits.substring(1, 12) + computeGs1CheckDigit(digits.substring(1, 12))
            14 if digits.startsWith("00") -> digits.substring(2, 13) + computeGs1CheckDigit(digits.substring(2, 13))
            else -> return null
        }

        val bits = StringBuilder("101")
        for (i in 0 until 6) {
            bits.append(L_CODES[twelve[i].digitToInt()])
        }
        bits.append("01010")
        for (i in 6 until 12) {
            bits.append(R_CODES[twelve[i].digitToInt()])
        }
        bits.append("101")

        val formatted = "${twelve[0]} ${twelve.substring(1, 6)} ${twelve.substring(6, 11)} ${twelve[11]}"
        return EncodedBarcode(
            symbology = BarcodeSymbology.UPC_A,
            displayText = formatted,
            modules = bits.map { it == '1' },
        )
    }

    private fun encodeEan13(raw: String): EncodedBarcode? {
        val digits = raw.filter { it.isDigit() }
        val thirteen = when (digits.length) {
            11 -> {
                val upcA = digits + computeGs1CheckDigit(digits)
                "0$upcA"
            }
            12 -> {
                val upcA = digits.substring(0, 11) + computeGs1CheckDigit(digits.substring(0, 11))
                "0$upcA"
            }
            13 -> digits.substring(0, 12) + computeGs1CheckDigit(digits.substring(0, 12))
            else -> return null
        }

        val firstDigit = thirteen[0].digitToInt()
        val parityPattern = EAN13_PARITY[firstDigit]
        val bits = StringBuilder("101")
        for (i in 1..6) {
            val d = thirteen[i].digitToInt()
            bits.append(if (parityPattern[i - 1] == 'L') L_CODES[d] else G_CODES[d])
        }
        bits.append("01010")
        for (i in 7..12) {
            bits.append(R_CODES[thirteen[i].digitToInt()])
        }
        bits.append("101")

        val formatted = "${thirteen[0]} ${thirteen.substring(1, 7)} ${thirteen.substring(7, 13)}"
        return EncodedBarcode(
            symbology = BarcodeSymbology.EAN_13,
            displayText = formatted,
            modules = bits.map { it == '1' },
        )
    }

    private fun encodeEan8(raw: String): EncodedBarcode? {
        val digits = raw.filter { it.isDigit() }
        val eight = when (digits.length) {
            7 -> digits + computeGs1CheckDigit(digits)
            8 -> digits.substring(0, 7) + computeGs1CheckDigit(digits.substring(0, 7))
            else -> return null
        }

        val bits = StringBuilder("101")
        for (i in 0..3) {
            bits.append(L_CODES[eight[i].digitToInt()])
        }
        bits.append("01010")
        for (i in 4..7) {
            bits.append(R_CODES[eight[i].digitToInt()])
        }
        bits.append("101")

        return EncodedBarcode(
            symbology = BarcodeSymbology.EAN_8,
            displayText = "${eight.substring(0, 4)} ${eight.substring(4, 8)}",
            modules = bits.map { it == '1' },
        )
    }

    private fun encodeUpcE(raw: String): EncodedBarcode? {
        val digits = raw.filter { it.isDigit() }
        val eight = when (digits.length) {
            8 if (digits[0] == '0' || digits[0] == '1') -> {
                val expanded = expandUpcEToUpcA(digits) ?: return null
                val check = computeGs1CheckDigit(expanded.substring(0, 11))
                digits.substring(0, 7) + check
            }
            12 -> tryConvertUpcAToUpcE(digits) ?: return null
            else -> return null
        }

        val numberSystem = eight[0].digitToInt()
        val checkDigit = eight[7].digitToInt()
        val baseParity = UPCE_PARITY_0[checkDigit]
        val bits = StringBuilder("101")
        for (i in 1..6) {
            val d = eight[i].digitToInt()
            val parityChar = baseParity[i - 1]
            val useG = if (numberSystem == 0) parityChar == 'G' else parityChar == 'L'
            bits.append(if (useG) G_CODES[d] else L_CODES[d])
        }
        bits.append("010101")

        return EncodedBarcode(
            symbology = BarcodeSymbology.UPC_E,
            displayText = "${eight[0]} ${eight.substring(1, 7)} ${eight[7]}",
            modules = bits.map { it == '1' },
        )
    }

    private fun encodeItf14(raw: String): EncodedBarcode? {
        val digits = raw.filter { it.isDigit() }
        val fourteen = when (digits.length) {
            14 -> digits.substring(0, 13) + computeGs1CheckDigit(digits.substring(0, 13))
            13 -> digits + computeGs1CheckDigit(digits)
            12 -> {
                val body = "00${digits.substring(0, 11)}"
                body + computeGs1CheckDigit(body)
            }
            11 -> {
                val body = "00$digits"
                body + computeGs1CheckDigit(body)
            }
            8 -> {
                val body = "000000${digits.substring(0, 7)}"
                body + computeGs1CheckDigit(body)
            }
            else -> return null
        }

        val modules = ArrayList<Boolean>()
        fun appendPattern(pattern: String, isBar: Boolean) {
            for (c in pattern) {
                val count = if (c == 'w') 3 else 1
                repeat(count) { modules.add(isBar) }
            }
        }

        // Start code: narrow bar, narrow space, narrow bar, narrow space (1010)
        appendPattern("n", true)
        appendPattern("n", false)
        appendPattern("n", true)
        appendPattern("n", false)

        for (i in 0 until 14 step 2) {
            val barWeights = ITF_WEIGHTS[fourteen[i].digitToInt()]
            val spaceWeights = ITF_WEIGHTS[fourteen[i + 1].digitToInt()]
            for (j in 0 until 5) {
                appendPattern(barWeights[j].toString(), true)
                appendPattern(spaceWeights[j].toString(), false)
            }
        }

        // Stop code: wide bar, narrow space, narrow bar (11101)
        appendPattern("w", true)
        appendPattern("n", false)
        appendPattern("n", true)

        val formatted = "${fourteen[0]} ${fourteen.substring(1, 3)} ${fourteen.substring(3, 8)} ${fourteen.substring(8, 13)} ${fourteen[13]}"
        return EncodedBarcode(
            symbology = BarcodeSymbology.ITF_14,
            displayText = formatted,
            modules = modules,
            hasBearerBars = true,
        )
    }

    private fun encodeCode39(raw: String): EncodedBarcode? {
        val upper = raw.trim().uppercase()
        if (upper.isEmpty() || upper.any { it !in CODE39_MAP || it == '*' }) return null
        val full = "*$upper*"
        val modules = ArrayList<Boolean>()

        full.forEachIndexed { idx, ch ->
            val pattern = CODE39_MAP[ch] ?: return null
            pattern.forEachIndexed { pos, weight ->
                val isBar = pos % 2 == 0
                val width = if (weight == 'w') 3 else 1
                repeat(width) { modules.add(isBar) }
            }
            if (idx < full.lastIndex) {
                modules.add(false) // inter-character narrow space
            }
        }

        return EncodedBarcode(
            symbology = BarcodeSymbology.CODE_39,
            displayText = "*$upper*",
            modules = modules,
        )
    }

    private fun encodeCode128(raw: String): EncodedBarcode {
        val text = raw.ifBlank { "000000000000" }
        val values = ArrayList<Int>()
        var i = 0
        var inCodeC = canUseCodeC(text, 0)
        values.add(if (inCodeC) 105 else 104) // Start C or Start B

        while (i < text.length) {
            if (inCodeC) {
                if (i + 1 < text.length && text[i].isDigit() && text[i + 1].isDigit()) {
                    values.add(text.substring(i, i + 2).toInt())
                    i += 2
                } else {
                    values.add(100) // Switch to Code B
                    inCodeC = false
                }
            } else {
                if (canUseCodeC(text, i) && i + 3 < text.length) {
                    values.add(99) // Switch to Code C
                    inCodeC = true
                } else {
                    val codePoint = text[i].code.coerceIn(32, 126)
                    values.add(codePoint - 32)
                    i++
                }
            }
        }

        var checksum = values[0]
        for (idx in 1 until values.size) {
            checksum += values[idx] * idx
        }
        values.add(checksum % 103)
        values.add(106) // Stop

        val modules = ArrayList<Boolean>()
        values.forEach { symbolVal ->
            val widths = CODE128_PATTERNS[symbolVal]
            widths.forEachIndexed { pos, ch ->
                val isBar = pos % 2 == 0
                val count = ch.digitToInt()
                repeat(count) { modules.add(isBar) }
            }
        }

        return EncodedBarcode(
            symbology = BarcodeSymbology.CODE_128,
            displayText = text,
            modules = modules,
        )
    }

    private fun canUseCodeC(text: String, start: Int): Boolean {
        if (start + 3 >= text.length) return false
        return (start until start + 4).all { text[it].isDigit() }
    }

    /**
     * Converts a 12-digit UPC-A to 8-digit UPC-E if it follows standard zero-suppression rules.
     */
    fun tryConvertUpcAToUpcE(upcA: String): String? {
        val digits = upcA.filter { it.isDigit() }
        if (digits.length != 12) return null
        val ns = digits[0]
        if (ns != '0' && ns != '1') return null
        val mfr = digits.substring(1, 6)
        val prod = digits.substring(6, 11)
        val check = computeGs1CheckDigit(digits.substring(0, 11))

        val body6 = when {
            mfr.endsWith("000") || mfr.endsWith("100") || mfr.endsWith("200") -> {
                if (!prod.startsWith("00")) return null
                "${mfr.substring(0, 2)}${prod.substring(2, 5)}${mfr[2]}"
            }
            mfr.endsWith("00") -> {
                if (!prod.startsWith("000")) return null
                "${mfr.substring(0, 3)}${prod.substring(3, 5)}3"
            }
            mfr.endsWith("0") -> {
                if (!prod.startsWith("0000")) return null
                "${mfr.substring(0, 4)}${prod[4]}4"
            }
            else -> {
                if (!prod.startsWith("0000")) return null
                val last = prod[4]
                if (last !in '5'..'9') return null
                "$mfr$last"
            }
        }
        return "$ns$body6$check"
    }

    /**
     * Expands an 8-digit UPC-E (e.g., 01234565) into its canonical 12-digit UPC-A representation.
     */
    fun expandUpcEToUpcA(upcE: String): String? {
        val digits = upcE.filter { it.isDigit() }
        if (digits.length != 8) return null
        val ns = digits[0]
        if (ns != '0' && ns != '1') return null
        val d1 = digits[1]
        val d2 = digits[2]
        val d3 = digits[3]
        val d4 = digits[4]
        val d5 = digits[5]
        val d6 = digits[6]

        val core11 = when (d6) {
            '0', '1', '2' -> "$ns$d1$d2${d6}0000$d3$d4$d5"
            '3' -> "$ns$d1$d2$d3" + "00000" + "$d4$d5"
            '4' -> "$ns$d1$d2$d3$d4" + "00000" + "$d5"
            else -> "$ns$d1$d2$d3$d4$d5" + "0000" + "$d6"
        }
        return core11 + computeGs1CheckDigit(core11)
    }

    /**
     * Produces normalized candidate lookup keys for any scanned retail/warehouse barcode:
     * UPC-A, UPC-E, EAN-13, EAN-8, ITF-14 master cases, Code 128/39 SKUs, and QR payloads.
     */
    fun expandLookupCandidates(rawCode: String): List<String> {
        val trimmed = rawCode.trim()
        if (trimmed.isEmpty()) return emptyList()
        val candidates = LinkedHashSet<String>()
        candidates.add(trimmed)

        // Strip common warehouse Code 128/39 SKU prefixes or separators
        val upper = trimmed.uppercase()
        if (upper.startsWith("SKU-") || upper.startsWith("SKU:") || upper.startsWith("ITEM-")) {
            candidates.add(trimmed.substringAfter('-').substringAfter(':').trim())
        }
        val strippedZeros = trimmed.trimStart('0')
        if (strippedZeros.isNotEmpty()) candidates.add(strippedZeros)

        // Extract numeric tokens from 2D QR/DataMatrix payloads if present
        Regex("\\d{8,14}").findAll(trimmed).forEach { match ->
            candidates.add(match.value)
        }

        // Expand numeric GS1 formats
        val digits = trimmed.filter { it.isDigit() }
        if (digits.isNotEmpty() && digits.length == trimmed.length) {
            when (digits.length) {
                14 -> {
                    // ITF-14: packaging indicator (0) + 12-digit body + check digit (13)
                    if (digits.startsWith("00")) {
                        candidates.add(digits.substring(2))
                    }
                    val inner11 = digits.substring(1, 12)
                    val upcA = inner11 + computeGs1CheckDigit(inner11)
                    candidates.add(upcA)
                    val inner12 = digits.substring(1, 13)
                    val ean13 = inner12 + computeGs1CheckDigit(inner12)
                    candidates.add(ean13)
                    if (ean13.startsWith("0")) candidates.add(ean13.substring(1))
                }
                13 -> {
                    // EAN-13 -> UPC-A
                    if (digits.startsWith("0")) {
                        candidates.add(digits.substring(1))
                    }
                }
                11 -> {
                    candidates.add("0$digits")
                    candidates.add(digits + computeGs1CheckDigit(digits))
                }
                8 -> {
                    expandUpcEToUpcA(digits)?.let { expanded ->
                        candidates.add(expanded)
                        candidates.add("0$expanded")
                    }
                }
            }
        }

        return candidates.toList()
    }
}
