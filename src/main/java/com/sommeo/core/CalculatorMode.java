package com.sommeo.core;

public enum CalculatorMode {
    NORMAL("Normal", "Calculs courants", "="),
    MONETARY("Monétaire", "Opérations sur les montants", "€"),
    SCIENTIFIC("Scientifique", "Fonctions avancées", "∑"),
    GRAPHING("Graphique", "Tracé de fonctions", "∿"),
    ACCOUNTING("Comptabilité", "TVA, marges et échéances", "▦"),
    ENGINEERING("Ingénierie", "Conversions et calculs techniques", "⚙"),
    HEALTH("Santé", "Dosages et indicateurs cliniques", "✚"),
    CONSTRUCTION("Construction", "Surfaces, volumes et matériaux", "⬒");

    private final String label;
    private final String description;
    private final String symbol;

    CalculatorMode(String label, String description, String symbol) {
        this.label = label;
        this.description = description;
        this.symbol = symbol;
    }

    public String getLabel() {
        return label;
    }

    public String getDescription() {
        return description;
    }

    public String getSymbol() {
        return symbol;
    }

    public boolean isProfessional() {
        return ordinal() >= ACCOUNTING.ordinal();
    }
}
