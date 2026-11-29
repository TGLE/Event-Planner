package com.tgle.planner.user.infrastructure.persistence;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface UserJpaRepository extends JpaRepository<UserEntity, Long>, JpaSpecificationExecutor<UserEntity> {

    @EntityGraph(attributePaths = {"roles", "cooldowns"})
    Optional<UserEntity> findById(Long id);

    @EntityGraph(attributePaths = {"roles", "cooldowns"})
    Optional<UserEntity> findByEmail(String email);

    @EntityGraph(attributePaths = {"roles", "cooldowns"})
    Optional<UserEntity> findByPublicId(Long publicId);

    boolean existsByEmail(String email);
}
