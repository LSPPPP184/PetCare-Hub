package com.petcare;

import com.petcare.config.MatchingProperties;
import com.petcare.domain.*;
import com.petcare.dto.HomeSize;
import com.petcare.dto.QuizReport;
import com.petcare.repository.*;
import com.petcare.service.MatchingService;
import com.petcare.service.matching.*;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import java.time.*;
import java.util.List;
import java.util.Optional;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class MatchingServiceTest {
    @Test void currentResultsUseOneBulkQueryAndPreserveScoresOrderAndSnapshot() {
        var pets = mock(MatchingPetRepository.class);
        var history = mock(QuizResultRepository.class);
        var users = mock(UserRepository.class);
        var strategy = mock(MatchingStrategy.class);
        when(strategy.key()).thenReturn("weighted");
        var service = new MatchingService(pets, history, users, new MatchingProperties(),
            Clock.fixed(Instant.parse("2026-12-02T01:00:00Z"), ZoneOffset.UTC), List.of(strategy));
        clearInvocations(strategy);
        var entries = List.of(
            new QuizReport.Entry(1L, "Mèo Một", 98.125, List.of("Lý do một"), "Giải thích một"),
            new QuizReport.Entry(2L, "Mèo Hai", 87.25, List.of("Lý do hai"), "Giải thích hai"),
            new QuizReport.Entry(3L, "Mèo Ba", 76.375, List.of("Lý do ba"), "Giải thích ba"));
        var snapshot = new QuizReport(9L, "Cân bằng", LocalDateTime.of(2026, 12, 2, 8, 0),
            MatchingStrategyTest.answers(HomeSize.LARGE, false, 3, 2, 3, false, 3), entries);
        // Kết quả truy vấn không cần cùng thứ tự với bản chụp.
        when(pets.findAvailableIds(List.of(1L, 2L, 3L))).thenReturn(List.of(3L, 1L));
        var current = service.currentResults(snapshot);
        assertThat(current.matches()).containsExactly(entries.get(0), entries.get(2));
        assertThat(current).usingRecursiveComparison().ignoringFields("matches").isEqualTo(snapshot);
        assertThat(snapshot.matches()).containsExactlyElementsOf(entries);
        verify(pets).findAvailableIds(List.of(1L, 2L, 3L));
        verifyNoMoreInteractions(pets);
        verifyNoInteractions(strategy, history, users);
    }

    @Test void missingOrEmptyCurrentResultsDoNotQueryProducts() {
        var pets = mock(MatchingPetRepository.class);
        var service = new MatchingService(pets, mock(QuizResultRepository.class), mock(UserRepository.class),
            new MatchingProperties(), Clock.fixed(Instant.EPOCH, ZoneOffset.UTC), List.of());
        assertThat(service.currentResults(null)).isNull();
        var empty = new QuizReport(null, "Cân bằng", LocalDateTime.of(2026, 12, 2, 8, 0),
            MatchingStrategyTest.answers(HomeSize.LARGE, false, 3, 2, 3, false, 3), List.of());
        assertThat(service.currentResults(empty)).isEqualTo(empty);
        assertThat(service.availablePetIds(empty)).isEmpty();
        verifyNoInteractions(pets);
    }

    @Test void configuredStrategyAndInjectedClockAreUsedWithoutSavingGuest() {
        var pets = mock(MatchingPetRepository.class);
        var history = mock(QuizResultRepository.class);
        var users = mock(UserRepository.class);
        var properties = new MatchingProperties(); properties.setDefaultStrategy("budget-first");
        var clock = Clock.fixed(Instant.parse("2026-12-31T17:00:00Z"), ZoneId.of("Asia/Ho_Chi_Minh"));
        var service = new MatchingService(pets, history, users, properties, clock,
            List.of(new WeightedScoreStrategy(properties), new BudgetFirstStrategy(properties)));
        when(pets.findCandidates()).thenReturn(List.of());
        var answers = MatchingStrategyTest.answers(HomeSize.SMALL, false, 1, 1, 1, false, 1);
        var report = service.submit(answers, null, null);
        assertThat(report.strategyLabel()).isEqualTo("Ưu tiên ngân sách");
        assertThat(report.createdAt()).isEqualTo(LocalDateTime.of(2027, 1, 1, 0, 0));
        verifyNoInteractions(history, users);
        when(users.findByEmail("customer@test.vn")).thenReturn(Optional.of(new User("Khách", "customer@test.vn", "hash", "", Role.CUSTOMER)));
        service.submit(answers, "weighted", "customer@test.vn");
        verify(history).save(any(QuizResult.class));
        assertThatThrownBy(() -> service.submit(answers, "unknown", null)).isInstanceOf(ResponseStatusException.class);
    }
}
