package com.tgle.planner.user.infrastructure.persistence.repository;

import com.tgle.planner.core.errorhandling.exception.ResourceNotFoundException;
import com.tgle.planner.user.application.projections.PublicUserSummary;
import com.tgle.planner.user.application.projections.UserIdentity;
import com.tgle.planner.user.application.projections.UserName;
import com.tgle.planner.user.domain.User;
import com.tgle.planner.user.domain.UserRepository;
import com.tgle.planner.user.domain.criteria.UserSearchCriteria;
import com.tgle.planner.user.infrastructure.persistence.entity.UserEntity;
import com.tgle.planner.user.infrastructure.persistence.mapper.UserPersistenceMapper;
import com.tgle.planner.user.infrastructure.persistence.projections.PublicUserSummaryView;
import com.tgle.planner.user.infrastructure.persistence.specifications.UserSpecifications;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Repository
@RequiredArgsConstructor
public class UserRepositoryImpl implements UserRepository {

    private final UserJpaRepository userJpaRepository;
    private final UserPersistenceMapper mapper;

    @Override
    public Optional<User> findById(Long id) {
        return userJpaRepository.findById(id)
                .map(mapper::toDomainEntity);
    }

    @Override
    public Optional<User> findByEmail(String email) {
        return userJpaRepository.findByEmail(email)
                .map(mapper::toDomainEntity);
    }

    @Override
    public Optional<User> findByPublicId(Long publicId) {
        return userJpaRepository.findByPublicId(publicId)
                .map(mapper::toDomainEntity);
    }

    @Override
    public Optional<UserName> findNameById(Long id) {
        return userJpaRepository.findNameById(id)
                .map(mapper::toName);
    }

    @Override
    public List<UserIdentity> findIdentitiesByPublicIds(Collection<Long> publicIds) {
        return userJpaRepository.findIdentitiesByPublicIdIn(publicIds).stream()
                .map(mapper::toIdentity)
                .toList();
    }

    @Override
    public Page<PublicUserSummary> searchUsers(UserSearchCriteria criteria, Pageable pageable) {
        Specification<UserEntity> specification = UserSpecifications.search(criteria);
        return userJpaRepository.findBy(specification, query -> query
                .as(PublicUserSummaryView.class)
                .page(pageable))
                .map(mapper::toSummary);
    }

    @Override
    public boolean existsByEmail(String email) {
        return userJpaRepository.existsByEmail(email);
    }

    @Override
    public User save(User user) {
        if (user.getId() == null) {
            UserEntity entity = mapper.toJpaEntity(user);
            return mapper.toDomainEntity(userJpaRepository.save(entity));
        }
        UserEntity existingEntity = userJpaRepository.findById(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User"));
        mapper.updateJpaEntity(user, existingEntity);
        return mapper.toDomainEntity(userJpaRepository.save(existingEntity));
    }

    @Override
    public List<User> saveAll(List<User> users) {
        Set<Long> existingIds = new HashSet<>();

        for (User user : users) {
            if (user.getId() == null) {
                continue;
            }

            if (existingIds.contains(user.getId())) {
                throw new IllegalArgumentException("Duplicate user id found: " + user.getId());
            }

            existingIds.add(user.getId());
        }

        if (existingIds.isEmpty()) {
            List<UserEntity> entities = mapper.toJpaEntityList(users);
            return mapper.toDomainEntityList(userJpaRepository.saveAll(entities));
        }

        Map<Long, UserEntity> existingEntities = userJpaRepository.findAllById(existingIds)
                .stream()
                .collect(Collectors.toMap(UserEntity::getId, Function.identity()));

        if (existingEntities.size() < existingIds.size()) {
            Set<Long> missingIds = new HashSet<>(existingIds);
            missingIds.removeAll(existingEntities.keySet());
            throw new ResourceNotFoundException("User", "ids", missingIds);
        }

        List<UserEntity> entities = new ArrayList<>(users.size());
        for (User user : users) {
            if (user.getId() == null) {
                entities.add(mapper.toJpaEntity(user));
                continue;
            }
            UserEntity existing = existingEntities.get(user.getId());
            mapper.updateJpaEntity(user, existing);
            entities.add(existing);
        }
        return mapper.toDomainEntityList(userJpaRepository.saveAll(entities));
    }
}
