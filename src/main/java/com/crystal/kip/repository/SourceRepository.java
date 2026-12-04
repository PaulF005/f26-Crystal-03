package com.crystal.kip.repository;

import com.crystal.kip.domain.Source;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

/**
 * Spring Data JPA repository for the Source entity.
 */
@SuppressWarnings("unused")
@Repository
public interface SourceRepository extends JpaRepository<Source, Long> {
    @Query(
        value = """
        SELECT s.*
        FROM source s
        JOIN fof_question f ON f.source_id = s.id
        WHERE f.question_id = :questionId
        """,
        nativeQuery = true
    )
    Optional<Source> findByQuestionId(@org.springframework.data.repository.query.Param("questionId") Long questionId);
}
