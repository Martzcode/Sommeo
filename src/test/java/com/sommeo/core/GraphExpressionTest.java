package com.sommeo.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GraphExpressionTest {

    private static final double EPSILON = 1e-9;

    @Test
    void evaluatesPolynomialsWithOperatorPrecedence() {
        GraphExpression expression = GraphExpression.compile("x^2 - 2x + 1");
        assertEquals(4, expression.evaluate(3), EPSILON);
        assertEquals(1, expression.evaluate(0), EPSILON);
        assertEquals(0, expression.evaluate(1), EPSILON);
    }

    @Test
    void supportsImplicitMultiplicationAndConstants() {
        assertEquals(6, GraphExpression.compile("2x").evaluate(3), EPSILON);
        assertEquals(8, GraphExpression.compile("(x+1)(x-1)").evaluate(3), EPSILON);
        assertEquals(2 * Math.PI, GraphExpression.compile("2π").evaluate(0), EPSILON);
        assertEquals(Math.E, GraphExpression.compile("e").evaluate(0), EPSILON);
        assertEquals(1000, GraphExpression.compile("1e3").evaluate(0), EPSILON);
        assertEquals(Math.PI, GraphExpression.compile("pi").evaluate(0), EPSILON);
    }

    @Test
    void handlesUnarySignsAndRightAssociativePowers() {
        assertEquals(-4, GraphExpression.compile("-x^2").evaluate(2), EPSILON);
        assertEquals(512, GraphExpression.compile("2^3^2").evaluate(0), EPSILON);
        assertEquals(0.25, GraphExpression.compile("2^-2").evaluate(0), EPSILON);
        assertEquals(4, GraphExpression.compile("(-x)^2").evaluate(2), EPSILON);
    }

    @Test
    void evaluatesBuiltInFunctions() {
        assertEquals(1, GraphExpression.compile("sin(x)").evaluate(Math.PI / 2), EPSILON);
        assertEquals(1, GraphExpression.compile("cos(x)").evaluate(0), EPSILON);
        assertEquals(2, GraphExpression.compile("log(100)").evaluate(0), EPSILON);
        assertEquals(1, GraphExpression.compile("ln(e)").evaluate(0), EPSILON);
        assertEquals(3, GraphExpression.compile("sqrt(9)").evaluate(0), EPSILON);
        assertEquals(3, GraphExpression.compile("abs(-3)").evaluate(0), EPSILON);
        assertEquals(2, GraphExpression.compile("floor(2.9)").evaluate(0), EPSILON);
        assertEquals(3, GraphExpression.compile("ceil(2.1)").evaluate(0), EPSILON);
        assertEquals(3, GraphExpression.compile("round(2.6)").evaluate(0), EPSILON);
        assertEquals(2, GraphExpression.compile("cbrt(8)").evaluate(0), EPSILON);
        assertEquals(Math.exp(1), GraphExpression.compile("exp(1)").evaluate(0), EPSILON);
    }

    @Test
    void supportsDegreeModeForTrigonometry() {
        GraphExpression sine = GraphExpression.compile("sin(x)", GraphExpression.AngleMode.DEG);
        assertEquals(0.5, sine.evaluate(30), EPSILON);
        GraphExpression arcSine = GraphExpression.compile("asin(x)", GraphExpression.AngleMode.DEG);
        assertEquals(30, arcSine.evaluate(0.5), EPSILON);
        assertEquals(Math.PI / 2, GraphExpression.compile("acos(0)").evaluate(0), EPSILON);
    }

    @Test
    void supportsWhitespaceAndCaseInsensitiveFunctions() {
        assertEquals(3, GraphExpression.compile("  SQRT ( 9 )  ").evaluate(0), EPSILON);
        assertEquals(1, GraphExpression.compile(" SIN ( x ) ").evaluate(Math.PI / 2), EPSILON);
    }

    @Test
    void rejectsInvalidExpressions() {
        assertThrows(IllegalArgumentException.class, () -> GraphExpression.compile(""));
        assertThrows(IllegalArgumentException.class, () -> GraphExpression.compile("x +"));
        assertThrows(IllegalArgumentException.class, () -> GraphExpression.compile("sin x"));
        assertThrows(IllegalArgumentException.class, () -> GraphExpression.compile("foo(x)"));
        assertThrows(IllegalArgumentException.class, () -> GraphExpression.compile("(x+1"));
        assertThrows(IllegalArgumentException.class, () -> GraphExpression.compile("x)"));
    }

    @Test
    void returnsNonFiniteValuesForUndefinedPoints() {
        assertFalse(Double.isFinite(GraphExpression.compile("1/x").evaluate(0)));
        assertTrue(Double.isNaN(GraphExpression.compile("sqrt(x)").evaluate(-1)));
        assertTrue(Double.isNaN(GraphExpression.compile("ln(x)").evaluate(-1)));
        assertTrue(Double.isNaN(GraphExpression.compile("asin(x)").evaluate(2)));
    }
}
