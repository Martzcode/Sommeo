package com.sommeo.core;

import java.math.BigDecimal;
import java.math.MathContext;

/**
 * Calculs techniques courants (électricité, mécanique, fluides, signal).
 * Tous les calculs sont menés en BigDecimal avec le contexte DECIMAL128.
 */
public final class EngineeringMath {

    private static final MathContext INTERNAL = MathContext.DECIMAL128;
    private static final BigDecimal TWO = BigDecimal.valueOf(2);
    private static final BigDecimal THREE_SIX = new BigDecimal("3.6");
    private static final BigDecimal SIXTY = BigDecimal.valueOf(60);
    private static final BigDecimal THOUSAND = BigDecimal.valueOf(1000);
    private static final BigDecimal MILLION = BigDecimal.valueOf(1_000_000);
    private static final BigDecimal MILLIWATT = new BigDecimal("0.001");
    private static final BigDecimal GRAVITY = new BigDecimal("9.80665");
    private static final BigDecimal LIGHT_SPEED = new BigDecimal("299792458");
    private static final BigDecimal PI = new BigDecimal(
            "3.14159265358979323846264338327950288419716939937510");
    private static final BigDecimal TWO_PI = PI.multiply(TWO, INTERNAL);
    private static final BigDecimal SQRT2 = TWO.sqrt(INTERNAL);

    public record EnergyResult(BigDecimal joules, BigDecimal kilowattHours) {
    }

    public record LinearSpeedResult(BigDecimal metersPerSecond, BigDecimal kilometersPerHour) {
    }

    public record GearResult(BigDecimal outputRpm, BigDecimal reductionRatio) {
    }

    public record PipeFlowResult(
            BigDecimal velocityMetersPerSecond,
            BigDecimal sectionSquareMillimeters,
            BigDecimal flowCubicMetersPerHour) {
    }

    private EngineeringMath() {
    }

    // ---------- Électricité ----------

    public static BigDecimal voltage(BigDecimal current, BigDecimal resistance) {
        requireNonNegative(current, "Intensité");
        requireNonNegative(resistance, "Résistance");
        return current.multiply(resistance, INTERNAL);
    }

    public static BigDecimal current(BigDecimal voltage, BigDecimal resistance) {
        requireNonNegative(voltage, "Tension");
        requirePositive(resistance, "Résistance");
        return voltage.divide(resistance, INTERNAL);
    }

    public static BigDecimal resistance(BigDecimal voltage, BigDecimal current) {
        requireNonNegative(voltage, "Tension");
        requirePositive(current, "Intensité");
        return voltage.divide(current, INTERNAL);
    }

    public static BigDecimal powerFromVoltageCurrent(BigDecimal voltage, BigDecimal current) {
        requireNonNegative(voltage, "Tension");
        requireNonNegative(current, "Intensité");
        return voltage.multiply(current, INTERNAL);
    }

    public static BigDecimal powerFromCurrentResistance(BigDecimal current, BigDecimal resistance) {
        requireNonNegative(current, "Intensité");
        requireNonNegative(resistance, "Résistance");
        return current.multiply(current, INTERNAL).multiply(resistance, INTERNAL);
    }

    public static BigDecimal powerFromVoltageResistance(BigDecimal voltage, BigDecimal resistance) {
        requireNonNegative(voltage, "Tension");
        requirePositive(resistance, "Résistance");
        return voltage.multiply(voltage, INTERNAL).divide(resistance, INTERNAL);
    }

    public static BigDecimal seriesResistance(BigDecimal first, BigDecimal second) {
        requireNonNegative(first, "Résistance 1");
        requireNonNegative(second, "Résistance 2");
        return first.add(second, INTERNAL);
    }

    public static BigDecimal parallelResistance(BigDecimal first, BigDecimal second) {
        requirePositive(first, "Résistance 1");
        requirePositive(second, "Résistance 2");
        return first.multiply(second, INTERNAL).divide(first.add(second, INTERNAL), INTERNAL);
    }

    public static BigDecimal voltageDivider(BigDecimal inputVoltage, BigDecimal first, BigDecimal second) {
        requireNonNegative(inputVoltage, "Tension d'entrée");
        requireNonNegative(first, "Résistance 1");
        requireNonNegative(second, "Résistance 2");
        BigDecimal total = first.add(second, INTERNAL);
        if (total.signum() <= 0) {
            throw new IllegalArgumentException("La somme des résistances doit être supérieure à 0");
        }
        return inputVoltage.multiply(second, INTERNAL).divide(total, INTERNAL);
    }

