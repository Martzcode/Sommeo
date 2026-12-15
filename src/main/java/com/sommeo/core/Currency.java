package com.sommeo.core;

public enum Currency {
    EUR("EUR", "€", "Euro"),
    USD("USD", "$", "Dollar américain"),
    GBP("GBP", "£", "Livre sterling"),
    CHF("CHF", "CHF", "Franc suisse"),
    JPY("JPY", "¥", "Yen japonais"),
    CAD("CAD", "C$", "Dollar canadien"),
    AUD("AUD", "A$", "Dollar australien"),
    NZD("NZD", "NZ$", "Dollar néo-zélandais"),
    CNY("CNY", "¥", "Yuan chinois"),
    HKD("HKD", "HK$", "Dollar de Hong Kong"),
    SGD("SGD", "S$", "Dollar de Singapour"),
    SEK("SEK", "kr", "Couronne suédoise"),
    NOK("NOK", "kr", "Couronne norvégienne"),
    DKK("DKK", "kr", "Couronne danoise"),
    ISK("ISK", "kr", "Couronne islandaise"),
    PLN("PLN", "zł", "Zloty polonais"),
    CZK("CZK", "Kč", "Couronne tchèque"),
    HUF("HUF", "Ft", "Forint hongrois"),
    RON("RON", "lei", "Leu roumain"),
    TRY("TRY", "₺", "Livre turque"),
    ILS("ILS", "₪", "Shekel israélien"),
    INR("INR", "₹", "Roupie indienne"),
    IDR("IDR", "Rp", "Roupie indonésienne"),
    KRW("KRW", "₩", "Won sud-coréen"),
    MXN("MXN", "MX$", "Peso mexicain"),
    MYR("MYR", "RM", "Ringgit malaisien"),
    PHP("PHP", "₱", "Peso philippin"),
    THB("THB", "฿", "Baht thaïlandais"),
    ZAR("ZAR", "R", "Rand sud-africain"),
    BRL("BRL", "R$", "Réal brésilien");

    private final String code;
    private final String symbol;
    private final String label;

    Currency(String code, String symbol, String label) {
        this.code = code;
        this.symbol = symbol;
        this.label = label;
    }

    public String getCode() {
        return code;
    }

    public String getSymbol() {
        return symbol;
    }

    public String getLabel() {
        return label;
    }

    @Override
    public String toString() {
        return code + " (" + symbol + ")";
    }
}
