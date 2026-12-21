package com.tgle.planner.user.infrastructure.persistence.specifications;

import com.tgle.planner.shared.infrastructure.persistence.SearchPatterns;
import com.tgle.planner.user.domain.search.UserSearchCriteria;
import com.tgle.planner.user.enums.ProfileVisibility;
import com.tgle.planner.user.infrastructure.persistence.entity.UserEntity;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

public final class UserSpecifications {
    private UserSpecifications() {}

    public static Specification<UserEntity> search(UserSearchCriteria criteria) {
        return Specification
                .where(isDiscoverable())
                .and(matchesName(criteria == null ? null : criteria.query()));
    }

    private static Specification<UserEntity> isDiscoverable() {
        return (root, query, cb) -> cb.and(
                cb.equal(root.get("visibility"), ProfileVisibility.PUBLIC),
                cb.isTrue(root.get("enabled")),
                cb.isFalse(root.get("locked")));
    }

    private static Specification<UserEntity> matchesName(String search) {
        return (root, query, cb) -> {
            List<String> terms = SearchPatterns.terms(search);
            if (terms.isEmpty()) {
                return cb.disjunction();
            }
            List<Predicate> predicates = new ArrayList<>();
            for (String term : terms) {
                predicates.add(matchesTerm(root, cb, term));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    private static Predicate matchesTerm(Root<UserEntity> root, CriteriaBuilder cb, String term) {
        String pattern = SearchPatterns.contains(term);
        return cb.or(
                cb.like(cb.lower(root.get("firstName")), pattern, '\\'),
                cb.like(cb.lower(root.get("lastName")), pattern, '\\')
        );
    }
}
