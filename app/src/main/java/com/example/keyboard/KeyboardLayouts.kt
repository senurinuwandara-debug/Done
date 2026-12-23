package com.example.keyboard

object KeyboardLayouts {

    private val letterAlternates = mapOf(
        "a" to listOf("á", "à", "â", "ä", "ã", "@"),
        "c" to listOf("ç", "ć", "č"),
        "e" to listOf("é", "è", "ê", "ë", "€"),
        "i" to listOf("í", "ì", "î", "ï"),
        "n" to listOf("ñ", "ń"),
        "o" to listOf("ó", "ò", "ô", "ö", "õ"),
        "s" to listOf("ß", "ś", "š", "$"),
        "u" to listOf("ú", "ù", "û", "ü"),
        "y" to listOf("ý", "ÿ"),
        "z" to listOf("ž", "ź", "ż"),
        "p" to listOf("0", ")", "¶"),
        "q" to listOf("1"),
        "w" to listOf("2"),
        "r" to listOf("4", "₹"),
        "t" to listOf("5"),
        "l" to listOf("£"),
        "d" to listOf("$"),
        "." to listOf(",", "?", "!", ";", ":", "…", "/", "෴"),
        "," to listOf(";", ":", "\"", "'", "“", "”"),
    )

    private val sinhalaDirectAlternates = mapOf(
        "ක" to listOf("ඛ", "කා", "කැ", "කි", "කී", "කු", "කූ", "ක්"),
        "ග" to listOf("ඝ", "ඟ", "ගා", "ගි", "ගු", "ග්"),
        "ත" to listOf("ථ", "තා", "ති", "තු", "ත්"),
        "ද" to listOf("ධ", "ඳ", "දා", "දි", "දු", "ද්"),
        "ට" to listOf("ඨ", "ටා", "ටි", "ටු", "ට්"),
        "ඩ" to listOf("ඪ", "ඬ", "ඩා", "ඩි", "ඩු", "ඩ්"),
        "ප" to listOf("ඵ", "පා", "පි", "පු", "ප්"),
        "බ" to listOf("භ", "ඹ", "බා", "බි", "බු", "බ්"),
        "ස" to listOf("ශ", "ෂ", "සා", "සි", "සු", "ස්"),
        "ල" to listOf("ළ", "ලා", "ලි", "ලු", "ල්"),
        "න" to listOf("ණ", "ඤ", "නා", "නි", "නු", "න්"),
        "ම" to listOf("ං", "ඃ", "මා", "මි", "මු", "ම්"),
        "අ" to listOf("ආ", "ඇ", "ඈ"),
        "." to listOf("෴", "।", "…", "?", "!"),
    )

    fun buildRows(
        language: KeyboardLanguage,
        sinhalaInputMode: SinhalaInputMode,
        layoutMode: KeyboardLayoutMode,
        isShifted: Boolean,
        showNumberRow: Boolean = false,
        profile: KeyboardInputProfile = KeyboardInputProfile.STANDARD,
        enterLabel: String = "↵",
    ): List<KeyRow> = when (layoutMode) {
        KeyboardLayoutMode.NUMBER_PAD -> numberPadRows(enterLabel, isPhone = false)
        KeyboardLayoutMode.PHONE_PAD -> numberPadRows(enterLabel, isPhone = true)
        KeyboardLayoutMode.SYMBOLS -> symbolsRows(enterLabel)
        KeyboardLayoutMode.SYMBOLS_ALT -> symbolsAltRows(enterLabel)
        KeyboardLayoutMode.LETTERS -> {
            val base = if (language == KeyboardLanguage.SINHALA && sinhalaInputMode == SinhalaInputMode.UNICODE_DIRECT) {
                sinhalaDirectRows(isShifted, enterLabel)
            } else {
                qwertyRows(language, isShifted, profile, enterLabel)
            }
            if (showNumberRow) listOf(numberRow()) + base else base
        }
    }

    private fun numberRow(): KeyRow {
        val digits = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
        return KeyRow(
            keys = digits.map { d -> KeySpec(id = "num_$d", label = d, action = KeyAction.Text(d)) },
            splitAfterIndex = 4,
        )
    }

