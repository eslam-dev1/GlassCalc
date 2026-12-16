package com.example.calculator

import java.math.BigDecimal

/**
 * Converts natural spoken English math transcripts (including Android SpeechRecognizer
 * formatted outputs like "25 * 4" or "twenty five times four") into clean GlassCalc expressions.
 */
object SpokenMathParser {

  private val SMALL_NUMBERS =
    mapOf(
      "zero" to 0L,
      "one" to 1L,
      "two" to 2L,
      "three" to 3L,
      "four" to 4L,
      "five" to 5L,
      "six" to 6L,
      "seven" to 7L,
      "eight" to 8L,
      "nine" to 9L,
      "ten" to 10L,
      "eleven" to 11L,
      "twelve" to 12L,
      "thirteen" to 13L,
      "fourteen" to 14L,
      "fifteen" to 15L,
      "sixteen" to 16L,
      "seventeen" to 17L,
      "eighteen" to 18L,
      "nineteen" to 19L,
    )

  private val TENS_NUMBERS =
    mapOf(
      "twenty" to 20L,
      "thirty" to 30L,
      "forty" to 40L,
      "fifty" to 50L,
      "sixty" to 60L,
      "seventy" to 70L,
      "eighty" to 80L,
      "ninety" to 90L,
    )

  private val SCALE_NUMBERS =
    mapOf(
      "hundred" to 100L,
      "thousand" to 1_000L,
      "million" to 1_000_000L,
      "billion" to 1_000_000_000L,
    )

