package com.krikbuzz.repository;

import com.krikbuzz.entity.MatchInnings;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MatchInningsRepository extends JpaRepository<MatchInnings, String> {

    Optional<MatchInnings> findByMatch_IdAndInningsNumber(String matchId, int inningsNumber);
}
