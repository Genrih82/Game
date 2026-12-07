package com.learnlock.app.data

import com.learnlock.app.text.ChildTextFilter

/** Единые правила ввода и сохранения клички, включая вставку из буфера. */
object PetNames {
    fun clean(raw: String): String = ChildTextFilter.clean(raw.filter { it.isLetter() || it == ' ' })
        .trimStart().replace(Regex(" {2,}"), " ").take(24)
        .replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }

    fun valid(name: String): Boolean = name.trim().isEmpty() || name.trim().length in 2..24
}
