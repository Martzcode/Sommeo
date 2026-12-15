package com.sommeo.core;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExchangeRateServiceTest {

    private static final String SAMPLE_JSON = """
            {"amount":1.0,"base":"EUR","date":"2026-12-15","rates":{"USD":1.16,"GBP":0.85,"JPY":183.42,"BGN":1.9558}}
            """;

    private static ExchangeRateService.RateSnapshot snapshot() {
        return new ExchangeRateService.RateSnapshot(LocalDate.of(2026, 12, 15), Map.of(
                "EUR", BigDecimal.ONE,
                "USD", new BigDecimal("1.16"),
                "GBP", new BigDecimal("0.85")));
    }

    @Test
    void parsesFrankfurterResponse() throws IOException {
        ExchangeRateService.RateSnapshot snapshot = ExchangeRateService.parseFrankfurter(SAMPLE_JSON);
        assertEquals(LocalDate.of(2026, 12, 15), snapshot.date());
        assertEquals(new BigDecimal("1.16"), snapshot.rate(Currency.USD));
        assertEquals(new BigDecimal("183.42"), snapshot.rate(Currency.JPY));
        assertEquals(BigDecimal.ONE, snapshot.rate(Currency.EUR));
        assertFalse(snapshot.supports(Currency.CAD));
    }

    @Test
    void rejectsInvalidResponse() {
        assertThrows(IOException.class, () -> ExchangeRateService.parseFrankfurter("{}"));
        assertThrows(IOException.class, () -> ExchangeRateService.parseFrankfurter("{\"date\":\"2026-12-15\",\"rates\":{}}"));
    }

    @Test
    void convertsBetweenCurrenciesUsingEurBase() throws IOException {
        ExchangeRateService service = new ExchangeRateService(() -> snapshot(), new InMemoryCache());
        ExchangeRateService.ConversionResult result = service.convert(new BigDecimal("100"), Currency.EUR, Currency.USD);
        assertEquals(new BigDecimal("116.00"), result.convertedAmount());
        assertEquals(LocalDate.of(2026, 12, 15), result.rateDate());
        assertFalse(result.fromStoredRates());

        ExchangeRateService.ConversionResult reverse = service.convert(new BigDecimal("116"), Currency.USD, Currency.EUR);
        assertEquals(new BigDecimal("100.00"), reverse.convertedAmount());
        assertTrue(reverse.fromStoredRates());

        ExchangeRateService.ConversionResult cross = service.convert(new BigDecimal("116"), Currency.USD, Currency.GBP);
        assertEquals(new BigDecimal("85.00"), cross.convertedAmount());
    }

    @Test
    void refreshStoresRatesAndConversionsReuseThemWithoutNetwork() throws IOException {
        InMemoryCache cache = new InMemoryCache();
        AtomicInteger calls = new AtomicInteger();
        ExchangeRateService service = new ExchangeRateService(() -> {
            calls.incrementAndGet();
            return snapshot();
        }, cache);

        ExchangeRateService.RateSnapshot refreshed = service.refresh();
        assertEquals(LocalDate.of(2026, 12, 15), refreshed.date());
        assertEquals(LocalDate.of(2026, 12, 15), cache.load().date());
        assertEquals(1, calls.get());

        ExchangeRateService.ConversionResult first = service.convert(new BigDecimal("100"), Currency.EUR, Currency.USD);
        ExchangeRateService.ConversionResult second = service.convert(new BigDecimal("50"), Currency.EUR, Currency.USD);
        assertEquals(new BigDecimal("116.00"), first.convertedAmount());
        assertEquals(new BigDecimal("58.00"), second.convertedAmount());
        assertTrue(first.fromStoredRates());
        assertEquals(1, calls.get());
    }

    @Test
    void refreshUpdatesRatesAlreadyStoredInCache() throws IOException {
        InMemoryCache cache = new InMemoryCache();
        cache.save(new ExchangeRateService.RateSnapshot(LocalDate.of(2026, 12, 14), Map.of(
                "EUR", BigDecimal.ONE,
                "USD", new BigDecimal("1.10"),
                "GBP", new BigDecimal("0.84"))));
        ExchangeRateService service = new ExchangeRateService(() -> snapshot(), cache);

        ExchangeRateService.ConversionResult beforeRefresh = service.convert(new BigDecimal("100"), Currency.EUR, Currency.USD);
        assertEquals(new BigDecimal("110.00"), beforeRefresh.convertedAmount());
        assertEquals(LocalDate.of(2026, 12, 14), beforeRefresh.rateDate());

        service.refresh();
        ExchangeRateService.ConversionResult afterRefresh = service.convert(new BigDecimal("100"), Currency.EUR, Currency.USD);
        assertEquals(new BigDecimal("116.00"), afterRefresh.convertedAmount());
        assertEquals(LocalDate.of(2026, 12, 15), afterRefresh.rateDate());
    }

    @Test
    void refreshFailureKeepsLastStoredRatesAvailable() throws IOException {
        InMemoryCache cache = new InMemoryCache();
        cache.save(snapshot());
        ExchangeRateService service = new ExchangeRateService(() -> {
            throw new IOException("offline");
        }, cache);

        assertThrows(IOException.class, service::refresh);
        ExchangeRateService.ConversionResult result = service.convert(new BigDecimal("10"), Currency.EUR, Currency.GBP);
        assertEquals(new BigDecimal("8.50"), result.convertedAmount());
        assertTrue(result.fromStoredRates());
    }

    @Test
    void returnsIdentityWithoutNetworkForSameCurrency() throws IOException {
        ExchangeRateService service = new ExchangeRateService(() -> {
            throw new IOException("network should not be called");
        }, new InMemoryCache());
        ExchangeRateService.ConversionResult result = service.convert(new BigDecimal("12.345"), Currency.EUR, Currency.EUR);
        assertEquals(new BigDecimal("12.35"), result.convertedAmount());
        assertEquals(BigDecimal.ONE, result.rate());
        assertFalse(result.fromStoredRates());
    }

    @Test
    void fallsBackToCacheWhenNetworkFails() throws IOException {
        InMemoryCache cache = new InMemoryCache();
        cache.save(snapshot());
        ExchangeRateService service = new ExchangeRateService(() -> {
            throw new IOException("offline");
        }, cache);
        ExchangeRateService.ConversionResult result = service.convert(new BigDecimal("10"), Currency.EUR, Currency.GBP);
        assertEquals(new BigDecimal("8.50"), result.convertedAmount());
        assertTrue(result.fromStoredRates());
        assertEquals(LocalDate.of(2026, 12, 15), result.rateDate());
    }

    @Test
    void failsWhenNetworkAndCacheAreUnavailable() {
        ExchangeRateService service = new ExchangeRateService(() -> {
            throw new IOException("offline");
        }, new InMemoryCache());
        assertThrows(IOException.class, () -> service.convert(BigDecimal.TEN, Currency.EUR, Currency.USD));
    }

    @Test
    void rejectsUnsupportedCurrency() {
        ExchangeRateService.RateSnapshot snapshot = new ExchangeRateService.RateSnapshot(
                LocalDate.of(2026, 12, 15), Map.of("EUR", BigDecimal.ONE));
        ExchangeRateService service = new ExchangeRateService(() -> snapshot, new InMemoryCache());
        assertThrows(IOException.class, () -> service.convert(BigDecimal.TEN, Currency.EUR, Currency.USD));
    }

    private static final class InMemoryCache implements ExchangeRateService.RateCache {
        private ExchangeRateService.RateSnapshot snapshot;

        @Override
        public ExchangeRateService.RateSnapshot load() {
            return snapshot;
        }

        @Override
        public void save(ExchangeRateService.RateSnapshot snapshot) {
            this.snapshot = snapshot;
        }
    }
}
