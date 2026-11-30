package com.zovic.clublocker.repository;

import com.zovic.clublocker.model.GolfClub;
import com.zovic.clublocker.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface GolfClubRepository
        extends JpaRepository<GolfClub, Long>, JpaSpecificationExecutor<GolfClub> {

    List<GolfClub> findTop3ByOrderByCreatedAtDesc();

    /** Used when a user account is deleted: their clubs stay in the catalogue, unowned. */
    @Modifying
    @Query("update GolfClub c set c.createdBy = null where c.createdBy = :user")
    void detachFromUser(@Param("user") User user);
}
