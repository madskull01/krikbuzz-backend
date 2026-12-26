package com.krikbuzz.repository;

import com.krikbuzz.entity.BallEvent;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BallEventRepository extends JpaRepository<BallEvent, String> {

    List<BallEvent> findAllByMatch_IdOrderBySequenceNumberAsc(String matchId);

    boolean existsByMatch_IdAndInningsNumberAndOverNumber(String matchId, int inningsNumber, int overNumber);

    List<BallEvent> findAllByMatch_IdAndInningsNumberAndOverNumber(
            String matchId,
            int inningsNumber,
            int overNumber);

    List<BallEvent> findAllByMatch_IdAndSequenceNumberGreaterThanOrderBySequenceNumberAsc(
            String matchId,
            long sequenceNumber);

    List<BallEvent> findPageByMatch_IdAndSequenceNumberGreaterThanOrderBySequenceNumberAsc(
            String matchId,
            long sequenceNumber,
            Pageable pageable);

    Optional<BallEvent> findFirstByMatch_IdOrderBySequenceNumberDesc(String matchId);

    @Query("""
            select b.match.id as matchId, max(b.sequenceNumber) as lastSequence
            from BallEvent b
            where b.match.id in :matchIds
            group by b.match.id
            """)
    List<LastSequenceRow> findLastSequences(@Param("matchIds") List<String> matchIds);

    @Query("""
            select b.batter as batter, sum(b.batterRuns) as runs
            from BallEvent b
            where b.match.id = :matchId and b.batter is not null
            group by b.batter
            order by sum(b.batterRuns) desc, b.batter asc
            """)
    List<TopScorerRow> findTopScorersByMatchId(
            @Param("matchId") String matchId,
            Pageable pageable);

    interface LastSequenceRow {
        String getMatchId();
        Long getLastSequence();
    }

    interface TopScorerRow {
        String getBatter();
        Long getRuns();
    }
}
