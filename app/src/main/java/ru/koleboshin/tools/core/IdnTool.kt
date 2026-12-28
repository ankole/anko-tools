package ru.koleboshin.tools.core

import java.net.IDN

object IdnTool {
    data class Result(val ok: Boolean, val value: String = "", val error: String = "")

    private fun clean(input: String): String {
        var value = input.trim()
        value = value.replace(Regex("^https?://", RegexOption.IGNORE_CASE), "")
        value = value.substringBefore('/').substringBefore('?').substringBefore('#')
        value = value.trimEnd('.')
        return value
    }

    fun toAscii(input: String): Result {
        val value = clean(input)
        if (value.isEmpty()) return Result(false, error = "Введите домен")
        if (value.any { it.isWhitespace() }) return Result(false, error = "Домен не должен содержать пробелы")
        return try {
            Result(true, IDN.toASCII(value, IDN.ALLOW_UNASSIGNED))
        } catch (e: Exception) {
            Result(false, error = "Не удалось преобразовать: ${e.message ?: "некорректный домен"}")
        }
    }

    fun toUnicode(input: String): Result {
        val value = clean(input)
        if (value.isEmpty()) return Result(false, error = "Введите домен")
        if (value.any { it.isWhitespace() }) return Result(false, error = "Домен не должен содержать пробелы")
        return try {
            Result(true, IDN.toUnicode(value, IDN.ALLOW_UNASSIGNED))
        } catch (e: Exception) {
            Result(false, error = "Не удалось преобразовать: ${e.message ?: "некорректный домен"}")
        }
    }
}
