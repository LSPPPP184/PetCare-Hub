package com.petcare;

import org.junit.jupiter.api.Test;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/** Ngoại lệ cố định từ main ad9df56: giữ kiến trúc cũ, cấm formatter và phụ thuộc mới. */
class DomainDependencyTest {
    private static final Pattern IMPORT = Pattern.compile(
        "(?m)^\\s*import\\s+(?:static\\s+)?(com\\.petcare\\.(?:config|dto|controller)\\.[\\w.*]+)\\s*;");
    // Người dùng chọn giữ domain đúng main; không dùng ngoại lệ chung theo package.
    private static final Set<String> EXISTING_ON_MAIN = """
        Accessory.java:com.petcare.dto.ProductForm
        GroomingService.java:com.petcare.dto.ProductForm
        LoyaltyAccount.java:com.petcare.config.LoyaltyProperties
        MonthlyCarePackage.java:com.petcare.dto.ProductForm
        Pet.java:com.petcare.dto.ProductForm
        PetProfile.java:com.petcare.dto.PetProfileForm
        Product.java:com.petcare.dto.ProductForm
        QuizMatchSnapshot.java:com.petcare.dto.MatchResult
        QuizResult.java:com.petcare.dto.*
        ServiceItem.java:com.petcare.dto.ProductForm
        VetService.java:com.petcare.dto.ProductForm
        discount/AbstractTierDiscount.java:com.petcare.config.LoyaltyProperties
        discount/BronzeDiscount.java:com.petcare.config.LoyaltyProperties
        discount/DiscountStrategyFactory.java:com.petcare.config.LoyaltyProperties
        discount/GoldDiscount.java:com.petcare.config.LoyaltyProperties
        discount/PlatinumDiscount.java:com.petcare.config.LoyaltyProperties
        discount/SilverDiscount.java:com.petcare.config.LoyaltyProperties
        factory/ProductFactory.java:com.petcare.dto.ProductForm
        """.lines().map(String::strip).filter(s -> !s.isEmpty()).collect(Collectors.toUnmodifiableSet());

    private static boolean allowed(String file, String dependency) {
        return !dependency.contains("MoneyFormatter") && EXISTING_ON_MAIN.contains(file + ":" + dependency);
    }

    @Test void domainDoesNotDependOnMoneyFormatterOrIntroduceNewPresentationImports() throws Exception {
        var root = Path.of("src/main/java/com/petcare/domain");
        try (var paths = Files.walk(root)) {
            for (var path : paths.filter(p -> p.toString().endsWith(".java")).toList()) {
                var source = Files.readString(path);
                assertThat(source).as("Domain không được biết MoneyFormatter: %s", path).doesNotContain("MoneyFormatter");
                var imports = IMPORT.matcher(source);
                while (imports.find()) {
                    assertThat(allowed(root.relativize(path).toString().replace('\\', '/'), imports.group(1)))
                        .as("Phụ thuộc mới ở %s: %s", path, imports.group(1)).isTrue();
                }
            }
        }
    }

    @Test void baselineCannotAuthorizeFormatterOrImportsInAnotherClass() {
        assertThat(allowed("GroomingService.java", "com.petcare.dto.ProductForm")).isTrue();
        assertThat(allowed("GroomingService.java", "com.petcare.config.MoneyFormatter")).isFalse();
        assertThat(allowed("GroomingService.java", "com.petcare.config.LoyaltyProperties")).isFalse();
        assertThat(allowed("GroomingService.java", "com.petcare.controller.ProductController")).isFalse();
        assertThat(allowed("NewEntity.java", "com.petcare.dto.ProductForm")).isFalse();
    }
}
