package com.petcare;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/** Quét template và kiểm chứng chính bộ quét bằng mẫu vi phạm, không cần thư viện HTML. */
class MoneyTemplateTest {
    /** Ngoại lệ duy nhất: QUIZ_SCORE_PERCENT, điểm phù hợp match.scorePercent làm tròn hai chữ số. */
    private static final String QUIZ_SCORE_PERCENT = "${#numbers.formatDecimal(T(java.math.BigDecimal).valueOf(match.scorePercent)"
        + ".setScale(2, T(java.math.RoundingMode).HALF_UP), 1, 2)}";
    private static final Pattern DISPLAY_ATTRIBUTE = Pattern.compile("(?s)\\bth:(?:text|utext)\\s*=\\s*([\"'])(.*?)\\1");
    private static final Pattern INLINE_EXPRESSION = Pattern.compile("(?s)\\[\\[(.*?)]]|\\[\\((.*?)\\)]");
    private static final Pattern UNIT = Pattern.compile("(?iuU)(?:VNĐ|VND|₫|(?<!\\p{L})đ(?!\\p{L}))");
    private static final Pattern LEGACY_UNIT = Pattern.compile("(?iuU)(?:₫|\\bVND\\b|\\bvnđ\\b)");
    private static final Pattern LITERAL_MONEY = Pattern.compile("(?iuU)[0-9][0-9.,]*[\\s\\u00a0]*(?:VNĐ|VND|đ\\b|₫)");
    private static final Pattern DECIMAL_ZERO = Pattern.compile("(?<![0-9.])[0-9]+\\.00(?![0-9.])");
    private static final Pattern RAW_AMOUNT = Pattern.compile(
        "(?i)\\b(?:[a-z]*price|petSizeSurcharge|[a-z]*amount|tierDiscount|voucherDiscount|total)\\b");
    private static final Pattern NUMBER_FORMATTER = Pattern.compile("#numbers\\s*\\.\\s*format\\w*\\s*\\(");
    private static final Pattern TAG = Pattern.compile("(?s)<(?:[^>\"']|\"[^\"]*\"|'[^']*')*>");

    private static List<String> violations(String template, String source) {
        var errors = new ArrayList<String>();
        // Chỉ bỏ đúng thuộc tính đã duyệt, không bỏ qua phần còn lại của trang quiz.
        var checked = template.equals("matching/results.html")
            ? source.replace("th:text=\"" + QUIZ_SCORE_PERCENT + "\"", "") : source;
        if (NUMBER_FORMATTER.matcher(checked).find()) errors.add("Định dạng số ngoài ngoại lệ QUIZ_SCORE_PERCENT");
        if (LEGACY_UNIT.matcher(checked.replace("VNĐ", "")).find()) errors.add("Đơn vị tiền cũ");
        var attributes = DISPLAY_ATTRIBUTE.matcher(checked);
        while (attributes.find()) checkExpression(attributes.group(2), errors);
        var inline = INLINE_EXPRESSION.matcher(checked);
        while (inline.find()) checkExpression(inline.group(1) == null ? inline.group(2) : inline.group(1), errors);
        var text = TAG.matcher(checked).replaceAll("").replace("&nbsp;", " ").replace("&#160;", " ");
        if (LITERAL_MONEY.matcher(text).find()) errors.add("Số tiền viết trực tiếp trong văn bản");
        if (DECIMAL_ZERO.matcher(text).find()) errors.add("Phần lẻ .00 viết trực tiếp trong văn bản");
        return errors;
    }

    private static void checkExpression(String expression, List<String> errors) {
        if (UNIT.matcher(expression).find() || DECIMAL_ZERO.matcher(expression).find())
            errors.add("Ghép đơn vị hoặc số tiền thô trong biểu thức hiển thị");
        if (RAW_AMOUNT.matcher(expression).find() && !expression.contains("@money.format("))
            errors.add("Hiển thị trường tiền không qua MoneyFormatter");
    }

    @Test void allTemplatesUseTheSharedFormatterForMoney() throws Exception {
        var root = Path.of("src/main/resources/templates");
        try (var files = Files.walk(root)) {
            for (var path : files.filter(p -> p.toString().endsWith(".html")).toList()) {
                assertThat(violations(root.relativize(path).toString().replace('\\', '/'), Files.readString(path)))
                    .as("Template %s", path).isEmpty();
            }
        }
    }

    static Stream<String> invalidTemplates() {
        return Stream.of(
            "<p th:text=\"${product.price + ' VNĐ'}\"></p>",
            "<p th:text=\"${product.price} + ' VNĐ'\"></p>",
            "<p th:utext=\"${product.price} + ' VNĐ'\"></p>",
            "<p th:utext=\"|${product.price} VNĐ|\"></p>",
            "<p th:text='${product.price}'></p>",
            "<p>[[${product.price} + ' VNĐ']]</p>",
            "<p>[(${product.price} + ' VNĐ')]</p>",
            "<p>[[${product.price + ' đ'}]]</p>",
            "<p>[(${product.price})] VNĐ</p>",
            "<p>80.000 VNĐ</p>", "<p>80000 VND</p>", "<p>80.000đ</p>", "<p>80.000 ₫</p>",
            "<p><span>80.000</span> VNĐ</p>", "<p>80.000&nbsp;VNĐ</p>",
            "<p>80000.00</p>", "<p th:text=\"'80000.00'\"></p>",
            "<p>[[${#numbers.formatDecimal(product.price, 1, 2)}]]</p>",
            "<p th:text=\"${#numbers.formatInteger(product.price, 1)}\"></p>",
            "<p th:text=\"${#numbers . formatDecimal(product.price, 1, 2)}\"></p>",
            "<p th:text=\"${@money.format(product.price)} + ' VNĐ'\"></p>"
        );
    }

    @ParameterizedTest @MethodSource("invalidTemplates")
    void rejectsViolationsIncludingInsideQuizPage(String source) {
        assertThat(violations("commerce/cart.html", source)).isNotEmpty();
        assertThat(violations("matching/results.html", source)).isNotEmpty();
    }

    @Test void quizExceptionIsLimitedToTheNamedExpressionAndFile() {
        var approved = "<span th:text=\"" + QUIZ_SCORE_PERCENT + "\"></span>% phù hợp";
        assertThat(violations("matching/results.html", approved)).isEmpty();
        assertThat(violations("commerce/cart.html", approved)).isNotEmpty();
        assertThat(violations("matching/results.html", approved.replace("match.scorePercent", "match.price"))).isNotEmpty();
        assertThat(violations("matching/results.html", approved
            + "<span th:text=\"${#numbers.formatInteger(product.price, 1)}\"></span>")).isNotEmpty();
    }

    @ParameterizedTest @ValueSource(strings = {
        "<p th:text=\"${@money.format(product.price)}\"></p>",
        "<p>Tổng tiền: [[${@money.format(cart.total)}]]</p>",
        "<p>Doanh thu (VNĐ)</p>", "<p>100 điểm</p>",
        "<input type=\"number\" name=\"basePrice\" value=\"80000.00\" step=\"0.01\">",
        "<span th:text=\"${part.text}\"></span>"
    })
    void acceptsSharedFormatterAndNonMoneyContent(String source) {
        assertThat(violations("commerce/cart.html", source)).isEmpty();
    }
}