    public static EnergyResult energy(BigDecimal power, BigDecimal hours) {
        requireNonNegative(power, "Puissance");
        requireNonNegative(hours, "Durée");
        BigDecimal kilowattHours = power.divide(THOUSAND, INTERNAL).multiply(hours, INTERNAL);
        BigDecimal joules = power.multiply(hours, INTERNAL).multiply(BigDecimal.valueOf(3600), INTERNAL);
        return new EnergyResult(joules, kilowattHours);
    }

    public static BigDecimal dbmToWatts(BigDecimal dbm) {
        requireNonNull(dbm, "Niveau");
        return pow10(dbm.subtract(BigDecimal.valueOf(30), INTERNAL).divide(BigDecimal.valueOf(10), INTERNAL));
    }

    public static BigDecimal wattsToDbm(BigDecimal watts) {
        requirePositive(watts, "Puissance");
        double value = 30 + 10 * Math.log10(watts.doubleValue());
        ensureFinite(value);
        return BigDecimal.valueOf(value);
    }

    // ---------- Mécanique ----------

    public static BigDecimal weight(BigDecimal massKg) {
        return weight(massKg, GRAVITY);
    }

    public static BigDecimal weight(BigDecimal massKg, BigDecimal gravity) {
        requireNonNegative(massKg, "Masse");
        requireNonNegative(gravity, "Gravité");
        return massKg.multiply(gravity, INTERNAL);
    }

    public static BigDecimal torque(BigDecimal force, BigDecimal radius) {
        requireNonNegative(force, "Force");
        requireNonNegative(radius, "Bras de levier");
        return force.multiply(radius, INTERNAL);
    }

    public static BigDecimal mechanicalPower(BigDecimal torque, BigDecimal rpm) {
        requireNonNegative(torque, "Couple");
        requireNonNegative(rpm, "Vitesse de rotation");
        return torque.multiply(rpm, INTERNAL).multiply(TWO_PI, INTERNAL).divide(SIXTY, INTERNAL);
    }

    public static LinearSpeedResult rotationToLinear(BigDecimal rpm, BigDecimal radius) {
        requireNonNegative(rpm, "Vitesse de rotation");
        requireNonNegative(radius, "Rayon");
        BigDecimal metersPerSecond = TWO_PI.multiply(radius, INTERNAL)
                .multiply(rpm, INTERNAL)
                .divide(SIXTY, INTERNAL);
        BigDecimal kilometersPerHour = metersPerSecond.multiply(THREE_SIX, INTERNAL);
        return new LinearSpeedResult(metersPerSecond, kilometersPerHour);
    }

    public static GearResult gearOutput(BigDecimal inputRpm, BigDecimal driverSize, BigDecimal drivenSize) {
        requireNonNegative(inputRpm, "Vitesse d'entrée");
        requirePositive(driverSize, "Grandeur menante");
        requirePositive(drivenSize, "Grandeur menée");
        BigDecimal ratio = drivenSize.divide(driverSize, INTERNAL);
        BigDecimal outputRpm = inputRpm.divide(ratio, INTERNAL);
        return new GearResult(outputRpm, ratio);
    }

    public static BigDecimal stress(BigDecimal force, BigDecimal areaSquareMillimeters) {
        requireNonNegative(force, "Force");
        requirePositive(areaSquareMillimeters, "Section");
        // N/mm² = MPa ; conversion en Pa pour l'affichage ingénieur.
        return force.multiply(MILLION, INTERNAL).divide(areaSquareMillimeters, INTERNAL);
    }

    // ---------- Fluides ----------

    public static BigDecimal hydrostaticPressure(BigDecimal density, BigDecimal height) {
        return hydrostaticPressure(density, height, GRAVITY);
    }

    public static BigDecimal hydrostaticPressure(BigDecimal density, BigDecimal height, BigDecimal gravity) {
        requireNonNegative(density, "Masse volumique");
        requireNonNegative(height, "Hauteur");
        requireNonNegative(gravity, "Gravité");
        return density.multiply(gravity, INTERNAL).multiply(height, INTERNAL);
    }

    public static BigDecimal volumetricFlow(BigDecimal volumeLiters, BigDecimal seconds) {
        requireNonNegative(volumeLiters, "Volume");
        requirePositive(seconds, "Durée");
        return volumeLiters.divide(seconds, INTERNAL);
    }

    public static PipeFlowResult pipeFlow(BigDecimal flowLitersPerSecond, BigDecimal diameterMillimeters) {
        requireNonNegative(flowLitersPerSecond, "Débit");
        requirePositive(diameterMillimeters, "Diamètre");
        BigDecimal sectionSquareMillimeters = PI.multiply(diameterMillimeters, INTERNAL)
                .multiply(diameterMillimeters, INTERNAL)
                .divide(BigDecimal.valueOf(4), INTERNAL);
        BigDecimal sectionSquareMeters = sectionSquareMillimeters.multiply(new BigDecimal("1E-6"), INTERNAL);
        BigDecimal flowCubicMetersPerSecond = flowLitersPerSecond.divide(THOUSAND, INTERNAL);
        BigDecimal velocity = flowCubicMetersPerSecond.divide(sectionSquareMeters, INTERNAL);
        BigDecimal flowCubicMetersPerHour = flowLitersPerSecond.multiply(THREE_SIX, INTERNAL);
        return new PipeFlowResult(velocity, sectionSquareMillimeters, flowCubicMetersPerHour);
    }

