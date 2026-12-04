package com.ninetyninevca.ezcat.ui.components

/**
 * Turns the LaTeX found in the question bank (\frac, \sqrt, \leq, x^{2} …) into readable
 * Unicode maths, so questions show "√(x+1) ≤ 3/4" instead of "\(\sqrt{x+1} \leq \frac{3}{4}\)".
 * Covers every command that appears in cat_questions.db; unknown commands lose their backslash.
 */
object MathText {

    private val symbols = mapOf(
        "pi" to "π", "leq" to "≤", "le" to "≤", "geq" to "≥", "ge" to "≥", "times" to "×", "cdot" to "·",
        "div" to "÷", "neq" to "≠", "ne" to "≠", "angle" to "∠", "alpha" to "α", "beta" to "β", "gamma" to "γ",
        "theta" to "θ", "phi" to "φ", "epsilon" to "ε", "lambda" to "λ", "mu" to "μ", "sigma" to "σ",
        "Delta" to "Δ", "triangle" to "△", "circ" to "°", "infty" to "∞", "cup" to "∪", "cap" to "∩",
        "approx" to "≈", "ldots" to "…", "cdots" to "⋯", "dots" to "…", "sum" to "Σ", "prod" to "Π", "mid" to "|",
        "Rightarrow" to "⇒", "Leftrightarrow" to "⇔", "rightarrow" to "→", "longrightarrow" to "⟶", "to" to "→",
        "therefore" to "∴", "because" to "∵", "lt" to "<", "gt" to ">", "surd" to "√", "pm" to "±", "mp" to "∓",
        "in" to "∈", "notin" to "∉", "subset" to "⊂", "subseteq" to "⊆", "emptyset" to "∅", "perp" to "⊥",
        "parallel" to "∥", "sim" to "~", "equiv" to "≡", "propto" to "∝", "degree" to "°",
        "log" to "log", "ln" to "ln", "sin" to "sin", "cos" to "cos", "tan" to "tan", "min" to "min", "max" to "max",
        "left" to "", "right" to "", "rm" to "", "displaystyle" to "", "limits" to "", "quad" to "  ", "qquad" to "   ",
        "%" to "%", "$" to "$", "{" to "{", "}" to "}", "," to " ", ";" to " ", "!" to "", ":" to " ", " " to " ",
    )

    private val sup = mapOf(
        '0' to '⁰', '1' to '¹', '2' to '²', '3' to '³', '4' to '⁴', '5' to '⁵', '6' to '⁶', '7' to '⁷', '8' to '⁸',
        '9' to '⁹', '+' to '⁺', '-' to '⁻', '=' to '⁼', '(' to '⁽', ')' to '⁾', 'n' to 'ⁿ', 'i' to 'ⁱ', 'x' to 'ˣ',
        'y' to 'ʸ', 'k' to 'ᵏ', 'm' to 'ᵐ', 'r' to 'ʳ', 'a' to 'ᵃ', 'b' to 'ᵇ', 'c' to 'ᶜ', 'p' to 'ᵖ', 't' to 'ᵗ',
    )
    private val sub = mapOf(
        '0' to '₀', '1' to '₁', '2' to '₂', '3' to '₃', '4' to '₄', '5' to '₅', '6' to '₆', '7' to '₇', '8' to '₈',
        '9' to '₉', '+' to '₊', '-' to '₋', '=' to '₌', '(' to '₍', ')' to '₎', 'n' to 'ₙ', 'i' to 'ᵢ', 'x' to 'ₓ',
        'k' to 'ₖ', 'm' to 'ₘ', 'r' to 'ᵣ', 'a' to 'ₐ', 'e' to 'ₑ', 'o' to 'ₒ', 'p' to 'ₚ', 't' to 'ₜ',
    )

    fun pretty(src: String): String {
        if (!src.contains('\\') && !src.contains('^') && !src.contains('$')) return src
        val stripped = src
            .replace("\\(", "").replace("\\)", "").replace("\\[", "").replace("\\]", "")
            .replace("$$", "").replace(Regex("(?<!\\\\)\\$"), "")
        return Parser(stripped).parse(untilBrace = false)
            .replace(Regex("[ \\t]{2,}"), " ")
    }

    private class Parser(val s: String) {
        var i = 0

        fun parse(untilBrace: Boolean): String {
            val out = StringBuilder()
            while (i < s.length) {
                val c = s[i]
                when {
                    c == '}' && untilBrace -> { i++; return out.toString() }
                    c == '{' -> { i++; out.append(parse(untilBrace = true)) }
                    c == '}' -> i++
                    c == '^' -> { i++; out.append(script(readArg(), sup, "^")) }
                    c == '_' && i + 1 < s.length && (s[i + 1] == '{' || s[i + 1].isLetterOrDigit()) && out.isNotEmpty() && !out.last().isWhitespace() -> {
                        i++; out.append(script(readArg(), sub, "_"))
                    }
                    c == '\\' -> out.append(command())
                    else -> { out.append(c); i++ }
                }
            }
            return out.toString()
        }

        /** Reads one argument: a {group} or a single token. */
        fun readArg(): String {
            while (i < s.length && s[i] == ' ') i++
            if (i >= s.length) return ""
            return when (s[i]) {
                '{' -> { i++; parse(untilBrace = true) }
                '\\' -> command()
                else -> s[i++].toString()
            }
        }

        fun command(): String {
            i++ // backslash
            if (i >= s.length) return ""
            val start = i
            if (s[i].isLetter()) {
                while (i < s.length && s[i].isLetter()) i++
            } else i++
            val name = s.substring(start, i)
            return when (name) {
                "frac", "dfrac", "tfrac", "cfrac" -> {
                    val num = readArg().trim(); val den = readArg().trim()
                    "${group(num)}/${group(den)}"
                }
                "sqrt" -> {
                    var index = ""
                    if (i < s.length && s[i] == '[') {
                        val end = s.indexOf(']', i)
                        if (end > i) { index = s.substring(i + 1, end); i = end + 1 }
                    }
                    val body = readArg().trim()
                    (if (index.isNotEmpty()) script(index, sup, "") else "") + "√" + group(body)
                }
                "text", "mathrm", "textbf", "mathbf", "operatorname", "textit", "mbox" -> readArg()
                "overline", "bar" -> readArg().map { "$it̅" }.joinToString("")
                "n" -> if (i < s.length && s[i].isLetter()) "\\n" else "\n"
                "r", "t" -> " "
                else -> symbols[name] ?: name
            }
        }

        fun group(x: String): String {
            // Bare only for a single symbol or a plain number; "2y" stays "(2y)" so 1/(2y) is unambiguous.
            val simple = x.length <= 1 || x.all { it.isDigit() || it == '.' } || (x.startsWith("√") && !x.contains(' '))
            return if (simple) x else "($x)"
        }

        fun script(x: String, map: Map<Char, Char>, fallback: String): String {
            val t = x.trim()
            if (t.isNotEmpty() && t.all { map.containsKey(it) }) return t.map { map.getValue(it) }.joinToString("")
            return if (t.length == 1) "$fallback$t" else "$fallback($t)"
        }
    }
}