    private fun letterKey(ch: String, isShifted: Boolean, hint: String? = null): KeySpec {
        val out = if (isShifted) ch.uppercase() else ch.lowercase()
        val alts = letterAlternates[ch.lowercase()].orEmpty().map { a ->
            if (isShifted && a.length == 1 && a[0].isLetter()) a.uppercase() else a
        }
        return KeySpec(
            id = "key_${ch.lowercase()}",
            label = out,
            secondaryLabel = hint,
            action = KeyAction.Text(out),
            alternates = alts,
        )
    }

    private fun qwertyRows(
        language: KeyboardLanguage,
        isShifted: Boolean,
        profile: KeyboardInputProfile,
        enterLabel: String,
    ): List<KeyRow> {
        val isPhonetic = language == KeyboardLanguage.SINHALA
        val row1 = listOf(
            letterKey("q", isShifted, "1"),
            letterKey("w", isShifted, "2"),
            letterKey("e", isShifted, "3"),
            letterKey("r", isShifted, "4"),
            letterKey("t", isShifted, "5"),
            letterKey("y", isShifted, "6"),
            letterKey("u", isShifted, "7"),
            letterKey("i", isShifted, "8"),
            letterKey("o", isShifted, "9"),
            letterKey("p", isShifted, "0"),
        )
        val row2 = listOf(
            letterKey("a", isShifted),
            letterKey("s", isShifted),
            letterKey("d", isShifted),
            letterKey("f", isShifted),
            letterKey("g", isShifted),
            letterKey("h", isShifted),
            letterKey("j", isShifted),
            letterKey("k", isShifted),
            letterKey("l", isShifted),
        )
        val row3 = buildList {
            add(KeySpec("key_shift", if (isShifted) "⬆" else "⇧", action = KeyAction.Shift, weight = 1.45f, isSpecial = true))
            add(letterKey("z", isShifted))
            add(letterKey("x", isShifted))
            add(letterKey("c", isShifted))
            add(letterKey("v", isShifted))
            add(letterKey("b", isShifted))
            add(letterKey("n", isShifted))
            add(letterKey("m", isShifted))
            add(KeySpec("key_backspace", "⌫", action = KeyAction.Backspace, weight = 1.45f, isSpecial = true))
        }

        val leftPunct = when (profile) {
            KeyboardInputProfile.EMAIL -> KeySpec("key_at", "@", action = KeyAction.Text("@"), weight = 0.9f, alternates = listOf("_", "-", "."))
            KeyboardInputProfile.URL -> KeySpec("key_slash", "/", action = KeyAction.Text("/"), weight = 0.9f, alternates = listOf("www.", "https://", ".lk"))
            else -> KeySpec("key_comma", ",", action = KeyAction.Text(","), weight = 0.9f, alternates = letterAlternates[","].orEmpty())
        }

        val rightPunct = when (profile) {
            KeyboardInputProfile.EMAIL -> KeySpec("key_dotcom", ".com", action = KeyAction.Text(".com"), weight = 1.05f, alternates = listOf(".lk", ".org", ".net", "."))
            KeyboardInputProfile.URL -> KeySpec("key_dotlk", ".com", action = KeyAction.Text(".com"), weight = 1.05f, alternates = listOf(".lk", ".org", ".io", "."))
            else -> KeySpec("key_period", ".", action = KeyAction.Text("."), weight = 0.9f, alternates = letterAlternates["."].orEmpty())
        }

        val row4 = listOf(
            KeySpec("key_symbols", "?123", action = KeyAction.ToggleSymbols, weight = 1.35f, isSpecial = true),
            KeySpec("key_lang", language.code, action = KeyAction.ToggleLanguage, weight = 1.15f, isSpecial = true, alternates = listOf("🌐")),
            leftPunct,
            KeySpec(
                id = "key_space",
                label = if (isPhonetic) "MATHRA · සිංහල" else "MATHRA · English",
                action = KeyAction.Space,
                weight = 3.8f,
            ),
            rightPunct,
            KeySpec("key_enter", enterLabel, action = KeyAction.Enter, weight = 1.55f, isSpecial = true),
        )
        return listOf(
            KeyRow(row1, splitAfterIndex = 4),
            KeyRow(row2, horizontalPaddingDp = 14f, splitAfterIndex = 4),
            KeyRow(row3, splitAfterIndex = 4),
            KeyRow(row4),
        )
    }

