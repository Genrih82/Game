package com.learnlock.app.ui.feedback

import kotlin.random.Random

/** Единый каталог текста для экрана, синтезатора и проверки встроенной мужской озвучки. */
internal object AnswerPhrases {
    val praise = listOf(
        "Верно!", "Отлично!", "Молодец!", "Великолепно!", "Так держать!",
        "Супер!", "Замечательно!", "Прекрасно!", "Умница!", "Получилось!",
        "Верно! Так держать!", "Отлично! Молодец!", "Супер! Всё верно!",
        "Молодец! Продолжай!", "Замечательно! Так держать!", "Ты отлично справляешься!"
    )
    val support = listOf(
        "Неверно. Попробуй ещё раз!", "Не расстраивайся — всё получится!",
        "Попробуй ещё раз. Ты сможешь!",
        "Ошибаться можно. Попробуй ещё!", "Не сдавайся — у тебя получится!",
        "Ничего страшного! Попробуем ещё раз.", "Подумай ещё. Ты справишься!",
        "Попробуй ещё раз — я в тебя верю!", "Не расстраивайся! Продолжай пробовать.",
        "Неверно. Не сдавайся!", "У тебя всё получится. Попробуй ещё!",
        "Давай попробуем ещё раз!", "Немного терпения — и всё получится!"
    )
    const val preview = "Молодец! Так держать! Не расстраивайся, у тебя всё получится!"
}

/** Фразы принадлежат экрану ответа; их текст не определяет правильность или анимацию. */
internal class AnswerEncouragement(private val random: Random = Random.Default) {
    private var lastPraise: String? = null
    private var lastSupport: String? = null

    /** В каждой группе исключаем предыдущую фразу, чтобы похвала и поддержка менялись. */
    fun next(correct: Boolean): String {
        val pool = if (correct) AnswerPhrases.praise else AnswerPhrases.support
        val previous = if (correct) lastPraise else lastSupport
        val text = pool.filterNot { it == previous }.random(random)
        if (correct) lastPraise = text else lastSupport = text
        return text
    }
}
