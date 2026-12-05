package com.crystal.kip.repository.CustomRepoCode;

import com.crystal.kip.domain.TopicProgress;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

/**
 * Spring Data JPA repository for the TopicProgress entity.
 * CustomTopicProgressRepository
 */
@Repository
public interface CustomTopicProgressRepository extends JpaRepository<TopicProgress, Long> {
    // READ functions
    @Query(
        """
        select tp.topic.name from TopicProgress tp
        where tp.userProfile.dataUser.login = :login and tp.lastPracticedAt > :unpracticed
        order by tp.competency desc, tp.lastPracticedAt desc, tp.topic.id asc
        limit 1
        """
    )
    Optional<String> findStrongestTopicName(@Param("login") String login, @Param("unpracticed") Instant unpracticed);

    // Only practiced, unmastered topics that improved from below the challenge threshold.
    // A small tolerance prevents floating-point rounding from including topics at the threshold.
    @Query(
        """
        select tp.topic.name from TopicProgress tp
        where tp.userProfile.dataUser.login = :login and tp.lastPracticedAt > :unpracticed
            and tp.competency < 1.0 and tp.improvement > 0
            and (tp.competency - tp.improvement) < (:challengeThreshold - 0.0000001)
        order by tp.improvement desc, tp.competency asc, tp.lastPracticedAt desc, tp.topic.id asc
        limit 1
        """
    )
    Optional<String> findMakingProgressTopicName(
        @Param("login") String login,
        @Param("unpracticed") Instant unpracticed,
        @Param("challengeThreshold") float challengeThreshold
    );

    // Lowest competency first; among equally weak topics, prioritize the least improvement.
    @Query(
        """
        select tp.topic.name from TopicProgress tp
        where tp.userProfile.dataUser.login = :login and tp.lastPracticedAt > :unpracticed
            and tp.competency < 1.0
        order by tp.competency asc, tp.improvement asc, tp.lastPracticedAt desc, tp.topic.id asc
        limit 1
        """
    )
    Optional<String> findNeedsPracticeTopicName(@Param("login") String login, @Param("unpracticed") Instant unpracticed);

    @Query(
        "SELECT tp.competency FROM TopicProgress tp " +
            "INNER JOIN tp.userProfile up " +
            "INNER JOIN up.dataUser u " +
            "WHERE u.login = :username " +
            "AND tp.topic.id = :topicId"
    )
    Optional<Float> getCompetencyDBTP(@Param("username") String username, @Param("topicId") Long topicId);

    default double getCurCompetencyTP(String username, Long topicId) {
        return getCompetencyDBTP(username, topicId).map(Float::doubleValue).orElse(-1.0);
    }

    @Query(
        "SELECT tp.improvement FROM TopicProgress tp " +
            "INNER JOIN tp.userProfile up " +
            "INNER JOIN up.dataUser u " +
            "WHERE u.login = :username " +
            "AND tp.topic.id = :topicId"
    )
    Optional<Float> getImprovementDBTP(@Param("username") String username, @Param("topicId") Long topicId);

    default double getImprovementTP(String username, Long topicId) {
        return getImprovementDBTP(username, topicId).map(Float::doubleValue).orElse(-1.0);
    }

    @Query(
        "SELECT tp.lastPracticedAt FROM TopicProgress tp " +
            "INNER JOIN tp.userProfile up " +
            "INNER JOIN up.dataUser u " +
            "WHERE u.login = :username " +
            "AND tp.topic.id = :topicId"
    )
    Optional<Instant> getLastPracticedAtDBTP(@Param("username") String username, @Param("topicId") Long topicId);

    default Instant getLastPracticedAtTP(String username, Long topicId) {
        return getLastPracticedAtDBTP(username, topicId).orElse(Instant.EPOCH);
    }

    @Query("SELECT COUNT(c) FROM Concept c " + "WHERE c.topic.id = :topicId")
    Long getAllTopicNumTPDB(@Param("topicId") Long topicId);

    /**
     * Gets number of Concepts associated with this Topic
     */
    default int getAllTopicNumTP(Long topicId) {
        Long count = getAllTopicNumTPDB(topicId);

        if (count == null) {
            return -1;
        }

        return count.intValue();
    }

    // UPDATE functions
    @Modifying
    @Query(
        "UPDATE TopicProgress tp " +
            "SET tp.competency = :competency, tp.improvement = :improvement, tp.lastPracticedAt = :lastPracticedAt " +
            "WHERE tp.topic.id = :topicId " +
            "AND tp.userProfile IN (" +
            "  SELECT up FROM UserProfile up JOIN up.dataUser u WHERE u.login = ?#{authentication.name}" +
            ")"
    )
    void updateTopicProgressToDB(
        @Param("topicId") Long topicId,
        @Param("competency") Float competency,
        @Param("improvement") Float improvement,
        @Param("lastPracticedAt") Instant lastPracticedAt
    );
}
