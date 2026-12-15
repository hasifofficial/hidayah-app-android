package com.hasifofficial.hidayah.core.models.quran

import androidx.annotation.StringRes
import com.hasifofficial.hidayah.R

/** A tajweed rule, keyed by the letter the `quran-tajweed` edition marks it with. */
enum class TajweedRule(val code: Char) {
    HAMZAT_WASL('h'),
    SILENT('s'),
    LAM_SHAMSIYYAH('l'),
    MADD_NATURAL('n'),
    MADD_PERMISSIBLE('p'),
    MADD_OBLIGATORY('o'),
    MADD_NECESSARY('m'),
    QALQALAH('q'),
    IKHFA_SHAFAWI('c'),
    IKHFA('f'),
    IDGHAM_SHAFAWI('w'),
    IQLAB('i'),
    IDGHAM_WITH_GHUNNAH('a'),
    IDGHAM_WITHOUT_GHUNNAH('u'),
    IDGHAM_MUTAJANISAYN('d'),
    IDGHAM_MUTAQARIBAYN('b'),
    GHUNNAH('g'),
    ;

    val legendItem: TajweedLegendItem
        get() = when (this) {
            GHUNNAH -> TajweedLegendItem.GHUNNAH
            IKHFA -> TajweedLegendItem.IKHFA
            IKHFA_SHAFAWI -> TajweedLegendItem.IKHFA_SHAFAWI
            IDGHAM_WITH_GHUNNAH -> TajweedLegendItem.IDGHAM_WITH_GHUNNAH
            IDGHAM_WITHOUT_GHUNNAH -> TajweedLegendItem.IDGHAM_WITHOUT_GHUNNAH
            IDGHAM_SHAFAWI -> TajweedLegendItem.IDGHAM_SHAFAWI
            IQLAB -> TajweedLegendItem.IQLAB
            QALQALAH -> TajweedLegendItem.QALQALAH
            MADD_NATURAL -> TajweedLegendItem.MADD_NATURAL
            MADD_PERMISSIBLE -> TajweedLegendItem.MADD_PERMISSIBLE
            MADD_OBLIGATORY -> TajweedLegendItem.MADD_OBLIGATORY
            MADD_NECESSARY -> TajweedLegendItem.MADD_NECESSARY
            HAMZAT_WASL, SILENT, LAM_SHAMSIYYAH, IDGHAM_MUTAJANISAYN, IDGHAM_MUTAQARIBAYN ->
                TajweedLegendItem.NOT_PRONOUNCED
        }

    companion object {
        private val byCode = entries.associateBy { it.code }

        fun fromCode(code: Char): TajweedRule? = byCode[code]
    }
}

/**
 * One row of the tajweed colour key. Rules whose letters aren't pronounced share one grey row.
 *
 * Listed in the order of the Mushaf's colour key: the madd reds and golds, the ghunnah greens, the
 * blues, then grey.
 *
 * @property descriptionRes one line on how the rule is read, for the Tajweed Guide.
 */
enum class TajweedLegendItem(@StringRes val titleRes: Int, @StringRes val descriptionRes: Int) {
    MADD_NECESSARY(R.string.tajweed_rule_madd_necessary, R.string.tajweed_rule_madd_necessary_description),
    MADD_OBLIGATORY(R.string.tajweed_rule_madd_obligatory, R.string.tajweed_rule_madd_obligatory_description),
    MADD_PERMISSIBLE(R.string.tajweed_rule_madd_permissible, R.string.tajweed_rule_madd_permissible_description),
    MADD_NATURAL(R.string.tajweed_rule_madd_natural, R.string.tajweed_rule_madd_natural_description),
    GHUNNAH(R.string.tajweed_rule_ghunnah, R.string.tajweed_rule_ghunnah_description),
    IKHFA(R.string.tajweed_rule_ikhfa, R.string.tajweed_rule_ikhfa_description),
    IKHFA_SHAFAWI(R.string.tajweed_rule_ikhfa_shafawi, R.string.tajweed_rule_ikhfa_shafawi_description),
    IDGHAM_WITH_GHUNNAH(R.string.tajweed_rule_idgham_ghunnah, R.string.tajweed_rule_idgham_ghunnah_description),
    IDGHAM_WITHOUT_GHUNNAH(R.string.tajweed_rule_idgham_no_ghunnah, R.string.tajweed_rule_idgham_no_ghunnah_description),
    IDGHAM_SHAFAWI(R.string.tajweed_rule_idgham_shafawi, R.string.tajweed_rule_idgham_shafawi_description),
    IQLAB(R.string.tajweed_rule_iqlab, R.string.tajweed_rule_iqlab_description),
    QALQALAH(R.string.tajweed_rule_qalqalah, R.string.tajweed_rule_qalqalah_description),
    /** Heavy letters. The Mushaf colours them; the List mode text doesn't mark them. */
    HEAVY_LETTERS(R.string.tajweed_rule_heavy_letters, R.string.tajweed_rule_heavy_letters_description),
    NOT_PRONOUNCED(R.string.tajweed_rule_not_pronounced, R.string.tajweed_rule_not_pronounced_description),
    ;

