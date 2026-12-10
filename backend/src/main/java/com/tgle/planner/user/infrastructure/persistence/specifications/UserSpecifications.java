package com.tgle.planner.user.infrastructure.persistence.specifications;

import com.tgle.planner.user.enums.ProfileVisibility;
import com.tgle.planner.user.infrastructure.persistence.entity.UserEntity;
import com.tgle.planner.user.domain.search.UserSearchCriteria;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

public final class UserSpecifications {
    private UserSpecifications() {}

    public static Specification<UserEntity> search(UserSearchCriteria criteria) {
        if (criteria == null) {
            return Specification.where(isDiscoverable());
        }

        return Specification
                .where(isDiscoverable())
                .and(matchesName(criteria.query()));
    }

    private static Specification<UserEntity> isDiscoverable() {
        return (root, query, cb) -> cb.and(
                cb.equal(root.get("visibility"), ProfileVisibility.PUBLIC),
                cb.isTrue(root.get("enabled")),
                cb.isFalse(root.get("locked")));
    }

    private static Specification<UserEntity> matchesName(String search) {
        return (root, query, cb) -> {
            if (search == null || search.isBlank()) {
                return cb.disjunction();
            }
            List<Predicate> terms = new ArrayList<>();
            for (String term: search.trim().toLowerCase().split("\\s+")) {
                terms.add(matchesTerm(root, cb, term));
            }
            return cb.and(terms.toArray(Predicate[]::new));
        };
    }

    private static Predicate matchesTerm(Root<UserEntity> root, CriteriaBuilder cb, String term) {
        String pattern = "%" + escapeLike(term) + "%";
        return cb.or(
                cb.like(cb.lower(root.get("firstName")), pattern, '\\'),
                cb.like(cb.lower(root.get("lastName")), pattern, '\\')
        );
    }

    private static String escapeLike(String value) {
        return value
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }
}
