package com.krikbuzz.repository;

import com.krikbuzz.entity.MatchEntity;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MatchRepository extends JpaRepository<MatchEntity, String> {

    @EntityGraph(attributePaths = "innings")
    List<MatchEntity> findAllByOrderByStartsAtAsc();

    @EntityGraph(attributePaths = "innings")
    Optional<MatchEntity> findWithInningsById(String id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from MatchEntity m where m.id = :id")
    Optional<MatchEntity> findLockedById(@Param("id") String id);
}
