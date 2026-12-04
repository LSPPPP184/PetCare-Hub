package com.petcare.config;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

@Component("money")
public class MoneyFormatter {
    private static final Pattern TEXT_AMOUNT = Pattern.compile(
        "(?<![\\p{L}\\p{N}.,+\\-])-?(?:[0-9]{1,3}(?:\\.[0-9]{3})+|[0-9]+)[ \\u00a0]VNĐ(?![\\p{L}\\p{N}])");

    public static String format(BigDecimal amount) {
        var symbols = DecimalFormatSymbols.getInstance(Locale.ROOT);
        symbols.setGroupingSeparator('.');
        symbols.setDecimalSeparator(',');
        symbols.setZeroDigit('0');
        symbols.setMinusSign('-');
        var formatter = new DecimalFormat("#,##0", symbols);
        formatter.setRoundingMode(RoundingMode.HALF_UP);
        return formatter.format(amount == null ? BigDecimal.ZERO : amount) + " VNĐ";
    }

        public static List<TextPart> parts(String text) {
        if (text == null || text.isEmpty()) return List.of();
        var parts = new ArrayList<TextPart>();
        var matcher = TEXT_AMOUNT.matcher(text);
        int start = 0;
        while (matcher.find()) {
            if (start < matcher.start()) parts.add(new TextPart(text.substring(start, matcher.start()), false));
            parts.add(new TextPart(matcher.group(), true));
            start = matcher.end();
        }
        if (start < text.length()) parts.add(new TextPart(text.substring(start), false));
        return List.copyOf(parts);
    }

        public record TextPart(String text, boolean money) {}
}
