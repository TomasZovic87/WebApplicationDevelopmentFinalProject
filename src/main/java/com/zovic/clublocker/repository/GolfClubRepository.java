package com.zovic.clublocker.repository;

import com.zovic.clublocker.model.Brand;
import com.zovic.clublocker.model.ClubType;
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

    boolean existsByBrandAndModelIgnoreCaseAndClubTypeAndReleaseYear(
            Brand brand, String model, ClubType clubType, Integer releaseYear);

    boolean existsByBrandAndModelIgnoreCaseAndClubTypeAndReleaseYearAndIdNot(
            Brand brand, String model, ClubType clubType, Integer releaseYear, Long id);

    /**
     * True if another club with the same brand, model (any case), type and year exists.
     * Pass the id of the club being edited so it is not compared with itself (null when adding).
     */
    default boolean isDuplicate(GolfClub club, Long excludeId) {
        if (club.getBrand() == null || club.getModel() == null
                || club.getClubType() == null || club.getReleaseYear() == null) {
            return false;
        }
        return excludeId == null
                ? existsByBrandAndModelIgnoreCaseAndClubTypeAndReleaseYear(
                        club.getBrand(), club.getModel(), club.getClubType(), club.getReleaseYear())
                : existsByBrandAndModelIgnoreCaseAndClubTypeAndReleaseYearAndIdNot(
                        club.getBrand(), club.getModel(), club.getClubType(), club.getReleaseYear(), excludeId);
    }

    /** Used when a user account is deleted: their clubs stay in the catalogue, unowned. */
    @Modifying
    @Query("update GolfClub c set c.createdBy = null where c.createdBy = :user")
    void detachFromUser(@Param("user") User user);
}
