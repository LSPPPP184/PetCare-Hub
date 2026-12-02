package com.petcare.service;

import com.petcare.config.LoyaltyProperties;
import com.petcare.dto.CustomerSummaryView;
import com.petcare.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Locale;

/** Danh bạ chỉ đọc: giới hạn tham số, tìm bằng truy vấn phân trang và không khóa khách hàng. */
@Service @RequiredArgsConstructor @Transactional(readOnly = true)
public class CustomerDirectoryService {
    private final CommerceAccess access;
    private final UserRepository users;
    private final LoyaltyProperties properties;

    public record Directory(Page<CustomerSummaryView> customers, String query) {}
    public Directory search(String query, String page, String size) {
        access.staff();
        String normalized = query == null ? "" : query.strip();
        if (normalized.length() > 254) normalized = normalized.substring(0, 254);
        String pattern = "%" + normalized.toLowerCase(Locale.ROOT).replace("!", "!!").replace("%", "!%")
            .replace("_", "!_").replace("[", "![") + "%";
        var result = users.searchCustomers(pattern, PageRequest.of(number(page, 0, 0, 1_000_000), number(size, 20, 1, 100)))
            .map(row -> {
                var tier = properties.tierFor(row.getTotalPoints());
                return new CustomerSummaryView(row.getId(), row.getFullName(), row.getEmail(), row.getPhone(), tier, properties.tier(tier).getName());
            });
        return new Directory(result, normalized);
    }
    private int number(String raw, int fallback, int min, int max) {
        try { return Math.max(min, Math.min(max, Integer.parseInt(raw))); }
        catch (NumberFormatException ex) { return fallback; }
    }
}
