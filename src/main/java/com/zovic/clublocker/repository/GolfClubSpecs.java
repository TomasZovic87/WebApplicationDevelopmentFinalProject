package com.zovic.clublocker.repository;

import com.zovic.clublocker.model.Brand;
import com.zovic.clublocker.model.ClubType;
import com.zovic.clublocker.model.GolfClub;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

/** Builds the WHERE clause for the list view; every filter is optional. */
public final class GolfClubSpecs {

    private GolfClubSpecs() {}

    public static Specification<GolfClub> filter(Brand brand, ClubType type,
                                                 Integer minYear, String keyword) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (brand != null) {
                predicates.add(cb.equal(root.get("brand"), brand));
            }
            if (type != null) {
                predicates.add(cb.equal(root.get("clubType"), type));
            }
            if (minYear != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.<Integer>get("releaseYear"), minYear));
            }
            if (keyword != null && !keyword.isBlank()) {
                predicates.add(cb.like(cb.lower(root.<String>get("model")),
                        "%" + keyword.trim().toLowerCase() + "%"));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
