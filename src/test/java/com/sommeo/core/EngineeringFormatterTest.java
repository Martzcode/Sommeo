package com.sommeo.core;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class EngineeringFormatterTest {

    private static BigDecimal bd(String value) {
        return new BigDecimal(value);
    }

    @Test
    void formatsValuesWithSiPrefixes() {
        assertEquals("5 mm", EngineeringFormatter.format(bd("0.005"), "m"));
        assertEquals("1,5 km", EngineeringFormatter.format(bd("1500"), "m"));
        assertEquals("1 kV", EngineeringFormatter.format(bd("1000"), "V"));
        assertEquals("2 µA", EngineeringFormatter.format(bd("0.000002"), "A"));
        assertEquals("1 MPa", EngineeringFormatter.format(bd("1000000"), "Pa"));
        assertEquals("100 Hz", EngineeringFormatter.format(bd("100"), "Hz"));
        assertEquals("2,5 µF", EngineeringFormatter.format(bd("2.5E-6"), "F"));
        assertEquals("470 mΩ", EngineeringFormatter.format(bd("0.47"), "Ω"));
        assertEquals("0 V", EngineeringFormatter.format(BigDecimal.ZERO, "V"));
    }

    @Test
    void fallsBackToScientificNotationOutsideSiRange() {
        assertEquals("1×10³⁰ m", EngineeringFormatter.format(bd("1E30"), "m"));
        assertEquals("1×10⁻³⁰ s", EngineeringFormatter.format(bd("1E-30"), "s"));
    }

    @Test
    void formatsDecimalsForChosenUnits() {
        assertEquals("1 234,5 m", EngineeringFormatter.formatDecimal(bd("1234.5"), "m"));
        assertEquals("0,001 km", EngineeringFormatter.formatDecimal(bd("0.001"), "km"));
        assertEquals("-40 °C", EngineeringFormatter.formatDecimal(bd("-40"), "°C"));
        assertEquals("123,457 kWh", EngineeringFormatter.formatDecimal(bd("123.45678"), "kWh"));
        assertEquals("1×10¹⁶ m", EngineeringFormatter.formatDecimal(bd("1E16"), "m"));
    }

    @Test
    void parsesFrenchAndScientificInput() {
        assertEquals(0, bd("1234.5").compareTo(EngineeringFormatter.parse(" 1 234,5 ")));
        assertEquals(0, bd("1000").compareTo(EngineeringFormatter.parse("1e3")));
        assertEquals(0, bd("-2.5").compareTo(EngineeringFormatter.parse("−2,5")));
        assertEquals(0, bd("0.25").compareTo(EngineeringFormatter.parse("2,5E-1")));
    }

    @Test
    void rejectsInvalidInput() {
        assertThrows(IllegalArgumentException.class, () -> EngineeringFormatter.parse(""));
        assertThrows(IllegalArgumentException.class, () -> EngineeringFormatter.parse("abc"));
        assertThrows(IllegalArgumentException.class, () -> EngineeringFormatter.parse("1,2,3"));
    }
}
