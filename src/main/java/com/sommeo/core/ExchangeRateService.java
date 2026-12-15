package com.sommeo.core;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.MathContext;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.prefs.Preferences;

/**
 * Conversion de devises à partir des taux de référence de la BCE fournis par Frankfurter.
 * Les taux sont mis à jour automatiquement dès qu'une connexion est disponible puis stockés localement.
 * Les conversions utilisent ensuite le dernier taux stocké, y compris hors ligne.
 */
public final class ExchangeRateService {

    private static final String ENDPOINT = "https://api.frankfurter.dev/v1/latest";
    private static final MathContext INTERNAL = MathContext.DECIMAL128;
    private static final Pattern DATE_PATTERN = Pattern.compile("\"date\"\\s*:\\s*\"(\\d{4}-\\d{2}-\\d{2})\"");
    private static final Pattern RATES_PATTERN = Pattern.compile("\"rates\"\\s*:\\s*\\{([^}]*)\\}");
    private static final Pattern RATE_PATTERN = Pattern.compile("\"([A-Z]{3})\"\\s*:\\s*([0-9]+(?:\\.[0-9]+)?(?:[eE][+-]?[0-9]+)?)");

    public record RateSnapshot(LocalDate date, Map<String, BigDecimal> ratesPerEur) {
        public RateSnapshot {
            ratesPerEur = Map.copyOf(ratesPerEur);
        }

        public boolean supports(Currency currency) {
            return currency == Currency.EUR || ratesPerEur.containsKey(currency.getCode());
        }

        public BigDecimal rate(Currency currency) {
            if (currency == Currency.EUR) {
                return BigDecimal.ONE;
            }
            BigDecimal rate = ratesPerEur.get(currency.getCode());
            if (rate == null || rate.signum() <= 0) {
                throw new IllegalArgumentException("Devise non supportée : " + currency.getCode());
            }
            return rate;
        }

        public BigDecimal rateBetween(Currency from, Currency to) {
            return rate(to).divide(rate(from), INTERNAL);
        }
    }

    public record ConversionResult(
            BigDecimal sourceAmount,
            Currency sourceCurrency,
            BigDecimal convertedAmount,
            Currency targetCurrency,
            BigDecimal rate,
            LocalDate rateDate,
            boolean fromStoredRates) {
    }

    interface RateProvider {
        RateSnapshot fetch() throws IOException;
    }

    interface RateCache {
        RateSnapshot load();

        void save(RateSnapshot snapshot);
    }

    private final RateProvider provider;
    private final RateCache cache;
    private volatile RateSnapshot currentSnapshot;
    private volatile boolean snapshotLoaded;

    public ExchangeRateService() {
        this(new FrankfurterRateProvider(), new PreferencesRateCache());
    }

    ExchangeRateService(RateProvider provider, RateCache cache) {
        this.provider = provider;
        this.cache = cache;
    }

    /**
     * Dernier instantané connu (en mémoire ou dans le cache local), sans accès réseau.
     */
    public RateSnapshot getLastSnapshot() {
        if (currentSnapshot != null) {
            return currentSnapshot;
        }
        if (snapshotLoaded) {
            return null;
        }
        synchronized (this) {
            if (!snapshotLoaded) {
                currentSnapshot = cache == null ? null : cache.load();
                snapshotLoaded = true;
            }
            return currentSnapshot;
        }
    }

    /**
     * Récupère les derniers taux auprès de la source en ligne et les stocke localement.
     */
    public RateSnapshot refresh() throws IOException {
        try {
            RateSnapshot snapshot = provider.fetch();
            if (cache != null) {
                cache.save(snapshot);
            }
            currentSnapshot = snapshot;
            snapshotLoaded = true;
            return snapshot;
        } catch (RuntimeException exception) {
            throw new IOException("Impossible de récupérer les taux de change", exception);
        }
    }

