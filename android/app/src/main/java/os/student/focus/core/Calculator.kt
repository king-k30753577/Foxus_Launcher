package os.student.focus.core

object Calculator {
    fun evaluate(raw: String): Double? {
        val expr = raw.trim().replace("×", "*").replace("÷", "/").replace(" ", "")
        if (expr.isEmpty() || !expr.all { it.isDigit() || it in "+-*/()." }) return null
        if (!expr.any { it.isDigit() }) return null
        return runCatching {
            val parser = Parser(expr)
            val value = parser.parseExpression()
            if (!parser.end() || value.isNaN() || value.isInfinite()) null else value
        }.getOrNull()
    }

    private class Parser(private val s: String) {
        private var i = 0
        fun end() = i >= s.length
        fun parseExpression(): Double {
            var value = parseTerm()
            while (true) {
                when (peek()) {
                    '+' -> { i++; value += parseTerm() }
                    '-' -> { i++; value -= parseTerm() }
                    else -> return value
                }
            }
        }
        private fun parseTerm(): Double {
            var value = parseFactor()
            while (true) {
                when (peek()) {
                    '*' -> { i++; value *= parseFactor() }
                    '/' -> {
                        i++
                        val d = parseFactor()
                        if (d == 0.0) error("div0")
                        value /= d
                    }
                    else -> return value
                }
            }
        }
        private fun parseFactor(): Double {
            if (peek() == '+') { i++; return parseFactor() }
            if (peek() == '-') { i++; return -parseFactor() }
            if (peek() == '(') {
                i++
                val v = parseExpression()
                if (peek() != ')') error("paren")
                i++
                return v
            }
            val start = i
            while (i < s.length && (s[i].isDigit() || s[i] == '.')) i++
            if (start == i) error("num")
            return s.substring(start, i).toDouble()
        }
        private fun peek(): Char? = if (i < s.length) s[i] else null
    }
}
