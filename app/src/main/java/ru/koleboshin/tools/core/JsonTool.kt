package ru.koleboshin.tools.core

sealed class JsonValue {
    data class Obj(val entries: List<Pair<String, JsonValue>>) : JsonValue()
    data class Arr(val items: List<JsonValue>) : JsonValue()
    data class Str(val value: String) : JsonValue()
    data class Num(val raw: String) : JsonValue()
    data class Bool(val value: Boolean) : JsonValue()
    object Null : JsonValue()
}

data class JsonStats(val keys: Int, val depth: Int, val chars: Int)

sealed interface JsonOutcome {
    data class Ok(val value: JsonValue, val stats: JsonStats) : JsonOutcome
    data class Err(val message: String, val line: Int, val column: Int) : JsonOutcome
}

private class JsonSyntaxError(val msg: String, val index: Int) : Exception(msg)

object JsonTool {

    fun parse(text: String): JsonOutcome {
        if (text.isBlank()) return JsonOutcome.Err("Пустой ввод", 1, 1)
        val parser = JsonParser(text)
        return try {
            val value = parser.parseDocument()
            JsonOutcome.Ok(value, JsonStats(parser.keyCount, parser.maxDepth, text.length))
        } catch (e: JsonSyntaxError) {
            val (line, col) = lineColumn(text, e.index)
            JsonOutcome.Err(e.msg, line, col)
        }
    }

    private fun lineColumn(text: String, index: Int): Pair<Int, Int> {
        var line = 1
        var col = 1
        val end = index.coerceIn(0, text.length)
        for (i in 0 until end) {
            if (text[i] == '\n') {
                line++
                col = 1
            } else {
                col++
            }
        }
        return line to col
    }

    fun format(value: JsonValue, indentUnit: String): String {
        val sb = StringBuilder()
        writePretty(value, sb, 0, indentUnit)
        return sb.toString()
    }

    fun minify(value: JsonValue): String {
        val sb = StringBuilder()
        writeCompact(value, sb)
        return sb.toString()
    }

    private fun writePretty(value: JsonValue, sb: StringBuilder, level: Int, unit: String) {
        when (value) {
            is JsonValue.Obj -> {
                if (value.entries.isEmpty()) {
                    sb.append("{}")
                    return
                }
                sb.append("{\n")
                value.entries.forEachIndexed { index, pair ->
                    sb.append(unit.repeat(level + 1)).append('"').append(escape(pair.first)).append("\": ")
                    writePretty(pair.second, sb, level + 1, unit)
                    if (index < value.entries.size - 1) sb.append(',')
                    sb.append('\n')
                }
                sb.append(unit.repeat(level)).append('}')
            }
            is JsonValue.Arr -> {
                if (value.items.isEmpty()) {
                    sb.append("[]")
                    return
                }
                sb.append("[\n")
                value.items.forEachIndexed { index, item ->
                    sb.append(unit.repeat(level + 1))
                    writePretty(item, sb, level + 1, unit)
                    if (index < value.items.size - 1) sb.append(',')
                    sb.append('\n')
                }
                sb.append(unit.repeat(level)).append(']')
            }
            is JsonValue.Str -> sb.append('"').append(escape(value.value)).append('"')
            is JsonValue.Num -> sb.append(value.raw)
            is JsonValue.Bool -> sb.append(if (value.value) "true" else "false")
            JsonValue.Null -> sb.append("null")
        }
    }

    private fun writeCompact(value: JsonValue, sb: StringBuilder) {
        when (value) {
            is JsonValue.Obj -> {
                sb.append('{')
                value.entries.forEachIndexed { index, pair ->
                    if (index > 0) sb.append(',')
                    sb.append('"').append(escape(pair.first)).append("\":")
                    writeCompact(pair.second, sb)
                }
                sb.append('}')
            }
            is JsonValue.Arr -> {
                sb.append('[')
                value.items.forEachIndexed { index, item ->
                    if (index > 0) sb.append(',')
                    writeCompact(item, sb)
                }
                sb.append(']')
            }
            is JsonValue.Str -> sb.append('"').append(escape(value.value)).append('"')
            is JsonValue.Num -> sb.append(value.raw)
            is JsonValue.Bool -> sb.append(if (value.value) "true" else "false")
            JsonValue.Null -> sb.append("null")
        }
    }

    private fun escape(value: String): String {
        val sb = StringBuilder(value.length + 8)
        for (c in value) {
            when (c) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                else -> if (c < ' ') sb.append("\\u").append(String.format("%04x", c.code)) else sb.append(c)
            }
        }
        return sb.toString()
    }
}

private class JsonParser(private val src: String) {
    private var pos = 0
    var keyCount = 0
        private set
    var maxDepth = 0
        private set

    fun parseDocument(): JsonValue {
        skipWhitespace()
        val value = parseValue(0)
        skipWhitespace()
        if (pos < src.length) fail("Лишние символы после JSON")
        return value
    }

    private fun fail(message: String): Nothing = throw JsonSyntaxError(message, pos)

    private fun skipWhitespace() {
        while (pos < src.length) {
            when (src[pos]) {
                ' ', '\t', '\n', '\r' -> pos++
                else -> return
            }
        }
    }

    private fun parseValue(depth: Int): JsonValue {
        if (depth > MAX_DEPTH) fail("Слишком глубокая вложенность")
        skipWhitespace()
        if (pos >= src.length) fail("Неожиданный конец JSON")
        return when (val c = src[pos]) {
            '{' -> parseObject(depth)
            '[' -> parseArray(depth)
            '"' -> JsonValue.Str(parseString())
            '-', in '0'..'9' -> JsonValue.Num(parseNumber())
            't' -> {
                expectLiteral("true")
                JsonValue.Bool(true)
            }
            'f' -> {
                expectLiteral("false")
                JsonValue.Bool(false)
            }
            'n' -> {
                expectLiteral("null")
                JsonValue.Null
            }
            else -> fail("Неожиданный символ '$c'")
        }
    }

