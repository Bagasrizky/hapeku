package com.smartphonemod.data;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Wilayah, mata uang, dan kurs. Kurs bawaan = perkiraan (unit per 1 USD); server menyegarkannya
 * dari internet (open.er-api.com) bila tersedia (lihat ExchangeRates).
 * Semua uang disimpan sebagai long "minor units" (nilai x 100) agar tidak ada galat desimal.
 */
public final class Regions {
    public record Region(String id, String name, String currency, String lang) {}

    public record Currency(String code, int decimals, double perUsd) {}

    public static final List<Region> ALL = List.of(
            new Region("US", "United States", "USD", "en"), new Region("ID", "Indonesia", "IDR", "id"),
            new Region("MY", "Malaysia", "MYR", "ms"), new Region("SG", "Singapore", "SGD", "en"),
            new Region("AU", "Australia", "AUD", "en"), new Region("GB", "United Kingdom", "GBP", "en"),
            new Region("CA", "Canada", "CAD", "en"), new Region("NZ", "New Zealand", "NZD", "en"),
            new Region("JP", "Japan", "JPY", "ja"), new Region("KR", "South Korea", "KRW", "ko"),
            new Region("CN", "China", "CNY", "zh"), new Region("HK", "Hong Kong", "HKD", "zh"),
            new Region("TW", "Taiwan", "TWD", "zh"), new Region("IN", "India", "INR", "en"),
            new Region("TH", "Thailand", "THB", "th"), new Region("PH", "Philippines", "PHP", "en"),
            new Region("VN", "Vietnam", "VND", "vi"), new Region("DE", "Germany", "EUR", "de"),
            new Region("FR", "France", "EUR", "fr"), new Region("ES", "Spain", "EUR", "es"),
            new Region("IT", "Italy", "EUR", "it"), new Region("NL", "Netherlands", "EUR", "en"),
            new Region("BR", "Brazil", "BRL", "pt"), new Region("MX", "Mexico", "MXN", "es"),
            new Region("AR", "Argentina", "ARS", "es"), new Region("ZA", "South Africa", "ZAR", "en"),
            new Region("NG", "Nigeria", "NGN", "en"), new Region("EG", "Egypt", "EGP", "en"),
            new Region("SA", "Saudi Arabia", "SAR", "en"), new Region("AE", "United Arab Emirates", "AED", "en"),
            new Region("TR", "Turkey", "TRY", "en"), new Region("RU", "Russia", "RUB", "en"),
            new Region("CH", "Switzerland", "CHF", "de"), new Region("SE", "Sweden", "SEK", "en"),
            new Region("NO", "Norway", "NOK", "en"), new Region("PL", "Poland", "PLN", "en"));

    /** Perkiraan offline (unit mata uang per 1 USD). */
    private static final Object[][] DEFAULT_RATES = {
            {"USD", 2, 1.0}, {"IDR", 0, 16300.0}, {"MYR", 2, 4.4}, {"SGD", 2, 1.31}, {"AUD", 2, 1.53}, {"GBP", 2, 0.78},
            {"CAD", 2, 1.37}, {"NZD", 2, 1.66}, {"JPY", 0, 150.0}, {"KRW", 0, 1400.0}, {"CNY", 2, 7.2}, {"HKD", 2, 7.8},
            {"TWD", 2, 32.0}, {"INR", 2, 85.0}, {"THB", 2, 34.0}, {"PHP", 2, 57.0}, {"VND", 0, 25500.0}, {"EUR", 2, 0.92},
            {"BRL", 2, 5.5}, {"MXN", 2, 19.0}, {"ARS", 2, 1000.0}, {"ZAR", 2, 18.0}, {"NGN", 2, 1550.0}, {"EGP", 2, 50.0},
            {"SAR", 2, 3.75}, {"AED", 2, 3.6725}, {"TRY", 2, 40.0}, {"RUB", 2, 90.0}, {"CHF", 2, 0.82}, {"SEK", 2, 10.0},
            {"NOK", 2, 10.5}, {"PLN", 2, 3.8}};

    public static final Map<String, Currency> CURRENCIES = new LinkedHashMap<>();

    static {
        for (Object[] r : DEFAULT_RATES) CURRENCIES.put((String) r[0], new Currency((String) r[0], (Integer) r[1], (Double) r[2]));
    }

    private Regions() {}

    public static Region find(String id) {
        for (Region r : ALL) if (r.id().equals(id)) return r;
        return ALL.get(0);
    }

    public static boolean valid(String id) {
        for (Region r : ALL) if (r.id().equals(id)) return true;
        return false;
    }

    /** Konversi minor units antar mata uang memakai peta kurs (unit per USD). */
    public static long convert(long minor, String from, String to, Map<String, Double> rates) {
        if (from.equals(to)) return minor;
        double rf = rates.getOrDefault(from, CURRENCIES.getOrDefault(from, CURRENCIES.get("USD")).perUsd());
        double rt = rates.getOrDefault(to, CURRENCIES.getOrDefault(to, CURRENCIES.get("USD")).perUsd());
        return BigDecimal.valueOf(minor).multiply(BigDecimal.valueOf(rt)).divide(BigDecimal.valueOf(rf), 0, RoundingMode.HALF_UP).longValue();
    }

    /** "IDR 1,630,000" / "USD 12.50" */
    public static String format(long minor, String code) {
        Currency c = CURRENCIES.getOrDefault(code, CURRENCIES.get("USD"));
        boolean neg = minor < 0;
        long abs = Math.abs(minor);
        long whole = abs / 100;
        String ws = String.format("%,d", whole);
        String s = c.decimals() == 0 ? ws : ws + "." + String.format("%02d", abs % 100);
        return code + " " + (neg ? "-" : "") + s;
    }

    /** Parse angka input pemain ("12.5") menjadi minor units; -1 bila tidak valid. */
    public static long parseMinor(String text) {
        try {
            BigDecimal b = new BigDecimal(text.trim());
            if (b.signum() <= 0) return -1;
            return b.multiply(BigDecimal.valueOf(100)).setScale(0, RoundingMode.DOWN).longValueExact();
        } catch (Exception e) {
            return -1;
        }
    }
}
