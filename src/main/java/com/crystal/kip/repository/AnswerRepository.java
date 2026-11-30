package com.crystal.kip.repository;

import com.crystal.kip.domain.Answer;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

/**
 * Spring Data JPA repository for the Answer entity.
 */
@SuppressWarnings("unused")
@Repository
public interface AnswerRepository extends JpaRepository<Answer, Long> {
    @EntityGraph(attributePaths = { "question", "feedback", "nextStage.question.answers", "nextStage.question.concept" })
    @Query("select a from Answer a where a.id = :id")
    Optional<Answer> findForGameplay(@Param("id") Long id);
}
