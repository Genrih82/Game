package com.learnlock.app.text

import org.junit.Assert.assertEquals
import org.junit.Test

class ChildTextFilterTest {
    @Test fun removesRussianWordsWithCaseAndInflections() {
        listOf("ХУЙ", "блядь", "блять", "пиздец", "сука", "мудаки", "ебать", "ёбаный", "нахуя", "подъебал")
            .forEach { assertEquals(it, "", ChildTextFilter.clean(it)) }
    }

    @Test fun preservesOtherWordsPunctuationAndWhitespace() {
        assertEquals("Привет, !\nИдея  хорошая.", ChildTextFilter.clean("Привет, сука!\nИдея блядь хорошая."))
        assertEquals(" Анна Мария ", ChildTextFilter.clean(" Анна Мария "))
    }

    @Test fun doesNotRemoveInnocentWordsContainingSimilarLetters() {
        val text = "Семён Любляна корабля рубля употреблять оскорблять страхуй подстрахуй мандарин мандат педикюр хулиган мудрец Херсон учеба хлеб Scunthorpe cocktail assignment"
        assertEquals(text, ChildTextFilter.clean(text))
    }

    @Test fun removesEnglishAndCommonTransliteration() {
        listOf("FUCK", "fucking", "shit", "bitch", "asshole", "blyat", "nahuy", "pizda", "suka")
            .forEach { assertEquals(it, "", ChildTextFilter.clean(it)) }
    }

    @Test fun recognizesMixedLettersLeetAndAccents() {
        listOf("хyй", "eбaть", "бл9ть", "sh1t", "b1tch", "хуй123", "х\u200Bуй", "бля\u0301дь")
            .forEach { assertEquals(it, "", ChildTextFilter.clean(it)) }
    }

    @Test fun allowsNumbersTaskAnswersAndOrdinaryEmail() {
        listOf("", " ", "2 + 2 = 4", "-12,5", "ёжик", "Anna", "parent@example.com", "мама мыла раму")
            .forEach { assertEquals(it, it, ChildTextFilter.clean(it)) }
    }

    @Test fun repeatedCleaningDoesNotChangeAlreadyCleanText() {
        val text = ChildTextFilter.clean("Текст хуй и shit здесь")
        assertEquals(text, ChildTextFilter.clean(text))
    }
    @Test fun removesProfanityWrittenAsSeparateLetters() {
        listOf("с у к а", "б л я д ь", "Х У Й", "b i t c h", "c y k a", "с  у   к    а")
            .forEach { assertEquals(it, "", ChildTextFilter.clean(it)) }
    }

    @Test fun recognizesTabsAndUnicodeSpacesBetweenLetters() {
        listOf("с\tу\tк\tа", "с\u00a0у\u2009к\u202fа")
            .forEach { assertEquals(it, "", ChildTextFilter.clean(it)) }
    }

    @Test fun removesSeveralSpacedWordsAndPreservesSurroundingText() {
        assertEquals("Привет, !", ChildTextFilter.clean("Привет, с у к а!"))
        assertEquals("и", ChildTextFilter.clean("с у к а и х у й"))
    }

    @Test fun doesNotRemoveSpelledOutOrdinaryWordsOrJoinAcrossLines() {
        listOf("с т р а х у й", "п е д и к ю р", "С У К А Ч Е В", "я и ты", "а  и", "с у\nк а")
            .forEach { assertEquals(it, it, ChildTextFilter.clean(it)) }
    }

    @Test fun removesWordsSplitIntoSeveralShortFragments() {
        listOf("су ка", "с ука", "сук а", "б ля дь", "fu ck", "b it ch")
            .forEach { assertEquals(it, "", ChildTextFilter.clean(it)) }
        assertEquals("Это", ChildTextFilter.clean("Это су ка"))
        assertEquals("ко раб ля", ChildTextFilter.clean("ко раб ля"))
    }

}
