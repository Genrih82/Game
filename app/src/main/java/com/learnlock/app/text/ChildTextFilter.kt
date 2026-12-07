package com.learnlock.app.text

import java.text.Normalizer
import java.util.Locale

/**
 * Локальный словарный фильтр для всех полей со свободным текстом.
 * Удаляет слово целиком, сохраняя остальной текст, пробелы и пунктуацию.
 * Нормализация нужна только для проверки: разрешённый текст не изменяется.
 */
object ChildTextFilter {
    private val words = Regex("[\\p{L}\\p{M}\\p{N}\\p{Cf}]+")
    private val marks = Regex("[\\p{M}\\p{Cf}]+")
    private const val prefixes = "(?:вы|за|на|по|до|от|при|про|пере|раз|рас|под|с|об|у|в|не|недо|вз)?"
    private val russian = Regex(
        listOf(
            "${prefixes}[ъь]?еб[а-я]*",
            "${prefixes}п[ие]зд[а-я]*",
            "(?:на|по|ни|не|за|до|от|при|с|о|а|в|раз|рас|вы|пере)?ху[йеяию][а-я]*",
            "(?:про|за|вы|с|у)?бляд[а-я]*", "бля(?:ть|т)?",
            "сук(?:а|и|у|е|ой|ою|ам|ами|ах|ин[а-я]*)", "суч(?:к|ар|он|ен)[а-я]*",
            "г[ао]ндон[а-я]*", "залуп[а-я]*", "муд(?:ак|ач|ил|озвон)[а-я]*",
            "пид(?:ор|ар|ерас)[а-я]*", "педик(?:а|и|у|ом|е|ов|ам|ами|ах)?",
            "(?:по|за|на|вы|от|про|пере|при)?дроч[а-я]*",
            "(?:на|по|до|ни|не|за|о|а|при)?хер(?:а|у|ом|е|ы|ов|н[яюеиь][а-я]*|о[вн][а-я]*)?",
            "жоп[а-я]*", "говн[а-я]*", "дерьм[а-я]*", "(?:за|на|по|обо|про|вы)?сра(?:ть|л[а-я]*|н[а-я]*)"
        ).joinToString("|", "(?:", ")")
    )
    private val english = Regex(
        "(?:fuck(?:s|ed|er|ers|ing|off)?|motherfuck[a-z]*|shit(?:s|ty|ting|ted|head|heads)?|bullshit|" +
            "bitch(?:es|y|ing)?|asshole(?:s)?|bastard(?:s)?|cunt(?:s)?|dick(?:s|head|heads)?|" +
            "cock(?:s|sucker|suckers)?|pussy|pussies|wanker(?:s)?)"
    )
    private val transliterated = Regex(
        "(?:(?:na|po|za|ot|vy|pro|pere)?(?:khuy|huy|hui|huya|pizd|yeb|ebat)[a-z]*|" +
            "blya(?:d|t|di|dy|dina)?|suk[aiu]|mudak(?:i|a|ov)?|pidor[a-z]*)"
    )

    // Короткие фрагменты и горизонтальные пробелы: распознаются «с у к а» и «су ка».
    private const val fragment = """[\p{L}\p{N}][\p{M}\p{Cf}]*(?:[\p{L}\p{N}][\p{M}\p{Cf}]*){0,2}"""
    private val spacedWords = Regex(
        """(?<![\p{L}\p{M}\p{N}])(?:$fragment[\p{Zs}\t]+)+$fragment(?![\p{L}\p{M}\p{N}])"""
    )
    private val fragmentsPattern = Regex(fragment)
    private val allowedWords = setOf(
        "а", "в", "и", "к", "о", "с", "у", "я", "a", "i",
        "это", "как", "не", "да", "но", "на", "по", "за", "от", "до", "из", "без", "про", "для"
    )

    fun clean(text: String): String {
        val unspaced = spacedWords.replace(text) { cleanSpacedWord(it.value) }
        return words.replace(unspaced) { match -> if (isForbidden(match.value)) "" else match.value }
    }

    private fun cleanSpacedWord(text: String): String {
        val parts = fragmentsPattern.findAll(text).map { it.value }.toList()
        if (isForbidden(parts.joinToString(""))) return ""
        // Несколько ругательств могут идти подряд с союзами «а», «и» между ними.
        // Разбираем всю цепочку, чтобы не вырезать часть обычного слова (например, «с т р а х у й»).
        val possible = BooleanArray(parts.size + 1)
        val next = IntArray(parts.size) { -1 }
        val removed = BooleanArray(parts.size)
        possible[parts.size] = true
        for (start in parts.indices.reversed()) {
            val joined = StringBuilder()
            for (end in start until minOf(parts.size, start + 40)) {
                joined.append(parts[end])
                if (possible[end + 1] && isForbidden(joined.toString())) {
                    possible[start] = true
                    next[start] = end + 1
                    removed[start] = true
                }
            }
            val part = parts[start].lowercase(Locale.ROOT)
            if (!possible[start] && possible[start + 1] &&
                (part in allowedWords || part.all(Char::isDigit))) {
                possible[start] = true
                next[start] = start + 1
            }
        }
        if (!possible[0]) return text
        var index = 0
        var changed = false
        val kept = mutableListOf<String>()
        while (index < parts.size) {
            if (removed[index]) changed = true else kept += parts[index]
            index = next[index]
        }
        return if (changed) kept.joinToString(" ") else text
    }

    private fun isForbidden(word: String): Boolean {
        // NFC оставляет й буквой й; отдельно удаляются добавленные ударения и другие метки.
        val lower = marks.replace(Normalizer.normalize(word.lowercase(Locale.ROOT), Normalizer.Form.NFC), "").trim { it.isDigit() }
        val latin = lower.map { char ->
            when (char) { '0' -> 'o'; '1' -> 'i'; '3' -> 'e'; '4' -> 'a'; '5' -> 's'; '7' -> 't'; else -> char }
        }.joinToString("")
        if (english.matches(latin) || transliterated.matches(latin)) return true
        // Частые подмены русских букв похожими латинскими символами и цифрами.
        val cyrillic = lower.map { char ->
            when (char) {
                'ё', 'e' -> 'е'; 'a' -> 'а'; 'c' -> 'с'; 'o', '0' -> 'о'; 'p' -> 'р'
                'x' -> 'х'; 'y' -> 'у'; 'k' -> 'к'; 'm' -> 'м'; 't' -> 'т'; 'h' -> 'н'
                'b' -> 'в'; '3' -> 'з'; '4' -> 'ч'; '6' -> 'б'; '9' -> 'я'; else -> char
            }
        }.joinToString("")
        return russian.matches(cyrillic)
    }
}
