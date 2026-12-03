package com.petcare;

import com.petcare.domain.*;
import com.petcare.dto.*;
import com.petcare.repository.*;
import com.petcare.service.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.util.HtmlUtils;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:matching_web;MODE=MSSQLServer;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc @ActiveProfiles("test") @Import(MatchingWebTest.FixedTime.class)
class MatchingWebTest {
    @TestConfiguration static class FixedTime {
        @Bean @Primary Clock matchingClock() {
            return Clock.fixed(Instant.parse("2026-12-02T01:00:00Z"), ZoneId.of("Asia/Ho_Chi_Minh"));
        }
    }
    @Autowired MockMvc mvc;
    @Autowired MatchingPetRepository pets;
    @Autowired QuizResultRepository history;
    @Autowired ProductService products;
    @Autowired MatchingService matching;
    @Autowired PlatformTransactionManager transactions;
    private <T> T db(Supplier<T> work) { return new TransactionTemplate(transactions).execute(s -> work.get()); }

    @BeforeEach void setup() {
        history.deleteAll(); pets.deleteAll();
        for (int i = 1; i <= 4; i++) {
            var pet = MatchingStrategyTest.pet(i, 1, i, true, 1, 1, 1, 1, 1);
            ReflectionTestUtils.setField(pet, "id", null);
            pets.saveAndFlush(pet);
        }
    }
    private MockHttpServletRequestBuilder quiz() {
        return post("/quiz").with(csrf()).param("homeSize", "LARGE").param("hasChildren", "true")
            .param("activityLevel", "3").param("freeHoursPerDay", "2").param("budgetLevel", "3")
            .param("furAllergy", "false").param("experienceLevel", "3");
    }

    private MockHttpServletRequestBuilder viewer(MockHttpServletRequestBuilder request, String role) {
        return role.equals("GUEST") ? request : request.with(user("customer@petcare.vn").roles(role));
    }
    private void visibility(Long id, String action) throws Exception {
        mvc.perform(post("/staff/products/{id}/" + action, id).with(user("staff@petcare.vn").roles("STAFF"))
                .with(csrf()).param("version", Long.toString(pets.findById(id).orElseThrow().getVersion())))
            .andExpect(status().is3xxRedirection());
    }

    private void assertNoScoreExplanation(String html) {
        assertThat(html).doesNotContain("Đáp án và cách tính điểm", "Vì sao được điểm này?",
            "Xem công thức và điểm thành phần", "Lọc trước khi chấm", "Điểm = tổng",
            "Điểm = 100", "Cộng điểm thành phần", "Đáp án: nhà", "Đây là gợi ý theo hồ sơ",
            "pc-match-overview", "pc-formula", "pc-explanation");
        // Menu chung vẫn dùng details/summary; chỉ phần nội dung kết quả không còn mục công thức.
        var main = Pattern.compile("<main\\b[^>]*>(.*?)</main>", Pattern.DOTALL).matcher(html);
        assertThat(main.find()).isTrue();
        assertThat(main.group(1)).doesNotContain("<details", "<summary");
    }

    private void assertResultCards(String html, List<QuizReport.Entry> matches, Long unavailablePetId) {
        assertNoScoreExplanation(html);
        assertThat(html).containsPattern("<h1>Kết quả ghép đôi thú cưng</h1>\\s*<div class=\"pc-match-grid\">");
        var cards = Pattern.compile("<article\\b[^>]*\\bpc-match-card\\b[^>]*>(.*?)</article>", Pattern.DOTALL)
            .matcher(html).results().map(m -> m.group(1)).toList();
        assertThat(cards).hasSize(matches.size());
        for (int i = 0; i < matches.size(); i++) {
            var match = matches.get(i);
            var card = cards.get(i);
            var displayedScore = BigDecimal.valueOf(match.scorePercent()).setScale(2, RoundingMode.HALF_UP);
            assertThat(card).contains("<h2 class=\"h4\">" + (i + 1) + ". " + HtmlUtils.htmlEscape(match.petName(), "UTF-8") + "</h2>",
                "<span>" + displayedScore + "</span>% phù hợp",
                "<progress class=\"pc-score\" max=\"100\" value=\"" + match.scorePercent() + "\"",
                "aria-label=\"Mức phù hợp của " + HtmlUtils.htmlEscape(match.petName(), "UTF-8") + "\"");
            var reasons = Pattern.compile("<ul class=\"pc-match-reasons\">(.*?)</ul>", Pattern.DOTALL).matcher(card);
            assertThat(reasons.find()).isTrue();
            assertThat(Pattern.compile("<li>(.*?)</li>", Pattern.DOTALL).matcher(reasons.group(1))
                .results().map(m -> m.group(1)).toList())
                .isNotEmpty().containsExactlyElementsOf(match.reasons().stream().map(reason -> HtmlUtils.htmlEscape(reason, "UTF-8")).toList());
            if (match.petId().equals(unavailablePetId)) {
                assertThat(card).contains("Không còn bán").doesNotContain("Xem thông tin thú cưng", "href=\"/products/");
            } else {
                assertThat(card).contains("href=\"/products/" + match.petId() + "\">Xem thông tin thú cưng</a>")
                    .doesNotContain("Không còn bán");
            }
        }
    }

