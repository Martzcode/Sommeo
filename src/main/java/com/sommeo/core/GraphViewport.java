package com.sommeo.core;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;

/**
 * Fenêtre de visualisation du plan cartésien. L'échelle reste identique sur
 * les deux axes afin de conserver les proportions des courbes.
 */
public final class GraphViewport {

    public static final double DEFAULT_PIXELS_PER_UNIT = 40;
    public static final double MIN_PIXELS_PER_UNIT = 0.05;
    public static final double MAX_PIXELS_PER_UNIT = 20_000;

    private double centerX;
    private double centerY;
    private double pixelsPerUnit = DEFAULT_PIXELS_PER_UNIT;

    public double getCenterX() {
        return centerX;
    }

    public double getCenterY() {
        return centerY;
    }

    public double getPixelsPerUnit() {
        return pixelsPerUnit;
    }

    public double xMin(double width) {
        return centerX - width / (2 * pixelsPerUnit);
    }

    public double xMax(double width) {
        return centerX + width / (2 * pixelsPerUnit);
    }

    public double yMin(double height) {
        return centerY - height / (2 * pixelsPerUnit);
    }

    public double yMax(double height) {
        return centerY + height / (2 * pixelsPerUnit);
    }

    public double toScreenX(double x, double width) {
        return width / 2 + (x - centerX) * pixelsPerUnit;
    }

    public double toScreenY(double y, double height) {
        return height / 2 - (y - centerY) * pixelsPerUnit;
    }

    public double toWorldX(double screenX, double width) {
        return centerX + (screenX - width / 2) / pixelsPerUnit;
    }

    public double toWorldY(double screenY, double height) {
        return centerY - (screenY - height / 2) / pixelsPerUnit;
    }

    public void panByPixels(double deltaX, double deltaY) {
        centerX -= deltaX / pixelsPerUnit;
        centerY += deltaY / pixelsPerUnit;
    }

    public void zoomAt(double factor, double anchorX, double anchorY, double width, double height) {
        if (!Double.isFinite(factor) || factor <= 0) {
            throw new IllegalArgumentException("Facteur de zoom invalide");
        }
        double worldX = toWorldX(anchorX, width);
        double worldY = toWorldY(anchorY, height);
        double target = clamp(pixelsPerUnit * factor);
        if (target == pixelsPerUnit) {
            return;
        }
        pixelsPerUnit = target;
        centerX = worldX - (anchorX - width / 2) / pixelsPerUnit;
        centerY = worldY + (anchorY - height / 2) / pixelsPerUnit;
    }

    public void zoomBy(double factor) {
        if (!Double.isFinite(factor) || factor <= 0) {
            throw new IllegalArgumentException("Facteur de zoom invalide");
        }
        pixelsPerUnit = clamp(pixelsPerUnit * factor);
    }

    public void reset() {
        centerX = 0;
        centerY = 0;
        pixelsPerUnit = DEFAULT_PIXELS_PER_UNIT;
    }

    public double tickStep(double targetPixels) {
        return niceStep(targetPixels / pixelsPerUnit);
    }

    public static double niceStep(double rawStep) {
        if (!Double.isFinite(rawStep) || rawStep <= 0) {
            return 1;
        }
        double exponent = Math.floor(Math.log10(rawStep));
        double base = Math.pow(10, exponent);
        double fraction = rawStep / base;
        double nice;
        if (fraction <= 1.5) {
            nice = 1;
        } else if (fraction <= 3) {
            nice = 2;
        } else if (fraction <= 7) {
            nice = 5;
        } else {
            nice = 10;
        }
        return nice * base;
    }

    public static String formatTick(double value, double step) {
        if (Math.abs(value) < Math.max(Math.abs(step) * 1e-6, 1e-12)) {
            return "0";
        }
        double absolute = Math.abs(value);
        if (absolute >= 1_000_000 || absolute < 0.0001) {
            String scientific = String.format(Locale.ROOT, "%.2E", value);
            int exponentIndex = scientific.indexOf('E');
            String mantissa = new BigDecimal(scientific.substring(0, exponentIndex))
                    .stripTrailingZeros()
                    .toPlainString()
                    .replace('.', ',');
            String exponent = scientific.substring(exponentIndex + 1);
            String sign = "";
            if (exponent.startsWith("+") || exponent.startsWith("-")) {
                sign = exponent.startsWith("-") ? "-" : "";
                exponent = exponent.substring(1);
            }
            exponent = exponent.replaceFirst("^0+", "");
            if (exponent.isEmpty()) {
                exponent = "0";
            }
            return mantissa + "E" + sign + exponent;
        }
        int decimals = Math.max(0, (int) Math.ceil(-Math.log10(step)));
        return BigDecimal.valueOf(value)
                .setScale(decimals, RoundingMode.HALF_UP)
                .stripTrailingZeros()
                .toPlainString()
                .replace('.', ',');
    }

    private static double clamp(double value) {
        return Math.max(MIN_PIXELS_PER_UNIT, Math.min(MAX_PIXELS_PER_UNIT, value));
    }
}
