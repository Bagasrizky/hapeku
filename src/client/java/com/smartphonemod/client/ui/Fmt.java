package com.smartphonemod.client.ui;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public final class Fmt {
    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("dd/MM HH:mm");

    private Fmt() {}

    public static String dateTime(long millis) {
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(millis), ZoneId.systemDefault()).format(DT);
    }

    private static final DateTimeFormatter HM = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DM = DateTimeFormatter.ofPattern("dd/MM");

    /** Hari ini = jam, selain itu = tanggal (gaya aplikasi pesan). */
    public static String shortTime(long millis) {
        LocalDateTime t = LocalDateTime.ofInstant(Instant.ofEpochMilli(millis), ZoneId.systemDefault());
        return t.toLocalDate().equals(LocalDateTime.now().toLocalDate()) ? t.format(HM) : t.format(DM);
    }

    public static String hm(long millis) {
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(millis), ZoneId.systemDefault()).format(HM);
    }

    public static String mmss(long seconds) {
        return String.format("%02d:%02d", seconds / 60, seconds % 60);
    }
}
