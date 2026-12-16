package com.example.calculator

import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

enum class Operator(val symbol: String) {
  ADD("+"),
  SUBTRACT("−"),
  MULTIPLY("×"),
  DIVIDE("÷"),
}

enum class AngleMode {
  DEG,
  RAD,
}

enum class SciFunction(val token: String) {
  SIN("sin("),
  COS("cos("),
  TAN("tan("),
  ASIN("asin("),
  ACOS("acos("),
  ATAN("atan("),
  LOG("log("),
  LN("ln("),
  SQRT("sqrt("),
  ABS("abs("),
}

enum class CalculatorError {
  DIVISION_BY_ZERO,
  INVALID_OPERATION,
  DOMAIN_ERROR,
  OVERFLOW,
}

data class BaseConversions(
  val dec: String,
  val hex: String,
  val bin: String,
  val oct: String,
  val isFractional: Boolean = false,
)

data class CalculationRecord(
  val id: String,
  val expression: String,
  val result: String,
  val timestampMillis: Long,
)

data class EngineState(
  val expression: String = "",
  val activeValue: String = "0",
  val livePreview: String? = null,
  val error: CalculatorError? = null,
  val justEvaluated: Boolean = false,
  val conversions: BaseConversions? = BaseConversions(dec = "0", hex = "0", bin = "0", oct = "0"),
)

data class EngineStepResult(
  val state: EngineState,
  val completedRecord: CalculationRecord? = null,
)

sealed class ParseOutcome {
  data class Success(val value: BigDecimal) : ParseOutcome()
  data class Failure(val error: CalculatorError) : ParseOutcome()
}

/**
 * Safe recursive-descent expression parser backed by BigDecimal & kotlin.math (no eval).
 * Also provides a high-speed Double evaluation path for real-time Canvas graphing of f(x).
 */
