package com.petcare.service;

import com.petcare.config.MatchingProperties;
import com.petcare.domain.QuizResult;
import com.petcare.dto.*;
import com.petcare.repository.*;
import com.petcare.service.matching.MatchingStrategy;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.server.ResponseStatusException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service @Validated @Transactional(readOnly = true)
public class MatchingService {
    private final MatchingPetRepository pets;
    private final QuizResultRepository history;
    private final UserRepository users;
    private final MatchingProperties properties;
    private final Clock clock;
    private final Map<String, MatchingStrategy> strategies;

    public MatchingService(MatchingPetRepository pets, QuizResultRepository history, UserRepository users,
                           MatchingProperties properties, Clock clock, List<MatchingStrategy> strategies) {
        this.pets = pets; this.history = history; this.users = users; this.properties = properties; this.clock = clock;
        this.strategies = strategies.stream().collect(Collectors.toUnmodifiableMap(MatchingStrategy::key, Function.identity()));
    }
    public Map<String, String> options() {
        return strategies.values().stream().collect(Collectors.toMap(MatchingStrategy::key, MatchingStrategy::label,
            (a, b) -> a, TreeMap::new));
    }
    public String defaultStrategy() { return properties.getDefaultStrategy(); }

    @Transactional
    public QuizReport submit(@NotNull @Valid QuizAnswers answers, String strategyKey, String email) {
        String key = strategyKey == null || strategyKey.isBlank() ? defaultStrategy() : strategyKey;
        var strategy = strategies.get(key);
        if (strategy == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Chiến lược ghép đôi không hợp lệ.");
        var owner = email == null ? null : users.findByEmail(email)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy tài khoản."));
        var matches = strategy.match(answers, pets.findCandidates()).stream().limit(3).toList();
        var result = new QuizResult(owner, answers, key, strategy.label(), LocalDateTime.now(clock), matches);
        if (owner != null) history.save(result);
        return QuizReport.from(result);
    }

    public List<QuizSummary> history(String email) {
        return history(email, org.springframework.data.domain.Pageable.unpaged()).getContent();
    }
    public org.springframework.data.domain.Page<QuizSummary> history(String email, org.springframework.data.domain.Pageable pageable) {
        return history.findSummaries(email, pageable);
    }
    public QuizReport detail(Long id, String email) {
        return QuizReport.from(history.findByIdAndOwnerEmail(id, email)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy kết quả quiz của bạn.")));
    }

    /**
     * Gợi ý hiện tại chỉ giữ thú cưng còn bán, đối chiếu bằng một truy vấn gộp.
     * Giữ nguyên điểm và thứ tự; không sửa bản chụp trong session hoặc lịch sử đã lưu.
     */
    public QuizReport currentResults(QuizReport snapshot) {
        if (snapshot == null) return null;
        var available = availablePetIds(snapshot);
        return new QuizReport(snapshot.id(), snapshot.strategyLabel(), snapshot.createdAt(), snapshot.answers(),
            snapshot.matches().stream().filter(match -> available.contains(match.petId())).toList());
    }

    /** Trạng thái hiện tại chỉ dùng cho nhãn/liên kết; nội dung lịch sử vẫn là bản chụp lúc làm quiz. */
    public Set<Long> availablePetIds(QuizReport snapshot) {
        var ids = snapshot.matches().stream().map(QuizReport.Entry::petId).distinct().toList();
        return ids.isEmpty() ? Set.of() : Set.copyOf(pets.findAvailableIds(ids));
    }
}
