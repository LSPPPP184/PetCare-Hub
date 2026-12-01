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

/**
 * Điểm định dạng tiền duy nhất cho Java và Thymeleaf ({@code @money.format(amount)}).
 * Giả định: null hiển thị là 0 VNĐ; phần lẻ làm tròn HALF_UP đến đồng chỉ khi hiển thị,
 * không thay đổi BigDecimal đầu vào hay kết quả tính nghiệp vụ. Ký hiệu được đặt tường minh,
 * không phụ thuộc locale hoặc múi giờ máy chạy. Mỗi lần gọi tạo DecimalFormat riêng để
 * an toàn khi nhiều yêu cầu web chạy đồng thời.
 */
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

    /**
     * Tách tiền đã có đơn vị VNĐ khỏi thông báo để view chỉ áp dụng .money cho số tiền.
     * Không sửa, làm tròn hay sinh HTML từ chuỗi đầu vào, kể cả văn bản do người dùng nhập.
     * View phải xuất từng phần bằng th:text để giữ escape HTML. Khoảng trắng thường được
     * giữ nguyên như format(); CSS nowrap chịu trách nhiệm không ngắt số và đơn vị.
     */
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

    /** Mảnh văn bản thuần để template render an toàn, không phải đoạn HTML. */
    public record TextPart(String text, boolean money) {}
}