    private fun siKey(id: String, base: String, shifted: String, isShifted: Boolean): KeySpec {
        val value = if (isShifted) shifted else base
        val alts = sinhalaDirectAlternates[base].orEmpty()
        return KeySpec(
            id = id,
            label = value,
            secondaryLabel = if (isShifted) base else shifted,
            action = KeyAction.Text(value),
            alternates = alts,
        )
    }

    private fun sinhalaDirectRows(isShifted: Boolean, enterLabel: String): List<KeyRow> {
        val row1 = listOf(
            siKey("si_q", "ු", "ූ", isShifted),
            siKey("si_w", "අ", "ඇ", isShifted),
            siKey("si_e", "ැ", "ෑ", isShifted),
            siKey("si_r", "ර", "ඍ", isShifted),
            siKey("si_t", "ත", "ථ", isShifted),
            siKey("si_y", "ය", "්‍ය", isShifted),
            siKey("si_u", "උ", "ඌ", isShifted),
            siKey("si_i", "ඉ", "ඊ", isShifted),
            siKey("si_o", "ඔ", "ඕ", isShifted),
            siKey("si_p", "ප", "ඵ", isShifted),
        )
        val row2 = listOf(
            siKey("si_a", "්", "ෟ", isShifted),
            siKey("si_s", "ස", "ශ", isShifted),
            siKey("si_d", "ද", "ධ", isShifted),
            siKey("si_f", "ෙ", "ේ", isShifted),
            siKey("si_g", "ග", "ඝ", isShifted),
            siKey("si_h", "හ", "ෂ", isShifted),
            siKey("si_j", "ජ", "ඣ", isShifted),
            siKey("si_k", "ක", "ඛ", isShifted),
            siKey("si_l", "ල", "ළ", isShifted),
        )
        val row3 = buildList {
            add(KeySpec("key_shift", if (isShifted) "⬆" else "⇧", action = KeyAction.Shift, weight = 1.4f, isSpecial = true))
            add(siKey("si_z", "ා", "ෛ", isShifted))
            add(siKey("si_x", "ි", "ී", isShifted))
            add(siKey("si_c", "ච", "ඡ", isShifted))
            add(siKey("si_v", "ව", "ෘ", isShifted))
            add(siKey("si_b", "බ", "භ", isShifted))
            add(siKey("si_n", "න", "ණ", isShifted))
            add(siKey("si_m", "ම", "ං", isShifted))
            add(KeySpec("key_backspace", "⌫", action = KeyAction.Backspace, weight = 1.4f, isSpecial = true))
        }
        val row4 = listOf(
            KeySpec("key_symbols", "?123", action = KeyAction.ToggleSymbols, weight = 1.35f, isSpecial = true),
            KeySpec("key_lang", "සිං", action = KeyAction.ToggleLanguage, weight = 1.15f, isSpecial = true),
            siKey("si_comma", "ට", "ඩ", isShifted).copy(weight = 0.9f),
            KeySpec("key_space", "MATHRA · සිංහල", action = KeyAction.Space, weight = 3.8f),
            KeySpec("si_period", ".", action = KeyAction.Text("."), weight = 0.9f, alternates = sinhalaDirectAlternates["."].orEmpty()),
            KeySpec("key_enter", enterLabel, action = KeyAction.Enter, weight = 1.55f, isSpecial = true),
        )
        return listOf(
            KeyRow(row1, splitAfterIndex = 4),
            KeyRow(row2, horizontalPaddingDp = 8f, splitAfterIndex = 4),
            KeyRow(row3, splitAfterIndex = 4),
            KeyRow(row4),
        )
    }

    private fun symbolKey(id: String, symbol: String, alts: List<String> = emptyList()): KeySpec =
        KeySpec(id = id, label = symbol, action = KeyAction.Text(symbol), alternates = alts)

