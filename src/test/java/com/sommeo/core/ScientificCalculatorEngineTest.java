package com.sommeo.core;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScientificCalculatorEngineTest {

    private ScientificCalculatorEngine engine;

    @BeforeEach
    void setUp() {
        engine = new ScientificCalculatorEngine();
    }

    private void type(String sequence) {
        for (char c : sequence.toCharArray()) {
            if (c >= '0' && c <= '9') {
                engine.inputDigit(c);
            } else if (c == '.') {
                engine.inputDecimal();
            } else if (c == '+' || c == '-' || c == '*' || c == '/' || c == '^') {
                engine.inputOperator(c);
            } else if (c == '(') {
                engine.inputOpenParen();
            } else if (c == ')') {
                engine.inputCloseParen();
            } else if (c == 'π' || c == 'e') {
                engine.inputConstant(c);
            } else if (c == '!' || c == '%') {
                engine.applyPostfix(c);
            } else if (c == '=') {
                engine.equals();
            }
        }
    }

    @Test
    void respectsOperatorPrecedence() {
        type("2+3*4=");
        assertEquals("14", engine.getDisplay());
        assertEquals("2+3×4 =", engine.getSecondaryDisplay());
    }

    @Test
    void evaluatesParenthesesFirst() {
        type("(2+3)*4=");
        assertEquals("20", engine.getDisplay());
    }

    @Test
    void handlesRightAssociativePowerAndUnaryMinus() {
        type("2^3^2=");
        assertEquals("512", engine.getDisplay());
        engine.clear();
        type("-2^2=");
        assertEquals("-4", engine.getDisplay());
    }

    @Test
    void supportsImplicitMultiplication() {
        type("2(3+4)=");
        assertEquals("14", engine.getDisplay());
        engine.clear();
        type("2π=");
        assertEquals("6.28318530718", engine.getDisplay());
    }

    @Test
    void showsLivePreviewWhileTyping() {
        type("2+3");
        assertEquals("= 5", engine.getSecondaryDisplay());
        type("+4");
        assertEquals("= 9", engine.getSecondaryDisplay());
    }

    @Test
    void computesTrigonometryInDegrees() {
        engine.inputFunction("sin(");
        type("30=");
        assertEquals("0.5", engine.getDisplay());

        engine.clear();
        engine.inputFunction("cos(");
        type("60=");
        assertEquals("0.5", engine.getDisplay());

        engine.clear();
        engine.inputFunction("tan(");
        type("45=");
        assertEquals("1", engine.getDisplay());

        engine.clear();
        engine.inputFunction("sin⁻¹(");
        type("0.5=");
        assertEquals("30", engine.getDisplay());
    }

    @Test
    void computesTrigonometryInRadians() {
        engine.toggleAngleMode();
        assertEquals(ScientificCalculatorEngine.AngleMode.RAD, engine.getAngleMode());
        engine.inputFunction("sin(");
        type("π/2=");
        assertEquals("1", engine.getDisplay());
    }

    @Test
    void computesLogsRootsSquareAndReciprocal() {
        engine.inputFunction("log(");
        type("100=");
        assertEquals("2", engine.getDisplay());

        engine.clear();
        engine.inputFunction("ln(");
        engine.inputConstant('e');
        engine.equals();
        assertEquals("1", engine.getDisplay());

        engine.clear();
        engine.inputFunction("√(");
        type("9=");
        assertEquals("3", engine.getDisplay());

        engine.clear();
        type("5");
        engine.square();
        engine.equals();
        assertEquals("25", engine.getDisplay());

        engine.clear();
        type("4");
        engine.reciprocal();
        engine.equals();
        assertEquals("0.25", engine.getDisplay());
    }

    @Test
    void computesFactorialAndPercent() {
        type("5!=");
        assertEquals("120", engine.getDisplay());

        engine.clear();
        type("200*10%=");
        assertEquals("20", engine.getDisplay());

        engine.clear();
        type("50%=");
        assertEquals("0.5", engine.getDisplay());
    }

    @Test
    void usesSecondFunctions() {
        engine.inputFunction("eˣ(");
        type("0=");
        assertEquals("1", engine.getDisplay());

        engine.clear();
        engine.inputFunction("10ˣ(");
        type("3=");
        assertEquals("1000", engine.getDisplay());
    }

    @Test
    void reportsDomainAndDivisionErrorsThenRecovers() {
        type("8/0=");
        assertEquals("Erreur", engine.getDisplay());
        engine.inputDigit('4');
        assertEquals("4", engine.getDisplay());

        engine.clear();
        engine.inputFunction("√(");
        type("-1=");
        assertEquals("Erreur", engine.getDisplay());

        engine.clear();
        type("3.5!=");
        assertEquals("Erreur", engine.getDisplay());

        engine.clear();
        engine.inputFunction("tan(");
        type("90=");
        assertEquals("Erreur", engine.getDisplay());

        engine.clear();
        engine.inputFunction("ln(");
        type("0=");
        assertEquals("Erreur", engine.getDisplay());
    }

    @Test
    void continuesCalculationAfterEquals() {
        type("2+3=");
        assertEquals("5", engine.getDisplay());
        type("+4=");
        assertEquals("9", engine.getDisplay());
    }

    @Test
    void appliesFunctionToPreviousResult() {
        type("30=");
        engine.inputFunction("sin(");
        assertTrue(engine.getSecondaryDisplay().startsWith("= "));
        engine.equals();
        assertEquals("0.5", engine.getDisplay());
    }

    @Test
    void backspaceRemovesFunctionTokensAsWhole() {
        engine.inputFunction("sin(");
        engine.backspace();
        assertEquals("0", engine.getDisplay());
        engine.inputFunction("sin⁻¹(");
        engine.backspace();
        assertEquals("0", engine.getDisplay());
        type("123");
        engine.backspace();
        assertEquals("12", engine.getDisplay());
    }

    @Test
    void togglesSignOnTrailingOperandAndResult() {
        type("5+3");
        engine.toggleSign();
        assertEquals("5+−3", engine.getDisplay());
        engine.equals();
        assertEquals("2", engine.getDisplay());

        engine.toggleSign();
        engine.equals();
        assertEquals("-2", engine.getDisplay());
    }

    @Test
    void wrapsTrailingOperandForReciprocal() {
        type("2+4");
        engine.reciprocal();
        assertEquals("2+1÷(4)", engine.getDisplay());
        engine.equals();
        assertEquals("2.25", engine.getDisplay());
    }

    @Test
    void usesScientificNotationAndCanContinueFromIt() {
        type("10^13=");
        assertEquals("1E+13", engine.getDisplay());
        type("/2=");
        assertEquals("5E+12", engine.getDisplay());
    }

    @Test
    void ignoresInvalidCloseParenAndLeadingZero() {
        type("5)");
        assertEquals("5", engine.getDisplay());
        type("+2=");
        assertEquals("7", engine.getDisplay());

        engine.clear();
        type("05=");
        assertEquals("5", engine.getDisplay());
    }

    @Test
    void clearsAndResetsEverything() {
        type("9+3");
        engine.clear();
        assertEquals("0", engine.getDisplay());
        assertEquals("", engine.getSecondaryDisplay());
    }

    @Test
    void cyclesDegreesRadiansAndGradians() {
        engine.toggleAngleMode();
        engine.toggleAngleMode();
        assertEquals(ScientificCalculatorEngine.AngleMode.GRAD, engine.getAngleMode());
        engine.inputFunction("sin(");
        type("100=");
        assertEquals("1", engine.getDisplay());

        engine.clear();
        engine.inputFunction("sin⁻¹(");
        type("1=");
        assertEquals("100", engine.getDisplay());

        engine.toggleAngleMode();
        assertEquals(ScientificCalculatorEngine.AngleMode.DEG, engine.getAngleMode());
    }

    @Test
    void computesHyperbolicFunctionsAndInverses() {
        engine.inputFunction("sinh(");
        type("0=");
        assertEquals("0", engine.getDisplay());

        engine.clear();
        engine.inputFunction("cosh(");
        type("0=");
        assertEquals("1", engine.getDisplay());

        engine.clear();
        engine.inputFunction("tanh(");
        type("0=");
        assertEquals("0", engine.getDisplay());

        engine.clear();
        engine.inputFunction("sinh⁻¹(");
        type("0=");
        assertEquals("0", engine.getDisplay());

        engine.clear();
        engine.inputFunction("cosh⁻¹(");
        type("1=");
        assertEquals("0", engine.getDisplay());

        engine.clear();
        engine.inputFunction("tanh⁻¹(");
        type("0=");
        assertEquals("0", engine.getDisplay());

        engine.clear();
        engine.inputFunction("cosh⁻¹(");
        type("0.5=");
        assertEquals("Erreur", engine.getDisplay());

        engine.clear();
        engine.inputFunction("tanh⁻¹(");
        type("1=");
        assertEquals("Erreur", engine.getDisplay());
    }

    @Test
    void entersExponentAndNegativeExponent() {
        type("1.5");
        engine.inputExponent();
        type("3=");
        assertEquals("1500", engine.getDisplay());

        engine.clear();
        type("2");
        engine.inputExponent();
        engine.inputOperator('-');
        type("3=");
        assertEquals("0.002", engine.getDisplay());
    }

    @Test
    void storesRecallsAddsAndSubtractsMemory() {
        assertTrue(!engine.hasMemory());
        type("2+3");
        engine.memoryAdd();
        assertTrue(engine.hasMemory());
        engine.clear();
        engine.memoryRecall();
        assertEquals("5", engine.getDisplay());
        type("+1=");
        assertEquals("6", engine.getDisplay());

        type("10");
        engine.memorySubtract();
        engine.clear();
        engine.memoryRecall();
        assertEquals("−5", engine.getDisplay());

        engine.memoryClear();
        assertTrue(!engine.hasMemory());
        engine.clear();
        engine.memoryRecall();
        assertEquals("0", engine.getDisplay());
    }

    @Test
    void multipliesNegativeMemoryValueOnRecall() {
        type("0");
        engine.inputOperator('-');
        type("5");
        engine.memoryAdd();
        engine.clear();
        type("2");
        engine.memoryRecall();
        assertEquals("2×(−5)", engine.getDisplay());
        engine.equals();
        assertEquals("-10", engine.getDisplay());
    }

    @Test
    void recallsLastAnswer() {
        assertTrue(!engine.hasAnswer());
        type("2+3=");
        assertTrue(engine.hasAnswer());
        engine.clear();
        engine.inputAnswer();
        assertEquals("5", engine.getDisplay());
        type("+4=");
        assertEquals("9", engine.getDisplay());

        engine.clear();
        type("2+3=");
        engine.inputOperator('+');
        engine.inputAnswer();
        engine.equals();
        assertEquals("10", engine.getDisplay());
    }

    @Test
    void computesCubeRootCubeAbsFloorCeilAndRound() {
        engine.inputFunction("∛(");
        type("-8=");
        assertEquals("-2", engine.getDisplay());

        engine.clear();
        type("3");
        engine.cube();
        engine.equals();
        assertEquals("27", engine.getDisplay());

        engine.clear();
        engine.inputFunction("abs(");
        type("-5=");
        assertEquals("5", engine.getDisplay());

        engine.clear();
        engine.inputFunction("floor(");
        type("2.7=");
        assertEquals("2", engine.getDisplay());

        engine.clear();
        engine.inputFunction("ceil(");
        type("2.1=");
        assertEquals("3", engine.getDisplay());

        engine.clear();
        engine.inputFunction("round(");
        type("2.5=");
        assertEquals("3", engine.getDisplay());

        engine.clear();
        engine.inputFunction("round(");
        type("-2.5=");
        assertEquals("-3", engine.getDisplay());
    }
}
