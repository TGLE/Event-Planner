package com.tgle.planner.user.application.service;

import com.tgle.planner.core.errorhandling.exception.ResourceAlreadyExistsException;
import com.tgle.planner.core.errorhandling.exception.ResourceNotFoundException;
import com.tgle.planner.user.application.projections.PublicUserSummary;
import com.tgle.planner.user.application.projections.UserIdentity;
import com.tgle.planner.user.application.projections.UserName;
import com.tgle.planner.user.domain.User;
import com.tgle.planner.user.domain.UserRepository;
import com.tgle.planner.user.domain.criteria.UserSearchCriteria;
import com.tgle.planner.user.domain.criteria.UserSortOption;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;

@Service
@RequiredArgsConstructor
public class UserLookupService {

    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public void ensureEmailNotTaken(String email) {
        if (userRepository.existsByEmail(email)) {
            throw new ResourceAlreadyExistsException("User", "email", email);
        }
    }

    @Transactional(readOnly = true)
    public User findById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User"));
    }

    @Transactional(readOnly = true)
    public User findByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", email));
    }

    @Transactional(readOnly = true)
    public User findByPublicId(Long publicId) {
        return userRepository.findByPublicId(publicId)
                .orElseThrow(() -> new ResourceNotFoundException("User"));
    }

    @Transactional(readOnly = true)
    public UserName findNameById(Long id) {
        return userRepository.findNameById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User"));
    }

    @Transactional(readOnly = true)
    public List<UserIdentity> findIdentitiesByPublicIds(Collection<Long> publicIds) {
        if (publicIds.isEmpty()) {
            return List.of();
        }
        return userRepository.findIdentitiesByPublicIds(publicIds);
    }

    @Transactional(readOnly = true)
    public Page<PublicUserSummary> searchUsers(UserSearchCriteria criteria, Pageable pageable) {
        Pageable sortedPageable = getSortedPageable(pageable, getSort(criteria.sortOption()));
        return userRepository.searchUsers(criteria, sortedPageable);
    }

    private Pageable getSortedPageable(Pageable pageable, Sort sort) {
        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort);
    }

    private Sort getSort(UserSortOption sortOption) {
        UserSortOption sort = sortOption != null ? sortOption : UserSortOption.NAME;
        return switch (sort) {
            case NAME -> Sort.by("lastName", "firstName", "id");
            case NEWEST -> Sort.by(Sort.Direction.DESC, "createdAt", "id");
            case OLDEST -> Sort.by(Sort.Direction.ASC, "createdAt", "id");
        };
    }
}
