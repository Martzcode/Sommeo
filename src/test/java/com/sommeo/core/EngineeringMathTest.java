package com.sommeo.core;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class EngineeringMathTest {

    private static BigDecimal bd(String value) {
        return new BigDecimal(value);
    }

    private static void assertClose(double expected, BigDecimal actual) {
        assertEquals(expected, actual.doubleValue(), Math.abs(expected) * 1e-9 + 1e-12);
    }

    @Test
    void computesOhmsLawAndPower() {
        assertClose(20, EngineeringMath.voltage(bd("2"), bd("10")));
        assertClose(2, EngineeringMath.current(bd("20"), bd("10")));
        assertClose(10, EngineeringMath.resistance(bd("20"), bd("2")));
        assertClose(40, EngineeringMath.powerFromVoltageCurrent(bd("20"), bd("2")));
        assertClose(40, EngineeringMath.powerFromCurrentResistance(bd("2"), bd("10")));
        assertClose(40, EngineeringMath.powerFromVoltageResistance(bd("20"), bd("10")));
    }

    @Test
    void computesResistorNetworksDividerAndEnergy() {
        assertClose(30, EngineeringMath.seriesResistance(bd("10"), bd("20")));
        assertClose(50, EngineeringMath.parallelResistance(bd("100"), bd("100")));
        assertClose(68.75, EngineeringMath.parallelResistance(bd("100"), bd("220")));
        assertClose(8, EngineeringMath.voltageDivider(bd("12"), bd("10"), bd("20")));

        EngineeringMath.EnergyResult energy = EngineeringMath.energy(bd("2000"), bd("1.5"));
        assertClose(10_800_000, energy.joules());
        assertClose(3, energy.kilowattHours());
    }

    @Test
    void convertsDbmAndWatts() {
        assertClose(1, EngineeringMath.dbmToWatts(bd("30")));
        assertClose(0.001, EngineeringMath.dbmToWatts(bd("0")));
        assertClose(0.000001, EngineeringMath.dbmToWatts(bd("-30")));
        assertClose(30, EngineeringMath.wattsToDbm(bd("1")));
        assertClose(0, EngineeringMath.wattsToDbm(bd("0.001")));
    }

    @Test
    void computesMechanics() {
        assertClose(735.49875, EngineeringMath.weight(bd("75")));
        assertClose(30, EngineeringMath.torque(bd("120"), bd("0.25")));
        assertClose(2500 * Math.PI, EngineeringMath.mechanicalPower(bd("50"), bd("1500")));

        EngineeringMath.LinearSpeedResult linear = EngineeringMath.rotationToLinear(bd("1500"), bd("0.1"));
        assertClose(5 * Math.PI, linear.metersPerSecond());
        assertClose(5 * Math.PI * 3.6, linear.kilometersPerHour());

        EngineeringMath.GearResult gear = EngineeringMath.gearOutput(bd("1500"), bd("20"), bd("60"));
        assertClose(500, gear.outputRpm());
        assertClose(3, gear.reductionRatio());

        assertClose(40_000_000, EngineeringMath.stress(bd("10000"), bd("250")));
    }

    @Test
    void computesFluids() {
        assertClose(98_066.5, EngineeringMath.hydrostaticPressure(bd("1000"), bd("10")));
        assertClose(5, EngineeringMath.volumetricFlow(bd("50"), bd("10")));

        EngineeringMath.PipeFlowResult pipe = EngineeringMath.pipeFlow(bd("2"), bd("40"));
        assertClose(400 * Math.PI, pipe.sectionSquareMillimeters());
        assertClose(0.002 / (400e-6 * Math.PI), pipe.velocityMetersPerSecond());
        assertClose(7.2, pipe.flowCubicMetersPerHour());

        assertClose(1000, EngineeringMath.density(bd("2.5"), bd("2.5")));
    }

    @Test
    void computesSignalValues() {
        assertClose(0.02, EngineeringMath.periodFromFrequency(bd("50")));
        assertClose(50, EngineeringMath.frequencyFromPeriod(bd("0.02")));
        assertClose(2.99792458, EngineeringMath.wavelength(bd("100000000")));

        assertClose(10, EngineeringMath.powerGainDb(bd("10"), bd("1")));
        assertClose(-10, EngineeringMath.powerGainDb(bd("1"), bd("10")));
        assertClose(20, EngineeringMath.voltageGainDb(bd("10"), bd("1")));
        assertClose(10, EngineeringMath.powerRatioFromDb(bd("10")));
        assertClose(10, EngineeringMath.voltageRatioFromDb(bd("20")));

        assertClose(1000, EngineeringMath.dbmToMilliwatts(bd("30")));
        assertClose(1, EngineeringMath.dbmToMilliwatts(bd("0")));
        assertClose(30, EngineeringMath.milliwattsToDbm(bd("1000")));
        assertClose(0, EngineeringMath.milliwattsToDbm(bd("1")));

        assertClose(325 / Math.sqrt(2), EngineeringMath.rmsFromPeak(bd("325")));
        assertClose(230 * Math.sqrt(2), EngineeringMath.peakFromRms(bd("230")));
    }

    @Test
    void rejectsInvalidInputs() {
        assertThrows(IllegalArgumentException.class, () -> EngineeringMath.voltage(bd("-1"), bd("10")));
        assertThrows(IllegalArgumentException.class, () -> EngineeringMath.current(bd("10"), bd("0")));
        assertThrows(IllegalArgumentException.class, () -> EngineeringMath.parallelResistance(bd("0"), bd("10")));
        assertThrows(IllegalArgumentException.class, () -> EngineeringMath.voltageDivider(bd("12"), bd("0"), bd("0")));
        assertThrows(IllegalArgumentException.class, () -> EngineeringMath.gearOutput(bd("1500"), bd("0"), bd("60")));
        assertThrows(IllegalArgumentException.class, () -> EngineeringMath.density(bd("1"), bd("0")));
        assertThrows(IllegalArgumentException.class, () -> EngineeringMath.periodFromFrequency(bd("0")));
        assertThrows(IllegalArgumentException.class, () -> EngineeringMath.powerGainDb(bd("0"), bd("1")));
        assertThrows(IllegalArgumentException.class, () -> EngineeringMath.rmsFromPeak(bd("-1")));
    }
}
