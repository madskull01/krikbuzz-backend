package com.krikbuzz.repository;

import com.krikbuzz.entity.Prediction;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PredictionRepository extends JpaRepository<Prediction, String> {

    boolean existsByMatch_IdAndUser_IdAndInningsAndOverNumber(
            String matchId,
            String userId,
            int innings,
            int overNumber);

    List<Prediction> findAllByMatch_IdAndInningsAndOverNumber(
            String matchId,
            int innings,
            int overNumber);

    @Query("""
            select p.user.id as userId, p.user.name as name, coalesce(sum(p.points), 0) as points
            from Prediction p
            where p.match.id = :matchId
            group by p.user.id, p.user.name
            order by coalesce(sum(p.points), 0) desc, p.user.name asc
            """)
    List<LeaderboardRow> findLeaderboardByMatchId(@Param("matchId") String matchId);

    interface LeaderboardRow {
        String getUserId();
        String getName();
        Long getPoints();
    }
}
