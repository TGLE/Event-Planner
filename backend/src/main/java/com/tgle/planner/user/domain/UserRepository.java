package com.tgle.planner.user.domain;

import com.tgle.planner.user.application.projections.PublicUserSummary;
import com.tgle.planner.user.application.projections.UserIdentity;
import com.tgle.planner.user.application.projections.UserName;
import com.tgle.planner.user.domain.criteria.UserSearchCriteria;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface UserRepository {
    Optional<User> findById(Long id);

    Optional<User> findByEmail(String email);

    Optional<User> findByPublicId(Long publicId);

    Optional<UserName> findNameById(Long id);

    List<UserIdentity> findIdentitiesByPublicIds(Collection<Long> publicIds);

    Page<PublicUserSummary> searchUsers(UserSearchCriteria criteria, Pageable pageable);

    boolean existsByEmail(String email);

    User save(User user);

    List<User> saveAll(List<User> users);
}
