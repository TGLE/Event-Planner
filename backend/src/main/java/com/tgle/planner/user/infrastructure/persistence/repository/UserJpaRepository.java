package com.tgle.planner.user.infrastructure.persistence.repository;

import com.tgle.planner.user.infrastructure.persistence.entity.UserEntity;
import com.tgle.planner.user.infrastructure.persistence.projections.UserIdentityView;
import com.tgle.planner.user.infrastructure.persistence.projections.UserNameView;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface UserJpaRepository extends JpaRepository<UserEntity, Long>, JpaSpecificationExecutor<UserEntity> {

    @EntityGraph(attributePaths = {"roles", "cooldowns"})
    Optional<UserEntity> findById(Long id);

    @EntityGraph(attributePaths = {"roles", "cooldowns"})
    Optional<UserEntity> findByEmail(String email);

    @EntityGraph(attributePaths = {"roles", "cooldowns"})
    Optional<UserEntity> findByPublicId(Long publicId);

    Optional<UserNameView> findNameById(Long id);

    List<UserIdentityView> findIdentitiesByPublicIdIn(Collection<Long> publicIds);

    boolean existsByEmail(String email);
}
