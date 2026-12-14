package com.zovic.fittingservice.repository;

import com.zovic.fittingservice.model.ClubType;
import com.zovic.fittingservice.model.FittingSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface FittingSessionRepository extends JpaRepository<FittingSession, Long> {

    /** Every filter is optional (pass null to skip it). Newest first. */
    @Query("""
            select f from FittingSession f
            where (:clubId is null or f.clubId = :clubId)
              and (:clubType is null or f.clubType = :clubType)
              and (:golfer is null or lower(f.golferName) like lower(concat('%', :golfer, '%')))
            order by f.createdAt desc, f.id desc
            """)
    List<FittingSession> search(@Param("clubId") Long clubId,
                                @Param("clubType") ClubType clubType,
                                @Param("golfer") String golfer);
}
