package com.crystal.kip.web.rest;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.crystal.kip.IntegrationTest;
import com.crystal.kip.domain.Topic;
import com.crystal.kip.domain.TopicProgress;
import com.crystal.kip.domain.User;
import com.crystal.kip.domain.UserProfile;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@IntegrationTest
@AutoConfigureMockMvc
@Transactional
@WithMockUser(username = "dashboard-learner")
class DashboardStatsResourceIT {

    private static final String SUMMARY = "/api/dashboard/summary";
    private static final Instant FIRST_PRACTICE = Instant.parse("2026-11-01T12:00:00Z");
    private static final Instant SECOND_PRACTICE = Instant.parse("2026-11-02T12:00:00Z");

    @Autowired
    private MockMvc mvc;

    @Autowired
    private EntityManager em;

    @Test
    void strongestTopicUsesOnlyThisLearnersScoresAndBreaksTiesByLastPracticeThenTopicId() throws Exception {
        UserProfile learner = createProfile("dashboard-learner");
        recordProgress(createProfile("another-learner"), "Another learner's topic", 1F, SECOND_PRACTICE);
        recordProgress(learner, "Driving Law", 0.8F, FIRST_PRACTICE);
        recordProgress(learner, "Workplace Law", 0.4F, SECOND_PRACTICE);

        mvc.perform(get(SUMMARY)).andExpect(status().isOk()).andExpect(jsonPath("$.strongestTopic").value("Driving Law"));

        recordProgress(learner, "Copyright Law", 0.8F, SECOND_PRACTICE);
        recordProgress(learner, "School Law", 0.8F, SECOND_PRACTICE);

        mvc.perform(get(SUMMARY)).andExpect(status().isOk()).andExpect(jsonPath("$.strongestTopic").value("Copyright Law"));
    }

    @Test
    void strongestTopicIsEmptyUntilPracticeAndAcceptsARecordedZero() throws Exception {
        UserProfile learner = createProfile("dashboard-learner");

        mvc.perform(get(SUMMARY)).andExpect(status().isOk()).andExpect(jsonPath("$.strongestTopic").doesNotExist());

        recordProgress(learner, "Unplayed topic", 0F, Instant.EPOCH);

        mvc.perform(get(SUMMARY)).andExpect(status().isOk()).andExpect(jsonPath("$.strongestTopic").doesNotExist());

        recordProgress(learner, "First practice", 0F, FIRST_PRACTICE);

        mvc.perform(get(SUMMARY)).andExpect(status().isOk()).andExpect(jsonPath("$.strongestTopic").value("First practice"));
    }

    @Test
    void makingProgressUsesLargestGainFromBelowHalfCompetency() throws Exception {
        UserProfile learner = createProfile("dashboard-learner");

        recordProgress(createProfile("another-learner"), "Other learner gain", 0.875F, 0.875F, SECOND_PRACTICE);
        recordProgress(learner, "Unplayed gain", 0.875F, 0.875F, Instant.EPOCH);
        recordProgress(learner, "Mastered topic", 1F, 0.75F, SECOND_PRACTICE);
        recordProgress(learner, "Already confident", 0.9375F, 0.4375F, SECOND_PRACTICE);
        recordProgress(learner, "No gain", 0.125F, 0F, SECOND_PRACTICE);
        recordProgress(learner, "Negative gain", 0.25F, -0.125F, SECOND_PRACTICE);
        recordProgress(learner, "Smaller gain", 0.5F, 0.25F, SECOND_PRACTICE);
        recordProgress(learner, "Largest gain", 0.625F, 0.375F, FIRST_PRACTICE);

        mvc.perform(get(SUMMARY)).andExpect(status().isOk()).andExpect(jsonPath("$.makingProgress").value("Largest gain"));
    }

    @Test
    void makingProgressBreaksTiesByCompetencyThenPracticeDateThenTopicId() throws Exception {
        UserProfile learner = createProfile("dashboard-learner");

        recordProgress(learner, "Higher competency", 0.625F, 0.25F, SECOND_PRACTICE);
        recordProgress(learner, "Older practice", 0.5F, 0.25F, FIRST_PRACTICE);
        recordProgress(learner, "Recent lower id", 0.5F, 0.25F, SECOND_PRACTICE);
        recordProgress(learner, "Recent higher id", 0.5F, 0.25F, SECOND_PRACTICE);

        mvc.perform(get(SUMMARY)).andExpect(status().isOk()).andExpect(jsonPath("$.makingProgress").value("Recent lower id"));
    }

