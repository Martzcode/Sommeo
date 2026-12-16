package com.sommeo.core;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.List;

/**
 * Conversions d'unités par familles, avec facteurs en BigDecimal.
 * Les facteurs et décalages sont exprimés vers l'unité de base de chaque
 * catégorie (mètre, gramme, litre, degré Celsius, pascal, etc.).
 */
public final class UnitConverter {

    private static final MathContext INTERNAL = MathContext.DECIMAL128;
    private static final BigDecimal THOUSAND = BigDecimal.valueOf(1000);
    private static final BigDecimal PI = new BigDecimal(
            "3.14159265358979323846264338327950288419716939937510");

    public record Unit(String symbol, String name, BigDecimal factor, BigDecimal offset) {
    }

    public record Category(String name, List<Unit> units) {
    }

    private static final List<Category> CATEGORIES = List.of(
            lengthCategory(),
            massCategory(),
            areaCategory(),
            volumeCategory(),
            temperatureCategory(),
            pressureCategory(),
            speedCategory(),
            flowCategory(),
            energyCategory(),
            powerCategory(),
            forceCategory(),
            angleCategory(),
            frequencyCategory(),
            dataCategory());

    private UnitConverter() {
    }

    public static List<Category> categories() {
        return CATEGORIES;
    }

    public static BigDecimal convert(BigDecimal value, Unit from, Unit to) {
        if (value == null || from == null || to == null) {
            throw new IllegalArgumentException("Conversion incomplète");
        }
        BigDecimal base = value.multiply(from.factor(), INTERNAL).add(from.offset(), INTERNAL);
        return base.subtract(to.offset(), INTERNAL).divide(to.factor(), INTERNAL);
    }

    private static Category lengthCategory() {
        return new Category("Longueur", List.of(
                unit("m", "mètre", "1"),
                unit("km", "kilomètre", "1000"),
                unit("cm", "centimètre", "0.01"),
                unit("mm", "millimètre", "0.001"),
                unit("µm", "micromètre", "1E-6"),
                unit("nm", "nanomètre", "1E-9"),
                unit("in", "pouce", "0.0254"),
                unit("ft", "pied", "0.3048"),
                unit("yd", "yard", "0.9144"),
                unit("mi", "mile", "1609.344"),
                unit("nmi", "mille marin", "1852")));
    }

    private static Category massCategory() {
        return new Category("Masse", List.of(
                unit("kg", "kilogramme", "1000"),
                unit("g", "gramme", "1"),
                unit("mg", "milligramme", "0.001"),
                unit("t", "tonne", "1000000"),
                unit("lb", "livre", "453.59237"),
                unit("oz", "once", "28.349523125")));
    }

    private static Category areaCategory() {
        return new Category("Surface", List.of(
                unit("m²", "mètre carré", "1"),
                unit("cm²", "centimètre carré", "0.0001"),
                unit("mm²", "millimètre carré", "0.000001"),
                unit("ha", "hectare", "10000"),
                unit("km²", "kilomètre carré", "1000000"),
                unit("in²", "pouce carré", "0.00064516"),
                unit("ft²", "pied carré", "0.09290304"),
                unit("acre", "acre", "4046.8564224")));
    }

    private static Category volumeCategory() {
        return new Category("Volume", List.of(
                unit("L", "litre", "1"),
                unit("m³", "mètre cube", "1000"),
                unit("mL", "millilitre", "0.001"),
                unit("cL", "centilitre", "0.01"),
                unit("dL", "décilitre", "0.1"),
                unit("in³", "pouce cube", "0.016387064"),
                unit("ft³", "pied cube", "28.316846592"),
                unit("gal US", "gallon américain", "3.785411784"),
                unit("gal UK", "gallon impérial", "4.54609")));
    }

    private static Category temperatureCategory() {
        BigDecimal fiveNinths = BigDecimal.valueOf(5).divide(BigDecimal.valueOf(9), INTERNAL);
        BigDecimal minusOneSixtyNinths = BigDecimal.valueOf(-160)
                .divide(BigDecimal.valueOf(9), INTERNAL);
        return new Category("Température", List.of(
                offsetUnit("°C", "degré Celsius", "1", "0"),
                offsetUnit("°F", "degré Fahrenheit", fiveNinths, minusOneSixtyNinths),
                offsetUnit("K", "kelvin", "1", "-273.15")));
    }

    private static Category pressureCategory() {
        return new Category("Pression", List.of(
                unit("bar", "bar", "100000"),
                unit("Pa", "pascal", "1"),
                unit("kPa", "kilopascal", "1000"),
                unit("MPa", "mégapascal", "1000000"),
                unit("mbar", "millibar", "100"),
                unit("atm", "atmosphère", "101325"),
                unit("psi", "livre par pouce carré", "6894.757293168"),
                unit("mmHg", "millimètre de mercure", "133.322387415")));
    }

