package com.crystal.kip.repository.CustomRepoCode;

import com.crystal.kip.domain.Scenario;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Spring Data JPA repository for the Scenario entity.
 */
@Repository
public interface CustomScenarioRepository extends JpaRepository<Scenario, Long> {
    @EntityGraph(
        attributePaths = {
            "startingStage.question.answers",
            "startingStage.question.concept",
            "stages.question.answers",
            "stages.question.concept",
        }
    )
    List<Scenario> findByGameIdAndTopicId(Long gameId, Long topicId);
}
