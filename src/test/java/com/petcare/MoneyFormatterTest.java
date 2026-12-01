package com.petcare;

import com.petcare.config.MoneyFormatter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

class MoneyFormatterTest {
    @ParameterizedTest @ResourceLock(Resources.LOCALE)
    @CsvSource(delimiter = '|', textBlock = """
        0 | 0 VNĐ
        1 | 1 VNĐ
        950 | 950 VNĐ
        999 | 999 VNĐ
        1000 | 1.000 VNĐ
        80000 | 80.000 VNĐ
        80000.00 | 80.000 VNĐ
        1234567 | 1.234.567 VNĐ
        1000000000 | 1.000.000.000 VNĐ
        -10000 | -10.000 VNĐ
        1234.49 | 1.234 VNĐ
        1234.50 | 1.235 VNĐ
        -1234.49 | -1.234 VNĐ
        -1234.50 | -1.235 VNĐ
        999.50 | 1.000 VNĐ
        1234567890123456789012345678901234567890.50 | 1.234.567.890.123.456.789.012.345.678.901.234.567.891 VNĐ
        """)
    void formatsWithoutChangingValueOrScale(BigDecimal amount, String expected) {
        var original = amount.toPlainString();
        var originalLocale = Locale.getDefault();
        var originalFormat = Locale.getDefault(Locale.Category.FORMAT);
        var originalDisplay = Locale.getDefault(Locale.Category.DISPLAY);
        try {
            for (var locale : List.of(Locale.US, Locale.GERMANY, Locale.forLanguageTag("vi-VN"))) {
                Locale.setDefault(locale);
                assertThat(MoneyFormatter.format(amount)).isEqualTo(expected);
                assertThat(amount.toPlainString()).isEqualTo(original);
            }
        } finally {
            Locale.setDefault(originalLocale);
            Locale.setDefault(Locale.Category.FORMAT, originalFormat);
            Locale.setDefault(Locale.Category.DISPLAY, originalDisplay);
        }
    }

    @Test void nullMeansZero() {
        assertThat(MoneyFormatter.format(null)).isEqualTo("0 VNĐ");
    }

    @Test void partsPreserveTextAndOnlyMarkAmountsForWrapping() {
        var text = "Đổi 100 điểm: 10.000 VNĐ; giảm -950 VNĐ, còn 0 VNĐ. <script>&</script>";
        var parts = MoneyFormatter.parts(text);
        assertThat(parts.stream().map(MoneyFormatter.TextPart::text).collect(java.util.stream.Collectors.joining()))
            .isEqualTo(text);
        assertThat(parts.stream().filter(MoneyFormatter.TextPart::money).map(MoneyFormatter.TextPart::text))
            .containsExactly("10.000 VNĐ", "-950 VNĐ", "0 VNĐ");
        assertThat(parts.getLast().money()).isFalse();
        assertThat(parts.getLast().text()).isEqualTo(". <script>&</script>");
        assertThat(MoneyFormatter.parts(null)).isEmpty();
        assertThat(MoneyFormatter.parts("")).isEmpty();
        assertThat(MoneyFormatter.parts("Không có tiền: 100 điểm."))
            .containsExactly(new MoneyFormatter.TextPart("Không có tiền: 100 điểm.", false));
    }

    @Test @ResourceLock(Resources.LOCALE)
    void defaultLocaleDoesNotAffectAnyAmount() {
        var original = Locale.getDefault();
        var originalFormat = Locale.getDefault(Locale.Category.FORMAT);
        var originalDisplay = Locale.getDefault(Locale.Category.DISPLAY);
        try {
            for (var locale : List.of(Locale.US, Locale.GERMANY, Locale.forLanguageTag("vi-VN"))) {
                Locale.setDefault(locale);
                assertThat(MoneyFormatter.format(new BigDecimal("80000.00"))).isEqualTo("80.000 VNĐ");
                assertThat(MoneyFormatter.format(new BigDecimal("1234567.50"))).isEqualTo("1.234.568 VNĐ");
                assertThat(MoneyFormatter.format(new BigDecimal("-10000.5"))).isEqualTo("-10.001 VNĐ");
                assertThat(MoneyFormatter.format(null)).isEqualTo("0 VNĐ");
            }
        } finally {
            Locale.setDefault(original);
            Locale.setDefault(Locale.Category.FORMAT, originalFormat);
            Locale.setDefault(Locale.Category.DISPLAY, originalDisplay);
        }
    }

    @Test void concurrentRequestsDoNotShareDecimalFormatState() {
        IntStream.range(0, 1000).parallel().forEach(i -> {
            assertThat(MoneyFormatter.format(new BigDecimal("1234567.50"))).isEqualTo("1.234.568 VNĐ");
            assertThat(MoneyFormatter.format(new BigDecimal("-10000"))).isEqualTo("-10.000 VNĐ");
        });
    }
}
