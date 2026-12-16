package com.sommeo.core;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class UnitConverterTest {

    private static UnitConverter.Unit unit(String categoryName, String symbol) {
        for (UnitConverter.Category category : UnitConverter.categories()) {
            if (!category.name().equals(categoryName)) {
                continue;
            }
            for (UnitConverter.Unit unit : category.units()) {
                if (unit.symbol().equals(symbol)) {
                    return unit;
                }
            }
        }
        throw new AssertionError("Unité introuvable : " + categoryName + " / " + symbol);
    }

    private static void assertConversion(String category, String from, String to, String value, double expected) {
        BigDecimal result = UnitConverter.convert(
                new BigDecimal(value), unit(category, from), unit(category, to));
        assertEquals(expected, result.doubleValue(), Math.abs(expected) * 1e-9 + 1e-12,
                from + " → " + to);
    }

    @Test
    void convertsLengthMassAreaAndVolume() {
        assertConversion("Longueur", "km", "m", "1", 1000);
        assertConversion("Longueur", "in", "cm", "1", 2.54);
        assertConversion("Longueur", "mi", "km", "1", 1.609344);
        assertConversion("Masse", "kg", "g", "1", 1000);
        assertConversion("Masse", "t", "kg", "1", 1000);
        assertConversion("Masse", "lb", "g", "1", 453.59237);
        assertConversion("Surface", "ha", "m²", "1", 10000);
        assertConversion("Surface", "m²", "cm²", "1", 10000);
        assertConversion("Volume", "m³", "L", "1", 1000);
        assertConversion("Volume", "gal US", "L", "1", 3.785411784);
    }

    @Test
    void convertsTemperaturesWithOffsets() {
        assertConversion("Température", "°C", "°F", "0", 32);
        assertConversion("Température", "°C", "°F", "100", 212);
        assertConversion("Température", "°F", "°C", "32", 0);
        assertConversion("Température", "°C", "K", "0", 273.15);
        assertConversion("Température", "°F", "°C", "212", 100);
        assertConversion("Température", "K", "°C", "300", 26.85);
    }

    @Test
    void convertsPressureSpeedFlowEnergyPowerAndForce() {
        assertConversion("Pression", "bar", "Pa", "1", 100000);
        assertConversion("Pression", "atm", "bar", "1", 1.01325);
        assertConversion("Vitesse", "km/h", "m/s", "36", 10);
        assertConversion("Vitesse", "m/s", "km/h", "1", 3.6);
        assertConversion("Débit", "m³/h", "L/s", "3.6", 1);
        assertConversion("Débit", "L/min", "L/s", "60", 1);
        assertConversion("Énergie", "kWh", "J", "1", 3_600_000);
        assertConversion("Énergie", "kcal", "J", "1", 4184);
        assertConversion("Puissance", "CV", "W", "1", 735.49875);
        assertConversion("Force", "kgf", "N", "1", 9.80665);
        assertConversion("Force", "kN", "N", "1", 1000);
    }

    @Test
    void convertsAnglesFrequencyAndData() {
        assertConversion("Angle", "rad", "°", "3.1415926535897932384626433832795", 180);
        assertConversion("Angle", "tr", "°", "1", 360);
        assertConversion("Fréquence", "tr/min", "Hz", "60", 1);
        assertConversion("Fréquence", "GHz", "MHz", "1", 1000);
        assertConversion("Données", "Mio", "o", "1", 1_048_576);
        assertConversion("Données", "Mo", "o", "1", 1_000_000);
        assertConversion("Données", "o", "bit", "1", 8);
    }

    @Test
    void rejectsMissingUnits() {
        assertThrows(IllegalArgumentException.class,
                () -> UnitConverter.convert(BigDecimal.ONE, null, unit("Longueur", "m")));
    }
}