    @Test
    void makingProgressExcludesTopicAtExactlyHalfPreviousCompetency() throws Exception {
        UserProfile learner = createProfile("dashboard-learner");

        // Previous competency was exactly 50% before a 20% improvement.
        // Floating-point rounding must not make this topic qualify.
        recordProgress(learner, "Previously at half competency", 0.7F, 0.2F, SECOND_PRACTICE);

        mvc.perform(get(SUMMARY)).andExpect(status().isOk()).andExpect(jsonPath("$.makingProgress").doesNotExist());
    }

    @Test
    void makingProgressDistinguishesScoresJustBelowAndAboveHalfCompetency() throws Exception {
        UserProfile learner = createProfile("dashboard-learner");

        // Previous competency: 50.1%.
        // Must not qualify even though it has a larger improvement.
        recordProgress(learner, "Previously above half", 0.751F, 0.25F, SECOND_PRACTICE);

        mvc.perform(get(SUMMARY)).andExpect(status().isOk()).andExpect(jsonPath("$.makingProgress").doesNotExist());

        // Previous competency: 49.9%.
        // Must still qualify because it was below the threshold.
        recordProgress(learner, "Previously below half", 0.699F, 0.2F, FIRST_PRACTICE);

        mvc.perform(get(SUMMARY)).andExpect(status().isOk()).andExpect(jsonPath("$.makingProgress").value("Previously below half"));
    }

    @Test
    void needsPracticeUsesLowestCompetencyThenLeastImprovement() throws Exception {
        UserProfile learner = createProfile("dashboard-learner");

        recordProgress(createProfile("another-learner"), "Other learner weakness", 0F, 0F, SECOND_PRACTICE);
        recordProgress(learner, "Unplayed topic", 0F, 0F, Instant.EPOCH);
        recordProgress(learner, "Higher competency", 0.5F, 0F, SECOND_PRACTICE);
        recordProgress(learner, "Weak but improving", 0.25F, 0.125F, SECOND_PRACTICE);
        recordProgress(learner, "Weak and stalled", 0.25F, 0F, FIRST_PRACTICE);

        mvc.perform(get(SUMMARY)).andExpect(status().isOk()).andExpect(jsonPath("$.needsPractice").value("Weak and stalled"));
    }

    @Test
    void needsPracticeBreaksTiesByPracticeDateThenTopicId() throws Exception {
        UserProfile learner = createProfile("dashboard-learner");

        recordProgress(learner, "Older practice", 0.25F, 0F, FIRST_PRACTICE);
        recordProgress(learner, "Recent lower id", 0.25F, 0F, SECOND_PRACTICE);
        recordProgress(learner, "Recent higher id", 0.25F, 0F, SECOND_PRACTICE);

        mvc.perform(get(SUMMARY)).andExpect(status().isOk()).andExpect(jsonPath("$.needsPractice").value("Recent lower id"));
    }

    @Test
    void topicRecommendationsAreEmptyWithoutQualifyingPractice() throws Exception {
        UserProfile learner = createProfile("dashboard-learner");

        mvc.perform(get(SUMMARY))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.makingProgress").doesNotExist())
            .andExpect(jsonPath("$.needsPractice").doesNotExist());

        recordProgress(learner, "Unplayed topic", 0F, 0F, Instant.EPOCH);
        recordProgress(learner, "Mastered topic", 1F, 0F, SECOND_PRACTICE);

        mvc.perform(get(SUMMARY))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.makingProgress").doesNotExist())
            .andExpect(jsonPath("$.needsPractice").doesNotExist());

        recordProgress(learner, "Practiced with zero competency", 0F, 0F, FIRST_PRACTICE);

        mvc.perform(get(SUMMARY))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.makingProgress").doesNotExist())
            .andExpect(jsonPath("$.needsPractice").value("Practiced with zero competency"));
    }

    @Test
    @WithAnonymousUser
    void dashboardSummaryRejectsUnauthenticatedRequests() throws Exception {
        mvc.perform(get(SUMMARY)).andExpect(status().isUnauthorized());
    }

    private UserProfile createProfile(String login) {
        User user = UserResourceIT.createEntity();
        user.setLogin(login);
        em.persist(user);

        UserProfile profile = new UserProfile()
            .username(login)
            .email(login + "@example.com")
            .dataUser(user);

        em.persist(profile);
        return profile;
    }

    private void recordProgress(UserProfile profile, String name, float score, Instant lastPractice) {
        recordProgress(profile, name, score, 0F, lastPractice);
    }

    private void recordProgress(UserProfile profile, String name, float score, float improvement, Instant lastPractice) {
        Topic topic = new Topic().name(name);
        em.persist(topic);

        em.persist(
            new TopicProgress().userProfile(profile).topic(topic).competency(score).improvement(improvement).lastPracticedAt(lastPractice)
        );

        em.flush();
    }
}