  fun parse(transcript: String, allowVariableX: Boolean = false): String {
    if (transcript.isBlank()) return ""

    var normalized = transcript.lowercase().trim()

    // Normalize common multi-word phrases before tokenizing
    val phraseReplacements =
      listOf(
        "what is" to " ",
        "what's" to " ",
        "calculate" to " ",
        "compute" to " ",
        "evaluate" to " ",
        "equals to" to " ",
        "equal to" to " ",
        "equals" to " ",
        "please" to " ",
        "multiplied by" to " × ",
        "multiply by" to " × ",
        "divided by" to " ÷ ",
        "divide by" to " ÷ ",
        "to the power of" to " ^ ",
        "to the power" to " ^ ",
        "raised to the power of" to " ^ ",
        "raised to" to " ^ ",
        "open parenthesis" to " ( ",
        "open parentheses" to " ( ",
        "left parenthesis" to " ( ",
        "open bracket" to " ( ",
        "close parenthesis" to " ) ",
        "close parentheses" to " ) ",
        "right parenthesis" to " ) ",
        "close bracket" to " ) ",
        "inverse sine of" to " asin( ",
        "inverse sine" to " asin( ",
        "arc sine of" to " asin( ",
        "arcsine of" to " asin( ",
        "arcsin of" to " asin( ",
        "arcsin" to " asin( ",
        "inverse cosine of" to " acos( ",
        "inverse cosine" to " acos( ",
        "arc cosine of" to " acos( ",
        "arccosine of" to " acos( ",
        "arccos of" to " acos( ",
        "arccos" to " acos( ",
        "inverse tangent of" to " atan( ",
        "inverse tangent" to " atan( ",
        "arc tangent of" to " atan( ",
        "arctangent of" to " atan( ",
        "arctan of" to " atan( ",
        "arctan" to " atan( ",
        "square root of" to " sqrt( ",
        "square root" to " sqrt( ",
        "root of" to " sqrt( ",
        "natural logarithm of" to " ln( ",
        "natural log of" to " ln( ",
        "natural log" to " ln( ",
        "logarithm of" to " log( ",
        "log base 10 of" to " log( ",
        "log of" to " log( ",
        "absolute value of" to " abs( ",
        "abs of" to " abs( ",
        "sine of" to " sin( ",
        "sin of" to " sin( ",
        "cosine of" to " cos( ",
        "cos of" to " cos( ",
        "tangent of" to " tan( ",
        "tan of" to " tan( ",
      )

    for ((phrase, replacement) in phraseReplacements) {
      normalized = Regex("""\b${Regex.escape(phrase)}\b""").replace(normalized, replacement)
    }

    // Separate attached operators/parentheses/symbols into tokens
    val spaced =
      normalized
        .replace("(", " ( ")
        .replace(")", " ) ")
        .replace("+", " + ")
        .replace("−", " - ")
        .replace("-", " - ")
        .replace("×", " × ")
        .replace("*", " × ")
        .replace("÷", " ÷ ")
        .replace("/", " ÷ ")
        .replace("^", " ^ ")
        .replace("!", " ! ")
        .replace("%", " percent ")
        .replace("π", " π ")
        .replace(",", "")

    // Re-join function name tokens like "sin (" -> "sin("
    val rawTokens = spaced.trim().split(Regex("""\s+""")).filter { it.isNotEmpty() }
    val tokens = mutableListOf<String>()
    var idx = 0
    while (idx < rawTokens.size) {
      val tok = rawTokens[idx]
      if (
        tok in listOf("sin", "cos", "tan", "asin", "acos", "atan", "log", "ln", "sqrt", "abs") &&
          idx + 1 < rawTokens.size &&
          rawTokens[idx + 1] == "("
      ) {
        tokens.add("$tok(")
        idx += 2
      } else {
        tokens.add(tok)
        idx++
      }
    }

    val out = StringBuilder()
    // Track how many implicit function parentheses are open so binary ops close them naturally
    var implicitFuncParenDepth = 0
    var explicitParenDepth = 0
    var i = 0

    fun closeImplicitFuncsIfNeeded() {
      while (implicitFuncParenDepth > 0) {
        out.append(')')
        implicitFuncParenDepth--
      }
    }

    fun appendBinaryOp(op: String) {
      closeImplicitFuncsIfNeeded()
      val current = out.toString()
      if (current.isNotEmpty() && !current.endsWith(" ") && !current.endsWith("(")) {
        out.append(" $op ")
      } else if (op == "−" && (current.isEmpty() || current.endsWith("(") || current.endsWith(" "))) {
        out.append("−")
      }
    }

    while (i < tokens.size) {
      val token = tokens[i]

      // 1. Check if token starts a spoken number sequence ("twenty five point three")
      if (isNumberWordOrNumeric(token)) {
        val (numStr, nextIdx) = consumeNumberPhrase(tokens, i)
        if (numStr != null) {
          out.append(numStr)
          i = nextIdx
          continue
        }
      }

      when (token) {
        "and" -> {
          // Filler word inside or between numbers
          i++
        }
        "plus",
        "add",
        "+" -> {
          appendBinaryOp("+")
          i++
        }
        "minus",
        "subtract",
        "less",
        "-" -> {
          // Determine unary negative vs binary subtraction
          val s = out.toString().trimEnd()
          val isUnaryPosition =
            s.isEmpty() ||
              s.endsWith("(") ||
              s.endsWith("+") ||
              s.endsWith("−") ||
              s.endsWith("×") ||
              s.endsWith("÷") ||
              s.endsWith("^")
          if (isUnaryPosition && token != "subtract") {
            out.append("-")
          } else {
            appendBinaryOp("−")
          }
          i++
        }
        "negative" -> {
          out.append("-")
          i++
        }
        "times",
        "multiply",
        "×" -> {
          appendBinaryOp("×")
          i++
        }
        "x" -> {
          if (allowVariableX) {
            val s = out.toString().trimEnd()
            if (s.isNotEmpty() && (s.last().isDigit() || s.last() == ')' || s.last() == 'π' || s.last() == 'e')) {
              out.append("x")
            } else {
              out.append("x")
            }
          } else {
            appendBinaryOp("×")
          }
          i++
        }
        "divided",
        "divide",
        "over",
        "÷" -> {
          appendBinaryOp("÷")
          i++
        }
        "^",
        "power" -> {
          closeImplicitFuncsIfNeeded()
          if (out.isNotEmpty() && !out.toString().endsWith("(")) {
            out.append("^")
          }
          i++
        }
        "squared" -> {
          if (out.isNotEmpty()) out.append("^2")
          i++
        }
        "cubed" -> {
          if (out.isNotEmpty()) out.append("^3")
          i++
        }
        "factorial",
        "!" -> {
          if (out.isNotEmpty()) out.append("!")
          i++
        }
        "percent" -> {
          if (out.isNotEmpty()) out.append(" ÷ 100")
          i++
        }
        "(" -> {
          out.append("(")
          explicitParenDepth++
          i++
        }
        ")" -> {
          if (explicitParenDepth > 0) {
            closeImplicitFuncsIfNeeded()
            out.append(")")
            explicitParenDepth--
          } else if (implicitFuncParenDepth > 0) {
            out.append(")")
            implicitFuncParenDepth--
          }
          i++
        }
        "sin(",
        "cos(",
        "tan(",
        "asin(",
        "acos(",
        "atan(",
        "log(",
        "ln(",
        "sqrt(",
        "abs(" -> {
          out.append(token)
          implicitFuncParenDepth++
          i++
        }
        "sin",
        "sine" -> {
          out.append("sin(")
          implicitFuncParenDepth++
          i++
        }
        "cos",
        "cosine" -> {
          out.append("cos(")
          implicitFuncParenDepth++
          i++
        }
        "tan",
        "tangent" -> {
          out.append("tan(")
          implicitFuncParenDepth++
          i++
        }
        "log" -> {
          out.append("log(")
          implicitFuncParenDepth++
          i++
        }
        "ln" -> {
          out.append("ln(")
          implicitFuncParenDepth++
          i++
        }
        "sqrt",
        "root" -> {
          out.append("sqrt(")
          implicitFuncParenDepth++
          i++
        }
        "abs" -> {
          out.append("abs(")
          implicitFuncParenDepth++
          i++
        }
        "pi",
        "pie",
        "π" -> {
          out.append("π")
          i++
        }
        "euler",
        "e" -> {
          out.append("e")
          i++
        }
        else -> {
          // Ignore unrecognized filler words
          i++
        }
      }
    }

    closeImplicitFuncsIfNeeded()
    while (explicitParenDepth > 0) {
      out.append(')')
      explicitParenDepth--
    }

    return out.toString().trim()
  }

