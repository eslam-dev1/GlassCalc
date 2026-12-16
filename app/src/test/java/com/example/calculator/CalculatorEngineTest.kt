package com.example.calculator

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class CalculatorEngineTest {

  private val engine = CalculatorEngine()

  private fun enterDigits(start: EngineState, digits: String, angleMode: AngleMode = AngleMode.DEG): EngineState {
    var state = start
    for (ch in digits) {
      state =
        when (ch) {
          '.' -> engine.onDecimal(state, angleMode)
          else -> engine.onDigit(state, ch, angleMode)
        }
    }
    return state
  }

  @Test
  fun recursiveDescentParser_respectsPrecedenceAndParentheses() {
    var s = enterDigits(EngineState(), "2")
    s = engine.onOperator(s, Operator.ADD)
    s = enterDigits(s, "3")
    s = engine.onOperator(s, Operator.MULTIPLY)
    s = engine.onOpenParen(s)
    s = enterDigits(s, "4")
    s = engine.onOperator(s, Operator.ADD)
    s = enterDigits(s, "6")
    s = engine.onCloseParen(s)

    assertEquals("32", s.livePreview)
    val res = engine.onEquals(s, 1000L)
    assertEquals("32", res.state.activeValue)
    assertNotNull(res.completedRecord)
  }

  @Test
  fun exactDecimalAddition_avoidsFloatingPointGlitch() {
    var s = enterDigits(EngineState(), "0.1")
    s = engine.onOperator(s, Operator.ADD)
    s = enterDigits(s, "0.2")
    assertEquals("0.3", s.livePreview)
    val res = engine.onEquals(s, 1000L)
    assertEquals("0.3", res.state.activeValue)
  }

  @Test
  fun trigonometricFunctions_workInDegAndRadAndHandleDomainErrors() {
    // sin(30°) = 0.5
    var s = engine.onFunction(EngineState(), SciFunction.SIN, AngleMode.DEG)
    s = enterDigits(s, "30", AngleMode.DEG)
    s = engine.onCloseParen(s, AngleMode.DEG)
    assertEquals("0.5", engine.onEquals(s, 1L, AngleMode.DEG).state.activeValue)

    // cos(0 rad) = 1
    s = engine.onFunction(EngineState(), SciFunction.COS, AngleMode.RAD)
    s = enterDigits(s, "0", AngleMode.RAD)
    s = engine.onCloseParen(s, AngleMode.RAD)
    assertEquals("1", engine.onEquals(s, 2L, AngleMode.RAD).state.activeValue)

    // asin(0.5) in DEG = 30
    s = engine.onFunction(EngineState(), SciFunction.ASIN, AngleMode.DEG)
    s = enterDigits(s, "0.5", AngleMode.DEG)
    s = engine.onCloseParen(s, AngleMode.DEG)
    assertEquals("30", engine.onEquals(s, 3L, AngleMode.DEG).state.activeValue)

    // tan(90°) -> DOMAIN_ERROR
    s = engine.onFunction(EngineState(), SciFunction.TAN, AngleMode.DEG)
    s = enterDigits(s, "90", AngleMode.DEG)
    s = engine.onCloseParen(s, AngleMode.DEG)
    assertEquals(CalculatorError.DOMAIN_ERROR, engine.onEquals(s, 4L, AngleMode.DEG).state.error)

    // asin(2) -> DOMAIN_ERROR
    s = engine.onFunction(EngineState(), SciFunction.ASIN, AngleMode.DEG)
    s = enterDigits(s, "2", AngleMode.DEG)
    s = engine.onCloseParen(s, AngleMode.DEG)
    assertEquals(CalculatorError.DOMAIN_ERROR, engine.onEquals(s, 5L, AngleMode.DEG).state.error)
  }

  @Test
  fun logarithmsExponentsAndFactorials_computeAccurately() {
    // log(1000) = 3
    var s = engine.onFunction(EngineState(), SciFunction.LOG)
    s = enterDigits(s, "1000")
    s = engine.onCloseParen(s)
    assertEquals("3", engine.onEquals(s, 1L).state.activeValue)

    // ln(e) = 1
    s = engine.onFunction(EngineState(), SciFunction.LN)
    s = engine.onConstant(s, 'e')
    s = engine.onCloseParen(s)
    assertEquals("1", engine.onEquals(s, 2L).state.activeValue)

    // 2^3^2 = 512 (right-associative)
    s = enterDigits(EngineState(), "2")
    s = engine.onPower(s)
    s = enterDigits(s, "3")
    s = engine.onPower(s)
    s = enterDigits(s, "2")
    assertEquals("512", engine.onEquals(s, 3L).state.activeValue)

    // 5! = 120
    s = enterDigits(EngineState(), "5")
    s = engine.onFactorial(s)
    assertEquals("120", engine.onEquals(s, 4L).state.activeValue)

    // log(0) -> DOMAIN_ERROR
    s = engine.onFunction(EngineState(), SciFunction.LOG)
    s = enterDigits(s, "0")
    s = engine.onCloseParen(s)
    assertEquals(CalculatorError.DOMAIN_ERROR, engine.onEquals(s, 5L).state.error)
  }

  @Test
  fun divisionByZeroAndNegativeSqrt_returnErrorStatesAndRecover() {
    var s = enterDigits(EngineState(), "10")
    s = engine.onOperator(s, Operator.DIVIDE)
    s = enterDigits(s, "0")
    val divZero = engine.onEquals(s, 1L)
    assertEquals(CalculatorError.DIVISION_BY_ZERO, divZero.state.error)
    assertNull(divZero.completedRecord)

    val recovered = engine.onDigit(divZero.state, '9')
    assertNull(recovered.error)
    val squared = engine.onSquare(recovered)
    assertEquals("81", squared.activeValue)

    val sqrtRes = engine.onSqrt(squared)
    assertEquals("9", sqrtRes.activeValue)

    val negated = engine.onToggleSign(sqrtRes)
    assertEquals("-9", negated.activeValue)
    val invalidSqrt = engine.onSqrt(negated)
    assertEquals(CalculatorError.DOMAIN_ERROR, invalidSqrt.error)
  }

  @Test
  fun reciprocalAndConversions_computeAccurately() {
    var s = enterDigits(EngineState(), "4")
    val rec = engine.onReciprocal(s)
    assertEquals("0.25", rec.activeValue)

    s = enterDigits(EngineState(), "42")
    assertEquals("42", s.conversions?.dec)
    assertEquals("2A", s.conversions?.hex)
    assertEquals("52", s.conversions?.oct)
    assertEquals("10 1010", s.conversions?.bin)
  }

  @Test
  fun percentageToggleSignClearEntryAndBackspace_behaveCorrectly() {
    var s = enterDigits(EngineState(), "200")
    s = engine.onOperator(s, Operator.ADD)
    s = enterDigits(s, "15")
    s = engine.onPercent(s)
    assertEquals("230", s.livePreview)
    s = engine.onEquals(s, 1L).state
    assertEquals("230", s.activeValue)

    // Toggle sign inside an active expression and type more digits
    s = enterDigits(EngineState(), "10")
    s = engine.onOperator(s, Operator.ADD)
    s = enterDigits(s, "5")
    s = engine.onToggleSign(s)
    assertEquals("5", s.livePreview)
    s = engine.onClearEntry(s)
    s = enterDigits(s, "2")
    s = engine.onEquals(s, 2L).state
    assertEquals("12", s.activeValue)

    // Backspace deletes whole function token
    s = engine.onFunction(EngineState(), SciFunction.SIN)
    s = engine.onBackspace(s)
    assertEquals("", s.expression)

    // Clear all
    val cleared = engine.onClearAll()
    assertEquals("0", cleared.activeValue)
    assertEquals("", cleared.expression)
  }

  @Test
  fun graphEvaluator_evaluatesFunctionsImplicitMultiplicationAndDomains() {
    val parser = RecursiveDescentParser()

    val yQuad = parser.evaluateGraphPoint("0.25x^2 - 1", 4.0)
    assertNotNull(yQuad)
    assertEquals(3.0, yQuad!!, 1e-9)

    val yImplicit = parser.evaluateGraphPoint("2sin(x)", 30.0, AngleMode.DEG)
    assertNotNull(yImplicit)
    assertEquals(1.0, yImplicit!!, 1e-9)

    val yRad = parser.evaluateGraphPoint("cos(x)", kotlin.math.PI, AngleMode.RAD)
    assertNotNull(yRad)
    assertEquals(-1.0, yRad!!, 1e-9)

    val yAbs = parser.evaluateGraphPoint("abs(x) - 2", -5.0)
    assertNotNull(yAbs)
    assertEquals(3.0, yAbs!!, 1e-9)

    // Asymptote / undefined domains
    assertNull(parser.evaluateGraphPoint("1/x", 0.0))
    assertNull(parser.evaluateGraphPoint("ln(x)", -1.0))
    assertEquals(true, parser.validateGraphExpression("sin(x) + 0.5x^2", AngleMode.RAD))
    assertEquals(false, parser.validateGraphExpression("sin(", AngleMode.RAD))
  }

  @Test
  fun spokenMathParser_parsesNaturalLanguageAndEvaluatesVoiceTranscripts() {
    assertEquals("25 × 4", SpokenMathParser.parse("what is twenty five times four"))
    assertEquals("123 + 3.14", SpokenMathParser.parse("one hundred and twenty three plus three point one four"))
    assertEquals("sqrt(144) + 5", SpokenMathParser.parse("square root of 144 plus 5"))
    assertEquals("sin(30) + cos(60)", SpokenMathParser.parse("sine of 30 plus cosine of 60"))
    assertEquals("2^5", SpokenMathParser.parse("two to the power of five"))
    assertEquals("2x^2 − 1", SpokenMathParser.parse("two x squared minus one", allowVariableX = true))
    assertEquals("sin(x) + 0.5x^2", SpokenMathParser.parse("sine of x plus 0.5 x squared", allowVariableX = true))
    assertEquals("", SpokenMathParser.parse("hello world"))

    // End-to-end voice evaluation through CalculatorEngine
    val trigStep = engine.onVoiceTranscript("sine of 30 plus square root of 16", 1000L, AngleMode.DEG)
    assertNull(trigStep.state.error)
    assertEquals("4.5", trigStep.state.activeValue)
    assertNotNull(trigStep.completedRecord)

    val arithmeticStep = engine.onVoiceTranscript("twenty five times four", 2000L, AngleMode.DEG)
    assertNull(arithmeticStep.state.error)
    assertEquals("100", arithmeticStep.state.activeValue)

    val invalidStep = engine.onVoiceTranscript("just some random words", 3000L, AngleMode.DEG)
    assertEquals(CalculatorError.INVALID_OPERATION, invalidStep.state.error)
    assertNull(invalidStep.completedRecord)
  }

  @Test
  fun computeConversions_handlesHugeAndEdgeNumbersSafely() {
    assertNull(engine.computeConversions(java.math.BigDecimal("1e25")))
    assertNull(engine.computeConversions(java.math.BigDecimal("1e100000")))
    assertNull(engine.computeConversions(java.math.BigDecimal.valueOf(Long.MIN_VALUE)))

    val tiny = engine.computeConversions(java.math.BigDecimal("1e-100000"))
    assertNotNull(tiny)
    assertEquals("0", tiny?.dec)
    assertEquals(true, tiny?.isFractional)

    val maxLong = engine.computeConversions(java.math.BigDecimal.valueOf(Long.MAX_VALUE))
    assertNotNull(maxLong)
    assertEquals(Long.MAX_VALUE.toString(), maxLong?.dec)
    assertEquals("7FFFFFFFFFFFFFFF", maxLong?.hex)
  }
}
