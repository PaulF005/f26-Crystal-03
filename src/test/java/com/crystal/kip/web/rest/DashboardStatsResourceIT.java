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
        Topic topic = new Topic().name(name);
        em.persist(topic);
        em.persist(new TopicProgress().userProfile(profile).topic(topic).competency(score).improvement(0F).lastPracticedAt(lastPractice));
        em.flush();
    }
}
