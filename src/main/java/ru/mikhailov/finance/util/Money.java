package ru.mikhailov.finance.util;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

public final class Money {
    private static final DecimalFormat FORMAT =
            new DecimalFormat("#,##0.0", DecimalFormatSymbols.getInstance(Locale.US));

    private Money() {
    }

    public static String format(double value) {
        synchronized (FORMAT) {
            return FORMAT.format(value);
        }
    }
}
