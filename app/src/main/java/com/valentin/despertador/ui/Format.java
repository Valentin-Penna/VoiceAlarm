package com.valentin.despertador.ui;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.Locale;
import java.util.Set;

/** Textos de horas, días y duraciones. */
public final class Format {
    private static final String[] SHORT_DAYS = {"", "lun", "mar", "mié", "jue", "vie", "sáb", "dom"};
    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", Locale.forLanguageTag("es-ES"));

    private Format() {
    }

    public static String time(int hour, int minute) {
        return String.format(Locale.ROOT, "%02d:%02d", hour, minute);
    }

    public static String days(Set<Integer> days) {
        if (days.isEmpty()) return "Una vez";
        if (days.size() == 7) return "Todos los días";
        // Tres o más días seguidos: "Lun a vie"
        int first = Collections.min(days), last = Collections.max(days);
        if (days.size() >= 3 && last - first == days.size() - 1) {
            return SHORT_DAYS[first].substring(0, 1).toUpperCase() + SHORT_DAYS[first].substring(1) + " a " + SHORT_DAYS[last];
        }
        StringBuilder sb = new StringBuilder();
        int left = days.size();
        for (int d : days) {
            if (sb.length() > 0) sb.append(left == 1 ? " y " : ", ");
            sb.append(SHORT_DAYS[d]);
            left--;
        }
        return sb.substring(0, 1).toUpperCase() + sb.substring(1);
    }

    /** 510 → "8 h 30 min" */
    public static String duration(int minutes) {
        int h = minutes / 60;
        int m = minutes % 60;
        if (h == 0) return m + " min";
        if (m == 0) return h + " h";
        return h + " h " + m + " min";
    }

    /** Lo que falta para una hora: "7 h 32 min", "2 días y 3 h" o "menos de 1 min". */
    public static String until(long millis) {
        long minutes = (millis - System.currentTimeMillis() + 59_999) / 60_000;
        if (minutes <= 1) return "menos de 1 min";
        if (minutes < 24 * 60) return duration((int) minutes);
        long d = minutes / (24 * 60), h = minutes / 60 % 24;
        return d + (d == 1 ? " día" : " días") + (h > 0 ? " y " + h + " h" : "");
    }

    private static ZonedDateTime at(long millis) {
        return Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault());
    }

    public static String timeOf(long millis) {
        ZonedDateTime t = at(millis);
        return time(t.getHour(), t.getMinute());
    }

    public static String dayOf(long millis) {
        return SHORT_DAYS[at(millis).getDayOfWeek().getValue()];
    }

    /** "sábado, 7 de noviembre" */
    public static String dateOf(long millis) {
        return at(millis).format(DATE);
    }

    public static String times(int n) {
        return n == 1 ? "1 vez" : n + " veces";
    }
}