    private fun symbolsRows(enterLabel: String): List<KeyRow> {
        val row1 = ('1'..'9').map { symbolKey("sym_$it", it.toString()) } + symbolKey("sym_0", "0")
        val row2 = listOf("@", "#", "$", "_", "&", "-", "+", "(", ")", "/").mapIndexed { i, s -> symbolKey("sym_r2_$i", s) }
        val row3 = buildList {
            add(KeySpec("key_sym_alt", "=\\<", action = KeyAction.ToggleSymbolsAlt, weight = 1.45f, isSpecial = true))
            listOf("*", "\"", "'", ":", ";", "!", "?").forEachIndexed { i, s -> add(symbolKey("sym_r3_$i", s)) }
            add(KeySpec("key_backspace", "⌫", action = KeyAction.Backspace, weight = 1.45f, isSpecial = true))
        }
        val row4 = listOf(
            KeySpec("key_letters", "ABC", action = KeyAction.ToggleSymbols, weight = 1.35f, isSpecial = true),
            KeySpec("key_lang", "🌐", action = KeyAction.ToggleLanguage, weight = 1.15f, isSpecial = true),
            symbolKey("sym_comma", ",", listOf("෴")),
            KeySpec("key_space", "MATHRA · 123", action = KeyAction.Space, weight = 3.8f),
            symbolKey("sym_dot", ".", listOf("…", "।")),
            KeySpec("key_enter", enterLabel, action = KeyAction.Enter, weight = 1.55f, isSpecial = true),
        )
        return listOf(KeyRow(row1, splitAfterIndex = 4), KeyRow(row2, splitAfterIndex = 4), KeyRow(row3), KeyRow(row4))
    }

    private fun symbolsAltRows(enterLabel: String): List<KeyRow> {
        val row1 = listOf("~", "`", "|", "•", "√", "π", "÷", "×", "§", "Δ").mapIndexed { i, s -> symbolKey("alt_r1_$i", s) }
        val row2 = listOf("£", "¢", "€", "¥", "^", "°", "=", "{", "}", "\\").mapIndexed { i, s -> symbolKey("alt_r2_$i", s) }
        val row3 = buildList {
            add(KeySpec("key_sym_main", "?123", action = KeyAction.ToggleSymbols, weight = 1.45f, isSpecial = true))
            listOf("%", "©", "®", "™", "෴", "[", "]").forEachIndexed { i, s -> add(symbolKey("alt_r3_$i", s)) }
            add(KeySpec("key_backspace", "⌫", action = KeyAction.Backspace, weight = 1.45f, isSpecial = true))
        }
        val row4 = listOf(
            KeySpec("key_letters", "ABC", action = KeyAction.ToggleSymbols, weight = 1.35f, isSpecial = true),
            KeySpec("key_lang", "🌐", action = KeyAction.ToggleLanguage, weight = 1.15f, isSpecial = true),
            symbolKey("alt_lt", "<"),
            KeySpec("key_space", "MATHRA · SYM", action = KeyAction.Space, weight = 3.8f),
            symbolKey("alt_gt", ">"),
            KeySpec("key_enter", enterLabel, action = KeyAction.Enter, weight = 1.55f, isSpecial = true),
        )
        return listOf(KeyRow(row1, splitAfterIndex = 4), KeyRow(row2, splitAfterIndex = 4), KeyRow(row3), KeyRow(row4))
    }

    private fun numberPadRows(enterLabel: String, isPhone: Boolean): List<KeyRow> = listOf(
        KeyRow(listOf(
            symbolKey("pad_1", "1"), symbolKey("pad_2", "2"), symbolKey("pad_3", "3"),
            symbolKey("pad_plus", if (isPhone) "+" else "-", if (isPhone) listOf("*", "#") else listOf("(", ")")),
        )),
        KeyRow(listOf(
            symbolKey("pad_4", "4"), symbolKey("pad_5", "5"), symbolKey("pad_6", "6"),
            KeySpec("pad_space", "␣", action = KeyAction.Space, isSpecial = true),
        )),
        KeyRow(listOf(
            symbolKey("pad_7", "7"), symbolKey("pad_8", "8"), symbolKey("pad_9", "9"),
            KeySpec("key_backspace", "⌫", action = KeyAction.Backspace, isSpecial = true),
        )),
        KeyRow(listOf(
            KeySpec("key_letters", "ABC", action = KeyAction.ToggleSymbols, isSpecial = true),
            symbolKey("pad_star", if (isPhone) "*" else "."),
            symbolKey("pad_0", "0", if (isPhone) listOf("+") else emptyList()),
            KeySpec("key_enter", enterLabel, action = KeyAction.Enter, isSpecial = true),
        )),
    )
}