    /** The Mushaf colour the rule shares with other rows. */
    val swatch: TajweedSwatch
        get() = when (this) {
            MADD_NECESSARY -> TajweedSwatch.MADD_NECESSARY
            MADD_OBLIGATORY -> TajweedSwatch.MADD_OBLIGATORY
            MADD_PERMISSIBLE -> TajweedSwatch.MADD_PERMISSIBLE
            MADD_NATURAL -> TajweedSwatch.MADD_NATURAL
            GHUNNAH, IKHFA, IKHFA_SHAFAWI, IDGHAM_WITH_GHUNNAH, IDGHAM_SHAFAWI, IQLAB -> TajweedSwatch.GHUNNAH
            QALQALAH -> TajweedSwatch.QALQALAH
            HEAVY_LETTERS -> TajweedSwatch.HEAVY_LETTERS
            // The merged noon isn't heard, so it is grey as in the Mushaf.
            IDGHAM_WITHOUT_GHUNNAH, NOT_PRONOUNCED -> TajweedSwatch.NOT_PRONOUNCED
        }

    companion object {
        /** The rows for a key or guide; heavy letters only where they are coloured. */
        fun items(includingHeavyLetters: Boolean): List<TajweedLegendItem> =
            entries.filter { includingHeavyLetters || it != HEAVY_LETTERS }
    }
}

/** The colours of the Mushaf's tajweed key, one per group of rules, in the order the key lists them. */
enum class TajweedSwatch {
    MADD_NECESSARY,
    MADD_OBLIGATORY,
    MADD_PERMISSIBLE,
    MADD_NATURAL,
    GHUNNAH,
    QALQALAH,
    HEAVY_LETTERS,
    NOT_PRONOUNCED,
}

/**
 * An ayah from the `quran-tajweed` edition, split into runs of text that share one rule.
 *
 * The edition marks a rule as `[code[letters]`, where the code is a rule letter with an
 * optional `:id`, as in `[h:4[ٱ]`. Marks can nest, as in `[o[ُوٓ[s[اْ]]`, and the innermost
 * rule colours the letters. A bracket with no code, which a few ayahs have, only groups letters.
 */
data class TajweedText(val runs: List<Run>) {
    data class Run(val text: String, val rule: TajweedRule?)

    /** The ayah without its marks. */
    val plainText: String get() = runs.joinToString("") { it.text }

    /** A stretch of text in one colour; a null swatch is the text's own colour. */
    data class ColorRun(val text: String, val swatch: TajweedSwatch?)

    /**
     * The ayah as the Mushaf colours it.
     *
     * The edition marks the noon and meem rules across two letters: the noon, meem or tanween and
     * the letter after it. The Mushaf colours them apart, so this does too: the hidden noon or meem
     * of ikhfa is green; a noon or tanween merged by idgham or turned by iqlab is grey, and iqlab's
     * small meem green; the letter merged into is green when the merge is nasal, and otherwise
     * keeps the text's colour.
     */
    val colorRuns: List<ColorRun>
        get() {
            val result = ArrayList<ColorRun>()
            fun append(ch: Char, swatch: TajweedSwatch?) {
                val last = result.lastOrNull()
                if (last != null && last.swatch == swatch) {
                    result[result.lastIndex] = ColorRun(last.text + ch, swatch)
                } else {
                    result += ColorRun(ch.toString(), swatch)
                }
            }

            for (run in runs) {
                val rule = run.rule
                val pair = rule?.let { pairColors(it) }
                val target = run.text.indexOfLast { isLetter(it) }
                if (pair == null || target <= 0) {
                    val swatch = rule?.legendItem?.swatch
                    run.text.forEach { append(it, swatch) }
                    continue
                }
                run.text.forEachIndexed { index, ch ->
                    when {
                        index >= target -> append(ch, pair.target)
                        ch == SMALL_MEEM -> append(ch, TajweedSwatch.GHUNNAH)
                        ch in pair.carriers -> append(ch, pair.carrier)
                        else -> append(ch, null)
                    }
                }
            }
            return result
        }