  private fun isNumberWordOrNumeric(token: String): Boolean {
    return token.toBigDecimalOrNull() != null ||
      token in SMALL_NUMBERS ||
      token in TENS_NUMBERS ||
      token in SCALE_NUMBERS ||
      token == "point" ||
      token == "dot"
  }

  private fun consumeNumberPhrase(tokens: List<String>, startIdx: Int): Pair<String?, Int> {
    // Fast path for already-numeric token like "25" or "3.14"
    val direct = tokens[startIdx].toBigDecimalOrNull()
    if (direct != null) {
      // Check if followed by scale word like "5 hundred" or "2.5 million"
      if (startIdx + 1 < tokens.size && tokens[startIdx + 1] in SCALE_NUMBERS) {
        val scale = SCALE_NUMBERS.getValue(tokens[startIdx + 1])
        val scaled = direct.multiply(BigDecimal(scale)).stripTrailingZeros().toPlainString()
        return scaled to (startIdx + 2)
      }
      return tokens[startIdx] to (startIdx + 1)
    }

    var idx = startIdx
    var total = 0L
    var current = 0L
    var hasIntegerWords = false
    val decimalDigits = StringBuilder()
    var inDecimal = false

    while (idx < tokens.size) {
      val t = tokens[idx]
      when {
        t == "and" && hasIntegerWords && !inDecimal -> {
          // e.g. "two hundred and fifty" -> continue only if next token is a number word
          if (idx + 1 < tokens.size && isNumberWordOrNumeric(tokens[idx + 1])) {
            idx++
          } else {
            break
          }
        }
        t == "point" || t == "dot" -> {
          if (inDecimal) break
          inDecimal = true
          idx++
        }
        inDecimal -> {
          val numeric = t.toBigDecimalOrNull()
          if (numeric != null && !t.contains('.')) {
            decimalDigits.append(t)
            idx++
          } else if (t in SMALL_NUMBERS && SMALL_NUMBERS.getValue(t) in 0..9) {
            decimalDigits.append(SMALL_NUMBERS.getValue(t))
            idx++
          } else {
            break
          }
        }
        t in SMALL_NUMBERS -> {
          current += SMALL_NUMBERS.getValue(t)
          hasIntegerWords = true
          idx++
        }
        t in TENS_NUMBERS -> {
          current += TENS_NUMBERS.getValue(t)
          hasIntegerWords = true
          idx++
        }
        t == "hundred" -> {
          if (current == 0L) current = 1L
          current *= 100L
          hasIntegerWords = true
          idx++
        }
        t in SCALE_NUMBERS -> {
          if (current == 0L) current = 1L
          total += current * SCALE_NUMBERS.getValue(t)
          current = 0L
          hasIntegerWords = true
          idx++
        }
        else -> break
      }
    }

    if (!hasIntegerWords && !inDecimal) return null to startIdx

    val intValue = total + current
    val formatted =
      if (inDecimal && decimalDigits.isNotEmpty()) {
        "$intValue.$decimalDigits"
      } else if (inDecimal) {
        "$intValue."
      } else {
        intValue.toString()
      }

    return formatted to idx
  }
}