    @ParameterizedTest @ValueSource(strings = {"GUEST", "CUSTOMER"})
    void sameSessionDropsHiddenSuggestionsWithoutRescoringAndNewQuizIncludesRestoredPet(String role) throws Exception {
        var response = mvc.perform(viewer(quiz(), role)).andExpect(redirectedUrl("/quiz/results")).andReturn();
        var session = (MockHttpSession) response.getRequest().getSession();
        var snapshot = (QuizReport) session.getAttribute("latestQuiz");
        var hidden = snapshot.matches().getFirst();
        visibility(hidden.petId(), "hide");
        var result = mvc.perform(viewer(get("/quiz/results").session(session), role)).andExpect(status().isOk()).andReturn();
        var current = (QuizReport) result.getModelAndView().getModel().get("report");
        assertThat(current.matches()).containsExactlyElementsOf(snapshot.matches().subList(1, 3));
        var html = result.getResponse().getContentAsString();
        assertThat(html).doesNotContain(hidden.petName(), "href=\"/products/" + hidden.petId() + "\"");
        assertThat(html).contains("1. " + current.matches().get(0).petName(), "2. " + current.matches().get(1).petName());
        assertResultCards(html, current.matches(), null);
        assertThat(session.getAttribute("latestQuiz")).isEqualTo(snapshot);
        if (!role.equals("GUEST")) assertThat(matching.detail(snapshot.id(), "customer@petcare.vn")).usingRecursiveComparison().isEqualTo(snapshot);
        visibility(hidden.petId(), "show");
        mvc.perform(viewer(quiz().session(session), role)).andExpect(redirectedUrl("/quiz/results"));
        var refreshed = (QuizReport) session.getAttribute("latestQuiz");
        assertThat(refreshed.matches()).anyMatch(match -> match.petId().equals(hidden.petId()));
        mvc.perform(viewer(get("/quiz/results").session(session), role)).andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("href=\"/products/" + hidden.petId() + "\"")));
    }

    @ParameterizedTest @EnumSource(value = PetStatus.class, names = {"RESERVED", "SOLD"})
    void currentResultsAlsoDropPetsNoLongerAvailable(PetStatus status) throws Exception {
        var response = mvc.perform(quiz()).andReturn();
        var session = (MockHttpSession) response.getRequest().getSession();
        var snapshot = (QuizReport) session.getAttribute("latestQuiz");
        var unavailable = snapshot.matches().getFirst();
        db(() -> { ReflectionTestUtils.setField(pets.findById(unavailable.petId()).orElseThrow(), "status", status); return null; });
        var result = mvc.perform(get("/quiz/results").session(session)).andExpect(status().isOk()).andReturn();
        var current = (QuizReport) result.getModelAndView().getModel().get("report");
        assertThat(current.matches()).containsExactlyElementsOf(snapshot.matches().subList(1, 3));
        assertThat(result.getResponse().getContentAsString()).doesNotContain(unavailable.petName(), "href=\"/products/" + unavailable.petId() + "\"");
    }

    @ParameterizedTest @ValueSource(strings = {"GUEST", "CUSTOMER"})
    void allSuggestionsHiddenAfterQuizShowsEmptyMessageAndRetryLink(String role) throws Exception {
        var response = mvc.perform(viewer(quiz(), role)).andReturn();
        var session = (MockHttpSession) response.getRequest().getSession();
        var snapshot = (QuizReport) session.getAttribute("latestQuiz");
        for (var match : snapshot.matches()) visibility(match.petId(), "hide");
        var result = mvc.perform(viewer(get("/quiz/results").session(session), role)).andExpect(status().isOk()).andReturn();
        assertThat(((QuizReport) result.getModelAndView().getModel().get("report")).matches()).isEmpty();
        assertThat(result.getResponse().getContentAsString()).contains("Hiện không còn thú cưng phù hợp đang bán", "href=\"/quiz\"", "Làm lại quiz");
        for (var match : snapshot.matches()) assertThat(result.getResponse().getContentAsString()).doesNotContain(match.petName());
    }

    @ParameterizedTest @ValueSource(strings = {"HIDDEN", "RESERVED", "SOLD"})
    void historyPreservesSnapshotButUnavailablePetsHaveBadgeAndNoDetailLink(String availability) throws Exception {
        var response = mvc.perform(quiz().with(user("customer@petcare.vn").roles("CUSTOMER"))).andReturn();
        var snapshot = (QuizReport) response.getRequest().getSession().getAttribute("latestQuiz");
        var unavailable = snapshot.matches().getFirst();
        var form = products.get(unavailable.petId()).toForm(); form.setName("Tên hiện tại đã đổi");
        products.save(unavailable.petId(), form);
        if (availability.equals("HIDDEN")) visibility(unavailable.petId(), "hide");
        else db(() -> { ReflectionTestUtils.setField(pets.findById(unavailable.petId()).orElseThrow(), "status", PetStatus.valueOf(availability)); return null; });
        var result = mvc.perform(get("/quiz/history/{id}", snapshot.id()).with(user("customer@petcare.vn").roles("CUSTOMER")))
            .andExpect(status().isOk()).andReturn();
        assertThat(result.getModelAndView().getModel().get("report")).usingRecursiveComparison().isEqualTo(snapshot);
        var html = result.getResponse().getContentAsString();
        assertThat(html).contains(unavailable.petName(), "Không còn bán").doesNotContain("Tên hiện tại đã đổi", "href=\"/products/" + unavailable.petId() + "\"");
        for (var match : snapshot.matches().subList(1, 3)) assertThat(html).contains("href=\"/products/" + match.petId() + "\"");
        assertResultCards(html, snapshot.matches(), unavailable.petId());
        assertThat(matching.detail(snapshot.id(), "customer@petcare.vn")).usingRecursiveComparison().isEqualTo(snapshot);
    }

    @Test void guestCompletesQuizGetsTopThreeCardsWithoutFormulaOrDatabaseHistory() throws Exception {
        mvc.perform(get("/quiz")).andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("Bước 3")));
        var response = mvc.perform(quiz()).andExpect(redirectedUrl("/quiz/results")).andReturn();
        var session = (MockHttpSession) response.getRequest().getSession();
        var report = (QuizReport) session.getAttribute("latestQuiz");
        assertThat(report.matches()).hasSize(3);
        assertThat(report.matches().getFirst().scorePercent()).isEqualTo(100);
        assertThat(history.count()).isZero();
        var html = mvc.perform(get("/quiz/results").session(session)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertResultCards(html, report.matches(), null);
        assertThat(report.matches()).extracting(QuizReport.Entry::petName)
            .containsExactly("Thú cưng 3", "Thú cưng 2", "Thú cưng 4");
        assertThat(report.matches()).extracting(QuizReport.Entry::scorePercent).containsExactly(100.0, 95.0, 95.0);
        assertThat(report.matches().getFirst().explanation()).contains("Điểm = 100", "Ngân sách", "độ khớp", "100.00%");
        for (var match : report.matches()) assertThat(html).contains("href=\"/products/" + match.petId() + "\"");
        var latest = mvc.perform(get("/quiz/results").session(session)).andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();
        assertResultCards(latest, report.matches(), null);
        assertThat(history.count()).isZero();
    }

    @ParameterizedTest @ValueSource(strings = {"CUSTOMER", "STAFF", "ADMIN"})
    void authenticatedRolesSaveHistoryAndViewTheirOwnSnapshot(String role) throws Exception {
        String email = role.toLowerCase() + "@petcare.vn";
        var response = mvc.perform(quiz().with(user(email).roles(role)).param("strategy", "budget-first"))
            .andExpect(redirectedUrl("/quiz/results")).andReturn();
        var session = (MockHttpSession) response.getRequest().getSession();
        var reports = matching.history(email);
        assertThat(reports).hasSize(1);
        var report = matching.detail(reports.getFirst().id(), email);
        assertThat(report.strategyLabel()).isEqualTo("Ưu tiên ngân sách");
        assertThat(report).usingRecursiveComparison().isEqualTo(session.getAttribute("latestQuiz"));
        assertThat(report.matches()).allSatisfy(match -> assertThat(match.explanation())
            .contains("Điểm = 100", "Cộng điểm thành phần", "trọng số chuẩn hóa"));
        var current = mvc.perform(get("/quiz/results").session(session).with(user(email).roles(role)))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertResultCards(current, report.matches(), null);
        var petId = report.matches().getFirst().petId();
        var edit = products.get(petId).toForm(); edit.setName("Tên đã sửa sau quiz"); edit.getProfile().setEnergyLevel(5);
        products.save(petId, edit);
        assertThat(matching.detail(report.id(), email).matches()).isEqualTo(report.matches());
        var html = mvc.perform(get("/quiz/history").with(user(email).roles(role))).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(html).contains("/quiz/history/" + report.id());
        assertNoScoreExplanation(html);
        var detail = mvc.perform(get("/quiz/history/" + report.id()).with(user(email).roles(role))).andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();
        assertResultCards(detail, report.matches(), null);
        mvc.perform(get("/quiz/history/" + report.id()).with(user("another@petcare.vn").roles(role))).andExpect(status().isNotFound());
    }

    @Test void invalidInputUnknownStrategyAndCsrfDoNotSaveResults() throws Exception {
        mvc.perform(post("/quiz").with(csrf())).andExpect(status().isOk()).andExpect(model().attributeHasErrors("answers"));
        for (var pair : new String[][]{{"activityLevel", "6"}, {"freeHoursPerDay", "-1"}, {"budgetLevel", "0"},
            {"experienceLevel", "6"}, {"homeSize", "UNKNOWN"}, {"freeHoursPerDay", "NaN"}}) {
            var params = new org.springframework.util.LinkedMultiValueMap<String, String>();
            params.set("homeSize", "LARGE"); params.set("hasChildren", "true"); params.set("activityLevel", "3");
            params.set("freeHoursPerDay", "2"); params.set("budgetLevel", "3"); params.set("furAllergy", "false"); params.set("experienceLevel", "3");
            params.set(pair[0], pair[1]);
            mvc.perform(post("/quiz").with(csrf()).params(params)).andExpect(status().isOk()).andExpect(model().attributeHasErrors("answers"));
        }
        mvc.perform(quiz().param("strategy", "unknown")).andExpect(status().isOk()).andExpect(model().attributeHasErrors("answers"));
        mvc.perform(post("/quiz")).andExpect(status().isForbidden());
        mvc.perform(get("/quiz/history")).andExpect(status().is3xxRedirection());
        assertThat(history.count()).isZero();
    }

    @Test void emptyResultsAndMissingSessionAreNavigable() throws Exception {
        var missing = mvc.perform(get("/quiz/results")).andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("Bạn chưa có kết quả")))
            .andReturn().getResponse().getContentAsString();
        assertNoScoreExplanation(missing);
        assertThat(missing).contains("href=\"/quiz\"", "Làm lại quiz").doesNotContain("pc-match-card");
        db(() -> { pets.findAll().forEach(Pet::hide); return null; });
        var response = mvc.perform(quiz()).andExpect(redirectedUrl("/quiz/results")).andReturn();
        var session = (MockHttpSession) response.getRequest().getSession();
        var empty = mvc.perform(get("/quiz/results").session(session)).andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("Hiện không còn thú cưng phù hợp đang bán")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("Làm lại quiz")))
            .andReturn().getResponse().getContentAsString();
        assertNoScoreExplanation(empty);
        assertThat(empty).contains("href=\"/quiz\"").doesNotContain("pc-match-card");
    }

    @ParameterizedTest @ValueSource(strings = {"GUEST", "CUSTOMER", "STAFF", "ADMIN"})
    void navigationInBothHeaderAndHomeRespectsRoles(String role) throws Exception {
        var request = get("/");
        if (!role.equals("GUEST")) request.with(user(role.toLowerCase() + "@petcare.vn").roles(role));
        String html = mvc.perform(request).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        for (String tag : new String[]{"header", "main"}) {
            var matcher = Pattern.compile("<" + tag + "\\b[^>]*>(.*?)</" + tag + ">", Pattern.DOTALL).matcher(html);
            assertThat(matcher.find()).isTrue(); String section = matcher.group(1);
            assertThat(section).contains("href=\"/quiz\"", "href=\"/quiz/results\"");
            assertThat(section.contains("href=\"/quiz/history\"")).isEqualTo(!role.equals("GUEST"));
            assertThat(section.contains("href=\"/staff/products\"")).isEqualTo(role.equals("STAFF") || role.equals("ADMIN"));
        }
    }

    @ParameterizedTest @ValueSource(strings = {"STAFF", "ADMIN"})
    void managementCanEditProfileWithoutOverwritingBusinessStatus(String role) throws Exception {
        Long id = pets.findAll().getFirst().getId();
        db(() -> { ReflectionTestUtils.setField(pets.findById(id).orElseThrow(), "status", PetStatus.RESERVED); return null; });
        var form = products.get(id).toForm();
        String html = mvc.perform(get("/staff/products/" + id + "/edit").with(user("editor").roles(role)))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(html).contains("name=\"profile.energyLevel\"", "name=\"profile.version\"");
        mvc.perform(post("/staff/products/save").with(user("editor").roles(role)).with(csrf())
            .param("id", id.toString()).param("version", form.getVersion().toString()).param("type", "PET")
            .param("name", "Mèo nhỏ có dấu").param("profile.version", form.getProfile().getVersion().toString())
            .param("profile.energyLevel", "5").param("profile.childFriendly", "true").param("status", "AVAILABLE"))
            .andExpect(redirectedUrl("/staff/products"));
        var saved = products.get(id).toForm();
        assertThat(saved.getProfile().getEnergyLevel()).isEqualTo(5);
        assertThat(saved.getStatus()).isEqualTo(PetStatus.RESERVED);
        assertThatThrownBy(() -> products.save(id, form)).isInstanceOf(ProductVersionConflictException.class);
        mvc.perform(post("/staff/products/save").with(user("customer").roles("CUSTOMER")).with(csrf()))
            .andExpect(status().isForbidden());
    }

    @Test void profileOnlyEditDetectsStaleFormAndValidationDoesNotPersist() throws Exception {
        Long id = pets.findAll().getFirst().getId();
        var first = products.get(id).toForm(); var stale = products.get(id).toForm();
        first.getProfile().setEnergyLevel(5); products.save(id, first);
        assertThatThrownBy(() -> products.save(id, stale)).isInstanceOf(ProductVersionConflictException.class);
        var current = products.get(id).toForm();
        mvc.perform(post("/staff/products/save").with(user("admin").roles("ADMIN")).with(csrf())
            .param("id", id.toString()).param("version", current.getVersion().toString()).param("name", "Tên không được lưu")
            .param("profile.version", current.getProfile().getVersion().toString()).param("profile.energyLevel", "9"))
            .andExpect(status().isOk()).andExpect(model().attributeHasFieldErrors("form", "profile.energyLevel"));
        assertThat(products.get(id).getName()).isNotEqualTo("Tên không được lưu");
    }

    @Test void legacyCatalogFormPreservesExistingProfile() throws Exception {
        Long id = pets.findAll().getFirst().getId();
        var first = products.get(id).toForm();
        first.getProfile().setEnergyLevel(5); products.save(id, first);
        var current = products.get(id).toForm();
        mvc.perform(post("/staff/products/save").with(user("editor").roles("STAFF")).with(csrf())
            .param("id", id.toString()).param("version", current.getVersion().toString())
            .param("type", "PET").param("name", "Sửa thông tin từ form cũ"))
            .andExpect(redirectedUrl("/staff/products"));
        var saved = products.get(id).toForm();
        assertThat(saved.getName()).isEqualTo("Sửa thông tin từ form cũ");
        assertThat(saved.getProfile().getEnergyLevel()).isEqualTo(5);
        assertThat(saved.getProfile().getVersion()).isEqualTo(current.getProfile().getVersion());
    }

    @Test void resultCardKeepsHalfCentRoundingAndExplanationRemainsInSnapshotOnly() throws Exception {
        var pet = pets.findAll().getFirst();
        var result = new MatchResult(pet, 2.675, java.util.List.of("Kiểm tra làm tròn"),
            java.util.List.of(new MatchComponent("Thời gian", 0.02675, 1, 2.675)));
        var report = QuizReport.from(new QuizResult(null,
            MatchingStrategyTest.answers(HomeSize.LARGE, false, 3, 2, 3, false, 3),
            "weighted", "Cân bằng các tiêu chí", java.time.LocalDateTime.of(2026, 11, 17, 12, 0), java.util.List.of(result)));
        var session = new MockHttpSession(); session.setAttribute("latestQuiz", report);
        String html = mvc.perform(get("/quiz/results").session(session)).andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();
        assertThat(html).contains("<span>2.68</span>% phù hợp");
        assertThat(report.matches().getFirst().explanation()).contains("= 2.68%.", "2.68 điểm %.");
        assertResultCards(html, report.matches(), null);
        assertThat(session.getAttribute("latestQuiz")).isEqualTo(report);
    }
}
