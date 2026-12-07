package com.learnlock.app.ui.feedback

import kotlin.random.Random

/** Фразы принадлежат экрану ответа; их текст не определяет правильность или анимацию. */
internal class AnswerEncouragement(private val random: Random = Random.Default) {
    private var lastPraise: String? = null
    private var lastSupport: String? = null

    private val praise = listOf(
        "Верно!", "Отлично!", "Молодец!", "Великолепно!", "Так держать!",
        "Супер!", "Замечательно!", "Прекрасно!", "Умница!", "Получилось!",
        "Верно! Так держать!", "Отлично! Молодец!", "Супер! Всё верно!",
        "Молодец! Продолжай!", "Замечательно! Так держать!", "Ты отлично справляешься!"
    )
    private val support = listOf(
        "Неверно. Попробуй ещё раз!", "Не расстраивайся — всё получится!",
        "Попробуй ещё раз. Ты сможешь!", "Не спеши, подумай ещё немного.",
        "Ошибаться можно. Попробуй ещё!", "Не сдавайся — у тебя получится!",
        "Ничего страшного! Попробуем ещё раз.", "Подумай ещё. Ты справишься!",
        "Попробуй ещё раз — я в тебя верю!", "Не расстраивайся! Продолжай пробовать.",
        "Неверно. Не сдавайся!", "У тебя всё получится. Попробуй ещё!",
        "Давай попробуем ещё раз!", "Немного терпения — и всё получится!"
    )

    /** В каждой группе исключаем предыдущую фразу, чтобы похвала и поддержка менялись. */
    fun next(correct: Boolean): String {
        val pool = if (correct) praise else support
        val previous = if (correct) lastPraise else lastSupport
        val text = pool.filterNot { it == previous }.random(random)
        if (correct) lastPraise = text else lastSupport = text
        return text
    }
}