    private static Category speedCategory() {
        return new Category("Vitesse", List.of(
                unit("m/s", "mètre par seconde", "1"),
                unit("km/h", "kilomètre par heure", divide("1", "3.6")),
                unit("mph", "mile par heure", "0.44704"),
                unit("kn", "nœud", divide("1852", "3600")),
                unit("cm/s", "centimètre par seconde", "0.01")));
    }

    private static Category flowCategory() {
        return new Category("Débit", List.of(
                unit("L/s", "litre par seconde", "1"),
                unit("m³/h", "mètre cube par heure", divide("1000", "3600")),
                unit("L/min", "litre par minute", divide("1", "60")),
                unit("L/h", "litre par heure", divide("1", "3600")),
                unit("m³/s", "mètre cube par seconde", "1000"),
                unit("mL/s", "millilitre par seconde", "0.001"),
                unit("gpm US", "gallon US par minute", "0.0630901964")));
    }

    private static Category energyCategory() {
        return new Category("Énergie", List.of(
                unit("J", "joule", "1"),
                unit("kJ", "kilojoule", "1000"),
                unit("Wh", "wattheure", "3600"),
                unit("kWh", "kilowattheure", "3600000"),
                unit("cal", "calorie", "4.184"),
                unit("kcal", "kilocalorie", "4184"),
                unit("BTU", "British thermal unit", "1055.05585262")));
    }

    private static Category powerCategory() {
        return new Category("Puissance", List.of(
                unit("W", "watt", "1"),
                unit("kW", "kilowatt", "1000"),
                unit("MW", "mégawatt", "1000000"),
                unit("CV", "cheval-vapeur", "735.49875"),
                unit("hp", "cheval mécanique", "745.69987158227022"),
                unit("BTU/h", "BTU par heure", "0.29307107017222")));
    }

    private static Category forceCategory() {
        return new Category("Force", List.of(
                unit("N", "newton", "1"),
                unit("kN", "kilonewton", "1000"),
                unit("daN", "décanewton", "10"),
                unit("kgf", "kilogramme-force", "9.80665"),
                unit("lbf", "livre-force", "4.4482216152605"),
                unit("dyn", "dyne", "0.00001")));
    }

    private static Category angleCategory() {
        return new Category("Angle", List.of(
                unit("°", "degré", "1"),
                unit("rad", "radian", divide("180", PI.toPlainString())),
                unit("grad", "grade", "0.9"),
                unit("tr", "tour", "360")));
    }

    private static Category frequencyCategory() {
        return new Category("Fréquence", List.of(
                unit("Hz", "hertz", "1"),
                unit("kHz", "kilohertz", "1000"),
                unit("MHz", "mégahertz", "1000000"),
                unit("GHz", "gigahertz", "1000000000"),
                unit("tr/min", "tour par minute", divide("1", "60"))));
    }

    private static Category dataCategory() {
        return new Category("Données", List.of(
                unit("o", "octet", "1"),
                unit("ko", "kilooctet (10³)", "1000"),
                unit("Mo", "mégaoctet (10⁶)", "1000000"),
                unit("Go", "gigaoctet (10⁹)", "1000000000"),
                unit("To", "téraoctet (10¹²)", "1000000000000"),
                unit("Kio", "kibioctet (2¹⁰)", "1024"),
                unit("Mio", "mébioctet (2²⁰)", "1048576"),
                unit("Gio", "gibioctet (2³⁰)", "1073741824"),
                unit("Tio", "tébioctet (2⁴⁰)", "1099511627776"),
                unit("bit", "bit", "0.125")));
    }

    private static Unit unit(String symbol, String name, String factor) {
        return new Unit(symbol, name, new BigDecimal(factor), BigDecimal.ZERO);
    }

    private static Unit unit(String symbol, String name, BigDecimal factor) {
        return new Unit(symbol, name, factor, BigDecimal.ZERO);
    }

    private static Unit offsetUnit(String symbol, String name, String factor, String offset) {
        return offsetUnit(symbol, name, new BigDecimal(factor), new BigDecimal(offset));
    }

    private static Unit offsetUnit(String symbol, String name, BigDecimal factor, BigDecimal offset) {
        return new Unit(symbol, name, factor, offset);
    }

    private static BigDecimal divide(String numerator, String denominator) {
        return new BigDecimal(numerator).divide(new BigDecimal(denominator), INTERNAL);
    }

    private static BigDecimal divide(BigDecimal numerator, BigDecimal denominator) {
        return numerator.divide(denominator, INTERNAL);
    }
}