    public static BigDecimal density(BigDecimal massKg, BigDecimal volumeLiters) {
        requireNonNegative(massKg, "Masse");
        requirePositive(volumeLiters, "Volume");
        return massKg.multiply(THOUSAND, INTERNAL).divide(volumeLiters, INTERNAL);
    }

    // ---------- Signal ----------

    public static BigDecimal periodFromFrequency(BigDecimal frequency) {
        requirePositive(frequency, "Fréquence");
        return BigDecimal.ONE.divide(frequency, INTERNAL);
    }

    public static BigDecimal frequencyFromPeriod(BigDecimal period) {
        requirePositive(period, "Période");
        return BigDecimal.ONE.divide(period, INTERNAL);
    }

    public static BigDecimal wavelength(BigDecimal frequency) {
        requirePositive(frequency, "Fréquence");
        return LIGHT_SPEED.divide(frequency, INTERNAL);
    }

    public static BigDecimal powerGainDb(BigDecimal outputPower, BigDecimal inputPower) {
        requirePositive(outputPower, "Puissance de sortie");
        requirePositive(inputPower, "Puissance d'entrée");
        return dbFromRatio(outputPower.divide(inputPower, INTERNAL), BigDecimal.TEN);
    }

    public static BigDecimal voltageGainDb(BigDecimal outputVoltage, BigDecimal inputVoltage) {
        requirePositive(outputVoltage, "Tension de sortie");
        requirePositive(inputVoltage, "Tension d'entrée");
        return dbFromRatio(outputVoltage.divide(inputVoltage, INTERNAL), BigDecimal.valueOf(20));
    }

    public static BigDecimal powerRatioFromDb(BigDecimal decibels) {
        requireNonNull(decibels, "Gain");
        return pow10(decibels.divide(BigDecimal.TEN, INTERNAL));
    }

    public static BigDecimal voltageRatioFromDb(BigDecimal decibels) {
        requireNonNull(decibels, "Gain");
        return pow10(decibels.divide(BigDecimal.valueOf(20), INTERNAL));
    }

    public static BigDecimal dbmToMilliwatts(BigDecimal dbm) {
        requireNonNull(dbm, "Niveau");
        return pow10(dbm.divide(BigDecimal.TEN, INTERNAL));
    }

    public static BigDecimal milliwattsToDbm(BigDecimal milliwatts) {
        requirePositive(milliwatts, "Puissance");
        return dbFromRatio(milliwatts, BigDecimal.TEN);
    }

    public static BigDecimal rmsFromPeak(BigDecimal peak) {
        requireNonNegative(peak, "Valeur crête");
        return peak.divide(SQRT2, INTERNAL);
    }

    public static BigDecimal peakFromRms(BigDecimal rms) {
        requireNonNegative(rms, "Valeur RMS");
        return rms.multiply(SQRT2, INTERNAL);
    }

    // ---------- Outils internes ----------

    private static BigDecimal dbFromRatio(BigDecimal ratio, BigDecimal multiplier) {
        double value = multiplier.doubleValue() * Math.log10(ratio.doubleValue());
        ensureFinite(value);
        return BigDecimal.valueOf(value);
    }

    private static BigDecimal pow10(BigDecimal exponent) {
        double value = Math.pow(10, exponent.doubleValue());
        if (!Double.isFinite(value) || value <= 0) {
            throw new IllegalArgumentException("Valeur hors plage");
        }
        return BigDecimal.valueOf(value).round(INTERNAL);
    }

    private static void ensureFinite(double value) {
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException("Valeur hors plage");
        }
    }

    private static void requireNonNull(BigDecimal value, String fieldName) {
        if (value == null) {
            throw new IllegalArgumentException(fieldName + " requis");
        }
    }

    private static void requireNonNegative(BigDecimal value, String fieldName) {
        requireNonNull(value, fieldName);
        if (value.signum() < 0) {
            throw new IllegalArgumentException(fieldName + " ne peut pas être négatif");
        }
    }

    private static void requirePositive(BigDecimal value, String fieldName) {
        requireNonNull(value, fieldName);
        if (value.signum() <= 0) {
            throw new IllegalArgumentException(fieldName + " doit être supérieur à 0");
        }
    }
}