    public ConversionResult convert(BigDecimal amount, Currency from, Currency to) throws IOException {
        BigDecimal source = MonetaryMath.roundMoney(amount);
        if (from == to) {
            return new ConversionResult(source, from, source, to, BigDecimal.ONE, LocalDate.now(), false);
        }
        RateSnapshot snapshot = getLastSnapshot();
        boolean fromStoredRates = snapshot != null;
        if (snapshot == null || !snapshot.supports(from) || !snapshot.supports(to)) {
            try {
                RateSnapshot refreshed = refresh();
                if (refreshed.supports(from) && refreshed.supports(to)) {
                    snapshot = refreshed;
                    fromStoredRates = false;
                } else if (snapshot == null || !snapshot.supports(from) || !snapshot.supports(to)) {
                    throw new IOException("Devise non supportée par la source de taux");
                }
            } catch (IOException exception) {
                if (snapshot == null || !snapshot.supports(from) || !snapshot.supports(to)) {
                    throw exception;
                }
            }
        }
        BigDecimal rate = snapshot.rateBetween(from, to);
        BigDecimal converted = MonetaryMath.roundMoney(source.multiply(rate, INTERNAL));
        return new ConversionResult(source, from, converted, to, rate, snapshot.date(), fromStoredRates);
    }

    static RateSnapshot parseFrankfurter(String json) throws IOException {
        Matcher dateMatcher = DATE_PATTERN.matcher(json);
        if (!dateMatcher.find()) {
            throw new IOException("Réponse de taux invalide : date manquante");
        }
        LocalDate date = LocalDate.parse(dateMatcher.group(1));
        Matcher ratesMatcher = RATES_PATTERN.matcher(json);
        if (!ratesMatcher.find()) {
            throw new IOException("Réponse de taux invalide : taux manquants");
        }
        Map<String, BigDecimal> rates = new HashMap<>();
        Matcher rateMatcher = RATE_PATTERN.matcher(ratesMatcher.group(1));
        while (rateMatcher.find()) {
            String code = rateMatcher.group(1);
            try {
                Currency.valueOf(code);
            } catch (IllegalArgumentException ignored) {
                continue;
            }
            BigDecimal rate = new BigDecimal(rateMatcher.group(2));
            if (rate.signum() > 0) {
                rates.put(code, rate);
            }
        }
        if (rates.isEmpty()) {
            throw new IOException("Réponse de taux vide");
        }
        rates.put("EUR", BigDecimal.ONE);
        return new RateSnapshot(date, rates);
    }

    private static final class FrankfurterRateProvider implements RateProvider {

        private final HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(8))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();

        @Override
        public RateSnapshot fetch() throws IOException {
            HttpRequest request = HttpRequest.newBuilder(URI.create(ENDPOINT))
                    .timeout(Duration.ofSeconds(12))
                    .header("Accept", "application/json")
                    .header("User-Agent", "Sommeo/1.0")
                    .GET()
                    .build();
            try {
                HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
                if (response.statusCode() != 200) {
                    throw new IOException("Service de taux indisponible (HTTP " + response.statusCode() + ")");
                }
                return parseFrankfurter(response.body());
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw new IOException("Récupération des taux interrompue", exception);
            }
        }
    }

    private static final class PreferencesRateCache implements RateCache {

        private static final Preferences PREFS = Preferences.userNodeForPackage(ExchangeRateService.class);

        @Override
        public RateSnapshot load() {
            try {
                String dateText = PREFS.get("date", null);
                if (dateText == null) {
                    return null;
                }
                LocalDate date = LocalDate.parse(dateText);
                Map<String, BigDecimal> rates = new HashMap<>();
                for (Currency currency : Currency.values()) {
                    if (currency == Currency.EUR) {
                        continue;
                    }
                    String value = PREFS.get(currency.getCode(), null);
                    if (value != null) {
                        BigDecimal rate = new BigDecimal(value);
                        if (rate.signum() > 0) {
                            rates.put(currency.getCode(), rate);
                        }
                    }
                }
                if (rates.isEmpty()) {
                    return null;
                }
                rates.put("EUR", BigDecimal.ONE);
                return new RateSnapshot(date, rates);
            } catch (RuntimeException exception) {
                return null;
            }
        }

        @Override
        public void save(RateSnapshot snapshot) {
            try {
                PREFS.clear();
                PREFS.put("date", snapshot.date().toString());
                for (Map.Entry<String, BigDecimal> entry : snapshot.ratesPerEur().entrySet()) {
                    PREFS.put(entry.getKey(), entry.getValue().toPlainString());
                }
                PREFS.flush();
            } catch (Exception ignored) {
                // Le cache est un secours : une erreur de préférences ne doit pas bloquer la conversion.
            }
        }
    }
}