    private fun parseObject(depth: Int): JsonValue {
        val newDepth = depth + 1
        if (newDepth > MAX_DEPTH) fail("Слишком глубокая вложенность")
        if (newDepth > maxDepth) maxDepth = newDepth
        pos++
        skipWhitespace()
        val entries = ArrayList<Pair<String, JsonValue>>()
        if (pos < src.length && src[pos] == '}') {
            pos++
            return JsonValue.Obj(entries)
        }
        while (true) {
            skipWhitespace()
            if (pos >= src.length) fail("Неожиданный конец JSON: ожидался ключ")
            if (src[pos] != '"') fail("Ожидалась строка (ключ)")
            val key = parseString()
            skipWhitespace()
            if (pos >= src.length || src[pos] != ':') fail("Ожидалось ':' после ключа")
            pos++
            val value = parseValue(newDepth)
            entries.add(key to value)
            keyCount++
            skipWhitespace()
            if (pos >= src.length) fail("Неожиданный конец JSON: ожидалась ',' или '}'")
            when (src[pos]) {
                ',' -> pos++
                '}' -> {
                    pos++
                    return JsonValue.Obj(entries)
                }
                else -> fail("Ожидалась ',' или '}'")
            }
        }
    }

    private fun parseArray(depth: Int): JsonValue {
        val newDepth = depth + 1
        if (newDepth > MAX_DEPTH) fail("Слишком глубокая вложенность")
        if (newDepth > maxDepth) maxDepth = newDepth
        pos++
        skipWhitespace()
        val items = ArrayList<JsonValue>()
        if (pos < src.length && src[pos] == ']') {
            pos++
            return JsonValue.Arr(items)
        }
        while (true) {
            val value = parseValue(newDepth)
            items.add(value)
            skipWhitespace()
            if (pos >= src.length) fail("Неожиданный конец JSON: ожидалась ',' или ']'")
            when (src[pos]) {
                ',' -> pos++
                ']' -> {
                    pos++
                    return JsonValue.Arr(items)
                }
                else -> fail("Ожидалась ',' или ']'")
            }
        }
    }

    private fun parseString(): String {
        pos++
        val sb = StringBuilder()
        while (true) {
            if (pos >= src.length) fail("Незакрытая строка")
            val c = src[pos]
            when {
                c == '"' -> {
                    pos++
                    return sb.toString()
                }
                c == '\\' -> {
                    pos++
                    if (pos >= src.length) fail("Незакрытая escape-последовательность")
                    when (val e = src[pos]) {
                        '"' -> {
                            sb.append('"')
                            pos++
                        }
                        '\\' -> {
                            sb.append('\\')
                            pos++
                        }
                        '/' -> {
                            sb.append('/')
                            pos++
                        }
                        'b' -> {
                            sb.append('\b')
                            pos++
                        }
                        'f' -> {
                            sb.append('\u000C')
                            pos++
                        }
                        'n' -> {
                            sb.append('\n')
                            pos++
                        }
                        'r' -> {
                            sb.append('\r')
                            pos++
                        }
                        't' -> {
                            sb.append('\t')
                            pos++
                        }
                        'u' -> {
                            pos++
                            if (pos + 4 > src.length) fail("Неполный \\uXXXX-код")
                            var code = 0
                            for (i in 0 until 4) {
                                val d = src[pos + i]
                                val v = when (d) {
                                    in '0'..'9' -> d - '0'
                                    in 'a'..'f' -> d - 'a' + 10
                                    in 'A'..'F' -> d - 'A' + 10
                                    else -> fail("Некорректный \\uXXXX-код")
                                }
                                code = code * 16 + v
                            }
                            sb.append(code.toChar())
                            pos += 4
                        }
                        else -> fail("Некорректная escape-последовательность '\\$e'")
                    }
                }
                c < ' ' -> fail("Управляющий символ в строке")
                else -> {
                    sb.append(c)
                    pos++
                }
            }
        }
    }

    private fun parseNumber(): String {
        val start = pos
        if (src[pos] == '-') pos++
        if (pos >= src.length) fail("Неожиданный конец числа")
        if (src[pos] == '0') {
            pos++
            if (pos < src.length && src[pos] in '0'..'9') fail("Ведущий ноль в числе")
        } else if (src[pos] in '1'..'9') {
            pos++
            while (pos < src.length && src[pos] in '0'..'9') pos++
        } else {
            fail("Некорректное число")
        }
        if (pos < src.length && src[pos] == '.') {
            pos++
            if (pos >= src.length || src[pos] !in '0'..'9') fail("Ожидались цифры после точки")
            while (pos < src.length && src[pos] in '0'..'9') pos++
        }
        if (pos < src.length && (src[pos] == 'e' || src[pos] == 'E')) {
            pos++
            if (pos < src.length && (src[pos] == '+' || src[pos] == '-')) pos++
            if (pos >= src.length || src[pos] !in '0'..'9') fail("Ожидались цифры в экспоненте")
            while (pos < src.length && src[pos] in '0'..'9') pos++
        }
        return src.substring(start, pos)
    }

    private fun expectLiteral(literal: String) {
        if (!src.startsWith(literal, pos)) fail("Ожидалось '$literal'")
        pos += literal.length
    }

    companion object {
        private const val MAX_DEPTH = 250
    }
}