class RecursiveDescentParser(
  private val mathContext: MathContext = MathContext(18, RoundingMode.HALF_UP),
) {

  fun evaluate(rawExpression: String, angleMode: AngleMode = AngleMode.DEG): ParseOutcome {
    val sanitized = sanitize(rawExpression)
    if (sanitized.isEmpty()) return ParseOutcome.Failure(CalculatorError.INVALID_OPERATION)

    val cursor = ParserCursor(sanitized)
    return try {
      val value = parseExpression(cursor, angleMode)
      if (!cursor.isAtEnd()) {
        ParseOutcome.Failure(CalculatorError.INVALID_OPERATION)
      } else if (isOverflow(value)) {
        ParseOutcome.Failure(CalculatorError.OVERFLOW)
      } else {
        ParseOutcome.Success(value)
      }
    } catch (_: DivisionByZeroException) {
      ParseOutcome.Failure(CalculatorError.DIVISION_BY_ZERO)
    } catch (_: DomainException) {
      ParseOutcome.Failure(CalculatorError.DOMAIN_ERROR)
    } catch (_: OverflowException) {
      ParseOutcome.Failure(CalculatorError.OVERFLOW)
    } catch (_: Exception) {
      ParseOutcome.Failure(CalculatorError.INVALID_OPERATION)
    }
  }

  /**
   * Fast recursive-descent evaluator for real-time graphing of f(x).
   * Returns null if syntax is incomplete/invalid or if the point is undefined (NaN/Infinite/domain error).
   */
  fun evaluateGraphPoint(
    rawExpression: String,
    xValue: Double,
    angleMode: AngleMode = AngleMode.RAD,
  ): Double? {
    val sanitized = sanitize(rawExpression)
    if (sanitized.isEmpty()) return null
    val cursor = ParserCursor(sanitized)
    return try {
      val y = parseGraphExpr(cursor, xValue, angleMode)
      if (!cursor.isAtEnd() || y.isNaN() || y.isInfinite()) null else y
    } catch (_: Exception) {
      null
    }
  }

  fun validateGraphExpression(
    rawExpression: String,
    angleMode: AngleMode = AngleMode.RAD,
  ): Boolean {
    val sanitized = sanitize(rawExpression)
    if (sanitized.isEmpty()) return false
    val cursor = ParserCursor(sanitized)
    return try {
      parseGraphExpr(cursor, 1.25, angleMode)
      cursor.isAtEnd()
    } catch (_: DomainException) {
      // Syntax is valid even if x = 1.25 is outside a specific function domain (e.g. acos(x))
      true
    } catch (_: DivisionByZeroException) {
      true
    } catch (_: Exception) {
      false
    }
  }

  private fun sanitize(raw: String): String {
    return raw
      .replace(" ", "")
      .replace('−', '-')
      .replace('×', '*')
      .replace('÷', '/')
      .replace('X', 'x')
  }

  // --- Fast Double Graph Evaluator ---

  private fun parseGraphExpr(cursor: ParserCursor, xValue: Double, angleMode: AngleMode): Double {
    var left = parseGraphTerm(cursor, xValue, angleMode)
    while (!cursor.isAtEnd()) {
      when (cursor.peek()) {
        '+' -> {
          cursor.advance()
          left += parseGraphTerm(cursor, xValue, angleMode)
        }
        '-' -> {
          cursor.advance()
          left -= parseGraphTerm(cursor, xValue, angleMode)
        }
        else -> break
      }
    }
    return left
  }

  private fun parseGraphTerm(cursor: ParserCursor, xValue: Double, angleMode: AngleMode): Double {
    var left = parseGraphUnary(cursor, xValue, angleMode)
    while (!cursor.isAtEnd()) {
      val next = cursor.peek()
      when {
        next == '*' -> {
          cursor.advance()
          left *= parseGraphUnary(cursor, xValue, angleMode)
        }
        next == '/' -> {
          cursor.advance()
          val right = parseGraphUnary(cursor, xValue, angleMode)
          if (abs(right) < 1e-12) return Double.NaN
          left /= right
        }
        startsImplicitFactor(cursor) -> {
          left *= parseGraphUnary(cursor, xValue, angleMode)
        }
        else -> break
      }
    }
    return left
  }

  private fun parseGraphUnary(cursor: ParserCursor, xValue: Double, angleMode: AngleMode): Double {
    if (!cursor.isAtEnd()) {
      when (cursor.peek()) {
        '+' -> {
          cursor.advance()
          return parseGraphUnary(cursor, xValue, angleMode)
        }
        '-' -> {
          cursor.advance()
          return -parseGraphUnary(cursor, xValue, angleMode)
        }
      }
    }
    return parseGraphPower(cursor, xValue, angleMode)
  }

  private fun parseGraphPower(cursor: ParserCursor, xValue: Double, angleMode: AngleMode): Double {
    val base = parseGraphPostfix(cursor, xValue, angleMode)
    if (!cursor.isAtEnd() && cursor.peek() == '^') {
      cursor.advance()
      val expVal = parseGraphUnary(cursor, xValue, angleMode)
      return base.pow(expVal)
    }
    return base
  }

  private fun parseGraphPostfix(cursor: ParserCursor, xValue: Double, angleMode: AngleMode): Double {
    var value = parseGraphPrimary(cursor, xValue, angleMode)
    while (!cursor.isAtEnd() && cursor.peek() == '!') {
      cursor.advance()
      if (value < 0.0 || value > 170.0 || value % 1.0 != 0.0) return Double.NaN
      var acc = 1.0
      for (i in 2..value.toInt()) acc *= i
      value = acc
    }
    return value
  }

  private fun parseGraphPrimary(cursor: ParserCursor, xValue: Double, angleMode: AngleMode): Double {
    if (cursor.isAtEnd()) throw IllegalArgumentException("Unexpected end")
    val ch = cursor.peek()
    if (ch == '(') {
      cursor.advance()
      val inner = parseGraphExpr(cursor, xValue, angleMode)
      if (cursor.isAtEnd() || cursor.peek() != ')') throw IllegalArgumentException("Missing ')'")
      cursor.advance()
      return inner
    }
    if (ch == 'x') {
      cursor.advance()
      return xValue
    }
    if (ch == 'π') {
      cursor.advance()
      return kotlin.math.PI
    }
    if (ch == 'e') {
      cursor.advance()
      return kotlin.math.E
    }
    if (ch in 'a'..'z') {
      val nameStart = cursor.index
      while (!cursor.isAtEnd() && cursor.peek() in 'a'..'z') {
        cursor.advance()
      }
      val funcName = cursor.slice(nameStart, cursor.index)
      if (cursor.isAtEnd() || cursor.peek() != '(') {
        throw IllegalArgumentException("Expected '(' after $funcName")
      }
      cursor.advance()
      val arg = parseGraphExpr(cursor, xValue, angleMode)
      if (cursor.isAtEnd() || cursor.peek() != ')') {
        throw IllegalArgumentException("Missing ')' for $funcName")
      }
      cursor.advance()
      return when (funcName) {
        "sin" -> sin(toRadiansIfNeeded(arg, angleMode))
        "cos" -> cos(toRadiansIfNeeded(arg, angleMode))
        "tan" -> {
          val rad = toRadiansIfNeeded(arg, angleMode)
          if (abs(cos(rad)) < 1e-7) Double.NaN else tan(rad)
        }
        "asin" -> if (arg < -1.0 || arg > 1.0) Double.NaN else fromRadiansIfNeeded(asin(arg), angleMode)
        "acos" -> if (arg < -1.0 || arg > 1.0) Double.NaN else fromRadiansIfNeeded(acos(arg), angleMode)
        "atan" -> fromRadiansIfNeeded(atan(arg), angleMode)
        "log" -> if (arg <= 0.0) Double.NaN else log10(arg)
        "ln" -> if (arg <= 0.0) Double.NaN else ln(arg)
        "sqrt" -> if (arg < 0.0) Double.NaN else sqrt(arg)
        "abs" -> abs(arg)
        else -> throw IllegalArgumentException("Unknown function: $funcName")
      }
    }

    val start = cursor.index
    var hasDigit = false
    var hasDot = false
    while (!cursor.isAtEnd()) {
      val c = cursor.peek()
      if (c in '0'..'9') {
        hasDigit = true
        cursor.advance()
      } else if (c == '.' && !hasDot) {
        hasDot = true
        cursor.advance()
      } else {
        break
      }
    }
    if (!hasDigit) throw IllegalArgumentException("Expected number")
    return cursor.slice(start, cursor.index).toDouble()
  }

  private fun startsImplicitFactor(cursor: ParserCursor): Boolean {
    if (cursor.isAtEnd()) return false
    val c = cursor.peek()
    return c == '(' || c == 'x' || c == 'π' || c == 'e' || (c in 'a'..'z')
  }

  // --- Exact BigDecimal Evaluator ---

  private fun parseExpression(cursor: ParserCursor, angleMode: AngleMode): BigDecimal {
    var left = parseTerm(cursor, angleMode)
    while (!cursor.isAtEnd()) {
      when (cursor.peek()) {
        '+' -> {
          cursor.advance()
          val right = parseTerm(cursor, angleMode)
          left = left.add(right, mathContext)
        }
        '-' -> {
          cursor.advance()
          val right = parseTerm(cursor, angleMode)
          left = left.subtract(right, mathContext)
        }
        else -> break
      }
      if (isOverflow(left)) throw OverflowException()
    }
    return left
  }

  private fun parseTerm(cursor: ParserCursor, angleMode: AngleMode): BigDecimal {
    var left = parseUnary(cursor, angleMode)
    while (!cursor.isAtEnd()) {
      when (cursor.peek()) {
        '*' -> {
          cursor.advance()
          val right = parseUnary(cursor, angleMode)
          left = left.multiply(right, mathContext)
        }
        '/' -> {
          cursor.advance()
          val right = parseUnary(cursor, angleMode)
          if (right.compareTo(BigDecimal.ZERO) == 0) {
            throw DivisionByZeroException()
          }
          left = left.divide(right, 14, RoundingMode.HALF_UP)
        }
        else -> break
      }
      if (isOverflow(left)) throw OverflowException()
    }
    return left
  }

  private fun parseUnary(cursor: ParserCursor, angleMode: AngleMode): BigDecimal {
    if (!cursor.isAtEnd()) {
      when (cursor.peek()) {
        '+' -> {
          cursor.advance()
          return parseUnary(cursor, angleMode)
        }
        '-' -> {
          cursor.advance()
          return parseUnary(cursor, angleMode).negate(mathContext)
        }
      }
    }
    return parsePower(cursor, angleMode)
  }

  private fun parsePower(cursor: ParserCursor, angleMode: AngleMode): BigDecimal {
    val base = parsePostfix(cursor, angleMode)
    if (!cursor.isAtEnd() && cursor.peek() == '^') {
      cursor.advance()
      val exponent = parseUnary(cursor, angleMode)
      return computePower(base, exponent)
    }
    return base
  }

  private fun parsePostfix(cursor: ParserCursor, angleMode: AngleMode): BigDecimal {
    var value = parsePrimary(cursor, angleMode)
    while (!cursor.isAtEnd() && cursor.peek() == '!') {
      cursor.advance()
      value = computeFactorial(value)
    }
    return value
  }

  private fun parsePrimary(cursor: ParserCursor, angleMode: AngleMode): BigDecimal {
    if (cursor.isAtEnd()) throw IllegalArgumentException("Unexpected end of expression")

    val ch = cursor.peek()
    if (ch == '(') {
      cursor.advance()
      val inner = parseExpression(cursor, angleMode)
      if (cursor.isAtEnd() || cursor.peek() != ')') {
        throw IllegalArgumentException("Missing closing parenthesis")
      }
      cursor.advance()
      return inner
    }

    if (ch == 'π') {
      cursor.advance()
      return PI_DECIMAL
    }

    if (ch == 'e') {
      cursor.advance()
      return E_DECIMAL
    }

    if (ch in 'a'..'z') {
      val nameStart = cursor.index
      while (!cursor.isAtEnd() && cursor.peek() in 'a'..'z') {
        cursor.advance()
      }
      val funcName = cursor.slice(nameStart, cursor.index)
      if (cursor.isAtEnd() || cursor.peek() != '(') {
        throw IllegalArgumentException("Expected '(' after function $funcName")
      }
      cursor.advance()
      val arg = parseExpression(cursor, angleMode)
      if (cursor.isAtEnd() || cursor.peek() != ')') {
        throw IllegalArgumentException("Missing ')' for function $funcName")
      }
      cursor.advance()
      return evaluateFunction(funcName, arg, angleMode)
    }

    val start = cursor.index
    var hasDigit = false
    var hasDot = false

    while (!cursor.isAtEnd()) {
      val c = cursor.peek()
      if (c in '0'..'9') {
        hasDigit = true
        cursor.advance()
      } else if (c == '.' && !hasDot) {
        hasDot = true
        cursor.advance()
      } else {
        break
      }
    }

    if (!hasDigit) {
      throw IllegalArgumentException("Expected number at ${cursor.index}")
    }

    val token = cursor.slice(start, cursor.index)
    return token.toBigDecimalOrNull() ?: throw IllegalArgumentException("Invalid number: $token")
  }

  private fun evaluateFunction(name: String, arg: BigDecimal, angleMode: AngleMode): BigDecimal {
    val x = arg.toDouble()
    if (x.isNaN() || x.isInfinite()) throw OverflowException()

    val result =
      when (name) {
        "sin" -> {
          val rad = toRadiansIfNeeded(x, angleMode)
          snapNearZero(sin(rad))
        }
        "cos" -> {
          val rad = toRadiansIfNeeded(x, angleMode)
          snapNearZero(cos(rad))
        }
        "tan" -> {
          val rad = toRadiansIfNeeded(x, angleMode)
          val c = cos(rad)
          if (abs(c) < 1e-12) throw DomainException()
          snapNearZero(tan(rad))
        }
        "asin" -> {
          if (x < -1.0 || x > 1.0) throw DomainException()
          val rad = asin(x)
          snapNearZero(fromRadiansIfNeeded(rad, angleMode))
        }
        "acos" -> {
          if (x < -1.0 || x > 1.0) throw DomainException()
          val rad = acos(x)
          snapNearZero(fromRadiansIfNeeded(rad, angleMode))
        }
        "atan" -> {
          val rad = atan(x)
          snapNearZero(fromRadiansIfNeeded(rad, angleMode))
        }
        "log" -> {
          if (x <= 0.0) throw DomainException()
          snapNearZero(log10(x))
        }
        "ln" -> {
          if (x <= 0.0) throw DomainException()
          snapNearZero(ln(x))
        }
        "sqrt" -> {
          if (arg.compareTo(BigDecimal.ZERO) < 0) throw DomainException()
          return bigDecimalSqrt(arg)
        }
        "abs" -> {
          return arg.abs()
        }
        else -> throw IllegalArgumentException("Unknown function: $name")
      }

    return doubleToBigDecimal(result)
  }

  private fun computePower(base: BigDecimal, exponent: BigDecimal): BigDecimal {
    if (base.compareTo(BigDecimal.ZERO) == 0 && exponent.compareTo(BigDecimal.ZERO) < 0) {
      throw DivisionByZeroException()
    }
    if (base.compareTo(BigDecimal.ZERO) == 0 && exponent.compareTo(BigDecimal.ZERO) == 0) {
      return BigDecimal.ONE
    }

    // Use exact BigDecimal.pow for small non-negative integer exponents
    val strippedExp = exponent.stripTrailingZeros()
    if (strippedExp.scale() <= 0) {
      try {
        val intExp = strippedExp.intValueExact()
        if (intExp in 0..1000) {
          val powered = base.pow(intExp, mathContext)
          if (isOverflow(powered)) throw OverflowException()
          return powered
        }
        if (intExp in -1000..-1) {
          val pos = base.pow(-intExp, mathContext)
          if (pos.compareTo(BigDecimal.ZERO) == 0) throw DivisionByZeroException()
          return BigDecimal.ONE.divide(pos, 14, RoundingMode.HALF_UP)
        }
      } catch (_: ArithmeticException) {
        // Fall through to Double pow for huge integer exponents
      }
    }

    val b = base.toDouble()
    val e = exponent.toDouble()
    if (b < 0.0 && strippedExp.scale() > 0) {
      throw DomainException()
    }
    val res = b.pow(e)
    return doubleToBigDecimal(res)
  }

  private fun computeFactorial(value: BigDecimal): BigDecimal {
    val stripped = value.stripTrailingZeros()
    if (stripped.scale() > 0 || stripped.compareTo(BigDecimal.ZERO) < 0) {
      throw DomainException()
    }
    val n =
      try {
        stripped.intValueExact()
      } catch (_: ArithmeticException) {
        throw OverflowException()
      }
    if (n > 170) throw OverflowException()
    var acc = BigDecimal.ONE
    for (i in 2..n) {
      acc = acc.multiply(BigDecimal(i), mathContext)
    }
    if (isOverflow(acc)) throw OverflowException()
    return acc
  }

  private fun bigDecimalSqrt(value: BigDecimal): BigDecimal {
    if (value.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ZERO
    var x = BigDecimal(sqrt(value.toDouble()), mathContext)
    if (x.compareTo(BigDecimal.ZERO) == 0) x = BigDecimal.ONE
    val two = BigDecimal("2")
    repeat(24) {
      val next = x.add(value.divide(x, mathContext), mathContext).divide(two, mathContext)
      if (next.compareTo(x) == 0) return next
      x = next
    }
    return x
  }

  private fun toRadiansIfNeeded(value: Double, angleMode: AngleMode): Double =
    if (angleMode == AngleMode.DEG) Math.toRadians(value) else value

  private fun fromRadiansIfNeeded(rad: Double, angleMode: AngleMode): Double =
    if (angleMode == AngleMode.DEG) Math.toDegrees(rad) else rad

  private fun snapNearZero(value: Double): Double =
    if (abs(value) < 1e-12) 0.0 else value

  private fun doubleToBigDecimal(value: Double): BigDecimal {
    if (value.isNaN()) throw DomainException()
    if (value.isInfinite() || abs(value) > 1e100) throw OverflowException()
    return BigDecimal(value.toString(), SCI_PRECISION_CONTEXT)
  }

  private fun isOverflow(value: BigDecimal): Boolean {
    if (value.compareTo(BigDecimal.ZERO) == 0) return false
    val d = value.toDouble()
    return d.isInfinite() || d.isNaN() || abs(d) > 1e100
  }

  private class ParserCursor(private val input: String) {
    var index: Int = 0
      private set

    fun isAtEnd(): Boolean = index >= input.length
    fun peek(): Char = input[index]
    fun advance() {
      index++
    }

    fun slice(start: Int, end: Int): String = input.substring(start, end)
  }

  private class DivisionByZeroException : RuntimeException()
  private class DomainException : RuntimeException()
  private class OverflowException : RuntimeException()

  companion object {
    private val SCI_PRECISION_CONTEXT = MathContext(12, RoundingMode.HALF_UP)
    private val PI_DECIMAL = BigDecimal("3.141592653589793")
    private val E_DECIMAL = BigDecimal("2.718281828459045")
  }
}

class CalculatorEngine {

  private val mathContext = MathContext(16, RoundingMode.HALF_UP)
  private val parser = RecursiveDescentParser(mathContext)

  fun onDigit(state: EngineState, digit: Char, angleMode: AngleMode = AngleMode.DEG): EngineState {
    require(digit in '0'..'9')
    if (state.error != null || state.justEvaluated) {
      return buildState(
        expression = digit.toString(),
        justEvaluated = false,
        angleMode = angleMode,
      )
    }

    val expr = state.expression
    val negWrapped = NEGATIVE_WRAPPED_REGEX.find(expr)
    if (negWrapped != null) {
      val num = negWrapped.groupValues[1]
      val prefix = expr.dropLast(negWrapped.value.length)
      val nextNum =
        when {
          num == "0" -> digit.toString()
          num.count { it.isDigit() } >= MAX_DIGITS -> num
          else -> num + digit
        }
      return buildState(expression = "$prefix(-$nextNum)", justEvaluated = false, angleMode = angleMode)
    }

    if (endsWithValueEnd(expr)) {
      return buildState(expression = "$expr × $digit", justEvaluated = false, angleMode = angleMode)
    }

    val lastToken = trailingNumberToken(expr)
    val nextExpr =
      when {
        lastToken == "0" -> expr.dropLast(1) + digit
        lastToken != null && lastToken.count { it.isDigit() } >= MAX_DIGITS -> expr
        else -> expr + digit
      }

    return buildState(expression = nextExpr, justEvaluated = false, angleMode = angleMode)
  }

  fun onDecimal(state: EngineState, angleMode: AngleMode = AngleMode.DEG): EngineState {
    if (state.error != null || state.justEvaluated) {
      return buildState(expression = "0.", justEvaluated = false, angleMode = angleMode)
    }

    val expr = state.expression
    val negWrapped = NEGATIVE_WRAPPED_REGEX.find(expr)
    if (negWrapped != null) {
      val num = negWrapped.groupValues[1]
      if (num.contains('.')) return state
      val prefix = expr.dropLast(negWrapped.value.length)
      return buildState(expression = "$prefix(-$num.)", justEvaluated = false, angleMode = angleMode)
    }

    if (endsWithValueEnd(expr)) {
      return buildState(expression = "$expr × 0.", justEvaluated = false, angleMode = angleMode)
    }

    val lastToken = trailingNumberToken(expr)
    val nextExpr =
      when {
        lastToken == null -> expr + "0."
        lastToken.contains('.') -> expr
        else -> "$expr."
      }

    return buildState(expression = nextExpr, justEvaluated = false, angleMode = angleMode)
  }

  fun onOperator(state: EngineState, op: Operator, angleMode: AngleMode = AngleMode.DEG): EngineState {
    if (state.error != null) return state
    val baseExpr =
      if (state.justEvaluated) {
        state.activeValue
      } else if (state.expression.isEmpty()) {
        "0"
      } else {
        state.expression
      }

    val trimmed = baseExpr.trimEnd()
    if (trimmed.endsWith("(")) {
      return if (op == Operator.SUBTRACT) {
        buildState(expression = "$trimmed−", justEvaluated = false, angleMode = angleMode)
      } else {
        state
      }
    }

    val lastNonSpace = trimmed.lastOrNull()
    val nextExpr =
      if (lastNonSpace != null && isBinaryOperatorChar(lastNonSpace)) {
        trimmed.dropLast(1).trimEnd() + " ${op.symbol} "
      } else {
        "$trimmed ${op.symbol} "
      }

    return buildState(expression = nextExpr, justEvaluated = false, angleMode = angleMode)
  }

  fun onFunction(
    state: EngineState,
    func: SciFunction,
    angleMode: AngleMode = AngleMode.DEG,
  ): EngineState {
    if (state.error != null) {
      return buildState(expression = func.token, justEvaluated = false, angleMode = angleMode)
    }
    if (state.justEvaluated) {
      return buildState(
        expression = "${func.token}${state.activeValue})",
        justEvaluated = false,
        angleMode = angleMode,
      )
    }

    val trimmed = state.expression.trimEnd()
    val last = trimmed.lastOrNull()
    val nextExpr =
      if (last != null && (last.isDigit() || last == '.' || endsWithValueEnd(trimmed))) {
        "$trimmed × ${func.token}"
      } else if (state.expression.endsWith(" ")) {
        state.expression + func.token
      } else {
        trimmed + func.token
      }
    return buildState(expression = nextExpr, justEvaluated = false, angleMode = angleMode)
  }

  fun onConstant(
    state: EngineState,
    symbol: Char,
    angleMode: AngleMode = AngleMode.DEG,
  ): EngineState {
    require(symbol == 'π' || symbol == 'e')
    if (state.error != null || state.justEvaluated) {
      return buildState(expression = symbol.toString(), justEvaluated = false, angleMode = angleMode)
    }
    val trimmed = state.expression.trimEnd()
    val last = trimmed.lastOrNull()
    val nextExpr =
      if (last != null && (last.isDigit() || last == '.' || endsWithValueEnd(trimmed))) {
        "$trimmed × $symbol"
      } else if (state.expression.endsWith(" ")) {
        state.expression + symbol
      } else {
        trimmed + symbol
      }
    return buildState(expression = nextExpr, justEvaluated = false, angleMode = angleMode)
  }

  fun onPower(state: EngineState, angleMode: AngleMode = AngleMode.DEG): EngineState {
    if (state.error != null) return state
    val baseExpr =
      if (state.justEvaluated) {
        state.activeValue
      } else if (state.expression.isEmpty()) {
        "0"
      } else {
        state.expression
      }
    val trimmed = baseExpr.trimEnd()
    val last = trimmed.lastOrNull() ?: return state
    if (isBinaryOperatorChar(last) || last == '(') return state
    return buildState(expression = "$trimmed^", justEvaluated = false, angleMode = angleMode)
  }

  fun onTenPower(state: EngineState, angleMode: AngleMode = AngleMode.DEG): EngineState {
    return onPrefixPower(state, "10^(", angleMode)
  }

  fun onExpPower(state: EngineState, angleMode: AngleMode = AngleMode.DEG): EngineState {
    return onPrefixPower(state, "e^(", angleMode)
  }

  private fun onPrefixPower(
    state: EngineState,
    prefixToken: String,
    angleMode: AngleMode,
  ): EngineState {
    if (state.error != null) {
      return buildState(expression = prefixToken, justEvaluated = false, angleMode = angleMode)
    }
    if (state.justEvaluated) {
      return buildState(
        expression = "$prefixToken${state.activeValue})",
        justEvaluated = false,
        angleMode = angleMode,
      )
    }
    val trimmed = state.expression.trimEnd()
    val last = trimmed.lastOrNull()
    val nextExpr =
      if (last != null && (last.isDigit() || last == '.' || endsWithValueEnd(trimmed))) {
        "$trimmed × $prefixToken"
      } else if (state.expression.endsWith(" ")) {
        state.expression + prefixToken
      } else {
        trimmed + prefixToken
      }
    return buildState(expression = nextExpr, justEvaluated = false, angleMode = angleMode)
  }

  fun onFactorial(state: EngineState, angleMode: AngleMode = AngleMode.DEG): EngineState {
    if (state.error != null) return state
    val baseExpr =
      if (state.justEvaluated) {
        state.activeValue
      } else {
        state.expression.trimEnd()
      }
    if (baseExpr.isEmpty()) return state
    val last = baseExpr.last()
    if (isBinaryOperatorChar(last) || last == '(') return state
    return buildState(expression = "$baseExpr!", justEvaluated = false, angleMode = angleMode)
  }

  fun onOpenParen(state: EngineState, angleMode: AngleMode = AngleMode.DEG): EngineState {
    if (state.error != null || state.justEvaluated) {
      return buildState(expression = "(", justEvaluated = false, angleMode = angleMode)
    }
    val trimmed = state.expression.trimEnd()
    val last = trimmed.lastOrNull()
    val nextExpr =
      if (last != null && (last.isDigit() || endsWithValueEnd(trimmed) || last == '.')) {
        "$trimmed × ("
      } else if (state.expression.endsWith(" ")) {
        state.expression + "("
      } else {
        trimmed + "("
      }
    return buildState(expression = nextExpr, justEvaluated = false, angleMode = angleMode)
  }

  fun onCloseParen(state: EngineState, angleMode: AngleMode = AngleMode.DEG): EngineState {
    if (state.error != null || state.justEvaluated) return state
    val openCount = state.expression.count { it == '(' }
    val closeCount = state.expression.count { it == ')' }
    if (openCount <= closeCount) return state
    val trimmed = state.expression.trimEnd()
    val last = trimmed.lastOrNull() ?: return state
    if (isBinaryOperatorChar(last) || last == '(') return state
    return buildState(expression = "$trimmed)", justEvaluated = false, angleMode = angleMode)
  }

  fun onToggleSign(state: EngineState, angleMode: AngleMode = AngleMode.DEG): EngineState {
    if (state.error != null) return state
    if (state.justEvaluated) {
      val current = state.activeValue.toBigDecimalOrNull() ?: return state
      if (current.compareTo(BigDecimal.ZERO) == 0) return state
      val negated = formatNumber(current.negate(mathContext))
      return buildState(expression = negated, justEvaluated = true, angleMode = angleMode)
    }

    val expr = state.expression
    if (expr.isEmpty()) return state

    val negWrapped = NEGATIVE_WRAPPED_REGEX.find(expr)
    if (negWrapped != null) {
      val num = negWrapped.groupValues[1]
      val prefix = expr.dropLast(negWrapped.value.length)
      return buildState(expression = "$prefix$num", justEvaluated = false, angleMode = angleMode)
    }

    val token = trailingNumberToken(expr) ?: return state
    val prefix = expr.dropLast(token.length)

    val toggledExpr =
      when {
        prefix == "-" || prefix == "−" -> token
        prefix.isEmpty() -> "-$token"
        else -> "$prefix(-$token)"
      }

    return buildState(expression = toggledExpr, justEvaluated = false, angleMode = angleMode)
  }

  fun onPercent(state: EngineState, angleMode: AngleMode = AngleMode.DEG): EngineState {
    if (state.error != null) return state
    if (state.justEvaluated) {
      val current = state.activeValue.toBigDecimalOrNull() ?: return state
      val pct = current.divide(HUNDRED, mathContext)
      return buildState(expression = formatNumber(pct), justEvaluated = true, angleMode = angleMode)
    }

    val expr = state.expression
    val token = trailingNumberToken(expr) ?: return state
    val value = token.toBigDecimalOrNull() ?: return state
    val prefix = expr.dropLast(token.length)

    val pctValue =
      computeContextualPercent(prefix, value, angleMode)
        ?: value.divide(HUNDRED, mathContext)

    return buildState(expression = prefix + formatNumber(pctValue), justEvaluated = false, angleMode = angleMode)
  }

  fun onSquare(state: EngineState, angleMode: AngleMode = AngleMode.DEG): EngineState =
    applyUnaryScientific(state, angleMode) { value ->
      ParseOutcome.Success(value.multiply(value, mathContext))
    }

  fun onSqrt(state: EngineState, angleMode: AngleMode = AngleMode.DEG): EngineState =
    applyUnaryScientific(state, angleMode) { value ->
      if (value.compareTo(BigDecimal.ZERO) < 0) {
        ParseOutcome.Failure(CalculatorError.DOMAIN_ERROR)
      } else {
        parser.evaluate("sqrt(${formatNumber(value)})", angleMode)
      }
    }

  fun onReciprocal(state: EngineState, angleMode: AngleMode = AngleMode.DEG): EngineState =
    applyUnaryScientific(state, angleMode) { value ->
      if (value.compareTo(BigDecimal.ZERO) == 0) {
        ParseOutcome.Failure(CalculatorError.DIVISION_BY_ZERO)
      } else {
        ParseOutcome.Success(BigDecimal.ONE.divide(value, 14, RoundingMode.HALF_UP))
      }
    }

  private fun applyUnaryScientific(
    state: EngineState,
    angleMode: AngleMode,
    transform: (BigDecimal) -> ParseOutcome,
  ): EngineState {
    if (state.error != null) return state
    val targetValue =
      if (state.justEvaluated || state.expression.isEmpty()) {
        state.activeValue.toBigDecimalOrNull()
      } else {
        when (val res = parser.evaluate(autoCloseParens(state.expression), angleMode)) {
          is ParseOutcome.Success -> res.value
          is ParseOutcome.Failure -> trailingNumberToken(state.expression)?.toBigDecimalOrNull()
        }
      } ?: return state

    return when (val outcome = transform(targetValue)) {
      is ParseOutcome.Failure ->
        EngineState(
          expression = state.expression,
          activeValue = "0",
          error = outcome.error,
          conversions = null,
        )
      is ParseOutcome.Success -> {
        val formatted = formatNumber(outcome.value)
        EngineState(
          expression = formatted,
          activeValue = formatted,
          livePreview = null,
          error = null,
          justEvaluated = true,
          conversions = computeConversions(outcome.value),
        )
      }
    }
  }

  fun onEquals(
    state: EngineState,
    nowMillis: Long,
    angleMode: AngleMode = AngleMode.DEG,
  ): EngineStepResult {
    if (state.error != null) return EngineStepResult(state)
    val raw = state.expression.trim()
    if (raw.isEmpty() || state.justEvaluated) return EngineStepResult(state)

    val balanced = autoCloseParens(raw)
    return when (val outcome = parser.evaluate(balanced, angleMode)) {
      is ParseOutcome.Failure -> {
        EngineStepResult(
          EngineState(
            expression = balanced,
            activeValue = "0",
            livePreview = null,
            error = outcome.error,
            justEvaluated = false,
            conversions = null,
          )
        )
      }
      is ParseOutcome.Success -> {
        val formatted = formatNumber(outcome.value)
        val record =
          if (hasOperatorOrFunction(balanced)) {
            CalculationRecord(
              id = "$nowMillis-${balanced.hashCode()}",
              expression = balanced,
              result = formatted,
              timestampMillis = nowMillis,
            )
          } else {
            null
          }
        EngineStepResult(
          state =
            EngineState(
              expression = "$balanced =",
              activeValue = formatted,
              livePreview = null,
              error = null,
              justEvaluated = true,
              conversions = computeConversions(outcome.value),
            ),
          completedRecord = record,
        )
      }
    }
  }

  fun onAngleModeChanged(state: EngineState, newAngleMode: AngleMode): EngineState {
    if (state.error != null || state.justEvaluated || state.expression.isEmpty()) return state
    return buildState(expression = state.expression, justEvaluated = false, angleMode = newAngleMode)
  }

  fun onBackspace(state: EngineState, angleMode: AngleMode = AngleMode.DEG): EngineState {
    if (state.error != null || state.justEvaluated) {
      return EngineState()
    }
    val expr = state.expression
    if (expr.isEmpty()) return EngineState()

    val negWrapped = NEGATIVE_WRAPPED_REGEX.find(expr)
    if (negWrapped != null) {
      val num = negWrapped.groupValues[1]
      val prefix = expr.dropLast(negWrapped.value.length)
      val nextExpr =
        if (num.length <= 1) {
          prefix
        } else {
          "$prefix(-${num.dropLast(1)})"
        }
      return buildState(expression = nextExpr, justEvaluated = false, angleMode = angleMode)
    }

    // Delete full function token like "sin(" or "asin(" at once
    val matchingFunc = SciFunction.entries.firstOrNull { expr.endsWith(it.token) }
    val nextExpr =
      when {
        matchingFunc != null -> expr.dropLast(matchingFunc.token.length)
        expr.endsWith(" ") -> {
          val trimmed = expr.trimEnd()
          if (trimmed.isNotEmpty() && isBinaryOperatorChar(trimmed.last())) {
            trimmed.dropLast(1).trimEnd()
          } else {
            trimmed.dropLast(1)
          }
        }
        else -> expr.dropLast(1)
      }

    return buildState(expression = nextExpr, justEvaluated = false, angleMode = angleMode)
  }

  fun onClearEntry(state: EngineState, angleMode: AngleMode = AngleMode.DEG): EngineState {
    if (state.error != null || state.justEvaluated || state.expression.isEmpty()) {
      return EngineState()
    }
    val negWrapped = NEGATIVE_WRAPPED_REGEX.find(state.expression)
    if (negWrapped != null) {
      val next = state.expression.dropLast(negWrapped.value.length)
      return buildState(expression = next, justEvaluated = false, angleMode = angleMode)
    }
    val token = trailingNumberToken(state.expression)
    return if (token != null) {
      val next = state.expression.dropLast(token.length)
      buildState(expression = next, justEvaluated = false, angleMode = angleMode)
    } else {
      onBackspace(state, angleMode)
    }
  }

  fun onClearAll(): EngineState = EngineState()

  fun onVoiceTranscript(
    transcript: String,
    nowMillis: Long,
    angleMode: AngleMode = AngleMode.DEG,
  ): EngineStepResult {
    val parsedExpression = SpokenMathParser.parse(transcript, allowVariableX = false)
    if (parsedExpression.isBlank()) {
      return EngineStepResult(
        EngineState(
          expression = transcript.trim(),
          activeValue = "0",
          error = CalculatorError.INVALID_OPERATION,
          conversions = null,
        )
      )
    }
    val pending = buildState(expression = parsedExpression, justEvaluated = false, angleMode = angleMode)
    return onEquals(pending, nowMillis, angleMode)
  }

  fun onUseHistoryItem(record: CalculationRecord): EngineState {
    val parsed = record.result.replace(",", "").toBigDecimalOrNull() ?: return EngineState()
    val formatted = formatNumber(parsed)
    return EngineState(
      expression = record.expression,
      activeValue = formatted,
      livePreview = formatted,
      error = null,
      justEvaluated = false,
      conversions = computeConversions(parsed),
    )
  }

  private fun buildState(
    expression: String,
    justEvaluated: Boolean,
    angleMode: AngleMode,
  ): EngineState {
    if (expression.isEmpty()) {
      return EngineState()
    }

    val singleNumber = expression.trim().toBigDecimalOrNull()
    if (singleNumber != null) {
      val displayNum = if (justEvaluated) formatNumber(singleNumber) else expression.trim()
      return EngineState(
        expression = expression,
        activeValue = displayNum,
        livePreview = null,
        error = null,
        justEvaluated = justEvaluated,
        conversions = computeConversions(singleNumber),
      )
    }

    val negWrapped = NEGATIVE_WRAPPED_REGEX.find(expression)
    val trailingToken =
      if (negWrapped != null) {
        "-${negWrapped.groupValues[1]}"
      } else {
        trailingNumberToken(expression)
      }

    val evalResult =
      if (hasOperatorOrFunction(expression)) {
        val balanced = autoCloseParens(expression)
        when (val outcome = parser.evaluate(balanced, angleMode)) {
          is ParseOutcome.Success -> outcome.value
          is ParseOutcome.Failure -> null
        }
      } else {
        null
      }

    val livePreview = evalResult?.let { formatNumber(it) }
    val activeValue =
      when {
        trailingToken != null -> trailingToken
        livePreview != null -> livePreview
        expression.endsWith("π") -> "3.14159265359"
        expression.endsWith("e") -> "2.71828182846"
        else -> "0"
      }

    val conversionTarget = evalResult ?: activeValue.toBigDecimalOrNull()

    return EngineState(
      expression = expression,
      activeValue = activeValue,
      livePreview = livePreview,
      error = null,
      justEvaluated = justEvaluated,
      conversions = conversionTarget?.let { computeConversions(it) },
    )
  }

  private fun computeContextualPercent(
    prefix: String,
    pctValue: BigDecimal,
    angleMode: AngleMode,
  ): BigDecimal? {
    val trimmed = prefix.trimEnd()
    if (trimmed.isEmpty()) return null
    val opChar = trimmed.last()
    if (opChar != '+' && opChar != '−') return null
    val lhsExpr = trimmed.dropLast(1).trimEnd()
    if (lhsExpr.isEmpty()) return null
    val outcome = parser.evaluate(autoCloseParens(lhsExpr), angleMode)
    return if (outcome is ParseOutcome.Success) {
      outcome.value.multiply(pctValue, mathContext).divide(HUNDRED, mathContext)
    } else {
      null
    }
  }

  private fun autoCloseParens(expr: String): String {
    val open = expr.count { it == '(' }
    val close = expr.count { it == ')' }
    val diff = (open - close).coerceAtLeast(0)
    return if (diff == 0) expr else expr + ")".repeat(diff)
  }

  private fun endsWithValueEnd(expr: String): Boolean {
    val last = expr.lastOrNull() ?: return false
    return last == ')' || last == 'π' || last == 'e' || last == '!'
  }

  private fun hasOperatorOrFunction(expr: String): Boolean {
    return expr.any {
      it == '+' ||
        it == '−' ||
        it == '×' ||
        it == '÷' ||
        it == '*' ||
        it == '/' ||
        it == '(' ||
        it == ')' ||
        it == '^' ||
        it == '!' ||
        it == 'π' ||
        it == 'e' ||
        it in 'a'..'z'
    }
  }

  private fun isBinaryOperatorChar(ch: Char): Boolean {
    return ch == '+' || ch == '−' || ch == '×' || ch == '÷' || ch == '*' || ch == '/' || ch == '^'
  }

  private fun trailingNumberToken(expr: String): String? {
    if (expr.isEmpty()) return null
    var idx = expr.length - 1
    while (idx >= 0 && (expr[idx].isDigit() || expr[idx] == '.')) {
      idx--
    }
    val digitsAndDots = expr.substring(idx + 1)
    if (digitsAndDots.isEmpty() || digitsAndDots == ".") return null
    return digitsAndDots
  }

  fun computeConversions(value: BigDecimal): BaseConversions? {
    return try {
      val stripped = value.stripTrailingZeros()
      val isFractional = stripped.scale() > 0
      if (stripped.compareTo(BigDecimal.ZERO) == 0) {
        return BaseConversions(
          dec = "0",
          hex = "0",
          bin = "0",
          oct = "0",
          isFractional = isFractional,
        )
      }
      val integerDigits = stripped.precision() - stripped.scale()
      if (integerDigits > 19) return null
      val bigInt = if (integerDigits <= 0) BigInteger.ZERO else stripped.toBigInteger()
      if (bigInt <= MIN_CONVERSION_BIGINT || bigInt > MAX_CONVERSION_BIGINT) return null
      val intPart = bigInt.longValueExact()
      val absLong = abs(intPart)
      val sign = if (intPart < 0) "-" else ""
      val binRaw = absLong.toString(2)
      val binGrouped = binRaw.reversed().chunked(4).joinToString(" ").reversed()

      BaseConversions(
        dec = intPart.toString(),
        hex = sign + absLong.toString(16).uppercase(),
        bin = sign + binGrouped,
        oct = sign + absLong.toString(8),
        isFractional = isFractional,
      )
    } catch (_: Exception) {
      null
    }
  }

  fun formatNumber(value: BigDecimal): String {
    if (value.compareTo(BigDecimal.ZERO) == 0) return "0"
    val stripped = value.stripTrailingZeros()
    val absDouble = abs(stripped.toDouble())
    if (absDouble >= 1e12 || (absDouble > 0.0 && absDouble < 1e-8)) {
      return stripped.round(MathContext(8, RoundingMode.HALF_UP)).toString()
    }
    return stripped.toPlainString()
  }

  companion object {
    private const val MAX_DIGITS = 15
    private val HUNDRED = BigDecimal("100")
    private val MIN_CONVERSION_BIGINT = BigInteger.valueOf(Long.MIN_VALUE)
    private val MAX_CONVERSION_BIGINT = BigInteger.valueOf(Long.MAX_VALUE)
    private val NEGATIVE_WRAPPED_REGEX = Regex("""\(-(\d+\.?\d*)\)$""")
  }
}