    /** For a rule marked across two letters: which letters carry it, their colour, and the colour of the letter after them. */
    private class PairColors(val carriers: Set<Char>, val carrier: TajweedSwatch?, val target: TajweedSwatch?)

    companion object {
        const val EDITION_IDENTIFIER = "quran-tajweed"

        private const val NOON = '\u0646'
        private const val MEEM = '\u0645'
        private const val SMALL_MEEM = '\u06E2'
        /** Fathatan, dammatan, kasratan and their open forms. */
        private val TANWEEN = setOf('\u064B', '\u064C', '\u064D', '\u08F0', '\u08F1', '\u08F2')
        private val NOON_OR_TANWEEN = TANWEEN + NOON

        private fun pairColors(rule: TajweedRule): PairColors? = when (rule) {
            TajweedRule.IKHFA -> PairColors(NOON_OR_TANWEEN, TajweedSwatch.GHUNNAH, null)
            TajweedRule.IKHFA_SHAFAWI -> PairColors(setOf(MEEM), TajweedSwatch.GHUNNAH, null)
            TajweedRule.IDGHAM_WITH_GHUNNAH -> PairColors(NOON_OR_TANWEEN, TajweedSwatch.NOT_PRONOUNCED, TajweedSwatch.GHUNNAH)
            TajweedRule.IDGHAM_SHAFAWI -> PairColors(emptySet(), null, TajweedSwatch.GHUNNAH)
            TajweedRule.IDGHAM_WITHOUT_GHUNNAH -> PairColors(NOON_OR_TANWEEN, TajweedSwatch.NOT_PRONOUNCED, null)
            TajweedRule.IQLAB -> PairColors(NOON_OR_TANWEEN, TajweedSwatch.NOT_PRONOUNCED, null)
            else -> null
        }

        private fun isLetter(ch: Char): Boolean = Character.getType(ch) == Character.OTHER_LETTER.toInt()

        fun parse(markup: String): TajweedText {
            // Null entries are brackets without a rule; they only group letters.
            val open = ArrayList<TajweedRule?>()
            val runs = ArrayList<Run>()
            val current = StringBuilder()
            var currentRule: TajweedRule? = null

            fun flush() {
                if (current.isNotEmpty()) runs += Run(current.toString(), currentRule)
                current.clear()
            }

            fun append(ch: Char) {
                val rule = open.lastOrNull { it != null }
                if (rule != currentRule) {
                    flush()
                    currentRule = rule
                }
                current.append(ch)
            }

            var index = 0
            while (index < markup.length) {
                val ch = markup[index]
                when {
                    ch == '[' -> {
                        val head = ruleHead(markup, index + 1)
                        if (head != null) {
                            open += TajweedRule.fromCode(head.first)
                            index = head.second
                        } else {
                            open += null
                            index++
                        }
                    }
                    ch == ']' && open.isNotEmpty() -> {
                        open.removeAt(open.lastIndex)
                        index++
                    }
                    else -> {
                        append(ch)
                        index++
                    }
                }
            }
            flush()
            return TajweedText(runs)
        }

        /** Reads `x[` or `x:123[` from [start]: the rule letter and the index after the second bracket. */
        private fun ruleHead(markup: String, start: Int): Pair<Char, Int>? {
            val code = markup.getOrNull(start) ?: return null
            if (code !in 'a'..'z') return null
            var index = start + 1
            if (markup.getOrNull(index) == ':') {
                index++
                while (markup.getOrNull(index)?.let { it in '0'..'9' } == true) index++
            }
            if (markup.getOrNull(index) != '[') return null
            return code to index + 1
        }
    }
}
